package com.ken.meeqat.ui.sadqa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

/** What the nisab is measured by: 612.36 g of silver or 87.48 g of gold (7.5 tola and 52.5 tola). */
enum class NisabBasis(val grams: Double) {
    SILVER(612.36),
    GOLD(87.48)
}

/** One fortieth. */
private const val ZAKAT_RATE = 0.025

/**
 * Zakat calculator. The user types today's gold and silver prices (remembered on the phone) and
 * what they own and owe (never stored); it shows the nisab, the net zakatable wealth and the zakat
 * due, in rupees and in US dollars.
 */
@Composable
fun ZakatScreen(
    hapticsEnabled: Boolean,
    vibrationStrength: VibrationStrength,
    onBack: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val prices = rememberCalculatorPrices()
    fun pulse() = AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)

    var currency by rememberSaveable { mutableStateOf(CalcCurrency.INR) }
    var basis by rememberSaveable {
        mutableStateOf(
            prices.saved(CalculatorPrices.NISAB_BASIS)
                ?.let { saved -> NisabBasis.entries.firstOrNull { it.name == saved } }
                ?: NisabBasis.SILVER
        )
    }
    var goldPriceText by rememberSaveable {
        mutableStateOf(prices.saved(CalculatorPrices.goldPerGram(CalcCurrency.INR)).orEmpty())
    }
    var silverPriceText by rememberSaveable {
        mutableStateOf(prices.saved(CalculatorPrices.silverPerGram(CalcCurrency.INR)).orEmpty())
    }
    var rateText by rememberSaveable {
        mutableStateOf(prices.saved(CalculatorPrices.INR_PER_USD) ?: plain(DEFAULT_INR_PER_USD))
    }

    // What the user owns and owes: kept only while the screen is open, never saved.
    var cashText by rememberSaveable { mutableStateOf("") }
    var goldGramsText by rememberSaveable { mutableStateOf("") }
    var silverGramsText by rememberSaveable { mutableStateOf("") }
    var businessText by rememberSaveable { mutableStateOf("") }
    var receivableText by rememberSaveable { mutableStateOf("") }
    var investmentsText by rememberSaveable { mutableStateOf("") }
    var debtsText by rememberSaveable { mutableStateOf("") }

    val rate = rateText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val goldPrice = goldPriceText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val silverPrice = silverPriceText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val goldGrams = amountOf(goldGramsText)
    val silverGrams = amountOf(silverGramsText)

    // A metal that is owned but has no price cannot be valued yet.
    val missingGoldPrice = goldPrice == null && (goldGrams > 0.0 || basis == NisabBasis.GOLD)
    val missingSilverPrice = silverPrice == null && (silverGrams > 0.0 || basis == NisabBasis.SILVER)

    val assets = amountOf(cashText) +
        goldGrams * (goldPrice ?: 0.0) +
        silverGrams * (silverPrice ?: 0.0) +
        amountOf(businessText) +
        amountOf(receivableText) +
        amountOf(investmentsText)
    val netWealth = (assets - amountOf(debtsText)).coerceAtLeast(0.0)
    val nisab: Double? = when (basis) {
        NisabBasis.SILVER -> silverPrice?.let { it * basis.grams }
        NisabBasis.GOLD -> goldPrice?.let { it * basis.grams }
    }
    val valued = !missingGoldPrice && !missingSilverPrice && nisab != null
    val isDue = valued && netWealth > 0.0 && netWealth >= nisab
    val zakat: Double? = when {
        !valued -> null
        isDue -> netWealth * ZAKAT_RATE
        else -> 0.0
    }

    fun inInr(value: Double?): Double? =
        value?.let { if (currency == CalcCurrency.INR) it else rate?.let { r -> it * r } }

    fun inUsd(value: Double?): Double? =
        value?.let { if (currency == CalcCurrency.USD) it else rate?.let { r -> it / r } }

    /** Switches the currency the amounts are typed in, converting what was typed. */
    fun switchCurrency(option: CalcCurrency) {
        if (option == currency) return
        val factor = rate?.let { if (option == CalcCurrency.USD) 1.0 / it else it }
        fun convert(text: String): String =
            if (factor == null || text.isBlank()) text else plain(amountOf(text) * factor)
        cashText = convert(cashText)
        businessText = convert(businessText)
        receivableText = convert(receivableText)
        investmentsText = convert(investmentsText)
        debtsText = convert(debtsText)
        currency = option
        goldPriceText = prices.saved(CalculatorPrices.goldPerGram(option)) ?: convert(goldPriceText)
        silverPriceText = prices.saved(CalculatorPrices.silverPerGram(option)) ?: convert(silverPriceText)
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassScreenHeader(
                title = strings.zakatTitle,
                subtitle = strings.zakatSubtitle,
                onBack = onBack
            )

            // Result first, so the answer is in view as the inputs change.
            GlassSurface(
                cornerRadius = 26.dp,
                borderColor = (if (isDue) palette.accent else palette.accentSecondary).copy(alpha = 0.6f),
                fillTint = palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                CalcResultColumn(
                    label = strings.zakatDue,
                    inr = inInr(zakat),
                    usd = inUsd(zakat),
                    emphasised = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    CalcResultColumn(
                        label = strings.zakatNetWealth,
                        inr = inInr(netWealth),
                        usd = inUsd(netWealth),
                        emphasised = false,
                        roundUp = false,
                        modifier = Modifier.weight(1f)
                    )
                    CalcResultColumn(
                        label = strings.zakatNisab,
                        inr = inInr(nisab),
                        usd = inUsd(nisab),
                        emphasised = false,
                        roundUp = false,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val status = when {
                    missingSilverPrice -> strings.zakatNeedSilverPrice
                    missingGoldPrice -> strings.zakatNeedGoldPrice
                    isDue -> strings.zakatAboveNisab
                    else -> strings.zakatBelowNisab
                }
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isDue) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isDue) palette.accent else palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Today's prices, remembered on the phone
            CalcSection(title = strings.zakatPricesTitle, hint = strings.zakatPricesHint) {
                CurrencyChips(selected = currency) { option ->
                    pulse()
                    switchCurrency(option)
                }
                Spacer(modifier = Modifier.height(10.dp))
                CalcNumberField(
                    label = strings.zakatGoldPerGram,
                    prefix = currency.symbol,
                    value = goldPriceText,
                    placeholder = "0",
                    fieldWidth = 104.dp,
                    onValueChange = {
                        goldPriceText = it
                        prices.save(CalculatorPrices.goldPerGram(currency), it)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                CalcNumberField(
                    label = strings.zakatSilverPerGram,
                    prefix = currency.symbol,
                    value = silverPriceText,
                    placeholder = "0",
                    fieldWidth = 104.dp,
                    onValueChange = {
                        silverPriceText = it
                        prices.save(CalculatorPrices.silverPerGram(currency), it)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                CalcNumberField(
                    label = strings.sadqaExchangeRate,
                    prefix = "1 $ = ₹",
                    value = rateText,
                    placeholder = plain(DEFAULT_INR_PER_USD),
                    onValueChange = {
                        rateText = it
                        prices.save(CalculatorPrices.INR_PER_USD, it)
                    }
                )
            }

            // Nisab basis
            CalcSection(title = strings.zakatNisabTitle, hint = strings.zakatNisabHint) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NisabBasis.entries.forEach { option ->
                        val name = if (option == NisabBasis.SILVER) strings.zakatSilver else strings.zakatGold
                        FrostChip(
                            label = "$name · ${plain(option.grams)} ${strings.zakatGrams}",
                            selected = basis == option,
                            role = Role.RadioButton,
                            onClick = {
                                pulse()
                                basis = option
                                prices.save(CalculatorPrices.NISAB_BASIS, option.name)
                            }
                        )
                    }
                }
            }

            // What the user owns
            CalcSection(title = strings.zakatOwnTitle, hint = strings.zakatOwnHint) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyField(strings.zakatCash, currency, cashText) { cashText = it }
                    CalcNumberField(
                        label = strings.zakatGoldGrams,
                        suffix = strings.zakatGrams,
                        value = goldGramsText,
                        placeholder = "0",
                        onValueChange = { goldGramsText = it }
                    )
                    CalcNumberField(
                        label = strings.zakatSilverGrams,
                        suffix = strings.zakatGrams,
                        value = silverGramsText,
                        placeholder = "0",
                        onValueChange = { silverGramsText = it }
                    )
                    MoneyField(strings.zakatBusiness, currency, businessText) { businessText = it }
                    MoneyField(strings.zakatReceivable, currency, receivableText) { receivableText = it }
                    MoneyField(strings.zakatInvestments, currency, investmentsText) { investmentsText = it }
                }
            }

            // What the user owes
            CalcSection(title = strings.zakatOweTitle, hint = strings.zakatOweHint) {
                MoneyField(strings.zakatDebts, currency, debtsText) { debtsText = it }
            }

            Text(
                text = strings.zakatNote,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

/** An amount of money in the chosen currency. */
@Composable
private fun MoneyField(
    label: String,
    currency: CalcCurrency,
    value: String,
    onValueChange: (String) -> Unit
) {
    CalcNumberField(
        label = label,
        prefix = currency.symbol,
        value = value,
        placeholder = "0",
        fieldWidth = 112.dp,
        onValueChange = onValueChange
    )
}

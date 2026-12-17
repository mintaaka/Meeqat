package com.ken.meeqat.ui.sadqa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.i18n.MeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.util.Locale

/** What the Fitrah is paid in: its measure per person (kg) and a typical price per kg. */
enum class FitrahStaple(
    val id: String,
    /** Half a sa' of wheat, a full sa' of the others (Hanafi measures, rounded). */
    val kgPerPerson: Double,
    val typicalInrPerKg: Double,
    val typicalUsdPerKg: Double
) {
    WHEAT("wheat", 1.75, 40.0, 1.10),
    BARLEY("barley", 3.5, 50.0, 2.50),
    RICE("rice", 3.5, 60.0, 2.00),
    DATES("dates", 3.5, 300.0, 9.00),
    RAISINS("raisins", 3.5, 450.0, 8.00);

    fun typicalPrice(currency: CalcCurrency): Double =
        if (currency == CalcCurrency.INR) typicalInrPerKg else typicalUsdPerKg
}

private const val MAX_PEOPLE = 99

/**
 * Sadqa-e-Fitr calculator: how many people, and either a staple with its price or the fixed amount
 * per person announced locally; the amount for each person and in total, in rupees and in US
 * dollars. The prices typed here are remembered on the phone; nothing leaves it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SadqaFitrScreen(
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

    fun storedPrice(staple: FitrahStaple, currency: CalcCurrency): String =
        prices.saved(CalculatorPrices.fitrahPrice(staple, currency)) ?: plain(staple.typicalPrice(currency))

    var people by rememberSaveable { mutableIntStateOf(1) }
    var staple by rememberSaveable { mutableStateOf(FitrahStaple.WHEAT) }
    // Instead of a staple: the amount per person announced where the user lives.
    var fixedAmount by rememberSaveable { mutableStateOf(false) }
    var currency by rememberSaveable { mutableStateOf(CalcCurrency.INR) }
    var kgText by rememberSaveable { mutableStateOf(plain(FitrahStaple.WHEAT.kgPerPerson)) }
    var priceText by rememberSaveable { mutableStateOf(storedPrice(FitrahStaple.WHEAT, CalcCurrency.INR)) }
    var amountText by rememberSaveable {
        mutableStateOf(prices.saved(CalculatorPrices.fitrahAmount(CalcCurrency.INR)).orEmpty())
    }
    var rateText by rememberSaveable {
        mutableStateOf(prices.saved(CalculatorPrices.INR_PER_USD) ?: plain(DEFAULT_INR_PER_USD))
    }

    fun loadPrices(newStaple: FitrahStaple, newCurrency: CalcCurrency) {
        priceText = storedPrice(newStaple, newCurrency)
        amountText = prices.saved(CalculatorPrices.fitrahAmount(newCurrency)).orEmpty()
    }

    val kg = amountOf(kgText)
    val rate = rateText.toDoubleOrNull()?.takeIf { it > 0.0 }
    val perPerson = if (fixedAmount) amountOf(amountText) else kg * amountOf(priceText)
    val perPersonInr = if (currency == CalcCurrency.INR) perPerson else rate?.let { perPerson * it }
    val perPersonUsd = if (currency == CalcCurrency.USD) perPerson else rate?.let { perPerson / it }
    val typicalPriceText = plain(staple.typicalPrice(currency))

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
                title = strings.sadqaFitrTitle,
                subtitle = strings.sadqaFitrSubtitle,
                onBack = onBack
            )

            // Result first, so the answer is in view as the inputs change.
            GlassSurface(
                cornerRadius = 26.dp,
                borderColor = palette.accent.copy(alpha = 0.6f),
                fillTint = palette.accent.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    CalcResultColumn(
                        label = strings.sadqaPerPerson,
                        inr = perPersonInr,
                        usd = perPersonUsd,
                        emphasised = false,
                        modifier = Modifier.weight(1f)
                    )
                    CalcResultColumn(
                        label = strings.sadqaTotal,
                        inr = perPersonInr?.times(people),
                        usd = perPersonUsd?.times(people),
                        emphasised = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!fixedAmount) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            strings.sadqaQuantityFormat,
                            people,
                            plain(kg),
                            plain(kg * people)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // People
            CalcSection(title = strings.sadqaPeople, hint = strings.sadqaPeopleHint) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    StepButton(
                        icon = Icons.Rounded.Remove,
                        description = strings.sadqaRemovePerson,
                        enabled = people > 1
                    ) {
                        pulse()
                        people = (people - 1).coerceAtLeast(1)
                    }
                    Text(
                        text = people.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(88.dp)
                    )
                    StepButton(
                        icon = Icons.Rounded.Add,
                        description = strings.sadqaAddPerson,
                        enabled = people < MAX_PEOPLE
                    ) {
                        pulse()
                        people = (people + 1).coerceAtMost(MAX_PEOPLE)
                    }
                }
            }

            // A staple and its quantity, or a fixed amount per person
            CalcSection(
                title = strings.sadqaStapleTitle,
                hint = if (fixedAmount) strings.sadqaFixedAmountHint else strings.sadqaQuantityHint
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FitrahStaple.entries.forEach { option ->
                        FrostChip(
                            label = strings.stapleName(option),
                            selected = !fixedAmount && staple == option,
                            role = Role.RadioButton,
                            onClick = {
                                pulse()
                                fixedAmount = false
                                staple = option
                                kgText = plain(option.kgPerPerson)
                                priceText = storedPrice(option, currency)
                            }
                        )
                    }
                    FrostChip(
                        label = strings.sadqaFixedAmount,
                        selected = fixedAmount,
                        leadingIcon = Icons.Rounded.Edit,
                        role = Role.RadioButton,
                        onClick = {
                            pulse()
                            fixedAmount = true
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (fixedAmount) {
                    CalcNumberField(
                        label = strings.sadqaAmountPerPerson,
                        prefix = currency.symbol,
                        value = amountText,
                        placeholder = "0",
                        onValueChange = {
                            amountText = it
                            prices.save(CalculatorPrices.fitrahAmount(currency), it)
                        }
                    )
                } else {
                    CalcNumberField(
                        label = strings.sadqaQuantityPerPerson,
                        suffix = strings.sadqaKg,
                        value = kgText,
                        onValueChange = { kgText = it }
                    )
                }
            }

            // Currency, price and exchange rate
            CalcSection(
                title = strings.sadqaPriceTitle,
                hint = if (fixedAmount) strings.sadqaCurrencyHint else strings.sadqaPriceHint
            ) {
                CurrencyChips(selected = currency) { option ->
                    pulse()
                    if (currency != option) {
                        currency = option
                        loadPrices(staple, option)
                    }
                }
                if (!fixedAmount) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CalcNumberField(
                        label = strings.sadqaPricePerKg,
                        prefix = currency.symbol,
                        value = priceText,
                        placeholder = typicalPriceText,
                        onValueChange = {
                            priceText = it
                            prices.save(CalculatorPrices.fitrahPrice(staple, currency), it)
                        }
                    )
                    if (priceText != typicalPriceText) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FrostChip(
                            label = strings.sadqaTypicalPrice,
                            selected = false,
                            leadingIcon = Icons.Rounded.Restore,
                            compact = true,
                            onClick = {
                                pulse()
                                priceText = typicalPriceText
                                prices.forget(CalculatorPrices.fitrahPrice(staple, currency))
                            }
                        )
                    }
                }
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

            Text(
                text = strings.sadqaNote,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun StepButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    GlassSurface(
        modifier = Modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        capsule = true,
        contentPadding = PaddingValues(0.dp),
        onClick = if (enabled) onClick else null
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) palette.accent else palette.textMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

private fun MeeqatStrings.stapleName(staple: FitrahStaple): String = when (staple) {
    FitrahStaple.WHEAT -> sadqaWheat
    FitrahStaple.BARLEY -> sadqaBarley
    FitrahStaple.RICE -> sadqaRice
    FitrahStaple.DATES -> sadqaDates
    FitrahStaple.RAISINS -> sadqaRaisins
}

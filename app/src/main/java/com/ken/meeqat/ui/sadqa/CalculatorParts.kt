package com.ken.meeqat.ui.sadqa

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/** The two currencies the calculators show: amounts are typed in one and shown in both. */
enum class CalcCurrency(val symbol: String, val chipLabel: String) {
    INR("₹", "₹ INR"),
    USD("$", "$ USD")
}

/** A starting exchange rate, to be corrected to today's rate on the screen. */
internal const val DEFAULT_INR_PER_USD = 88.0

/**
 * The prices typed into the calculators (staple prices, a fixed Fitrah amount, gold and silver,
 * the exchange rate), remembered on this phone so they need typing only when they change.
 * Nothing here leaves the phone, and the amounts of someone's wealth are never stored.
 */
internal class CalculatorPrices(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The saved text for [key], or null when nothing was typed. */
    fun saved(key: String): String? = prefs.getString(key, null)?.takeIf { it.isNotBlank() }

    /** Saves [value] for [key]; a blank value forgets it, so the default returns next time. */
    fun save(key: String, value: String) {
        prefs.edit {
            if (value.isBlank()) remove(key) else putString(key, value)
        }
    }

    fun forget(key: String) {
        prefs.edit { remove(key) }
    }

    companion object {
        private const val FILE = "calculator_prices"
        const val INR_PER_USD = "inr_per_usd"
        const val NISAB_BASIS = "zakat_nisab_basis"
        fun fitrahPrice(staple: FitrahStaple, currency: CalcCurrency) = "fitrah_price_${staple.id}_${currency.name}"
        fun fitrahAmount(currency: CalcCurrency) = "fitrah_amount_${currency.name}"
        fun goldPerGram(currency: CalcCurrency) = "gold_gram_${currency.name}"
        fun silverPerGram(currency: CalcCurrency) = "silver_gram_${currency.name}"
    }
}

@Composable
internal fun rememberCalculatorPrices(): CalculatorPrices {
    val context = LocalContext.current
    return remember(context) { CalculatorPrices(context) }
}

/** A glass section with a title and a hint. */
@Composable
internal fun CalcSection(title: String, hint: String, content: @Composable () -> Unit) {
    val palette = LocalMeeqatPalette.current
    GlassSurface(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

/** ₹ INR / $ USD chips. */
@Composable
internal fun CurrencyChips(selected: CalcCurrency, onSelect: (CalcCurrency) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CalcCurrency.entries.forEach { option ->
            FrostChip(
                label = option.chipLabel,
                selected = selected == option,
                role = Role.RadioButton,
                onClick = { onSelect(option) }
            )
        }
    }
}

/** One result: a label, the amount in rupees and in dollars. */
@Composable
internal fun CalcResultColumn(
    label: String,
    inr: Double?,
    usd: Double?,
    emphasised: Boolean,
    modifier: Modifier = Modifier,
    roundUp: Boolean = true
) {
    val palette = LocalMeeqatPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary
        )
        Text(
            text = inr?.let { rupees(it, roundUp) } ?: "—",
            style = if (emphasised) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (emphasised) palette.accent else palette.textPrimary,
            maxLines = 1
        )
        Text(
            text = usd?.let { dollars(it, roundUp) } ?: "—",
            style = MaterialTheme.typography.titleSmall,
            color = palette.accentSecondary,
            maxLines = 1
        )
    }
}

/** A frosted capsule with a label and a decimal number field; [placeholder] shows while empty. */
@Composable
internal fun CalcNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    prefix: String? = null,
    suffix: String? = null,
    placeholder: String? = null,
    fieldWidth: Dp = 96.dp
) {
    val palette = LocalMeeqatPalette.current
    val textStyle = MaterialTheme.typography.titleMedium.copy(
        color = palette.textPrimary,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.End
    )
    GlassSurface(
        capsule = true,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f)
            )
            if (prefix != null) {
                Text(text = prefix, style = textStyle.copy(color = palette.textSecondary))
                Spacer(modifier = Modifier.width(4.dp))
            }
            BasicTextField(
                value = value,
                onValueChange = { onValueChange(cleanNumber(it)) },
                singleLine = true,
                textStyle = textStyle,
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = palette.textMuted, fontWeight = FontWeight.Normal),
                                maxLines = 1
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.width(fieldWidth)
            )
            if (suffix != null) {
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = suffix, style = textStyle.copy(color = palette.textSecondary))
            }
        }
    }
}

/** Digits and one decimal point (a comma counts as one), at most 9 characters. */
internal fun cleanNumber(raw: String): String {
    val out = StringBuilder()
    var dot = false
    for (ch in raw) {
        when {
            ch.isDigit() -> out.append(ch)
            (ch == '.' || ch == ',') && !dot -> {
                dot = true
                out.append('.')
            }
        }
        if (out.length >= 9) break
    }
    return out.toString()
}

/** The number in a field, or 0 when it is empty. */
internal fun amountOf(text: String): Double = text.toDoubleOrNull() ?: 0.0

/** A number without needless zeros: 1.75, 3.5, 40. */
internal fun plain(value: Double): String =
    BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

/** Rupees to the whole rupee (rounded up when paying, so never short), with Indian grouping. */
internal fun rupees(value: Double, roundUp: Boolean = true): String {
    val whole = BigDecimal.valueOf(value).setScale(0, if (roundUp) RoundingMode.CEILING else RoundingMode.HALF_UP)
    return "₹" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN")).format(whole)
}

/** Dollars to the cent (rounded up when paying). */
internal fun dollars(value: Double, roundUp: Boolean = true): String {
    val cents = BigDecimal.valueOf(value).setScale(2, if (roundUp) RoundingMode.CEILING else RoundingMode.HALF_UP)
    val format = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "$" + format.format(cents)
}

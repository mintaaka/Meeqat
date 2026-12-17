package com.ken.meeqat.data.prayer

import android.content.Context
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.TimetableDayEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Serializable
data class TimetableJsonRoot(
    val source: String? = null,
    val notes: String? = null,
    val entries: List<TimetableJsonRow> = emptyList()
)

@Serializable
data class TimetableJsonRow(
    val date: String,
    val fajr: String,
    val sunrise: String,
    val zawal: String? = null,
    val zuhr: String,
    val asr: String,
    val sunset: String? = null,
    val maghrib: String,
    val isha: String
)

data class TimetableSnapshot(
    val entriesByDateKey: Map<String, TimetableDayEntry>,
    val loadedFrom: String?
) {
    val size: Int get() = entriesByDateKey.size

    fun findForDate(date: LocalDate): TimetableDayEntry? {
        val exactKey = date.format(ISO_DATE_FORMATTER)
        entriesByDateKey[exactKey]?.let { return it }

        val annualKey = date.format(ANNUAL_DATE_FORMATTER)
        return entriesByDateKey[annualKey]
    }

    companion object {
        private val ISO_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE
        private val ANNUAL_DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd", Locale.US)
    }
}

object TimetableParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val timeFormatters24 = listOf(
        DateTimeFormatter.ofPattern("H:mm", Locale.US),
        DateTimeFormatter.ofPattern("HH:mm", Locale.US),
        DateTimeFormatter.ofPattern("H:mm:ss", Locale.US),
        DateTimeFormatter.ofPattern("HH:mm:ss", Locale.US)
    )

    private val timeFormatter12 = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("h:mm")
        .optionalStart()
        .appendPattern(":ss")
        .optionalEnd()
        .appendLiteral(' ')
        .appendPattern("a")
        .toFormatter(Locale.US)

    private val timeFormatter12Compact = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("h:mm")
        .optionalStart()
        .appendPattern(":ss")
        .optionalEnd()
        .appendPattern("a")
        .toFormatter(Locale.US)

    fun parseJson(rawJson: String): Map<String, TimetableDayEntry> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return emptyMap()
        val element = json.parseToJsonElement(trimmed)
        val rows: List<TimetableJsonRow> = when (element) {
            is JsonArray -> json.decodeFromJsonElement(element)
            is JsonObject -> json.decodeFromJsonElement<TimetableJsonRoot>(element).entries
            else -> emptyList()
        }
        val map = LinkedHashMap<String, TimetableDayEntry>(rows.size)
        for (row in rows) {
            val normalizedKey = normalizeDateKey(row.date) ?: continue
            val fajr = parseTime(row.fajr, PrayerType.FAJR) ?: continue
            val sunrise = parseTime(row.sunrise, PrayerType.SUNRISE) ?: continue
            val zawal = row.zawal?.takeIf { it.isNotBlank() }?.let { parseTime(it, PrayerType.NISF_UN_NAHAR) }
            val zuhr = parseTime(row.zuhr, PrayerType.ZUHR) ?: continue
            val asr = parseTime(row.asr, PrayerType.ASR) ?: continue
            val sunset = row.sunset?.takeIf { it.isNotBlank() }?.let { parseTime(it, PrayerType.SUNSET) }
            val maghrib = parseTime(row.maghrib, PrayerType.MAGHRIB) ?: continue
            val isha = parseTime(row.isha, PrayerType.ISHA) ?: continue
            map[normalizedKey] = TimetableDayEntry(
                dateKey = normalizedKey,
                fajr = fajr,
                sunrise = sunrise,
                zawal = zawal,
                zuhr = zuhr,
                asr = asr,
                sunset = sunset,
                maghrib = maghrib,
                isha = isha
            )
        }
        return map
    }

    internal fun normalizeDateKey(raw: String): String? {
        val trimmed = raw.trim()
        val fullMatch = Regex("^(\\d{4})-(\\d{1,2})-(\\d{1,2})$").matchEntire(trimmed)
        if (fullMatch != null) {
            val y = fullMatch.groupValues[1].toInt()
            val m = fullMatch.groupValues[2].toInt()
            val d = fullMatch.groupValues[3].toInt()
            if (m in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(Locale.US, y, m, d)
            }
        }
        val annualDash = Regex("^(\\d{1,2})-(\\d{1,2})$").matchEntire(trimmed)
        if (annualDash != null) {
            val m = annualDash.groupValues[1].toInt()
            val d = annualDash.groupValues[2].toInt()
            if (m in 1..12 && d in 1..31) {
                return "%02d-%02d".format(Locale.US, m, d)
            }
        }
        return null
    }

    internal fun parseTime(raw: String, prayerType: PrayerType): LocalTime? {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isEmpty()) return null

        val hasMeridiem = cleaned.contains("AM", ignoreCase = true) ||
            cleaned.contains("PM", ignoreCase = true)

        if (hasMeridiem) {
            runCatching { return LocalTime.parse(cleaned, timeFormatter12) }
            runCatching { return LocalTime.parse(cleaned, timeFormatter12Compact) }
            return null
        }

        val parsed = timeFormatters24.firstNotNullOfOrNull { formatter ->
            runCatching { LocalTime.parse(cleaned, formatter) }.getOrNull()
        } ?: return null

        return when (prayerType) {
            PrayerType.FAJR, PrayerType.SUNRISE, PrayerType.TAHAJJUD, PrayerType.ISLAMIC_MIDNIGHT -> parsed
            PrayerType.NISF_UN_NAHAR, PrayerType.ZUHR ->
                if (parsed.hour in 1..6) parsed.plusHours(12) else parsed
            PrayerType.ASR, PrayerType.SUNSET, PrayerType.IFTAR, PrayerType.MAGHRIB, PrayerType.ISHA ->
                if (parsed.hour in 1..11) parsed.plusHours(12) else parsed
        }
    }
}

interface TimetableDataSource {
    fun snapshot(method: CalculationMethodOption): TimetableSnapshot
}

class TimetableAssetDataSource(
    private val context: Context
) : TimetableDataSource {

    private val cache = ConcurrentHashMap<CalculationMethodOption, TimetableSnapshot>()

    override fun snapshot(method: CalculationMethodOption): TimetableSnapshot {
        return cache.getOrPut(method) { loadFromAssets(method) }
    }

    private fun loadFromAssets(method: CalculationMethodOption): TimetableSnapshot {
        val assetName = method.jsonAssetName
            ?: return TimetableSnapshot(entriesByDateKey = emptyMap(), loadedFrom = null)
        val jsonEntries = runCatching {
            context.assets.open(assetName)
                .bufferedReader()
                .use { TimetableParser.parseJson(it.readText()) }
        }.getOrDefault(emptyMap())

        return if (jsonEntries.isNotEmpty()) {
            TimetableSnapshot(entriesByDateKey = jsonEntries, loadedFrom = assetName)
        } else {
            TimetableSnapshot(entriesByDateKey = emptyMap(), loadedFrom = null)
        }
    }
}

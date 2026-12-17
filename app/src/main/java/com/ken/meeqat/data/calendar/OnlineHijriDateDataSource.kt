package com.ken.meeqat.data.calendar

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

data class ParsedHijriDate(
    val day: Int,
    val monthNumber: Int,
    val year: Int
)

sealed interface OnlineHijriFetchOutcome {
    data class Success(val parsed: ParsedHijriDate) : OnlineHijriFetchOutcome
    data object Offline : OnlineHijriFetchOutcome
    data object NetworkOrParseFailure : OnlineHijriFetchOutcome
}

interface OnlineHijriDateDataSource {
    suspend fun fetchTodayHijriDate(): OnlineHijriFetchOutcome
}

object HamariWebHijriParser {

    // Matches headline statements like "Islamic date in Pakistan is 04 Rajab 1448" or
    // "Today Islamic Date in Pakistan: 04 Rajab 1448" / "04 Rajab 1448 AH".
    private val headlineIsRegex = Regex(
        """Islamic\s+date(?:\s+today)?\s+in\s+Pakistan\s+(?:is|:|-)\s*(\d{1,2})\s+([A-Za-z'\-\s]{3,28}?)\s+(14\d{2}|15\d{2})\b""",
        RegexOption.IGNORE_CASE
    )

    private val headlineFallbackRegex = Regex(
        """\b(\d{1,2})\s+([A-Za-z][A-Za-z'\-\s]{2,26}?)\s+(14\d{2}|15\d{2})\b""",
        RegexOption.IGNORE_CASE
    )

    private val monthMap: Map<String, Int> = mapOf(
        "muharram" to 1, "moharram" to 1, "muharam" to 1, "moharam" to 1, "muharram ul haram" to 1,
        "safar" to 2, "safr" to 2, "safar ul muzaffar" to 2,
        "rabi ul awwal" to 3, "rabi al awwal" to 3, "rabi awwal" to 3, "rabi ul awal" to 3,
        "rabi al awal" to 3, "rabi i" to 3, "rabi 1" to 3,
        "rabi us sani" to 4, "rabi ul sani" to 4, "rabi al thani" to 4, "rabi thani" to 4,
        "rabi al sani" to 4, "rabi us thani" to 4, "rabi ii" to 4, "rabi 2" to 4,
        "jamadi ul awwal" to 5, "jamadi al awwal" to 5, "jumada al awwal" to 5,
        "jumada ul awwal" to 5, "jumada al ula" to 5, "jamadi ul awal" to 5, "jumada i" to 5,
        "jamadi us sani" to 6, "jamadi ul sani" to 6, "jamadi ul akhir" to 6,
        "jumada al thani" to 6, "jumada ul thani" to 6, "jumada al akhirah" to 6,
        "jumada al sani" to 6, "jumada ii" to 6,
        "rajab" to 7, "rajab ul murajjab" to 7,
        "shaban" to 8, "sha ban" to 8, "shaaban" to 8, "shaban ul muazzam" to 8,
        "ramadan" to 9, "ramazan" to 9, "ramzan" to 9, "ramadhan" to 9, "ramazan ul mubarak" to 9,
        "shawwal" to 10, "shawal" to 10, "shawwal ul mukarram" to 10,
        "zilqad" to 11, "zilqadah" to 11, "zulqadah" to 11, "ziquad" to 11, "ziqad" to 11,
        "dhu al qidah" to 11, "dhu al qadah" to 11, "dhul qadah" to 11, "dhul qidah" to 11,
        "zul qadah" to 11, "zul qidah" to 11,
        "zilhaj" to 12, "zil hajj" to 12, "zil haj" to 12, "zilhijjah" to 12, "zulhijjah" to 12,
        "zul hijjah" to 12, "dhu al hijjah" to 12, "dhul hijjah" to 12, "zul hajj" to 12
    )

    /**
     * Parses ONLY the headline / meta description Islamic date from HamariWeb HTML.
     * Deliberately ignores "Current Islamic Month", ordinal month labels ("5th month"),
     * and body tables that frequently contradict the headline date.
     */
    fun parseHtml(html: String): ParsedHijriDate? {
        if (html.isBlank()) return null
        return runCatching {
            val doc = Jsoup.parse(html)

            // 1. Check meta description and og:description first
            val metaCandidates = listOfNotNull(
                doc.selectFirst("meta[property=og:description]")?.attr("content")?.trim(),
                doc.selectFirst("meta[name=description]")?.attr("content")?.trim(),
                doc.selectFirst("meta[property=og:title]")?.attr("content")?.trim()
            ).filter { it.isNotEmpty() }

            for (text in metaCandidates) {
                extractHeadlineDate(text)?.let { return@runCatching it }
            }

            // 2. Check the first heading / headline element describing "Islamic Date Today in Pakistan"
            val headingCandidates = doc.select("h1, h2, .islamic_date, .today_date, .date_box, title")
                .map { it.text().trim() }
                .filter { line ->
                    line.isNotEmpty() &&
                        !line.contains("Current Islamic Month", ignoreCase = true) &&
                        !Regex("""\b\d{1,2}(?:st|nd|rd|th)\s+month\b""", RegexOption.IGNORE_CASE).containsMatchIn(line)
                }

            val prioritizedHeadings = headingCandidates.sortedByDescending {
                it.contains("Islamic Date", ignoreCase = true) ||
                    it.contains("Pakistan", ignoreCase = true)
            }

            for (text in prioritizedHeadings) {
                extractHeadlineDate(text)?.let { return@runCatching it }
            }

            null
        }.getOrNull()
    }

    internal fun extractHeadlineDate(text: String): ParsedHijriDate? {
        val cleanedText = text
            .split('\n', '|')
            .filterNot { segment ->
                segment.contains("Current Islamic Month", ignoreCase = true) ||
                    Regex("""\b\d{1,2}(?:st|nd|rd|th)\s+month\b""", RegexOption.IGNORE_CASE).containsMatchIn(segment)
            }
            .joinToString(" ")

        if (cleanedText.isBlank()) return null

        for (match in headlineIsRegex.findAll(cleanedText)) {
            buildParsedDate(
                dayStr = match.groupValues[1],
                monthStr = match.groupValues[2],
                yearStr = match.groupValues[3]
            )?.let { return it }
        }

        for (match in headlineFallbackRegex.findAll(cleanedText)) {
            buildParsedDate(
                dayStr = match.groupValues[1],
                monthStr = match.groupValues[2],
                yearStr = match.groupValues[3]
            )?.let { return it }
        }

        return null
    }

    private fun buildParsedDate(dayStr: String, monthStr: String, yearStr: String): ParsedHijriDate? {
        val day = dayStr.toIntOrNull() ?: return null
        val year = yearStr.toIntOrNull() ?: return null
        if (day !in 1..30 || year !in 1400..1550) return null

        val normalizedMonth = monthStr
            .lowercase(Locale.US)
            .replace("'", " ")
            .replace("’", " ")
            .replace("-", " ")
            .replace(Regex("""\b(ah|ad)\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()

        val monthNumber = monthMap[normalizedMonth] ?: return null
        return ParsedHijriDate(day = day, monthNumber = monthNumber, year = year)
    }

    fun isValidAgainstLocal(
        parsed: ParsedHijriDate,
        referenceLocalCivilDate: LocalDate,
        maxDiffDays: Long = PrayerCalculationConfig.HIJRI_VALIDATION_MAX_DIFF_DAYS
    ): Boolean {
        if (parsed.day !in 1..30) return false
        val parsedAsHijrah = runCatching {
            HijrahDate.of(parsed.year, parsed.monthNumber, parsed.day)
        }.getOrNull() ?: return false
        val parsedAsGregorian = LocalDate.from(parsedAsHijrah)
        return abs(ChronoUnit.DAYS.between(referenceLocalCivilDate, parsedAsGregorian)) <= maxDiffDays
    }
}

class HamariWebHijriDateDataSource(
    private val context: Context,
    private val okHttpClient: OkHttpClient
) : OnlineHijriDateDataSource {

    override suspend fun fetchTodayHijriDate(): OnlineHijriFetchOutcome = withContext(Dispatchers.IO) {
        if (!isNetworkAvailable()) return@withContext OnlineHijriFetchOutcome.Offline

        val parsed = runCatching {
            val request = Request.Builder()
                .url(PrayerCalculationConfig.HAMARIWEB_HIJRI_URL)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                HamariWebHijriParser.parseHtml(body)
            }
        }.getOrNull()

        if (parsed != null) {
            OnlineHijriFetchOutcome.Success(parsed)
        } else {
            OnlineHijriFetchOutcome.NetworkOrParseFailure
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

package com.ken.meeqat

import com.ken.meeqat.data.calendar.HamariWebHijriParser
import com.ken.meeqat.data.calendar.ParsedHijriDate
import com.ken.meeqat.data.calendar.UmmAlQuraHijriCalendarService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class HamariWebHijriParserTest {

    @Test
    fun `parses headline date from saved HamariWeb HTML and ignores contradicting body month lines`() {
        val savedHamariWebHtml = """
            <!doctype html>
            <html lang="en">
            <head>
                <title>Today Islamic Date in Pakistan - 04 Rajab 1448 AH</title>
                <meta property="og:description" content="Today Islamic date in Pakistan is 04 Rajab 1448 AH, Sunday 13 December 2026." />
                <meta name="description" content="Islamic date in Pakistan is 04 Rajab 1448." />
            </head>
            <body>
                <header>
                    <h1>Islamic Date Today in Pakistan - 04 Rajab 1448</h1>
                </header>
                <section class="details">
                    <p>Current Islamic Month: Jumada al-Awwal (5th month)</p>
                    <div>21 Jumada al-Awwal 1448 AH</div>
                    <table>
                        <tr><td>01 Jamadi ul Awwal 1448</td><td>November 2026</td></tr>
                    </table>
                </section>
            </body>
            </html>
        """.trimIndent()

        val parsed = HamariWebHijriParser.parseHtml(savedHamariWebHtml)
        assertNotNull(parsed)
        assertEquals(ParsedHijriDate(day = 4, monthNumber = 7, year = 1448), parsed)
    }

    @Test
    fun `handles HamariWeb HTML where meta description differs or month line appears first in body`() {
        val htmlWithBodyDistractor = """
            <!doctype html>
            <html>
            <head>
                <title>Islamic Date</title>
                <meta property="og:description" content="Current Islamic Month: 5th month Jamadi ul Awwal 1448 AH" />
            </head>
            <body>
                <h1>Today Islamic Date in Pakistan: 14 Sha'ban 1448 AH</h1>
                <p>Current Islamic Month: Rajab (7th month) 10 Rajab 1448</p>
            </body>
            </html>
        """.trimIndent()

        val parsed = HamariWebHijriParser.parseHtml(htmlWithBodyDistractor)
        assertEquals(ParsedHijriDate(day = 14, monthNumber = 8, year = 1448), parsed)
    }

    @Test
    fun `maps spelling variants across Islamic months`() {
        val shaban = HamariWebHijriParser.extractHeadlineDate("Islamic date in Pakistan is 15 Shaban 1448")
        val ramzan = HamariWebHijriParser.extractHeadlineDate("Islamic date today in Pakistan is 1 Ramzan 1448")
        val zilHajj = HamariWebHijriParser.extractHeadlineDate("Islamic date in Pakistan is 10 Zil Hajj 1448")
        val dhulHijjah = HamariWebHijriParser.extractHeadlineDate("Islamic date in Pakistan is 9 Dhul Hijjah 1448")
        val jamadiAwwal = HamariWebHijriParser.extractHeadlineDate("Islamic date in Pakistan is 21 Jamadi ul Awwal 1448")

        assertEquals(ParsedHijriDate(15, 8, 1448), shaban)
        assertEquals(ParsedHijriDate(1, 9, 1448), ramzan)
        assertEquals(ParsedHijriDate(10, 12, 1448), zilHajj)
        assertEquals(ParsedHijriDate(9, 12, 1448), dhulHijjah)
        assertEquals(ParsedHijriDate(21, 5, 1448), jamadiAwwal)
    }

    @Test
    fun `ignores invalid days or contradicting body-only text`() {
        val invalidDayHtml = """
            <html><body>
            <h1>Islamic date in Pakistan is 31 Rajab 1448</h1>
            </body></html>
        """.trimIndent()
        val missingHeadlineHtml = """
            <html><body>
            <p>Current Islamic Month: 5th month 04 Jumada al-Awwal 1448</p>
            </body></html>
        """.trimIndent()

        assertNull(HamariWebHijriParser.parseHtml(invalidDayHtml))
        assertNull(HamariWebHijriParser.parseHtml(missingHeadlineHtml))
    }

    @Test
    fun `validates parsed date within 2 days of local Umm al-Qura calculation`() {
        val referenceCivil = LocalDate.of(2026, 12, 13)
        val service = UmmAlQuraHijriCalendarService()
        val localBaseline = service.getHijriDate(referenceCivil, adjustmentDays = 0)

        val matchingOnline = ParsedHijriDate(
            day = localBaseline.day,
            monthNumber = localBaseline.monthNumber,
            year = localBaseline.year
        )
        assertTrue(HamariWebHijriParser.isValidAgainstLocal(matchingOnline, referenceCivil))

        val offByMonth = ParsedHijriDate(day = 1, monthNumber = 1, year = 1448)
        assertFalse(HamariWebHijriParser.isValidAgainstLocal(offByMonth, referenceCivil))
    }

    @Test
    fun `local Hijri calculation rolls over at local Maghrib time`() {
        val service = UmmAlQuraHijriCalendarService()
        val zone = ZoneId.of("Asia/Kolkata")
        val date = LocalDate.of(2026, 12, 13)
        val maghribInstant = ZonedDateTime.of(date, LocalTime.of(17, 20), zone).toInstant()

        val beforeMaghrib: Instant = ZonedDateTime.of(date, LocalTime.of(17, 19), zone).toInstant()
        val afterMaghrib: Instant = ZonedDateTime.of(date, LocalTime.of(17, 21), zone).toInstant()

        val rolledBefore = !beforeMaghrib.isBefore(maghribInstant)
        val rolledAfter = !afterMaghrib.isBefore(maghribInstant)

        val beforeDate = service.getHijriDate(date, adjustmentDays = 0, rolledOverAtMaghrib = rolledBefore)
        val afterDate = service.getHijriDate(date, adjustmentDays = 0, rolledOverAtMaghrib = rolledAfter)

        assertFalse(rolledBefore)
        assertTrue(rolledAfter)
        assertTrue(afterDate.day != beforeDate.day || afterDate.monthNumber != beforeDate.monthNumber)
    }
}

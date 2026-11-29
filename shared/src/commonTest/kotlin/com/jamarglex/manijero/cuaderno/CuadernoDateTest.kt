package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CuadernoDateTest {
    @Test
    fun a_leap_day_exists_only_in_a_leap_year() {
        assertEquals(CuadernoDate(2028, 2, 29), CuadernoDate.parse("2028-02-29"))
        assertNull(CuadernoDate.parse("2027-02-29"))
        assertNull(CuadernoDate.parse("2100-02-29"), "a century is not a leap year")
        assertEquals(CuadernoDate(2000, 2, 29), CuadernoDate.parse("2000-02-29"))
        assertEquals(29, CuadernoDate.daysInMonth(2028, 2))
        assertEquals(28, CuadernoDate.daysInMonth(2027, 2))
    }

    @Test
    fun the_stored_text_is_one_iso_day_and_nothing_else() {
        val date = CuadernoDate(2026, 3, 1)
        assertEquals("2026-03-01", date.toIsoString())
        assertEquals(date, CuadernoDate.parse(date.toIsoString()))
        for (value in listOf(
            null,
            "",
            "2026-3-1",
            "2026/03/01",
            "2026-03-01T00:00",
            "26-03-01",
            "2026-13-01",
            "2026-00-10",
            "2026-04-31",
            "2026-03-00",
            "+206-03-01",
            "2026-03-1a",
        )) {
            assertNull(CuadernoDate.parse(value), "accepted an invalid day: $value")
        }
        assertFailsWith<IllegalArgumentException> { CuadernoDate(999, 3, 1) }
        assertFailsWith<IllegalArgumentException> { CuadernoDate(2026, 2, 30) }
    }

    @Test
    fun a_label_needs_two_consecutive_four_digit_years() {
        assertEquals(2026, CampaignLabel.parse("2026/2027")?.firstYear)
        assertNull(CampaignLabel.parse("2026/2028"))
        assertNull(CampaignLabel.parse("2026/2026"))
        assertNull(CampaignLabel.parse("26/2027"))
        assertNull(CampaignLabel.parse("0999/1000"))
        assertNull(CampaignLabel.parse("9999/10000"))
        assertNull(CampaignLabel.parse(null))
        assertEquals("9998/9999", CampaignLabel(9998).text)
    }

    @Test
    fun the_march_defaults_bound_a_campaign() {
        val label = CampaignLabel(2026)
        assertEquals(CuadernoDate(2026, 3, 1), label.defaultStart)
        assertEquals(CuadernoDate(2027, 2, 28), label.defaultEnd)
        assertEquals(CuadernoDate(2028, 2, 29), CampaignLabel(2027).defaultEnd)
    }

    @Test
    fun the_march_label_of_a_day_changes_on_the_first_of_march() {
        assertEquals("2025/2026", CampaignLabel.forDate(CuadernoDate(2026, 2, 28)).text)
        assertEquals("2026/2027", CampaignLabel.forDate(CuadernoDate(2026, 3, 1)).text)
        assertEquals("2026/2027", CampaignLabel.forDate(CuadernoDate(2027, 1, 15)).text)
    }

    @Test
    fun advice_prefers_a_containing_campaign_then_the_newest_label_then_a_draft() {
        val adjusted = Campaña(
            id = "campaign-0",
            label = "2025/2026",
            start = CuadernoDate(2025, 9, 1),
            end = CuadernoDate(2026, 6, 30),
        )
        val march = Campaña(
            id = "campaign-1",
            label = "2026/2027",
            start = CuadernoDate(2026, 3, 1),
            end = CuadernoDate(2026, 6, 30),
        )
        val campaigns = listOf(adjusted, march)

        assertEquals(
            CampaignAdvice.Containing(adjusted),
            adviseCampaign(campaigns, CuadernoDate(2026, 1, 10)),
        )
        assertEquals(
            CampaignAdvice.Newest(march),
            adviseCampaign(campaigns, CuadernoDate(2026, 10, 1)),
        )
        assertEquals(
            CampaignAdvice.Newest(march),
            adviseCampaign(campaigns.reversed(), CuadernoDate(2027, 3, 1)),
        )
        assertEquals(
            CampaignAdvice.Suggested(
                label = "2027/2028",
                start = CuadernoDate(2027, 3, 1),
                end = CuadernoDate(2028, 2, 29),
            ),
            adviseCampaign(emptyList(), CuadernoDate(2027, 3, 1)),
        )
    }

    @Test
    fun a_containing_campaign_wins_over_a_newer_label() {
        val current = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
        val next = Campaña("campaign-1", "2027/2028", CuadernoDate(2027, 3, 1), CuadernoDate(2028, 2, 29))

        assertEquals(
            CampaignAdvice.Containing(current),
            adviseCampaign(listOf(current, next), CuadernoDate(2026, 11, 29)),
        )
        val old = Campaña("campaign-2", "2025/2026", CuadernoDate(2025, 3, 1), CuadernoDate(2026, 2, 28))
        assertEquals(
            CampaignAdvice.Newest(next),
            adviseCampaign(listOf(next, old), CuadernoDate(2026, 11, 29)),
        )
    }

    @Test
    fun an_adjusted_campaign_says_so_without_storing_a_flag() {
        val label = CampaignLabel(2026)
        val standard = Campaña("campaign-0", label.text, label.defaultStart, label.defaultEnd)
        assertEquals(false, standard.datesAdjusted)
        assertEquals(true, standard.copy(start = CuadernoDate(2026, 2, 1)).datesAdjusted)
        assertEquals(true, standard.copy(end = CuadernoDate(2027, 3, 31)).datesAdjusted)
        val next = CampaignLabel(2027)
        assertEquals(
            false,
            Campaña("campaign-1", next.text, next.defaultStart, next.defaultEnd).datesAdjusted,
        )
    }
}

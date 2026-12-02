package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals

class CampaignAddTest {
    private fun stored(vararg years: Int): List<Campaña> = years.map {
        val label = CampaignLabel(it)
        Campaña(id = "c$it", label = label.text, start = label.defaultStart, end = label.defaultEnd)
    }

    private val today = CuadernoDate(2026, 11, 29)

    @Test
    fun suggestion_starts_at_the_label_year_of_today() {
        assertEquals(2026, suggestedNewCampaignYear(emptyList(), today))
        assertEquals(2025, suggestedNewCampaignYear(emptyList(), CuadernoDate(2026, 2, 28)))
    }

    @Test
    fun suggestion_skips_stored_labels_forward_only() {
        assertEquals(2027, suggestedNewCampaignYear(stored(2026), today))
        assertEquals(2029, suggestedNewCampaignYear(stored(2026, 2027, 2028), today))
        assertEquals(2026, suggestedNewCampaignYear(stored(2024, 2027), today))
    }

    @Test
    fun suggestion_is_null_when_no_year_is_left() {
        assertEquals(null, suggestedNewCampaignYear(stored(9998), CuadernoDate(9999, 6, 1)))
        assertEquals(9998, suggestedNewCampaignYear(emptyList(), CuadernoDate(9999, 6, 1)))
    }

    @Test
    fun invalid_years_are_a_year_problem() {
        for (text in listOf("", "  ", "202", "20266", "20a6", "999", "9999", "abcd", "٢٠٢٦")) {
            assertEquals(
                ParsedNewCampaignYear.Problem(NewCampaignLabelProblem.YEAR),
                parseNewCampaignYear(text, emptyList()),
                "for '$text'",
            )
        }
    }

    @Test
    fun a_stored_label_is_taken_and_a_free_one_parses() {
        assertEquals(
            ParsedNewCampaignYear.Problem(NewCampaignLabelProblem.TAKEN),
            parseNewCampaignYear("2026", stored(2026)),
        )
        assertEquals(ParsedNewCampaignYear.Label(CampaignLabel(2024)), parseNewCampaignYear(" 2024 ", stored(2026)))
        assertEquals(ParsedNewCampaignYear.Label(CampaignLabel(9998)), parseNewCampaignYear("9998", emptyList()))
    }
}

package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CampaignDatesTest {
    @Test
    fun three_numeric_fields_read_as_one_exact_day() {
        val parsed = assertIs<ParsedCampaignDate.Parsed>(parseCampaignDate("1", "3", "2026"))
        assertEquals(CuadernoDate(2026, 3, 1), parsed.date)
        assertEquals(
            CuadernoDate(2028, 2, 29),
            assertIs<ParsedCampaignDate.Parsed>(parseCampaignDate("29", "2", "2028")).date,
        )
        assertEquals(
            CuadernoDate(2026, 3, 1),
            assertIs<ParsedCampaignDate.Parsed>(parseCampaignDate(" 01 ", " 03 ", " 2026 ")).date,
        )
        assertNull(parsed.problemOrNull())
    }

    @Test
    fun a_blank_field_is_incomplete_and_never_defaulted() {
        for (fields in listOf(
            Triple("", "3", "2026"),
            Triple("1", "", "2026"),
            Triple("1", "3", ""),
            Triple(" ", " ", " "),
        )) {
            assertEquals(
                ParsedCampaignDate.Incomplete,
                parseCampaignDate(fields.first, fields.second, fields.third),
            )
        }
        assertEquals(CampaignDateProblem.INCOMPLETE, ParsedCampaignDate.Incomplete.problemOrNull())
    }

    @Test
    fun a_year_needs_four_digits_in_the_stored_range() {
        for (year in listOf("26", "026", "20026", "20a6", "0999", "0000")) {
            assertEquals(
                ParsedCampaignDate.YearOutOfRange,
                parseCampaignDate("1", "3", year),
                "accepted the year $year",
            )
        }
        assertEquals(CampaignDateProblem.YEAR, ParsedCampaignDate.YearOutOfRange.problemOrNull())
    }

    @Test
    fun a_day_that_does_not_exist_is_impossible() {
        for (fields in listOf(
            Triple("31", "2", "2026"),
            Triple("29", "2", "2027"),
            Triple("0", "3", "2026"),
            Triple("1", "0", "2026"),
            Triple("1", "13", "2026"),
            Triple("a", "3", "2026"),
            Triple("1", "b", "2026"),
            Triple("001", "3", "2026"),
        )) {
            assertEquals(
                ParsedCampaignDate.Impossible,
                parseCampaignDate(fields.first, fields.second, fields.third),
                "accepted ${fields.first}/${fields.second}/${fields.third}",
            )
        }
        assertEquals(
            CampaignDateProblem.IMPOSSIBLE,
            ParsedCampaignDate.Impossible.problemOrNull(),
        )
    }

    @Test
    fun the_range_needs_an_end_after_the_start() {
        assertEquals(
            CampaignRange.Valid(CuadernoDate(2026, 3, 1), CuadernoDate(2026, 6, 30)),
            validateCampaignRange("1", "3", "2026", "30", "6", "2026"),
        )
        assertEquals(
            CampaignRange.Invalid(startProblem = null, endProblem = null, order = true),
            validateCampaignRange("1", "3", "2026", "1", "3", "2026"),
        )
        assertEquals(
            CampaignRange.Invalid(startProblem = null, endProblem = null, order = true),
            validateCampaignRange("2", "3", "2026", "1", "3", "2026"),
        )
    }

    @Test
    fun a_field_problem_is_reported_before_the_order() {
        assertEquals(
            CampaignRange.Invalid(startProblem = null, endProblem = CampaignDateProblem.IMPOSSIBLE),
            validateCampaignRange("1", "3", "2026", "31", "2", "2026"),
        )
        assertEquals(
            CampaignRange.Invalid(startProblem = CampaignDateProblem.INCOMPLETE, endProblem = null),
            validateCampaignRange("", "3", "2026", "1", "3", "2025"),
        )
    }

    @Test
    fun one_date_format_everywhere_has_no_month_names() {
        assertEquals("1/3/2026", CuadernoDate(2026, 3, 1).dayMonthYearText())
        assertEquals("28/2/2027", CuadernoDate(2027, 2, 28).dayMonthYearText())
    }
}

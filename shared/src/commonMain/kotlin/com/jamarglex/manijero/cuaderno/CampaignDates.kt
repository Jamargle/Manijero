package com.jamarglex.manijero.cuaderno

/**
 * Why a typed campaña date could not become a [CuadernoDate]. The UI copy for each lives in
 * `strings.xml`; this enum only lets the state and the screen agree on which one to show.
 */
enum class CampaignDateProblem {
    /** One of the three fields is empty. */
    INCOMPLETE,

    /** A non-numeric value, a month outside 1–12, or a day the month does not have. */
    IMPOSSIBLE,

    /** The year is not four digits or is outside the stored range (1000–9999). */
    YEAR,
}

/** The result of reading the three typed fields of one campaña date. */
sealed interface ParsedCampaignDate {
    /** A real calendar day. */
    data class Parsed(val date: CuadernoDate) : ParsedCampaignDate

    /** One of the fields is blank, so there is nothing to judge yet. */
    data object Incomplete : ParsedCampaignDate

    /** The day, month, or non-numeric value cannot be a real date. */
    data object Impossible : ParsedCampaignDate

    /** The year is not a four-digit year in the stored range. */
    data object YearOutOfRange : ParsedCampaignDate
}

/**
 * Reads `day`, `month` and `year` as one exact campaign date, forgivingly.
 *
 * A blank field is [ParsedCampaignDate.Incomplete], a year that is not four digits (1000–9999) is
 * [ParsedCampaignDate.YearOutOfRange], and anything else that is not a real day is
 * [ParsedCampaignDate.Impossible]. Leading zeros are accepted so `03` reads as March, and nothing is
 * defaulted: the caller keeps the typed text and decides which message to show.
 */
fun parseCampaignDate(day: String, month: String, year: String): ParsedCampaignDate {
    val dayText = day.trim()
    val monthText = month.trim()
    val yearText = year.trim()
    if (dayText.isEmpty() || monthText.isEmpty() || yearText.isEmpty()) {
        return ParsedCampaignDate.Incomplete
    }
    if (yearText.length != 4 || yearText.any { it !in '0'..'9' }) {
        return ParsedCampaignDate.YearOutOfRange
    }
    val yearValue = yearText.toInt()
    if (yearValue !in CuadernoDate.MIN_YEAR..CuadernoDate.MAX_YEAR) {
        return ParsedCampaignDate.YearOutOfRange
    }
    if (dayText.length > 2 || monthText.length > 2) return ParsedCampaignDate.Impossible
    if (dayText.any { it !in '0'..'9' } || monthText.any { it !in '0'..'9' }) {
        return ParsedCampaignDate.Impossible
    }
    val dayValue = dayText.toInt()
    val monthValue = monthText.toInt()
    if (monthValue !in 1..12) return ParsedCampaignDate.Impossible
    if (dayValue !in 1..CuadernoDate.daysInMonth(yearValue, monthValue)) {
        return ParsedCampaignDate.Impossible
    }
    return ParsedCampaignDate.Parsed(CuadernoDate(yearValue, monthValue, dayValue))
}

/** The problem this parse result carries, or `null` when it is a real date. */
internal fun ParsedCampaignDate.problemOrNull(): CampaignDateProblem? = when (this) {
    is ParsedCampaignDate.Parsed -> null
    ParsedCampaignDate.Incomplete -> CampaignDateProblem.INCOMPLETE
    ParsedCampaignDate.Impossible -> CampaignDateProblem.IMPOSSIBLE
    ParsedCampaignDate.YearOutOfRange -> CampaignDateProblem.YEAR
}

/** The two dates read from the six editor fields, or the reason one side cannot be used. */
sealed interface CampaignRange {
    /** Both dates exist and the end is after the start. */
    data class Valid(val start: CuadernoDate, val end: CuadernoDate) : CampaignRange

    /**
     * At least one side needs correction. [startProblem] and [endProblem] belong to their own date
     * group, and [order] is set only when both dates exist but the end is not after the start.
     */
    data class Invalid(
        val startProblem: CampaignDateProblem?,
        val endProblem: CampaignDateProblem?,
        val order: Boolean = false,
    ) : CampaignRange
}

/**
 * Reads the six typed fields into one range. A field problem wins over the order check, so a person
 * who typed `31/2` reads that message rather than an order message they cannot act on.
 */
fun validateCampaignRange(
    startDay: String,
    startMonth: String,
    startYear: String,
    endDay: String,
    endMonth: String,
    endYear: String,
): CampaignRange {
    val start = parseCampaignDate(startDay, startMonth, startYear)
    val end = parseCampaignDate(endDay, endMonth, endYear)
    val startProblem = start.problemOrNull()
    val endProblem = end.problemOrNull()
    if (startProblem != null || endProblem != null) {
        return CampaignRange.Invalid(startProblem = startProblem, endProblem = endProblem)
    }
    val startDate = (start as ParsedCampaignDate.Parsed).date
    val endDate = (end as ParsedCampaignDate.Parsed).date
    if (endDate <= startDate) {
        return CampaignRange.Invalid(startProblem = null, endProblem = null, order = true)
    }
    return CampaignRange.Valid(startDate, endDate)
}

/** `1/3/2026` — the one date format every cuaderno surface shows. */
fun CuadernoDate.dayMonthYearText(): String = "$day/$month/$year"

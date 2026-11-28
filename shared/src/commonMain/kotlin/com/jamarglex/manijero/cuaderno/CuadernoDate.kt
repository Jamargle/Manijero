package com.jamarglex.manijero.cuaderno

/**
 * One exact calendar day, with no time and no timezone.
 *
 * The cuaderno never reads a clock: callers pass "today" in, so the same stored record means the
 * same day on a phone in Madrid and a computer that changed timezone, and no test needs to fake time.
 * The value is stored as ISO `YYYY-MM-DD`; a year without four digits and an impossible day of the
 * month are refused at construction, so a known-bad date can never reach the store.
 */
data class CuadernoDate(val year: Int, val month: Int, val day: Int) : Comparable<CuadernoDate> {
    init {
        require(year in MIN_YEAR..MAX_YEAR) { "The year is out of the supported range" }
        require(month in 1..12) { "The month is out of range" }
        require(day in 1..daysInMonth(year, month)) { "That day does not exist in the month" }
    }

    /** The ISO `YYYY-MM-DD` text this date is stored as. */
    fun toIsoString(): String = buildString {
        append(year.toString().padStart(4, '0'))
        append('-')
        append(month.toString().padStart(2, '0'))
        append('-')
        append(day.toString().padStart(2, '0'))
    }

    override fun compareTo(other: CuadernoDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    companion object {
        const val MIN_YEAR: Int = 1000
        const val MAX_YEAR: Int = 9999

        /** The stored ISO `YYYY-MM-DD`, or `null` when [value] is not exactly one valid date. */
        fun parse(value: String?): CuadernoDate? {
            if (value == null || value.length != ISO_LENGTH) return null
            if (value[4] != '-' || value[7] != '-') return null
            if (value.withIndex().any { (index, character) ->
                    index != 4 && index != 7 && character !in '0'..'9'
                }
            ) {
                return null
            }
            return runCatching {
                CuadernoDate(
                    year = value.substring(0, 4).toInt(),
                    month = value.substring(5, 7).toInt(),
                    day = value.substring(8, 10).toInt(),
                )
            }.getOrNull()
        }

        fun isLeapYear(year: Int): Boolean =
            year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

        fun daysInMonth(year: Int, month: Int): Int = when (month) {
            2 -> if (isLeapYear(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }

        private const val ISO_LENGTH = 10
    }
}

/**
 * A campaña label: two consecutive four-digit years, `YYYY/YYYY`.
 *
 * The label is the identity a person reads; it also fixes the March-to-March default dates, which
 * are derived here instead of being stored again. A campaign whose stored dates differ from those
 * defaults is an adjusted one, so no flag can go stale.
 */
data class CampaignLabel(val firstYear: Int) {
    init {
        require(firstYear in CuadernoDate.MIN_YEAR..MAX_FIRST_YEAR) { "The campaña year is out of range" }
    }

    /** The stored label text, `YYYY/YYYY`. */
    val text: String get() = "$firstYear/${firstYear + 1}"

    /** 1 March of the first year: the default start of a campaña. */
    val defaultStart: CuadernoDate get() = CuadernoDate(firstYear, MARCH, 1)

    /** The last day of February of the second year: the default end of a campaña. */
    val defaultEnd: CuadernoDate
        get() = CuadernoDate(firstYear + 1, FEBRUARY, CuadernoDate.daysInMonth(firstYear + 1, FEBRUARY))

    companion object {
        /** A label's second year is also a four-digit year, so the first stops here. */
        const val MAX_FIRST_YEAR: Int = 9998

        private const val FEBRUARY = 2
        private const val MARCH = 3
        private const val LABEL_LENGTH = 9

        /** The label `YYYY/YYYY` whose second year is [firstYear] + 1, or `null` when malformed. */
        fun parse(value: String?): CampaignLabel? {
            if (value == null || value.length != LABEL_LENGTH || value[4] != '/') return null
            if (value.withIndex().any { (index, character) ->
                    index != 4 && character !in '0'..'9'
                }
            ) {
                return null
            }
            val first = value.substring(0, 4).toIntOrNull() ?: return null
            val second = value.substring(5).toIntOrNull() ?: return null
            if (second != first + 1) return null
            return if (first in CuadernoDate.MIN_YEAR..MAX_FIRST_YEAR) CampaignLabel(first) else null
        }

        /** The March label a date belongs to by default: March starts a new campaña. */
        fun forDate(date: CuadernoDate): CampaignLabel {
            val first = if (date.month >= MARCH) date.year else date.year - 1
            return CampaignLabel(first.coerceIn(CuadernoDate.MIN_YEAR, MAX_FIRST_YEAR))
        }
    }
}

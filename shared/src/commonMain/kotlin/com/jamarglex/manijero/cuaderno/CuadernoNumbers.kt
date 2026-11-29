package com.jamarglex.manijero.cuaderno

/**
 * Exact decimal entry for every stored number in the cuaderno.
 *
 * A person may type a comma or a dot, and may type more decimals than the store keeps. The text is
 * read digit by digit into a scaled whole number, so no `Double` ever touches money, quantity,
 * weight, or percentage: a total computed from stored values can never drift from what the person
 * entered. Rounding is half away from zero at the stored precision, applied once, when the text is
 * saved.
 *
 * A blank value is absent (allowed only for optional fields) and returns `null`. Anything else that
 * is not a plain unsigned decimal — letters, signs, several separators, an out-of-range value — is
 * refused instead of guessed. The messages never repeat what the person typed.
 */
internal object CuadernoNumbers {
    private val POWERS_OF_TEN = longArrayOf(1, 10, 100, 1_000, 10_000)
    private const val MAX_INTEGER_DIGITS = 12

    /**
     * [raw] as a whole number scaled by [scale] decimals, or `null` when [raw] is blank.
     *
     * Throws [IllegalArgumentException] when the text is not a plain unsigned decimal or the value
     * falls outside [minValue]..[maxValue].
     */
    fun parseScaled(raw: String?, scale: Int, minValue: Long, maxValue: Long): Long? {
        require(scale in POWERS_OF_TEN.indices) { "Unsupported decimal precision" }
        require(minValue <= maxValue) { "Invalid numeric range" }
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        require(text.all { it in '0'..'9' || it == ',' || it == '.' }) {
            "A number may only contain digits and one decimal separator"
        }
        val separator = text.indexOfFirst { it == ',' || it == '.' }
        require(separator < 0 || text.count { it == ',' || it == '.' } == 1) {
            "A number may only contain one decimal separator"
        }
        val integerPart = if (separator < 0) text else text.substring(0, separator)
        val fractionPart = if (separator < 0) "" else text.substring(separator + 1)
        require(integerPart.isNotEmpty() || fractionPart.isNotEmpty()) { "A number is missing" }
        require(integerPart.length <= MAX_INTEGER_DIGITS) { "A number is too large" }

        val power = POWERS_OF_TEN[scale]
        val whole = if (integerPart.isEmpty()) 0L else integerPart.toLong()
        var scaled = whole * power
        if (scale > 0) {
            val kept = fractionPart.take(scale)
            if (kept.isNotEmpty()) scaled += kept.padEnd(scale, '0').toLong()
        }
        val nextDigit = fractionPart.getOrNull(scale)
        if (nextDigit != null && nextDigit >= '5') scaled += 1
        require(scaled in minValue..maxValue) { "A number falls outside the allowed range" }
        return scaled
    }

    /** [raw] as a whole number scaled by [scale], refusing a blank value for a required field. */
    fun requireScaled(raw: String?, scale: Int, minValue: Long, maxValue: Long): Long =
        requireNotNull(parseScaled(raw, scale, minValue, maxValue)) { "A required number is missing" }
}

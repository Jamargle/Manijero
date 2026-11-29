package com.jamarglex.manijero.cuaderno

/**
 * The one number format every cuaderno surface shows.
 *
 * Money always carries two decimals and the euro sign (`1 234,56 €`); litres and percentages carry
 * one decimal; kilos keep up to three but drop trailing zeros (`1 234,5 kg`). Whole parts are
 * grouped with a plain space, never a dot, so `1 234,56` cannot be misread as a decimal point. The
 * unit is part of the text, so no caller's copy repeats `€`, `l` or `kg`.
 *
 * The input helpers return the same value without grouping or unit, so editing prefills exactly
 * what was stored and the person can retype it with a comma.
 */
internal fun formatCents(cents: Long): String = "${scaledText(cents, scale = 2, trim = false, grouped = true)} €"

/** Litres, from tenths of a litre, one decimal: `265,4 l`. */
internal fun formatLitres(tenths: Long): String = "${scaledText(tenths, scale = 1, trim = false, grouped = true)} l"

/** Kilos, from thousandths of a kilo, no trailing zeros: `1 234,5 kg`. */
internal fun formatKilos(grams: Long): String = "${scaledText(grams, scale = 3, trim = true, grouped = true)} kg"

/** A percentage, from tenths of a percent, one decimal: `21,5 %`. */
internal fun formatPercent(tenths: Long): String = "${scaledText(tenths, scale = 1, trim = false, grouped = true)} %"

/** A quantity such as person-days, from thousandths, grouped and without trailing zeros. */
internal fun formatQuantity(thousandths: Long): String = scaledText(thousandths, scale = 3, trim = true, grouped = true)

/** The editable text of a stored amount: `250,50`, never grouped and never with a unit. */
internal fun centsInputText(cents: Long?): String = cents?.let { scaledText(it, 2, trim = false, grouped = false) }.orEmpty()

/** The editable text of a stored quantity: `3,5`. */
internal fun quantityInputText(thousandths: Long): String = scaledText(thousandths, 3, trim = true, grouped = false)

/** The editable text of a stored unit price: `45,00`. */
internal fun priceInputText(cents: Long): String = scaledText(cents, 2, trim = false, grouped = false)

/** The editable text of a stored prueba, from tenths of a percent: `21,5`, never grouped. */
internal fun percentInputText(tenths: Long): String = scaledText(tenths, 1, trim = false, grouped = false)

private fun scaledText(value: Long, scale: Int, trim: Boolean, grouped: Boolean): String {
    val text = value.toString()
    val negative = text.startsWith('-')
    val digits = if (negative) text.substring(1) else text
    val padded = digits.padStart(scale + 1, '0')
    val wholeDigits = padded.dropLast(scale)
    val fraction = if (scale == 0) "" else padded.takeLast(scale)
    val keptFraction = if (trim) fraction.trimEnd('0') else fraction
    val whole = if (grouped) groupDigits(wholeDigits) else wholeDigits
    val decimal = if (keptFraction.isEmpty()) "" else ",$keptFraction"
    return (if (negative) "-" else "") + whole + decimal
}

/** Groups the whole digits in threes from the right with a plain space: `1234567` -> `1 234 567`. */
private fun groupDigits(digits: String): String = buildString {
    digits.forEachIndexed { index, character ->
        if (index > 0 && (digits.length - index) % 3 == 0) append(' ')
        append(character)
    }
}

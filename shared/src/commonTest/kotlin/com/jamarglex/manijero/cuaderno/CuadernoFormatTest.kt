package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The one number format every cuaderno surface shows: space groups, decimal comma, fixed decimals
 * for money and one for litres/percentages, no trailing zeros for kilos, and the editing helpers
 * that prefill exactly what was stored.
 */
class CuadernoFormatTest {

    @Test
    fun moneyAlwaysCarriesTwoDecimalsAndTheEuroSign() {
        assertEquals("1 234,56 €", formatCents(123_456))
        assertEquals("250,50 €", formatCents(25_050))
        assertEquals("8,00 €", formatCents(800))
        assertEquals("0,00 €", formatCents(0))
        assertEquals("99 999 999,99 €", formatCents(MAX_CENTS))
    }

    @Test
    fun litresAndPercentagesKeepOneDecimal() {
        assertEquals("265,4 l", formatLitres(2_654))
        assertEquals("0,0 l", formatLitres(0))
        assertEquals("21,5 %", formatPercent(215))
        assertEquals("100,0 %", formatPercent(MAX_RENDIMIENTO_TENTHS))
    }

    @Test
    fun kilosKeepUpToThreeDecimalsAndDropTrailingZeros() {
        assertEquals("1 234,5 kg", formatKilos(1_234_500))
        assertEquals("123 kg", formatKilos(123_000))
        assertEquals("0,125 kg", formatKilos(125))
        assertEquals("1 kg", formatKilos(1_000))
    }

    @Test
    fun quantitiesAreGroupedAndTrimmedTheSameWay() {
        assertEquals("3,5", formatQuantity(3_500))
        assertEquals("1", formatQuantity(1_000))
        assertEquals("999 999,999", formatQuantity(MAX_THOUSANDTHS))
    }

    @Test
    fun editingPrefillsTheStoredValueWithoutGroupsOrUnit() {
        assertEquals("250,50", centsInputText(25_050))
        assertEquals("", centsInputText(null))
        assertEquals("3,5", quantityInputText(3_500))
        assertEquals("45,00", priceInputText(4_500))
    }

    @Test
    fun thePruebaPrefillsOneDecimalIncludingZero() {
        assertEquals("21,5", percentInputText(215))
        assertEquals("0,0", percentInputText(0))
        assertEquals("100,0", percentInputText(MAX_RENDIMIENTO_TENTHS))
    }
}

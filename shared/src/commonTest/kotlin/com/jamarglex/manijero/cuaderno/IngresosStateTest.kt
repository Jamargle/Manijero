package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pure money form: the date, the required amount, and nothing inferred from a delivery. A blank
 * or zero amount is refused and keeps what the person typed.
 */
class IngresosStateTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun campaign(label: String = "2026/2027"): Campaña {
        val years = requireNotNull(CampaignLabel.parse(label))
        return Campaña("c-1", label, years.defaultStart, years.defaultEnd)
    }

    private fun form(): IngresoFormState = IngresoFormState.newFor(
        picker = singleLandPicker(),
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign()),
        selected = CampaignChoice.Stored(campaign()),
    )

    private fun filled(amount: String = "500"): IngresoFormState = form().copy(
        day = "20",
        month = "1",
        year = "2027",
        amount = amount,
    )

    @Test
    fun aNewFormStartsWithTheViewedCampaignAndTodayAndNoAmount() {
        val form = form()

        assertEquals(CampaignChoice.Stored(campaign()), form.selected)
        assertEquals(campaignCreationChoice(today), form.includeNew)
        assertNull(form.editingId)
        assertEquals("", form.amount)
        assertEquals(Triple("29", "11", "2026"), Triple(form.day, form.month, form.year))
    }

    @Test
    fun aBlankAmountIsRefusedInPlainSpanishAndWritesNothing() {
        val validation = filled(amount = "").validation()

        assertNull(validation.amountCents)
        assertNull(validation.amountProblem)
        assertFalse(validation.isValid)
        assertTrue(validation.hasFieldProblem)
    }

    @Test
    fun aZeroOrWordedAmountIsNeverStored() {
        val zero = filled(amount = "0").validation()
        assertNull(zero.amountCents)
        assertNull(zero.amountProblem, "zero reads as no money, not as a too-big number")
        assertFalse(zero.isValid)
        assertEquals(CuadernoFieldProblem.INVALID, filled(amount = "abc").validation().amountProblem)
        assertEquals(CuadernoFieldProblem.INVALID, filled(amount = "-5").validation().amountProblem)
    }

    @Test
    fun anAmountWithADecimalCommaIsReadAsCents() {
        assertEquals(50_000L, filled(amount = "500").validation().amountCents)
        assertEquals(50_050L, filled(amount = "500,50").validation().amountCents)
        assertEquals(123_456L, filled(amount = "1234,56").validation().amountCents)
        assertTrue(filled(amount = "500,50").validation().isValid)
    }

    @Test
    fun anAmountTooBigForTheStoreIsNamedNotTruncated() {
        val validation = filled(amount = "100000000,00").validation()

        assertEquals(CuadernoFieldProblem.TOO_BIG, validation.amountProblem)
        assertNull(validation.amountCents)
        assertFalse(validation.isValid)
    }

    @Test
    fun everyDateProblemIsNamedAndTheTypedAmountStays() {
        val missing = form().copy(amount = "500", day = "", month = "", year = "").validation()
        assertEquals(RecordDateProblem.MISSING, missing.dateProblem)
        assertFalse(missing.isValid)

        assertEquals(
            RecordDateProblem.INCOMPLETE,
            filled().copy(month = "").validation().dateProblem,
        )
        assertEquals(
            RecordDateProblem.IMPOSSIBLE,
            filled().copy(day = "31", month = "2").validation().dateProblem,
        )
        assertEquals(
            RecordDateProblem.YEAR,
            filled().copy(year = "27").validation().dateProblem,
        )
    }

    @Test
    fun theDraftKeepsTheCampaignAndTheExactTypedAmountText() {
        val draft = filled(amount = "500,50").toDraft("c-9")

        assertEquals("c-9", draft.campaignId)
        assertEquals(listOf("land-1"), draft.lands.map { it.landId })
        assertEquals(CuadernoDate(2027, 1, 20), draft.date)
        assertEquals("500,50", draft.amount)
        assertEquals(
            50_050L,
            IngresoDraft(
                campaignId = "c-9",
                landId = "land-1",
                date = draft.date,
                categoryId = "venta_aceituna",
                amount = draft.amount,
            ).toIngreso("i-9").amountCents,
        )
    }

    @Test
    fun editingPrefillsEveryStoredValueExactly() {
        val ingreso = Ingreso(
            id = "i-1",
            campaignId = "c-1",
            landId = "land-1",
            date = CuadernoDate(2027, 1, 20),
            categoryId = "venta_aceite",
            amountCents = 120_000,
        )

        val state = IngresoFormState.fromIngreso(
            ingreso = ingreso,
            picker = singleLandPicker(),
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign()),
        )

        assertEquals("i-1", state.editingId)
        assertEquals("20", state.day)
        assertEquals("1", state.month)
        assertEquals("2027", state.year)
        assertEquals("1200,00", state.amount)
    }

    @Test
    fun changingAFieldClearsTheRefusalThatNoLongerApplies() {
        val refused = filled(amount = "abc").copy(showProblems = true, storageFailed = true)

        val corrected = refused.reduce(IngresoFormAction.AmountChanged("500"))

        assertFalse(corrected.showProblems)
        assertFalse(corrected.storageFailed)
        assertEquals(50_000L, corrected.validation().amountCents)
        assertTrue(corrected.validation().isValid)
    }

    @Test
    fun theEmptyListNamesTheViewedCampaignOrTheMarchOne() {
        assertEquals(
            "2025/2026",
            IngresosListState(
                today = today,
                selected = CampaignChoice.Stored(campaign("2025/2026")),
            ).campaignLabel,
        )
        assertEquals("2026/2027", IngresosListState(today = today).campaignLabel)
    }

    @Test
    fun aNewFormStartsOnVentaDeAceitunaAndOffersTheSevenIncomeCategories() {
        val form = form()

        assertEquals("venta_aceituna", form.category)
        assertEquals(
            listOf(
                "Venta de aceituna",
                "Venta de aceite",
                "Subvenciones y ayudas",
                "Indemnizaciones y seguros",
                "Alquiler de tierras",
                "Venta de otros productos",
                "Otros ingresos",
            ),
            BUILT_IN_INGRESO_CATEGORIES.map { it.label },
        )
        assertEquals("venta_aceituna", filled().toDraft("c-1").categoryId, "saving untouched stores the default")
    }

    @Test
    fun theChosenCategoryReachesTheDraftAndAnUnknownOneIsRefused() {
        val chosen = filled().reduce(IngresoFormAction.CategorySelected("subvenciones_ayudas"))
        assertEquals("subvenciones_ayudas", chosen.toDraft("c-1").categoryId)
        assertTrue(chosen.validation().isValid)

        val blank = filled().reduce(IngresoFormAction.CategorySelected(""))
        assertFalse(blank.validation().isValid)
        assertFalse(blank.validation().categoryKnown)
        assertFalse(filled().reduce(IngresoFormAction.CategorySelected("otros")).validation().isValid)
    }
}

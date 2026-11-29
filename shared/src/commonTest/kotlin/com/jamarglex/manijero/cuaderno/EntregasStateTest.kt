package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pure delivery form: the date, the origin that is never assumed, the kilos, the optional prueba,
 * and the one litres preview the stored formula would produce. A pending prueba is not an error and
 * never previews as `0`.
 */
class EntregasStateTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun campaign(label: String = "2026/2027"): Campaña {
        val years = requireNotNull(CampaignLabel.parse(label))
        return Campaña("c-1", label, years.defaultStart, years.defaultEnd)
    }

    private fun form(): EntregaFormState = EntregaFormState.newFor(
        landId = "land-1",
        landName = "El Llano",
        today = today,
        campaigns = listOf(campaign()),
        selected = CampaignChoice.Stored(campaign()),
    )

    private fun filled(
        prueba: String = "",
        origin: EntregaOrigin? = EntregaOrigin.VUELO,
        weight: String = "1234,5",
    ): EntregaFormState = form().copy(
        day = "3",
        month = "12",
        year = "2026",
        origin = origin,
        weight = weight,
        prueba = prueba,
    )

    @Test
    fun aNewFormOpensOnTodayAndVueloAndNoCampaignIsCreated() {
        val form = form()

        assertEquals(EntregaOrigin.VUELO, form.origin)
        assertEquals(Triple("29", "11", "2026"), Triple(form.day, form.month, form.year))
        assertNull(form.editingId)
        assertEquals(CampaignChoice.Stored(campaign()), form.selected)
        assertEquals(campaignCreationChoice(today), form.includeNew)
        assertNull(form.validation().litresTenths)
    }

    @Test
    fun aBlankPruebaIsValidAndPreviewsNoLitresInsteadOfZero() {
        val validation = filled(prueba = "").validation()

        assertTrue(validation.isValid)
        assertNull(validation.pruebaProblem)
        assertNull(validation.pruebaTenths)
        assertNull(validation.litresTenths, "a pending prueba never previews as 0 l")
    }

    @Test
    fun aKnownPruebaPreviewsTheSameLitresTheStoreWouldKeep() {
        val validation = filled(prueba = "21,5").validation()

        assertEquals(215L, validation.pruebaTenths)
        assertEquals(2_654L, validation.litresTenths)
        assertEquals(2_654L, entregaLitresTenths(1_234_500, 215))
    }

    @Test
    fun aPruebaOfZeroIsARealValueAndNotPending() {
        val validation = filled(prueba = "0").validation()

        assertTrue(validation.isValid)
        assertEquals(0L, validation.pruebaTenths)
        assertEquals(0L, validation.litresTenths)
    }

    @Test
    fun aPruebaAboveOneHundredIsRefusedAndKeepsTheTypedValue() {
        val state = filled(prueba = "120").copy(showProblems = true)
        val validation = state.validation()

        assertEquals(CuadernoFieldProblem.TOO_BIG, validation.pruebaProblem)
        assertFalse(validation.isValid)
        assertEquals("120", state.prueba)
        assertNull(validation.litresTenths)
    }

    @Test
    fun everyDateProblemIsNamedWithoutLosingTheValues() {
        assertEquals(
            RecordDateProblem.MISSING,
            form().copy(day = "", month = "", year = "").validation().dateProblem,
        )
        assertEquals(
            RecordDateProblem.INCOMPLETE,
            form().copy(day = "3", month = "", year = "").validation().dateProblem,
        )
        assertEquals(
            RecordDateProblem.IMPOSSIBLE,
            form().copy(day = "31", month = "2", year = "2026").validation().dateProblem,
        )
        assertEquals(
            RecordDateProblem.YEAR,
            form().copy(day = "3", month = "12", year = "26").validation().dateProblem,
        )
    }

    @Test
    fun aMissingOriginOrWeightIsNamedAndRefusesTheSave() {
        val noOrigin = filled(origin = null).validation()
        assertTrue(noOrigin.originMissing)
        assertFalse(noOrigin.isValid)

        val noWeight = filled(weight = "").validation()
        assertTrue(noWeight.weightProblem == null)
        assertNull(noWeight.weightGrams)
        assertFalse(noWeight.isValid)

        val letters = filled(weight = "abc").validation()
        assertEquals(CuadernoFieldProblem.INVALID, letters.weightProblem)
        assertFalse(letters.isValid)
    }

    @Test
    fun theDraftKeepsTheCampaignTheControllerResolvedAndABlankPruebaAsPending() {
        val draft = filled(prueba = "").toDraft("c-9")

        assertEquals("c-9", draft.campaignId)
        assertEquals(CuadernoDate(2026, 12, 3), draft.date)
        assertEquals("1234,5", draft.weightKilos)
        assertEquals(EntregaOrigin.VUELO, draft.origin)
        assertNull(draft.rendimiento, "a blank prueba is stored as pending")
    }

    @Test
    fun editingPrefillsEveryStoredValueExactly() {
        val entrega = Entrega(
            id = "e-1",
            campaignId = "c-1",
            landId = "land-1",
            date = CuadernoDate(2026, 12, 3),
            weightGrams = 1_234_500,
            rendimientoTenths = 215,
            origin = EntregaOrigin.SUELO,
        )

        val state = EntregaFormState.fromEntrega(
            entrega = entrega,
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign()),
        )

        assertEquals("e-1", state.editingId)
        assertEquals("3", state.day)
        assertEquals("12", state.month)
        assertEquals("2026", state.year)
        assertEquals(EntregaOrigin.SUELO, state.origin)
        assertEquals("1234,5", state.weight)
        assertEquals("21,5", state.prueba)
        assertEquals(215L, entrega.rendimientoTenths)
    }

    @Test
    fun clearingAStoredPruebaReturnsTheDraftToPending() {
        val state = EntregaFormState.fromEntrega(
            entrega = Entrega(
                id = "e-1",
                campaignId = "c-1",
                landId = "land-1",
                date = CuadernoDate(2026, 12, 3),
                weightGrams = 100_000,
                rendimientoTenths = 215,
                origin = EntregaOrigin.VUELO,
            ),
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign()),
        ).reduce(EntregaFormAction.PruebaChanged(""))

        assertNull(state.validation().pruebaTenths)
        assertNull(state.toDraft("c-1").rendimiento)
    }

    @Test
    fun changingAFieldClearsTheRefusalThatNoLongerApplies() {
        val refused = filled(prueba = "120").copy(showProblems = true, storageFailed = true)

        val corrected = refused.reduce(EntregaFormAction.PruebaChanged("21,5"))

        assertFalse(corrected.showProblems)
        assertFalse(corrected.storageFailed)
        assertNull(corrected.validation().pruebaProblem)
        assertEquals(215L, corrected.validation().pruebaTenths)
    }

    @Test
    fun theLiteralPreviewMatchesTheStoredFormulaWithoutAnEstimate() {
        assertNull(entregaLitresTenths(weightGrams = null, pruebaTenths = 215))
        assertNull(entregaLitresTenths(weightGrams = 100_000, pruebaTenths = null))
        assertEquals(2_654L, entregaLitresTenths(weightGrams = 1_234_500, pruebaTenths = 215))
        assertEquals(
            215L,
            entregaLitresTenths(weightGrams = 100_000, pruebaTenths = 215),
            "100 kg at 21,5 % is 21,5 l",
        )
        assertNull(
            entregaLitresTenths(weightGrams = 100_000, pruebaTenths = MAX_RENDIMIENTO_TENTHS + 1),
            "an out-of-range prueba never previews a figure",
        )
    }

    @Test
    fun theEmptyListNamesTheViewedCampaignOrTheMarchOne() {
        val state = EntregasListState(today = today, selected = CampaignChoice.Stored(campaign()))

        assertEquals("2026/2027", state.campaignLabel)
        assertEquals("2026/2027", EntregasListState(today = today).campaignLabel)
    }
}

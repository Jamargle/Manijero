package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pure gasto list and form: record dates, per-field number problems, category names, product
 * rows, jornales, the total line, and the empty-but-honest list. No store and no clock is touched.
 */
class GastosStateTest {
    private val today = CuadernoDate(2026, 11, 29)

    private fun form(
        campaigns: List<Campaña> = listOf(campaign()),
        categories: List<GastoCategory> = emptyList(),
        selected: CampaignChoice? = CampaignChoice.Stored(campaign()),
    ) = GastoFormState.newFor(
        picker = singleLandPicker(),
        landName = "El Llano",
        today = today,
        campaigns = campaigns,
        categories = categories,
        selected = selected,
    )

    private fun campaign(id: String = "c-1", label: String = "2026/2027"): Campaña {
        val years = requireNotNull(CampaignLabel.parse(label))
        return Campaña(id, label, years.defaultStart, years.defaultEnd)
    }

    @Test
    fun aRecordDateNamesEachWayItCanBeWrong() {
        assertEquals(
            ParsedRecordDate.Invalid(RecordDateProblem.MISSING),
            parseRecordDate("", "", ""),
        )
        assertEquals(
            ParsedRecordDate.Invalid(RecordDateProblem.INCOMPLETE),
            parseRecordDate("2", "", "2026"),
        )
        assertEquals(
            ParsedRecordDate.Invalid(RecordDateProblem.IMPOSSIBLE),
            parseRecordDate("31", "2", "2026"),
        )
        assertEquals(
            ParsedRecordDate.Invalid(RecordDateProblem.YEAR),
            parseRecordDate("2", "4", "26"),
        )
        assertEquals(
            ParsedRecordDate.Valid(CuadernoDate(2026, 4, 2)),
            parseRecordDate("2", "4", "2026"),
        )
    }

    @Test
    fun aTypedNumberIsAbsentInvalidOrOutOfRange() {
        assertEquals(ParsedCuadernoNumber.Absent, parseCuadernoNumber("  ", 2, MAX_CENTS))
        assertEquals(
            ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.INVALID),
            parseCuadernoNumber("2,5,0", 2, MAX_CENTS),
        )
        assertEquals(
            ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.INVALID),
            parseCuadernoNumber("abc", 2, MAX_CENTS),
        )
        assertEquals(
            ParsedCuadernoNumber.Invalid(CuadernoFieldProblem.TOO_BIG),
            parseCuadernoNumber("0", 2, MAX_CENTS),
        )
        assertEquals(
            ParsedCuadernoNumber.Present(25_050),
            parseCuadernoNumber("250,50", 2, MAX_CENTS),
        )
    }

    @Test
    fun aCategoryNameIsCheckedAgainstBuiltInsAndOtherCategoriesInAnyCase() {
        val stored = listOf(GastoCategory("cat-1", "Vivero"))
        assertEquals(GastoCategoryProblem.BLANK, categoryNameProblem(" ", stored))
        assertEquals(GastoCategoryProblem.TOO_LONG, categoryNameProblem("a".repeat(41), stored))
        assertEquals(GastoCategoryProblem.TAKEN, categoryNameProblem("Abonos", stored))
        assertEquals(GastoCategoryProblem.TAKEN, categoryNameProblem("vivero", stored))
        assertEquals(GastoCategoryProblem.TAKEN, categoryNameProblem("Vivero", stored))
        assertNull(categoryNameProblem("Vivero", stored, excludeId = "cat-1"))
        assertNull(categoryNameProblem(" Plantones ", stored))
    }

    @Test
    fun twoProductLinesAndJornalesAddUpToTheStoredFormula() {
        val state = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            productLines = listOf(
                ProductLineFormState("Aceite", "2", "l", "8,00"),
                ProductLineFormState("Filtro", "1", "ud", "12,50"),
            ),
            jornalesEnabled = true,
            jornalesDays = "3,5",
            jornalesPrice = "45,00",
        )

        val validation = state.validation()

        assertTrue(validation.isValid)
        assertEquals(18_600L, validation.totalCents, "16,00 + 12,50 + 157,50")
        val draft = state.toDraft("c-1", "recoleccion")
        assertNull(draft.amount, "no direct amount is stored")
        assertEquals(2, draft.productLines.size)
        assertEquals("3,5", draft.jornales?.personDays)
    }

    @Test
    fun oneDirectAmountIsEnoughAndPrefillsOnEdit() {
        val state = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            amount = "250,50",
        )

        assertEquals(25_050L, state.validation().totalCents)
        assertEquals("250,50", state.toDraft("c-1", "recoleccion").amount)

        val gasto = Gasto(
            id = "g-1",
            campaignId = "c-1",
            landId = "land-1",
            date = CuadernoDate(2026, 4, 2),
            categoryId = "recoleccion",
            description = "Aceite y filtro",
            amountCents = 25_050,
            productLines = listOf(ProductLine("Aceite", 2_000, "l", 800)),
            jornales = Jornales(3_500, 4_500),
        )
        val edit = GastoFormState.fromGasto(
            gasto = gasto,
            picker = singleLandPicker(),
            landName = "El Llano",
            today = today,
            campaigns = listOf(campaign()),
            categories = emptyList(),
        )

        assertEquals("2", edit.day)
        assertEquals("4", edit.month)
        assertEquals("2026", edit.year)
        assertEquals("250,50", edit.amount)
        assertEquals("Aceite y filtro", edit.description)
        assertEquals(GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]), edit.category)
        assertEquals(listOf("2", "l", "8,00"), edit.productLines.single().let { listOf(it.quantity, it.unit, it.price) })
        assertTrue(edit.jornalesEnabled)
        assertEquals("3,5", edit.jornalesDays)
        assertEquals("45,00", edit.jornalesPrice)
        assertTrue(edit.validation().isValid)
    }

    @Test
    fun aBlankOptionalRowIsDroppedAndAPartlyFilledOneNamesItsOwnFields() {
        val blankSecondRow = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            productLines = listOf(
                ProductLineFormState("Aceite", "2", "l", "8,00"),
                ProductLineFormState(),
            ),
        )

        assertTrue(blankSecondRow.validation().isValid)
        assertEquals(1, blankSecondRow.toDraft("c-1", "recoleccion").productLines.size)

        val incomplete = blankSecondRow.copy(
            productLines = listOf(ProductLineFormState("Aceite", "2"), ProductLineFormState()),
        )
        val validation = incomplete.validation()

        assertFalse(validation.isValid)
        assertEquals(CuadernoFieldProblem.MISSING, validation.products.first().problems.unit)
        assertEquals(CuadernoFieldProblem.MISSING, validation.products.first().problems.price)
        assertEquals("2", incomplete.productLines.first().quantity, "the typed value stays")
    }

    @Test
    fun aGastoWithNoAmountNoProductAndNoJornalesIsNamed() {
        val validation = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        ).validation()

        assertTrue(validation.missingAmount)
        assertFalse(validation.isValid)
    }

    @Test
    fun aDescriptionAtItsLimitSavesAndOneCharacterMoreIsMarked() {
        val filled = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
            amount = "10,00",
        )
        val atLimit = filled.copy(description = "a".repeat(MAX_DESCRIPTION_LENGTH))

        assertTrue(atLimit.validation().isValid)
        assertNull(atLimit.validation().descriptionProblem)
        assertEquals(MAX_DESCRIPTION_LENGTH, atLimit.toDraft("c-1", "recoleccion").description?.length)

        val tooLong = filled.copy(description = "a".repeat(MAX_DESCRIPTION_LENGTH + 1))
        val refused = tooLong.validation()

        assertFalse(refused.isValid, "the repository would refuse it, so the form must too")
        assertEquals(CuadernoFieldProblem.TOO_LONG, refused.descriptionProblem)
        assertFalse(refused.missingAmount, "the amount is fine; only the description is wrong")
    }

    @Test
    fun anOverLongProductNameOrUnitIsMarkedWithItsOwnProblem() {
        val filled = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        )
        val nameAtLimit = filled.copy(
            productLines = listOf(
                ProductLineFormState("a".repeat(MAX_PRODUCT_NAME_LENGTH), "2", "l", "8,00"),
            ),
        )
        assertTrue(nameAtLimit.validation().isValid)

        val longName = filled.copy(
            productLines = listOf(
                ProductLineFormState("a".repeat(MAX_PRODUCT_NAME_LENGTH + 1), "2", "l", "8,00"),
            ),
        ).validation()
        assertFalse(longName.isValid)
        assertEquals(CuadernoFieldProblem.TOO_LONG, longName.products.single().problems.name)
        assertNull(longName.products.single().line)

        val unitAtLimit = filled.copy(
            productLines = listOf(
                ProductLineFormState("Aceite", "2", "a".repeat(MAX_UNIT_LENGTH), "8,00"),
            ),
        )
        assertTrue(unitAtLimit.validation().isValid)

        val longUnit = filled.copy(
            productLines = listOf(
                ProductLineFormState("Aceite", "2", "a".repeat(MAX_UNIT_LENGTH + 1), "8,00"),
            ),
        ).validation()
        assertFalse(longUnit.isValid)
        assertEquals(CuadernoFieldProblem.TOO_LONG, longUnit.products.single().problems.unit)
        assertNull(longUnit.products.single().line)
    }

    @Test
    fun aComponentThatRoundsToNoCentimoIsMarkedOnItsPrice() {
        val filled = form().copy(
            day = "2",
            month = "4",
            year = "2026",
            category = GastoCategoryChoice.BuiltIn(BUILT_IN_GASTO_CATEGORIES[0]),
        )
        val subCentimoProduct = filled.copy(
            productLines = listOf(ProductLineFormState("Aceite", "0,001", "l", "0,01")),
        ).validation()

        assertFalse(subCentimoProduct.isValid)
        assertEquals(
            CuadernoFieldProblem.NO_AMOUNT,
            subCentimoProduct.products.single().problems.price,
        )
        assertNull(subCentimoProduct.products.single().line)

        val subCentimoJornales = filled.copy(
            jornalesEnabled = true,
            jornalesDays = "0,001",
            jornalesPrice = "0,01",
        ).validation()

        assertFalse(subCentimoJornales.isValid)
        assertEquals(
            CuadernoFieldProblem.NO_AMOUNT,
            subCentimoJornales.jornalesProblems.price,
        )
        assertNull(subCentimoJornales.jornales)
    }

    @Test
    fun productRowsAreAddedAndRemovedWithoutLosingTheOthers() {
        val withTwo = form()
            .reduce(GastoFormAction.AddProduct)
            .reduce(GastoFormAction.ProductNameChanged(0, "Aceite"))
            .reduce(GastoFormAction.ProductNameChanged(1, "Filtro"))

        assertEquals(listOf("Aceite", "Filtro"), withTwo.productLines.map { it.name })

        val afterRemove = withTwo.reduce(GastoFormAction.RemoveProduct(0))
        assertEquals(listOf("Filtro"), afterRemove.productLines.map { it.name })

        val emptied = afterRemove.reduce(GastoFormAction.RemoveProduct(0))
        assertEquals(listOf(ProductLineFormState()), emptied.productLines, "one blank row always remains")
    }

    @Test
    fun turningJornalesOffClearsTheirTypedValues() {
        val on = form()
            .reduce(GastoFormAction.ToggleJornales)
            .reduce(GastoFormAction.JornalesDaysChanged("3,5"))
            .reduce(GastoFormAction.JornalesPriceChanged("45,00"))

        assertTrue(on.jornalesEnabled)

        val off = on.reduce(GastoFormAction.ToggleJornales)

        assertFalse(off.jornalesEnabled)
        assertEquals("", off.jornalesDays)
        assertEquals("", off.jornalesPrice)
    }

    @Test
    fun theEmptyListNamesTheViewedCampaignIncludingTheOneOnlyASaveWouldCreate() {
        val stored = GastosListState(today = today, selected = CampaignChoice.Stored(campaign()))
        assertEquals("2026/2027", stored.campaignLabel)

        val pending = GastosListState(
            today = today,
            selected = campaignCreationChoice(today),
        )
        assertEquals("2026/2027", pending.campaignLabel)

        val none = GastosListState(today = today)
        assertEquals("2026/2027", none.campaignLabel)
        assertNull(none.totalCents, "an empty list never reads as 0 €")
    }

    @Test
    fun aNewFormOffersTheMarchCampaignAndStartsOnToday() {
        val new = form(selected = null)

        assertNotNull(new.includeNew)
        assertEquals("2026/2027", new.includeNew?.label)
        assertEquals("29", new.day)
        assertEquals("11", new.month)
        assertEquals("2026", new.year)
        assertNull(new.category)
        assertEquals("", new.amount)
        assertEquals(1, new.productLines.size)
        assertTrue(new.validation().hasFieldProblem, "nothing typed yet is never valid")
    }

    @Test
    fun theBuiltInCategoriesAreTheEighteenApprovedOnesInOrderAndTheSevenOldIdsStillResolve() {
        assertEquals(
            listOf(
                "Recolección", "Riegos", "Fitosanitarios", "Abonos", "Poda", "Combustible", "Transporte",
                "Maquinaria y reparaciones", "Mantenimiento del terreno", "Seguros", "Impuestos y tasas",
                "Cuotas (cooperativa, almazara, asociación)", "Asesoría y servicios profesionales",
                "Energía y electricidad", "Materiales y herramientas", "Análisis (suelo y aceite)",
                "Alquiler de tierras", "Otros",
            ),
            BUILT_IN_GASTO_CATEGORIES.map { it.label },
        )
        val ids = BUILT_IN_GASTO_CATEGORIES.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        listOf("recoleccion", "riegos", "fitosanitarios", "abonos", "poda", "combustible", "otros")
            .forEach { assertTrue(it in ids, it) }
    }
}

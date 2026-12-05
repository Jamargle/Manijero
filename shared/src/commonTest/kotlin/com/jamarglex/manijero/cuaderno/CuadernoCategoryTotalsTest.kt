package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CuadernoCategoryTotalsTest {
    private val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
    private val other = Campaña("campaign-1", "2027/2028", CuadernoDate(2027, 3, 1), CuadernoDate(2028, 2, 29))

    private fun gasto(
        id: String,
        category: String,
        cents: Long,
        landId: String? = "land-1",
        campaignId: String = campaign.id,
    ) = Gasto(
        id, campaignId, landId?.let { listOf(LandShare(it, cents)) } ?: sharedLandShares(cents), SplitMode.EQUAL,
        CuadernoDate(2026, 4, 1), category, null, cents, emptyList(), null,
    )

    private fun ingreso(
        id: String,
        category: String,
        cents: Long,
        landId: String = "land-1",
        campaignId: String = campaign.id,
    ) = Ingreso(id, campaignId, landId, CuadernoDate(2027, 1, 1), category, cents)

    private val snapshot = CuadernoSnapshot(
        campaigns = listOf(campaign, other),
        categories = listOf(GastoCategory("c-vivero", "Vivero"), GastoCategory("c-asesor", "asesor")),
        gastos = listOf(
            gasto("g0", "abonos", 1_000),
            gasto("g1", "abonos", 500),
            gasto("g2", "riegos", 4_000, landId = "land-2"),
            gasto("g3", "seguros", 8_000, landId = null),
            gasto("g4", "poda", 16_000, campaignId = other.id),
        ),
        ingresos = listOf(
            ingreso("i0", "venta_aceite", 5_000),
            ingreso("i1", "venta_aceituna", 7_000, landId = "gone"),
            ingreso("i2", "venta_aceite", 32_000, campaignId = other.id),
        ),
    )

    @Test
    fun a_land_holds_only_its_records_and_matches_its_totals() {
        val categories = landCategoryTotals(snapshot, campaign.id, "land-1")
        val totals = landTotals(snapshot, campaign.id, "land-1")

        assertEquals(
            listOf(CategoryTotal("seguros", "Seguros", 4_000), CategoryTotal("abonos", "Abonos", 1_500)),
            categories.gastos,
            "the land holds its own gastos and its share of the shared one",
        )
        assertEquals(listOf(CategoryTotal("venta_aceite", "Venta de aceite", 5_000)), categories.ingresos)
        assertEquals(totals.gastosCents, categories.gastos.sumOf { it.cents })
        assertEquals(totals.ingresosCents, categories.ingresos.sumOf { it.cents })
    }

    @Test
    fun all_lands_include_shared_removed_and_unknown_lands_and_match_the_campaign_totals() {
        val categories = campaignCategoryTotals(snapshot, campaign.id)
        val totals = campaignTotals(snapshot, campaign.id)

        assertEquals(listOf("seguros", "riegos", "abonos"), categories.gastos.map { it.categoryId })
        assertEquals(listOf("venta_aceituna", "venta_aceite"), categories.ingresos.map { it.categoryId })
        assertEquals(totals.gastosCents, categories.gastos.sumOf { it.cents })
        assertEquals(totals.ingresosCents, categories.ingresos.sumOf { it.cents })
    }

    @Test
    fun an_absent_side_is_an_empty_list_never_a_zero_row() {
        val empty = landCategoryTotals(snapshot, campaign.id, "land-9")
        assertEquals(CategoryTotals(), empty)
        assertNull(landTotals(snapshot, campaign.id, "land-9").gastosCents)
        assertEquals(CategoryTotals(), campaignCategoryTotals(snapshot, "no-campaign"))
    }

    @Test
    fun ties_keep_the_built_in_order_then_custom_names_by_lowercase_name() {
        val tied = CuadernoSnapshot(
            campaigns = listOf(campaign),
            categories = snapshot.categories,
            gastos = listOf(
                gasto("a", "c-vivero", 100),
                gasto("b", "otros", 100),
                gasto("c", "abonos", 100),
                gasto("d", "c-asesor", 100),
            ),
        )

        val ids = landCategoryTotals(tied, campaign.id, "land-1").gastos.map { it.categoryId }

        assertEquals(listOf("abonos", "otros", "c-asesor", "c-vivero"), ids)
    }

    @Test
    fun a_renamed_custom_category_shows_its_current_name() {
        val renamed = CuadernoSnapshot(
            campaigns = listOf(campaign),
            categories = listOf(GastoCategory("c-vivero", "Plantones")),
            gastos = listOf(gasto("a", "c-vivero", 100)),
        )

        assertEquals(
            "Plantones",
            landCategoryTotals(renamed, campaign.id, "land-1").gastos.single().label,
        )
    }

    @Test
    fun an_unresolvable_id_keeps_a_null_label_and_sorts_last_on_a_tie() {
        val odd = CuadernoSnapshot(
            campaigns = listOf(campaign),
            gastos = listOf(gasto("a", "ghost", 100), gasto("b", "otros", 100)),
        )

        val gastos = landCategoryTotals(odd, campaign.id, "land-1").gastos

        assertEquals(listOf("otros", "ghost"), gastos.map { it.categoryId })
        assertNull(gastos.last().label)
    }

    @Test
    fun a_pre_category_ingreso_counts_under_venta_de_aceituna() {
        val v1 = listOf(
            "cuaderno-store-v1",
            "campaigns",
            "campaign-0|2026/2027|2026-03-01|2027-02-28",
            "categories",
            "gastos",
            "entregas",
            "ingresos",
            "ingreso-0|campaign-0|land-1|2027-01-20|50000",
        ).joinToString("\n")
        val decoded = requireNotNull(CuadernoStoreFormat.decode(v1, requireEveryRecord = true))

        val ingresos = landCategoryTotals(decoded, "campaign-0", "land-1").ingresos

        assertEquals(listOf(CategoryTotal("venta_aceituna", "Venta de aceituna", 50_000)), ingresos)
    }

    @Test
    fun product_lines_and_jornales_count_in_the_gastos_category() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft("2026/2027"))
        val id = repository.campaignId()
        repository.createGasto(gastoDraft(id, categoryId = "abonos", amount = "10,00"))
        repository.createGasto(gastoDraft(id, categoryId = "abonos", amount = "5,50"))
        val snap = repository.snapshot()

        assertEquals(1_550L, landCategoryTotals(snap, id, "land-1").gastos.single().cents)
        assertEquals(snap.gastos.sumOf { it.totalCents }, campaignTotals(snap, id).gastosCents)
    }
}

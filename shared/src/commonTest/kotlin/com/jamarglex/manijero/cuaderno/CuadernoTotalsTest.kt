package com.jamarglex.manijero.cuaderno

import com.jamarglex.manijero.lands.Land
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoTotalsTest {
    private val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
    private val otherCampaign = Campaña("campaign-1", "2027/2028", CuadernoDate(2027, 3, 1), CuadernoDate(2028, 2, 29))

    @Test
    fun a_land_total_holds_only_that_lands_gastos_and_ingresos() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign),
            gastos = listOf(
                gasto("gasto-0", campaign.id, "land-1", 1_000),
                gasto("gasto-1", campaign.id, "land-2", 4_000),
                gasto("gasto-2", campaign.id, null, 8_000),
                gasto("gasto-3", otherCampaign.id, "land-1", 16_000),
            ),
            ingresos = listOf(
                ingreso("ingreso-0", campaign.id, "land-1", 5_000),
                ingreso("ingreso-1", campaign.id, "land-2", 9_000),
            ),
        )

        assertEquals(
            CuadernoTotals(gastosCents = 1_000, ingresosCents = 5_000),
            landTotals(snapshot, campaign.id, "land-1"),
        )
        assertEquals(4_000, landTotals(snapshot, campaign.id, "land-2").gastosCents)
        assertEquals(5_000, landTotals(snapshot, campaign.id, "land-2").rentabilidadCents)
    }

    @Test
    fun a_campaign_total_includes_general_gastos_and_no_other_campaign() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign, otherCampaign),
            gastos = listOf(
                gasto("gasto-0", campaign.id, "land-1", 1_000),
                gasto("gasto-1", campaign.id, null, 8_000),
                gasto("gasto-2", otherCampaign.id, "land-1", 16_000),
            ),
            ingresos = listOf(
                ingreso("ingreso-0", campaign.id, "land-1", 5_000),
                ingreso("ingreso-1", otherCampaign.id, "land-1", 32_000),
            ),
        )

        assertEquals(
            CuadernoTotals(gastosCents = 9_000, ingresosCents = 5_000),
            campaignTotals(snapshot, campaign.id),
        )
        assertEquals(-4_000, campaignTotals(snapshot, campaign.id).rentabilidadCents)
        assertEquals(8_000, generalGastosCents(snapshot, campaign.id))
        assertNull(generalGastosCents(snapshot, otherCampaign.id))
    }

    @Test
    fun an_absent_side_is_no_data_never_zero() {
        val gastosOnly = CuadernoSnapshot(
            campaigns = listOf(campaign),
            gastos = listOf(gasto("gasto-0", campaign.id, "land-1", 1_000)),
        )
        val totals = campaignTotals(gastosOnly, campaign.id)
        assertEquals(1_000, totals.gastosCents)
        assertNull(totals.ingresosCents)
        assertNull(totals.rentabilidadCents)

        val empty = campaignTotals(CuadernoSnapshot(campaigns = listOf(campaign)), campaign.id)
        assertNull(empty.gastosCents)
        assertNull(empty.ingresosCents)
        assertNull(empty.rentabilidadCents)
        assertNull(generalGastosCents(gastosOnly, campaign.id))
        assertNull(landTotals(gastosOnly, campaign.id, "land-2").gastosCents)
    }

    @Test
    fun line_and_jornal_totals_are_rounded_before_they_are_summed() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign),
            gastos = listOf(
                Gasto(
                    id = "gasto-0",
                    campaignId = campaign.id,
                    landId = "land-1",
                    date = CuadernoDate(2026, 4, 1),
                    categoryId = "abonos",
                    description = null,
                    amountCents = null,
                    productLines = listOf(
                        // 0,333 unidad × 1,00 € = 0,333 € -> 33 céntimos (rounded once, on the line).
                        ProductLine("Grapa", 333, "unidad", 100),
                        ProductLine("Malla", 1_500, "metro", 33),
                    ),
                    jornales = Jornales(personDaysMilli = 333, pricePerJornalCents = 100),
                ),
            ),
        )
        val gasto = snapshot.gastos.single()
        assertEquals(33, gasto.productLines[0].totalCents)
        assertEquals(50, gasto.productLines[1].totalCents)
        assertEquals(33, gasto.jornales?.totalCents)
        assertEquals(116, gasto.totalCents)
        assertEquals(116, campaignTotals(snapshot, campaign.id).gastosCents)
    }

    @Test
    fun the_breakdown_rows_plus_the_general_row_always_equal_the_campaign_totals() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign, otherCampaign),
            gastos = listOf(
                gasto("gasto-0", campaign.id, "land-1", 1_000),
                gasto("gasto-1", campaign.id, "land-2", 4_000),
                gasto("gasto-2", campaign.id, null, 8_000),
                gasto("gasto-3", campaign.id, "land-removed", 16_000),
                gasto("gasto-4", campaign.id, "land-gone", 32_000),
                gasto("gasto-5", otherCampaign.id, "land-1", 64_000),
            ),
            ingresos = listOf(
                ingreso("ingreso-0", campaign.id, "land-1", 5_000),
                ingreso("ingreso-1", campaign.id, "land-2", 9_000),
                ingreso("ingreso-2", campaign.id, "land-gone", 13_000),
                ingreso("ingreso-3", otherCampaign.id, "land-1", 64_000),
            ),
        )
        val active = listOf(
            land("land-1", "El Llano"),
            land("land-2", "La Loma"),
            land("land-3", "El Cerro"),
        )
        val removed = listOf(
            land("land-removed", "La Cañada"),
            land("land-empty", "Sin apuntes"),
        )

        val rows = campaignBreakdown(snapshot, campaign.id, active, removed)
        val totals = campaignTotals(snapshot, campaign.id)

        assertEquals(
            listOf(
                Triple(BreakdownRowKind.LAND, "land-1", "El Llano"),
                Triple(BreakdownRowKind.LAND, "land-2", "La Loma"),
                Triple(BreakdownRowKind.LAND, "land-3", "El Cerro"),
                Triple(BreakdownRowKind.REMOVED, "land-removed", "La Cañada"),
                Triple(BreakdownRowKind.UNKNOWN, "land-gone", null),
                Triple(BreakdownRowKind.GENERAL, null, null),
            ),
            rows.map { Triple(it.kind, it.landId, it.landName) },
        )

        // The non-negotiable invariant: every row plus the general row equals the all-lands figures.
        assertEquals(61_000L, totals.gastosCents)
        assertEquals(27_000L, totals.ingresosCents)
        assertEquals(totals.gastosCents, rows.sumOf { it.totals.gastosCents ?: 0L })
        assertEquals(totals.ingresosCents, rows.sumOf { it.totals.ingresosCents ?: 0L })

        // Every land row is exactly that land's own summary, so the two can never disagree.
        rows.filter { it.kind == BreakdownRowKind.LAND || it.kind == BreakdownRowKind.REMOVED }
            .forEach { row ->
                assertEquals(
                    landTotals(snapshot, campaign.id, requireNotNull(row.landId)),
                    row.totals,
                    row.landName,
                )
            }
        val general = rows.last()
        assertEquals(CuadernoTotals(gastosCents = 8_000), general.totals)
        assertNull(general.totals.ingresosCents, "a general row never counts money received")
        assertFalse(rows[2].hasRecords, "an active land with no apunte is still listed and empty")
        assertEquals(CuadernoTotals(), rows[2].totals)
        assertEquals(
            landTotals(snapshot, campaign.id, "land-gone"),
            rows[4].totals,
            "an orphan land id keeps its own row",
        )
        assertTrue(rows[3].totals.gastosCents != null, "a removed land's records stay counted")
    }

    @Test
    fun a_general_only_campaign_lists_every_active_land_empty_and_the_general_row_last() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign),
            gastos = listOf(gasto("gasto-0", campaign.id, null, 9_000)),
        )
        val active = listOf(land("land-1", "El Llano"), land("land-2", "La Loma"))

        val rows = campaignBreakdown(snapshot, campaign.id, active, emptyList())
        val totals = campaignTotals(snapshot, campaign.id)

        assertEquals(
            listOf(BreakdownRowKind.LAND, BreakdownRowKind.LAND, BreakdownRowKind.GENERAL),
            rows.map { it.kind },
            "the general row closes the breakdown and an active land is still listed",
        )
        assertEquals(CuadernoTotals(gastosCents = 9_000), totals)
        assertNull(totals.ingresosCents, "no money received, so no estimate either")
        assertNull(totals.rentabilidadCents)
        assertEquals(totals.gastosCents, rows.sumOf { it.totals.gastosCents ?: 0L })
        assertTrue(
            rows.dropLast(1).all { row -> !row.hasRecords && row.totals == CuadernoTotals() },
            "a land with only general apuntes keeps an empty row",
        )
        assertEquals(CuadernoTotals(gastosCents = 9_000), rows.last().totals)
        assertNull(rows.last().totals.ingresosCents, "a general row never counts money received")
        assertEquals(9_000, generalGastosCents(snapshot, campaign.id))
    }

    @Test
    fun record_counts_span_every_campaign_and_leave_general_and_other_lands_out() {
        val snapshot = CuadernoSnapshot(
            campaigns = listOf(campaign, otherCampaign),
            gastos = listOf(
                gasto("gasto-0", campaign.id, "land-1", 1_000),
                gasto("gasto-1", otherCampaign.id, "land-1", 2_000),
                gasto("gasto-2", campaign.id, null, 4_000),
                gasto("gasto-3", campaign.id, "land-2", 8_000),
            ),
            entregas = listOf(
                entrega("entrega-0", campaign.id, "land-1"),
                entrega("entrega-1", otherCampaign.id, "land-1"),
                entrega("entrega-2", campaign.id, "land-2"),
            ),
            ingresos = listOf(
                ingreso("ingreso-0", campaign.id, "land-1", 16_000),
                ingreso("ingreso-1", otherCampaign.id, "land-2", 32_000),
            ),
        )

        assertEquals(
            LandRecordCounts(gastos = 2, entregas = 2, ingresos = 1),
            landRecordCounts(snapshot, "land-1"),
        )
        assertFalse(landRecordCounts(snapshot, "land-1").isEmpty)
        val none = landRecordCounts(snapshot, "land-9")
        assertEquals(LandRecordCounts(), none)
        assertTrue(none.isEmpty, "a land with no apunte says so instead of guessing")
    }

    @Test
    fun litres_are_computed_from_the_stored_weight_and_prueba_or_absent() {
        val pending = Entrega("entrega-0", campaign.id, "land-1", CuadernoDate(2026, 12, 1), 5_000_000, null, EntregaOrigin.VUELO)
        val known = pending.copy(id = "entrega-1", rendimientoTenths = 216)
        assertNull(pending.litresTenths)
        assertEquals(10_800, known.litresTenths)

        val rounded = pending.copy(id = "entrega-2", weightGrams = 1_234, rendimientoTenths = 215)
        assertEquals(3, rounded.litresTenths)
    }

    private fun gasto(id: String, campaignId: String, landId: String?, amountCents: Long): Gasto =
        Gasto(
            id = id,
            campaignId = campaignId,
            landId = landId,
            date = CuadernoDate(2026, 4, 1),
            categoryId = "abonos",
            description = null,
            amountCents = amountCents,
            productLines = emptyList(),
            jornales = null,
        )

    private fun ingreso(id: String, campaignId: String, landId: String, amountCents: Long): Ingreso =
        Ingreso(id, campaignId, landId, CuadernoDate(2027, 1, 1), "venta_aceituna", amountCents)

    private fun entrega(id: String, campaignId: String, landId: String): Entrega =
        Entrega(id, campaignId, landId, CuadernoDate(2026, 12, 1), 5_000_000, null, EntregaOrigin.VUELO)

    private fun land(id: String, name: String): Land = Land(
        id = id,
        name = name,
        zone = "Camino de la Fuente",
        createdAtEpochMillis = 0,
        updatedAtEpochMillis = 0,
    )
}

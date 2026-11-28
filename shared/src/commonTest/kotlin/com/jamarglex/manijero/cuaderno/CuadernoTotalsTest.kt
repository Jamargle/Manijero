package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
        Ingreso(id, campaignId, landId, CuadernoDate(2027, 1, 1), amountCents)
}

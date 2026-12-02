package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoStoreFormatTest {
    @Test
    fun an_empty_store_is_the_six_header_lines_and_reads_back_empty() {
        val encoded = CuadernoStoreFormat.encode(CuadernoSnapshot())
        assertEquals(6, encoded.lines().size)
        assertEquals(CuadernoSnapshot(), CuadernoStoreFormat.decode(encoded))
    }

    @Test
    fun every_field_round_trips_in_its_stored_order() {
        val snapshot = fullSnapshot()
        val decoded = CuadernoStoreFormat.decode(CuadernoStoreFormat.encode(snapshot))
        assertEquals(snapshot, decoded)
    }

    @Test
    fun separators_percent_signs_and_line_breaks_survive_the_line_format() {
        val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
        val gasto = Gasto(
            id = "gasto-0",
            campaignId = campaign.id,
            landId = "land-1",
            date = CuadernoDate(2026, 4, 1),
            categoryId = "otros",
            description = "Compra 100% | cien\ndos líneas",
            amountCents = 100,
            productLines = listOf(ProductLine("Malla | 50%", 1_000, "m\nl", 25)),
            jornales = null,
        )
        val decoded = CuadernoStoreFormat.decode(CuadernoStoreFormat.encode(CuadernoSnapshot(campaigns = listOf(campaign), gastos = listOf(gasto))))
        assertEquals(gasto, decoded?.gastos?.single())
    }

    @Test
    fun a_pending_prueba_never_leaves_a_trailing_empty_field() {
        val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
        val entrega = Entrega("entrega-0", campaign.id, "land-1", CuadernoDate(2026, 11, 2), 1_500_000, null, EntregaOrigin.SUELO)
        val snapshot = CuadernoSnapshot(campaigns = listOf(campaign), entregas = listOf(entrega))
        val encoded = CuadernoStoreFormat.encode(snapshot)
        val line = encoded.lines().last { it.startsWith("entrega-0") }
        assertTrue(line.endsWith("|SUELO"), "the origin must be the last field, was $line")
        assertEquals(entrega, CuadernoStoreFormat.decode(encoded)?.entregas?.single())
    }

    @Test
    fun a_v1_store_reads_every_record_with_the_default_income_category_and_writes_v3() {
        val v1 = listOf(
            "cuaderno-store-v1",
            "campaigns",
            "campaign-0|2026/2027|2026-03-01|2027-02-28",
            "categories",
            "gastos",
            "gasto-0|campaign-0|land-1|2026-04-01|abonos||100|||0",
            "entregas",
            "entrega-0|campaign-0|land-1|2026-11-02|1000||VUELO",
            "ingresos",
            "ingreso-0|campaign-0|land-1|2027-01-20|50000",
        ).joinToString("\n")

        val decoded = assertNotNull(CuadernoStoreFormat.decode(v1, requireEveryRecord = true))

        assertEquals(1, decoded.gastos.size)
        assertEquals(1, decoded.entregas.size)
        assertEquals(DEFAULT_INGRESO_CATEGORY_ID, decoded.ingresos.single().categoryId)
        assertEquals(50_000L, decoded.ingresos.single().amountCents)
        val rewritten = CuadernoStoreFormat.encode(decoded)
        assertTrue(rewritten.startsWith("cuaderno-store-v3\n"))
        assertTrue(rewritten.lines().contains("ingreso-0|campaign-0|2027-01-20|venta_aceituna|50000|EQUAL|1|land-1|50000|"))
        assertEquals(decoded, CuadernoStoreFormat.decode(rewritten, requireEveryRecord = true))
    }

    @Test
    fun a_mixed_shape_or_an_unknown_income_category_is_not_read() {
        val head = "campaigns\ncampaign-0|2026/2027|2026-03-01|2027-02-28\ncategories\ngastos\nentregas\ningresos\n"
        val sixFieldsUnderV1 = "cuaderno-store-v1\n${head}ingreso-0|campaign-0|land-1|2027-01-20|venta_aceite|50000"
        val fiveFieldsUnderV2 = "cuaderno-store-v2\n${head}ingreso-0|campaign-0|land-1|2027-01-20|50000"
        val unknownCategory = "cuaderno-store-v2\n${head}ingreso-0|campaign-0|land-1|2027-01-20|inventada|50000"

        listOf(sixFieldsUnderV1, fiveFieldsUnderV2, unknownCategory).forEach { value ->
            assertEquals(0, CuadernoStoreFormat.decode(value)?.ingresos?.size)
            assertNull(CuadernoStoreFormat.decode(value, requireEveryRecord = true))
        }
    }

    @Test
    fun a_missing_or_repeated_section_marker_is_not_a_store() {
        val encoded = CuadernoStoreFormat.encode(fullSnapshot())
        assertNull(CuadernoStoreFormat.decode(null))
        assertNull(CuadernoStoreFormat.decode(""))
        assertNull(CuadernoStoreFormat.decode("cuaderno-store-v4\ncampaigns\ncategories\ngastos\nentregas\ningresos"))
        val withoutEntregas = encoded.lines().filterNot { it == "entregas" }.joinToString("\n")
        assertNull(CuadernoStoreFormat.decode(withoutEntregas))
        val repeated = encoded + "\ncampaigns"
        assertNull(CuadernoStoreFormat.decode(repeated))
        val reordered = encoded.lines().toMutableList().also { lines ->
            val campaigns = lines.indexOf("campaigns")
            val categories = lines.indexOf("categories")
            lines[campaigns] = "categories"
            lines[categories] = "campaigns"
        }.joinToString("\n")
        assertNull(CuadernoStoreFormat.decode(reordered))
        assertNull(CuadernoStoreFormat.decode("campaigns\ncategories\ngastos\nentregas\ningresos"))
    }

    @Test
    fun a_record_that_cannot_be_decoded_is_skipped_whole_and_strict_reads_refuse_it() {
        val encoded = CuadernoStoreFormat.encode(fullSnapshot())
        val damaged = encoded.lines().toMutableList().also { lines ->
            lines += "ingreso-roto|solo|tres|campos"
        }.joinToString("\n")
        val decoded = CuadernoStoreFormat.decode(damaged)
        assertEquals(fullSnapshot(), decoded, "the damaged line is dropped, the rest is read")
        assertNull(
            CuadernoStoreFormat.decode(damaged, requireEveryRecord = true),
            "a copy with a dropped line is never a complete copy",
        )
    }

    @Test
    fun a_record_for_a_missing_campaign_or_category_is_skipped_whole() {
        val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
        val gasto = Gasto("gasto-0", "campaign-9", "land-1", CuadernoDate(2026, 4, 1), "abonos", null, 100, emptyList(), null)
        val entrega = Entrega("entrega-0", campaign.id, "land-1", CuadernoDate(2026, 11, 2), 1_000, null, EntregaOrigin.VUELO)
        val ingreso = Ingreso("ingreso-0", campaign.id, "land-1", CuadernoDate(2027, 1, 2), "venta_aceituna", 200)
        val encoded = CuadernoStoreFormat.encode(
            CuadernoSnapshot(campaigns = listOf(campaign), gastos = listOf(gasto), entregas = listOf(entrega), ingresos = listOf(ingreso)),
        )
        val decoded = CuadernoStoreFormat.decode(encoded)
        assertEquals(0, decoded?.gastos?.size, "a gasto without its campaña cannot be kept")
        assertEquals(listOf(entrega), decoded?.entregas)
        assertEquals(listOf(ingreso), decoded?.ingresos)
        assertNull(CuadernoStoreFormat.decode(encoded, requireEveryRecord = true))
    }

    @Test
    fun a_gasto_line_whose_line_count_does_not_match_is_dropped() {
        val snapshot = fullSnapshot()
        val encoded = CuadernoStoreFormat.encode(snapshot)
        val damaged = encoded.lines().map { line ->
            if (line.startsWith("gasto-0|")) line.replace("|2|", "|3|") else line
        }.joinToString("\n")
        assertNull(CuadernoStoreFormat.decode(damaged)?.gastos?.firstOrNull { it.id == "gasto-0" })
    }

    @Test
    fun a_duplicate_custom_category_id_is_skipped_and_strict_reads_refuse_it() {
        val snapshot = fullSnapshot()
        val encoded = CuadernoStoreFormat.encode(
            snapshot.copy(categories = snapshot.categories + snapshot.categories),
        )

        assertEquals(snapshot, CuadernoStoreFormat.decode(encoded), "the first one is kept, the duplicate dropped")
        assertNull(
            CuadernoStoreFormat.decode(encoded, requireEveryRecord = true),
            "a copy that dropped a duplicate category is never a complete copy",
        )
    }

    private fun fullSnapshot(): CuadernoSnapshot {
        val campaign = Campaña("campaign-0", "2026/2027", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))
        val category = GastoCategory("cat-0", "Vivero")
        val gasto = Gasto(
            id = "gasto-0",
            campaignId = campaign.id,
            landId = "land-1",
            date = CuadernoDate(2026, 4, 2),
            categoryId = category.id,
            description = "Plantones",
            amountCents = 2_500,
            productLines = listOf(
                ProductLine("Olivo picual", 12_000, "unidad", 350),
                ProductLine("Malla", 1_000, "metro", 25),
            ),
            jornales = Jornales(personDaysMilli = 2_500, pricePerJornalCents = 5_000),
        )
        val general = Gasto(
            id = "gasto-1",
            campaignId = campaign.id,
            shares = sharedLandShares(6_000),
            split = SplitMode.EQUAL,
            date = CuadernoDate(2026, 5, 2),
            categoryId = "combustible",
            description = null,
            amountCents = 6_000,
            productLines = emptyList(),
            jornales = null,
        )
        val entrega = Entrega("entrega-0", campaign.id, "land-1", CuadernoDate(2026, 12, 3), 1_234_500, 215, EntregaOrigin.VUELO)
        val pendingPrueba = Entrega("entrega-1", campaign.id, "land-1", CuadernoDate(2026, 12, 4), 900_000, null, EntregaOrigin.SUELO)
        val ingreso = Ingreso("ingreso-0", campaign.id, "land-1", CuadernoDate(2027, 1, 20), "venta_aceituna", 50_000)
        return CuadernoSnapshot(
            campaigns = listOf(campaign),
            categories = listOf(category),
            gastos = listOf(gasto, general),
            entregas = listOf(entrega, pendingPrueba),
            ingresos = listOf(ingreso),
        )
    }
}

package com.jamarglex.manijero.cuaderno

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The portable cuaderno section on its own: a full round trip, every rule a record must satisfy, and
 * the strict reader that refuses an unknown or missing key. Broken records are built as portable
 * values, because the stored model refuses them at construction and this section is what a hand-made
 * or damaged file can hold. No file, store, or device is involved.
 */
class CuadernoBackupFormatTest {
    @Test
    fun `a round trip keeps every record, its order, its values and a pending prueba`() {
        val backup = sampleBackup()

        assertEquals(sampleSnapshot(), backup.toSnapshotOrNull())
        assertEquals(CuadernoBackupCounts(campaigns = 1, gastos = 3, entregas = 2, ingresos = 2), backup.counts)
        assertEquals(7, backup.counts.records)
        assertEquals(setOf("land-1", "land-2", "land-desconocida"), backup.landIds())
        assertFalse("" in backup.landIds(), "a general gasto names no land")
        assertNull(backup.entregas.first().rendimientoTenths, "a pending prueba stays pending")
        assertNull(backup.gastos.first { it.id == "gasto-2" }.landId, "a general gasto stays general")
        assertEquals(sampleSnapshot(), CuadernoBackup.of(sampleSnapshot()).toSnapshotOrNull())
    }

    @Test
    fun `an empty cuaderno round trips to an empty section`() {
        val backup = CuadernoBackup.of(CuadernoSnapshot())

        assertEquals(CuadernoSnapshot(), backup.toSnapshotOrNull())
        assertTrue(backup.counts.isEmpty)
        assertEquals(emptySet(), backup.landIds())
    }

    @Test
    fun `an absent optional value is omitted instead of written as zero or empty`() {
        val text = strictWriter().encodeToString(CuadernoBackup.serializer(), sampleBackup())

        val root = Json.parseToJsonElement(text).jsonObject
        assertEquals(setOf("campaigns", "categories", "gastos", "entregas", "ingresos"), root.keys)
        val pending = root.getValue("entregas").jsonArray.first().jsonObject
        assertFalse("rendimientoTenths" in pending, "the pending prueba is omitted, never written as zero")
        val general = root.getValue("gastos").jsonArray[1].jsonObject
        assertFalse("landId" in general, "a general gasto omits its land")
        assertFalse("description" in general)
        assertFalse("amountCents" in general)
    }

    @Test
    fun `a date outside its campana imports unchanged`() {
        val outside = CuadernoBackup(
            campaigns = listOf(portableCampaign()),
            ingresos = listOf(PortableIngreso("ingreso-1", "campaign-1", "land-1", "2028-06-01", 1_000)),
        )

        assertEquals(
            CuadernoSnapshot(
                campaigns = listOf(campaign()),
                ingresos = listOf(Ingreso("ingreso-1", "campaign-1", "land-1", CuadernoDate(2028, 6, 1), "venta_aceituna", 1_000)),
            ),
            outside.toSnapshotOrNull(),
        )
    }

    @Test
    fun `an unknown land id is kept`() {
        val backup = CuadernoBackup(
            campaigns = listOf(portableCampaign()),
            entregas = listOf(
                PortableEntrega("entrega-1", "campaign-1", "land-que-no-esta", "2026-12-03", 1_000, origin = "SUELO"),
            ),
        )

        val decoded = assertNotNull(backup.toSnapshotOrNull())
        assertEquals("land-que-no-esta", decoded.entregas.single().landId)
        assertEquals(setOf("land-que-no-esta"), backup.landIds())
    }

    @Test
    fun `an id repeated within a list or across the five lists is refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(campaigns = base.campaigns + portableCampaign(label = "2019/2020")),
            base.copy(campaigns = base.campaigns + portableCampaign(label = base.campaigns.single().label, id = "campaign-2")),
            base.copy(categories = base.categories + PortableCategory("cat-1", "Otro nombre")),
            base.copy(gastos = base.gastos + base.gastos.first().copy(description = "Repetido")),
            base.copy(ingresos = base.ingresos + base.ingresos.first().copy(amountCents = 2_000)),
            base.copy(entregas = base.entregas + base.entregas.first().copy(weightGrams = 2_000)),
            base.copy(gastos = listOf(base.gastos.first().copy(id = "campaign-1"))),
            base.copy(ingresos = listOf(base.ingresos.first().copy(id = "entrega-2"))),
            base.copy(categories = listOf(PortableCategory("gasto-1", "Vivero"))),
            base.copy(campaigns = listOf(portableCampaign(id = "ingreso-1"))),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "a repeated id must be refused: $broken")
        }
    }

    @Test
    fun `a record naming a campana or category the file does not hold is refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(gastos = listOf(base.gastos.first().copy(campaignId = "campaign-9"))),
            base.copy(entregas = listOf(base.entregas.first().copy(campaignId = "campaign-9"))),
            base.copy(ingresos = listOf(base.ingresos.first().copy(campaignId = "campaign-9"))),
            base.copy(gastos = listOf(base.gastos.first().copy(categoryId = "cat-9"))),
            base.copy(gastos = listOf(base.gastos.first().copy(categoryId = "requirements"))),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "an unknown reference must be refused: $broken")
        }
    }

    @Test
    fun `a custom category with a built-in id or a repeated name is refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(categories = listOf(PortableCategory("abonos", "El mío"))),
            base.copy(categories = listOf(PortableCategory("otros", "Otros"))),
            base.copy(categories = base.categories + PortableCategory("cat-2", "vivero")),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "$broken")
        }
    }

    @Test
    fun `clashing campana labels or overlapping ranges are refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(campaigns = listOf(portableCampaign(label = "2026/2028"))),
            base.copy(campaigns = listOf(portableCampaign(start = "2027-02-28"))),
            base.copy(
                campaigns = base.campaigns + portableCampaign(
                    id = "campaign-2",
                    label = "2017/2018",
                    start = "2017-01-01",
                    end = "2027-01-01",
                ),
            ),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "$broken")
        }
    }

    @Test
    fun `a bad date, a bad enum name and a blank required value are refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(gastos = listOf(base.gastos.first().copy(date = "2026-02-30"))),
            base.copy(gastos = listOf(base.gastos.first().copy(date = "2026-4-2"))),
            base.copy(campaigns = listOf(portableCampaign(start = "01/03/2026"))),
            base.copy(categories = listOf(PortableCategory("cat-1", "  "))),
            base.copy(categories = listOf(PortableCategory("cat-1", " Vivero"))),
            base.copy(categories = listOf(PortableCategory("", "Vivero"))),
            base.copy(gastos = listOf(base.gastos.first().copy(id = ""))),
            base.copy(entregas = listOf(base.entregas.first().copy(landId = ""))),
            base.copy(entregas = listOf(base.entregas.first().copy(origin = "AIRE"))),
            base.copy(entregas = listOf(base.entregas.first().copy(origin = "vuelo"))),
            base.copy(ingresos = listOf(base.ingresos.first().copy(landId = " "))),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "$broken")
        }
    }

    @Test
    fun `an out-of-range amount, weight or prueba is refused`() {
        val base = sampleBackup()
        listOf(
            base.copy(gastos = listOf(base.gastos.first().copy(amountCents = 0))),
            base.copy(gastos = listOf(base.gastos.first().copy(amountCents = MAX_CENTS + 1))),
            base.copy(ingresos = listOf(base.ingresos.first().copy(amountCents = -1))),
            base.copy(ingresos = listOf(base.ingresos.first().copy(amountCents = MAX_CENTS + 1))),
            base.copy(entregas = listOf(base.entregas.first().copy(weightGrams = 0))),
            base.copy(entregas = listOf(base.entregas.first().copy(weightGrams = MAX_THOUSANDTHS + 1))),
            base.copy(entregas = listOf(base.entregas.first().copy(rendimientoTenths = MAX_RENDIMIENTO_TENTHS + 1))),
            base.copy(entregas = listOf(base.entregas.first().copy(rendimientoTenths = -1))),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "$broken")
        }
    }

    @Test
    fun `text over its cap and a gasto with no amount source are refused`() {
        val base = sampleBackup()
        val line = PortableProductLine("Abono", 1_000, "kg", 100)
        listOf(
            base.copy(gastos = listOf(base.gastos.first().copy(description = "x".repeat(MAX_DESCRIPTION_LENGTH + 1)))),
            base.copy(gastos = listOf(base.gastos.first().copy(description = " descripción"))),
            base.copy(categories = listOf(PortableCategory("cat-1", "V".repeat(MAX_CATEGORY_NAME_LENGTH + 1)))),
            base.copy(
                gastos = listOf(
                    base.gastos.first().copy(amountCents = null, productLines = listOf(line.copy(name = "P".repeat(61)))),
                ),
            ),
            base.copy(
                gastos = listOf(base.gastos.first().copy(amountCents = null, productLines = listOf(line.copy(quantityMilli = 0)))),
            ),
            base.copy(
                gastos = listOf(base.gastos.first().copy(amountCents = null, productLines = listOf(line.copy(unit = "")))),
            ),
            base.copy(
                gastos = listOf(
                    base.gastos.first().copy(amountCents = null, jornales = PortableJornales(1_000, 0)),
                ),
            ),
            base.copy(gastos = listOf(base.gastos.first().copy(amountCents = null))),
        ).forEach { broken ->
            assertNull(broken.toSnapshotOrNull(), "$broken")
        }
    }

    @Test
    fun `the strict reader refuses an unknown key, a missing key and a wrong type`() {
        val valid = strictWriter().encodeToString(CuadernoBackup.serializer(), sampleBackup())
        assertNotNull(CuadernoBackupFormat.fromJson(Json.parseToJsonElement(valid)))

        val root = Json.parseToJsonElement(valid).jsonObject
        val gastos = root.getValue("gastos").jsonArray
        val firstGasto = gastos.first().jsonObject
        listOf(
            JsonObject(root + ("deviceId" to JsonPrimitive("abc"))),
            JsonObject(root + ("campañas" to JsonArray(emptyList()))),
            JsonObject(root - "entregas"),
            JsonObject(root + ("gastos" to JsonArray(listOf(JsonObject(firstGasto - "campaignId"))))),
            JsonObject(root + ("gastos" to JsonArray(listOf(JsonObject(firstGasto + ("weightGrams" to JsonPrimitive("uno"))))))),
            JsonObject(root + ("ingresos" to JsonArray(listOf(JsonObject(root.getValue("gastos").jsonArray.first().jsonObject))))),
            Json.parseToJsonElement("[1, 2, 3]"),
            Json.parseToJsonElement("{}"),
        ).forEach { element ->
            assertNull(
                CuadernoBackupFormat.fromJson(element),
                "the strict reader must refuse: ${element.toString().take(80)}",
            )
        }
        val half = runCatching { Json.parseToJsonElement(valid.take(valid.length / 2)) }.getOrNull()
        assertNull(half?.let(CuadernoBackupFormat::fromJson), "a truncated section is refused, never partly read")
    }

    @Test
    fun `a version 3 section carries the category on every ingreso and a version 2 section carries none`() {
        val v3 = strictWriter().encodeToJsonElement(CuadernoBackup.serializer(), sampleBackup())
        val ingresoKeys = v3.jsonObject.getValue("ingresos").jsonArray.map { it.jsonObject.keys }
        assertTrue(ingresoKeys.isNotEmpty() && ingresoKeys.all { "categoryId" in it })
        assertNotNull(CuadernoBackupFormat.fromJson(v3, withIngresoCategory = true))
        assertNull(CuadernoBackupFormat.fromJson(v3, withIngresoCategory = false), "a v2 file never carried the key")

        val v2 = JsonObject(
            v3.jsonObject + ("ingresos" to JsonArray(
                v3.jsonObject.getValue("ingresos").jsonArray.map { JsonObject(it.jsonObject - "categoryId") },
            )),
        )
        val restored = assertNotNull(CuadernoBackupFormat.fromJson(v2, withIngresoCategory = false))
        assertTrue(restored.ingresos.all { it.categoryId == DEFAULT_INGRESO_CATEGORY_ID })
        assertTrue(assertNotNull(restored.toSnapshotOrNull()).ingresos.all { it.categoryId == "venta_aceituna" })
        assertNull(CuadernoBackupFormat.fromJson(v2, withIngresoCategory = true), "a v3 file must name every category")
    }

    @Test
    fun `an unknown or blank income category is refused`() {
        val base = sampleBackup()
        listOf("inventada", "", "otros").forEach { bad ->
            val broken = base.copy(ingresos = base.ingresos.map { it.copy(categoryId = bad) })
            assertNull(broken.toSnapshotOrNull(), bad)
        }
    }

    @Test
    fun `value boundaries the store accepts are kept`() {
        val backup = CuadernoBackup(
            campaigns = listOf(portableCampaign()),
            categories = listOf(PortableCategory("cat-1", "V".repeat(MAX_CATEGORY_NAME_LENGTH))),
            gastos = listOf(
                PortableGasto(
                    id = "gasto-1",
                    campaignId = "campaign-1",
                    date = "2026-04-02",
                    categoryId = "cat-1",
                    description = "D".repeat(MAX_DESCRIPTION_LENGTH),
                    amountCents = MAX_CENTS,
                    productLines = listOf(
                        PortableProductLine(
                            name = "P".repeat(MAX_PRODUCT_NAME_LENGTH),
                            quantityMilli = MAX_THOUSANDTHS,
                            unit = "U".repeat(MAX_UNIT_LENGTH),
                            pricePerUnitCents = MAX_UNIT_PRICE_CENTS,
                        ),
                    ),
                ),
            ),
            entregas = listOf(
                PortableEntrega(
                    "entrega-1",
                    "campaign-1",
                    "land-1",
                    "2026-12-03",
                    MAX_THOUSANDTHS,
                    MAX_RENDIMIENTO_TENTHS,
                    "VUELO",
                ),
            ),
            ingresos = listOf(PortableIngreso("ingreso-1", "campaign-1", "land-1", "2027-01-20", MAX_CENTS)),
        )

        assertNotNull(backup.toSnapshotOrNull())
        assertNull(backup.copy(gastos = listOf(backup.gastos.first().copy(productLines = emptyList(), amountCents = null))).toSnapshotOrNull())
    }
}

private fun strictWriter() = Json { encodeDefaults = true; explicitNulls = false }

private fun campaign(
    label: String = "2026/2027",
    start: CuadernoDate = CuadernoDate(2026, 3, 1),
    end: CuadernoDate = CuadernoDate(2027, 2, 28),
    id: String = "campaign-1",
): Campaña = Campaña(id, label, start, end)

private fun portableCampaign(
    label: String = "2026/2027",
    start: String = "2026-03-01",
    end: String = "2027-02-28",
    id: String = "campaign-1",
): PortableCampaign = PortableCampaign(id, label, start, end)

private fun sampleBackup(): CuadernoBackup = CuadernoBackup(
    campaigns = listOf(portableCampaign()),
    categories = listOf(PortableCategory("cat-1", "Vivero")),
    gastos = listOf(
        PortableGasto(
            id = "gasto-1",
            campaignId = "campaign-1",
            landId = "land-1",
            date = "2026-04-02",
            categoryId = "abonos",
            description = "Abono de fondo",
            amountCents = 10_000,
        ),
        PortableGasto(
            id = "gasto-2",
            campaignId = "campaign-1",
            date = "2026-05-01",
            categoryId = "cat-1",
            productLines = listOf(PortableProductLine("Plantones", 1_500, "kg", 3_000)),
        ),
        PortableGasto(
            id = "gasto-3",
            campaignId = "campaign-1",
            landId = "land-2",
            date = "2026-06-01",
            categoryId = "recoleccion",
            jornales = PortableJornales(2_000, 5_000),
        ),
    ),
    entregas = listOf(
        PortableEntrega("entrega-1", "campaign-1", "land-1", "2026-12-03", 1_234_500, origin = "VUELO"),
        PortableEntrega("entrega-2", "campaign-1", "land-2", "2026-12-04", 500_000, 210, "SUELO"),
    ),
    ingresos = listOf(
        PortableIngreso("ingreso-1", "campaign-1", "land-1", "2027-01-20", 50_000),
        PortableIngreso("ingreso-2", "campaign-1", "land-desconocida", "2027-06-01", 7_500),
    ),
)

private fun sampleSnapshot(): CuadernoSnapshot = CuadernoSnapshot(
    campaigns = listOf(campaign()),
    categories = listOf(GastoCategory("cat-1", "Vivero")),
    gastos = listOf(
        Gasto(
            id = "gasto-1",
            campaignId = "campaign-1",
            landId = "land-1",
            date = CuadernoDate(2026, 4, 2),
            categoryId = "abonos",
            description = "Abono de fondo",
            amountCents = 10_000,
            productLines = emptyList(),
            jornales = null,
        ),
        Gasto(
            id = "gasto-2",
            campaignId = "campaign-1",
            landId = null,
            date = CuadernoDate(2026, 5, 1),
            categoryId = "cat-1",
            description = null,
            amountCents = null,
            productLines = listOf(ProductLine("Plantones", 1_500, "kg", 3_000)),
            jornales = null,
        ),
        Gasto(
            id = "gasto-3",
            campaignId = "campaign-1",
            landId = "land-2",
            date = CuadernoDate(2026, 6, 1),
            categoryId = "recoleccion",
            description = null,
            amountCents = null,
            productLines = emptyList(),
            jornales = Jornales(2_000, 5_000),
        ),
    ),
    entregas = listOf(
        Entrega("entrega-1", "campaign-1", "land-1", CuadernoDate(2026, 12, 3), 1_234_500, null, EntregaOrigin.VUELO),
        Entrega("entrega-2", "campaign-1", "land-2", CuadernoDate(2026, 12, 4), 500_000, 210, EntregaOrigin.SUELO),
    ),
    ingresos = listOf(
        Ingreso("ingreso-1", "campaign-1", "land-1", CuadernoDate(2027, 1, 20), "venta_aceituna", 50_000),
        Ingreso("ingreso-2", "campaign-1", "land-desconocida", CuadernoDate(2027, 6, 1), "venta_aceituna", 7_500),
    ),
)

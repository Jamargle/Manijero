package com.jamarglex.manijero.cuaderno

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CuadernoRepositoryTest {
    @Test
    fun every_record_type_survives_reopening_the_repository() {
        val storage = MemoryCuadernoStorage()
        val ids = CuadernoIds()
        val repository = testCuadernoRepository(storage, ids)
        assertEquals(CuadernoWriteResult.Done, repository.createCampaign(marchDraft()))
        val campaignId = repository.campaignId()
        assertEquals(CuadernoWriteResult.Done, repository.createCategory(CategoryDraft("Vivero")))
        val categoryId = repository.categoryId()
        assertEquals(
            CuadernoWriteResult.Done,
            repository.createGasto(
                GastoDraft(
                    campaignId = campaignId,
                    date = CuadernoDate(2026, 4, 2),
                    categoryId = categoryId,
                    landId = "land-1",
                    description = "  Plantones del vivero ",
                    amount = "2,345",
                    productLines = listOf(
                        ProductLineDraft(name = "Manguera", quantity = "2", unit = "metro", pricePerUnit = "3,50"),
                        ProductLineDraft(name = "Tutor", quantity = "12", unit = "unidad", pricePerUnit = "1,25"),
                    ),
                    jornales = JornalesDraft(personDays = "1,5", pricePerJornal = "50"),
                ),
            ),
        )
        assertEquals(
            CuadernoWriteResult.Done,
            repository.createGasto(sharedGastoDraft(campaignId, amount = "40,00")),
        )
        assertEquals(CuadernoWriteResult.Done, repository.createEntrega(entregaDraft(campaignId)))
        assertEquals(
            CuadernoWriteResult.Done,
            repository.createEntrega(entregaDraft(campaignId, weightKilos = "980,5", rendimiento = "21,5")),
        )
        assertEquals(CuadernoWriteResult.Done, repository.createIngreso(ingresoDraft(campaignId)))
        assertEquals(
            CuadernoWriteResult.Done,
            repository.createIngreso(ingresoDraft(campaignId, amount = "125,75")),
        )

        val saved = repository.snapshot()
        val reopened = testCuadernoRepository(storage, ids)
        assertEquals(saved, reopened.snapshot())
        assertEquals("2026/2027", saved.campaigns.single().label)
        assertEquals(listOf("Vivero"), saved.categories.map { it.name })
        assertEquals(2, saved.gastos.size)
        assertEquals(2, saved.entregas.size)
        assertEquals(2, saved.ingresos.size)
        val productGasto = saved.gastos.first()
        assertEquals("Plantones del vivero", productGasto.description)
        assertEquals(235, productGasto.amountCents)
        assertEquals(700, productGasto.productLines[0].totalCents)
        assertEquals(1_500, productGasto.productLines[1].totalCents)
        assertEquals(7_500, productGasto.jornales?.totalCents)
        assertEquals(1_234_500, saved.entregas.first().weightGrams)
        assertNull(saved.entregas.first().litresTenths, "a pending prueba is never zero")
        assertEquals(2_108, saved.entregas[1].litresTenths)
    }

    @Test
    fun an_update_keeps_the_record_id_and_its_position() {
        val repository = seededRepository()
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, amount = "20,00"))
        val before = repository.snapshot().gastos
        assertEquals(2, before.size)
        val target = before[1]

        assertEquals(
            CuadernoWriteResult.Done,
            repository.updateGasto(target.id, gastoDraft(campaignId, landId = "land-2", amount = "99,99")),
        )

        val after = repository.snapshot().gastos
        assertEquals(before.map { it.id }, after.map { it.id }, "the stored order and ids do not move")
        assertEquals("land-2", after[1].onlyLandId)
        assertEquals(9_999, after[1].amountCents)
        assertEquals(listOf("land-1", "land-2"), after.map { it.onlyLandId })
    }

    @Test
    fun a_delete_removes_only_its_target() {
        val repository = seededRepository()
        val campaignId = repository.campaignId()
        repository.createGasto(gastoDraft(campaignId, amount = "30,00"))
        val before = repository.snapshot().gastos

        assertEquals(CuadernoWriteResult.Done, repository.deleteGasto(before.first().id))
        assertEquals(listOf(before[1]), repository.snapshot().gastos)
        assertEquals(
            CuadernoWriteResult.Done,
            repository.deleteIngreso(repository.snapshot().ingresos.single().id),
        )
        assertEquals(emptyList<Ingreso>(), repository.snapshot().ingresos)
    }

    @Test
    fun a_missing_record_is_reported_and_nothing_is_written() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        val writes = storage.primaryWrites

        assertEquals(CuadernoWriteResult.Missing, repository.updateGasto("gasto-404", gastoDraft(campaignId)))
        assertEquals(CuadernoWriteResult.Missing, repository.deleteGasto("gasto-404"))
        assertEquals(CuadernoWriteResult.Missing, repository.updateEntrega("entrega-404", entregaDraft(campaignId)))
        assertEquals(CuadernoWriteResult.Missing, repository.deleteIngreso("ingreso-404"))
        assertEquals(CuadernoWriteResult.Missing, repository.updateCampaign("campaign-404", marchDraft()))
        assertEquals(CuadernoWriteResult.Missing, repository.renameCategory("cat-404", "Otro nombre"))
        assertEquals(writes, storage.primaryWrites, "a missing record never writes")
    }

    @Test
    fun a_missing_campaign_or_category_is_reported_without_a_write() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        val writes = storage.primaryWrites

        assertEquals(CuadernoWriteResult.Missing, repository.createGasto(gastoDraft("campaign-404")))
        assertEquals(
            CuadernoWriteResult.Missing,
            repository.createGasto(gastoDraft(campaignId, categoryId = "cat-404")),
        )
        assertEquals(CuadernoWriteResult.Missing, repository.createEntrega(entregaDraft("campaign-404")))
        assertEquals(CuadernoWriteResult.Missing, repository.createIngreso(ingresoDraft("campaign-404")))
        assertEquals(writes, storage.primaryWrites)
        assertTrue(repository.snapshot().gastos.isEmpty())
    }

    @Test
    fun a_refused_primary_write_is_reported_as_a_storage_failure() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        val before = repository.snapshot()
        storage.refusePrimaryWrite = true

        assertEquals(CuadernoWriteResult.StorageFailed, repository.createIngreso(ingresoDraft(campaignId)))
        assertEquals(CuadernoWriteResult.StorageFailed, repository.createEntrega(entregaDraft(campaignId)))
        storage.refusePrimaryWrite = false
        assertEquals(before, repository.snapshot())
    }

    @Test
    fun invalid_values_are_refused_before_any_write() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        val writes = storage.primaryWrites

        val refusals: List<() -> Unit> = listOf(
            { repository.createCampaign(CampaignDraft("2026/2028", CuadernoDate(2026, 3, 1), CuadernoDate(2027, 2, 28))) },
            { repository.createCampaign(marchDraft()) },
            {
                repository.createCampaign(
                    CampaignDraft("2027/2028", CuadernoDate(2027, 1, 1), CuadernoDate(2027, 12, 31)),
                )
            },
            { repository.createCategory(CategoryDraft("   ")) },
            { repository.createCategory(CategoryDraft("poda")) },
            {
                repository.createGasto(
                    GastoDraft(campaignId, CuadernoDate(2026, 4, 1), "abonos", lands = emptyList()),
                )
            },
            {
                repository.createGasto(
                    GastoDraft(
                        campaignId,
                        CuadernoDate(2026, 4, 1),
                        "abonos",
                        landId = "land-1",
                        productLines = listOf(ProductLineDraft("Grapa", "0,001", "caja", "1")),
                    ),
                )
            },
            { repository.createGasto(GastoDraft(campaignId, CuadernoDate(2026, 4, 1), "abonos", landId = " ")) },
            { repository.createGasto(gastoDraft(campaignId, amount = "0")) },
            { repository.createGasto(gastoDraft(campaignId, amount = "mucho")) },
            {
                repository.createGasto(
                    gastoDraft(campaignId).copy(description = "x".repeat(MAX_DESCRIPTION_LENGTH + 1)),
                )
            },
            { repository.createEntrega(entregaDraft(campaignId, weightKilos = "0")) },
            { repository.createEntrega(entregaDraft(campaignId, rendimiento = "100,1")) },
            { repository.createEntrega(entregaDraft(campaignId, landId = "")) },
            { repository.createIngreso(ingresoDraft(campaignId, amount = "-5")) },
            { repository.createIngreso(ingresoDraft(campaignId, landId = "")) },
        )
        refusals.forEachIndexed { index, refusal ->
            assertFailsWith<IllegalArgumentException>("refusal $index was accepted") { refusal() }
        }
        assertEquals(writes, storage.primaryWrites, "an invalid value never writes")
        assertEquals(1, repository.snapshot().campaigns.size)
        assertTrue(repository.snapshot().gastos.isEmpty())
    }

    @Test
    fun a_pending_entrega_is_completed_in_place_by_its_prueba() {
        val repository = seededRepository()
        val campaignId = repository.campaignId()
        repository.createEntrega(entregaDraft(campaignId, weightKilos = "1234,5"))
        val before = repository.snapshot().entregas
        val pending = before.single()
        assertNull(pending.litresTenths, "a pending prueba is never zero")

        assertEquals(
            CuadernoWriteResult.Done,
            repository.updateEntrega(
                pending.id,
                entregaDraft(campaignId, weightKilos = "1234,5", rendimiento = "21,5"),
            ),
        )

        val after = repository.snapshot().entregas
        assertEquals(1, after.size, "the update replaces in place, it never appends")
        assertEquals(pending.id, after.single().id, "the entrega keeps its id and position")
        assertEquals(215, after.single().rendimientoTenths)
        assertEquals(2_654, after.single().litresTenths)
    }

    @Test
    fun a_successful_delete_entrega_and_update_ingreso_change_only_their_target() {
        val repository = seededRepository()
        val campaignId = repository.campaignId()
        repository.createEntrega(entregaDraft(campaignId, landId = "land-1", weightKilos = "1234,5"))
        repository.createEntrega(entregaDraft(campaignId, landId = "land-2", weightKilos = "980,5"))
        val entregas = repository.snapshot().entregas
        assertEquals(2, entregas.size)

        assertEquals(CuadernoWriteResult.Done, repository.deleteEntrega(entregas.first().id))
        val remainingEntregas = repository.snapshot().entregas
        assertEquals(listOf(entregas[1].id), remainingEntregas.map { it.id }, "only the target is gone")
        assertEquals(980_500, remainingEntregas.single().weightGrams)

        val ingreso = repository.snapshot().ingresos.single()
        assertEquals(
            CuadernoWriteResult.Done,
            repository.updateIngreso(ingreso.id, ingresoDraft(campaignId, amount = "125,75")),
        )
        val updated = repository.snapshot().ingresos.single()
        assertEquals(ingreso.id, updated.id, "the ingreso keeps its id")
        assertEquals(12_575, updated.amountCents)
    }

    @Test
    fun a_category_cannot_repeat_another_custom_name_ignoring_case() {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        assertEquals(CuadernoWriteResult.Done, repository.createCategory(CategoryDraft("Vivero")))
        assertFailsWith<IllegalArgumentException> {
            repository.createCategory(CategoryDraft(" vivero "))
        }
        val id = repository.categoryId()
        assertEquals(CuadernoWriteResult.Done, repository.renameCategory(id, "Semillero"))
        assertFailsWith<IllegalArgumentException> { repository.renameCategory(id, "Poda") }
        assertEquals(listOf("Semillero"), repository.snapshot().categories.map { it.name })
    }

    @Test
    fun dates_adjusted_is_derived_from_the_stored_dates() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(
            CampaignDraft("2026/2027", CuadernoDate(2026, 2, 1), CuadernoDate(2027, 2, 28)),
        )
        val campaign = repository.snapshot().campaigns.single()
        assertEquals(true, campaign.datesAdjusted)
        assertEquals(
            CuadernoWriteResult.Done,
            repository.updateCampaign(campaign.id, marchDraft()),
        )
        assertEquals(false, repository.snapshot().campaigns.single().datesAdjusted)
    }

    @Test
    fun ids_are_prefixed_and_a_taken_id_is_never_reused() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        repository.createCategory(CategoryDraft("Vivero"))
        repository.createIngreso(ingresoDraft(repository.campaignId()))
        val ids = repository.snapshot().let { snapshot ->
            snapshot.campaigns.map { it.id } + snapshot.categories.map { it.id } + snapshot.ingresos.map { it.id }
        }
        assertEquals(listOf("campaign-0", "cat-1", "ingreso-2"), ids)
        assertTrue(ids.first().startsWith("campaign-"))
        assertNotEquals(ids[0], ids[1])

        var calls = 0
        val colliding = CuadernoRepository(
            storage = storage,
            idGenerator = { prefix -> if (calls++ == 0) "ingreso-2" else "$prefix-99" },
        )
        assertEquals(CuadernoWriteResult.Done, colliding.createIngreso(ingresoDraft(colliding.campaignId())))
        assertEquals("ingreso-99", colliding.snapshot().ingresos.last().id)
    }

    @Test
    fun an_unreadable_store_throws_and_a_write_reports_a_failure() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        storage.primary = "esto no es un cuaderno"
        storage.copies.clear()

        assertFailsWith<CuadernoStoreUnreadableException> { repository.snapshot() }
        assertEquals(CuadernoWriteResult.StorageFailed, repository.createIngreso(ingresoDraft("campaign-0")))
    }

    @Test
    fun advice_reads_the_stored_campaigns_without_creating_one() {
        val repository = seededRepository()
        val campaign = repository.snapshot().campaigns.single()
        assertEquals(
            CampaignAdvice.Containing(campaign),
            repository.adviseCampaign(CuadernoDate(2026, 4, 1)),
        )
        assertEquals(1, repository.snapshot().campaigns.size)
    }

    private fun seededRepository(): CuadernoRepository {
        val repository = testCuadernoRepository(MemoryCuadernoStorage())
        repository.createCampaign(marchDraft())
        repository.createGasto(gastoDraft(repository.campaignId(), amount = "10,00"))
        repository.createIngreso(ingresoDraft(repository.campaignId()))
        return repository
    }

    @Test
    fun an_ingreso_without_a_known_category_is_refused_without_a_write() {
        val storage = MemoryCuadernoStorage()
        val repository = testCuadernoRepository(storage)
        repository.createCampaign(marchDraft())
        val campaignId = repository.campaignId()
        val writes = storage.primaryWrites

        listOf("inventada", "otros", "").forEach { bad ->
            val result = runCatching { repository.createIngreso(ingresoDraft(campaignId, categoryId = bad)) }
            assertTrue(result.getOrNull() != CuadernoWriteResult.Done, "'$bad' must not be stored")
        }
        assertEquals(
            CuadernoWriteResult.Missing,
            repository.createIngreso(ingresoDraft(campaignId, categoryId = "inventada")),
        )
        assertEquals(CuadernoWriteResult.Done, repository.createIngreso(ingresoDraft(campaignId, categoryId = "venta_aceite")))
        assertEquals(listOf("venta_aceite"), repository.snapshot().ingresos.map { it.categoryId })
        assertEquals(writes + 1, storage.primaryWrites)
    }
}

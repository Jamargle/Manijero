package com.jamarglex.manijero

import com.jamarglex.manijero.design.selectedDestinationIndex
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.all_lands_title
import manijero.shared.generated.resources.gastos_add_title
import manijero.shared.generated.resources.gastos_edit_title
import manijero.shared.generated.resources.ingresos_add_title
import manijero.shared.generated.resources.ingresos_edit_title
import manijero.shared.generated.resources.resumen_title
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The shell's route table is pure, so it can be pinned without rendering anything: which tabs
 * exist, which tab owns each screen, when the bars are hidden, and where back goes.
 */
class AppNavigationTest {

    @Test
    fun `lands tab exists only with a local repository`() {
        assertEquals(
            listOf(AppSection.Lands, AppSection.Cuaderno, AppSection.Assistant, AppSection.Settings),
            availableSections(landsAvailable = true, cuadernoAvailable = true),
        )
        assertEquals(
            listOf(AppSection.Assistant, AppSection.Settings),
            availableSections(landsAvailable = false, cuadernoAvailable = false),
        )
        assertEquals(
            listOf(AppSection.Lands, AppSection.Assistant, AppSection.Settings),
            availableSections(landsAvailable = true, cuadernoAvailable = false),
        )
        assertEquals(
            listOf(AppSection.Cuaderno, AppSection.Assistant, AppSection.Settings),
            availableSections(landsAvailable = false, cuadernoAvailable = true),
        )
    }

    @Test
    fun `lands opens on the leftmost tab and the assistant sits beside it`() {
        val sections = availableSections(landsAvailable = true, cuadernoAvailable = true)

        assertEquals(0, sections.indexOf(AppSection.Lands))
        assertEquals(1, sections.indexOf(AppSection.Cuaderno))
        assertEquals(2, sections.indexOf(AppSection.Assistant))
        assertEquals(3, sections.indexOf(AppSection.Settings))
    }

    @Test
    fun `lands is the launch destination when a store exists`() {
        assertEquals(AppDestination.CuadernoHome, initialDestination(landsAvailable = true, cuadernoAvailable = true))
        assertEquals(AppSection.Cuaderno, initialSection(landsAvailable = true, cuadernoAvailable = true))
    }

    @Test
    fun `assistant is the launch destination without a store`() {
        assertEquals(AppDestination.Chat, initialDestination(landsAvailable = false, cuadernoAvailable = false))
        assertEquals(AppSection.Assistant, initialSection(landsAvailable = false, cuadernoAvailable = false))
    }

    @Test
    fun `lands remains the fallback when the cuaderno store is absent`() {
        assertEquals(AppDestination.LandList, initialDestination(landsAvailable = true, cuadernoAvailable = false))
        assertEquals(AppSection.Lands, initialSection(landsAvailable = true, cuadernoAvailable = false))
        assertEquals(
            AppDestination.Chat,
            backTarget(
                AppDestination.LandList,
                AppSection.Lands,
                AppDestination.Chat,
                cuadernoAvailable = false,
            ),
        )
    }

    @Test
    fun `the launch tab is always an available section`() {
        listOf(false, true).forEach { landsAvailable ->
            listOf(false, true).forEach { cuadernoAvailable ->
                assertTrue(
                    initialSection(landsAvailable, cuadernoAvailable) in
                        availableSections(landsAvailable, cuadernoAvailable),
                )
            }
        }
    }

    @Test
    fun `back to a top-level tab remembers that tab`() {
        assertEquals(
            AppSection.Assistant,
            rememberedSectionAfterBack(
                destination = AppDestination.Chat,
                previousSection = AppSection.Lands,
            ),
        )
        assertEquals(
            AppSection.Lands,
            rememberedSectionAfterBack(
                destination = AppDestination.LandList,
                previousSection = AppSection.Assistant,
            ),
        )
        assertEquals(
            AppSection.Cuaderno,
            rememberedSectionAfterBack(AppDestination.CuadernoHome, AppSection.Lands),
        )
    }

    @Test
    fun `back to a detail route keeps the remembered tab`() {
        AppSection.entries.forEach { remembered ->
            listOf(
                AppDestination.Coverage,
                AppDestination.Privacy,
                AppDestination.AddLand,
                AppDestination.EditLand,
                AppDestination.RemoveLand,
                AppDestination.RemovedLands,
                AppDestination.PermanentlyDeleteLand,
                AppDestination.LandBackup,
                AppDestination.Connection,
            ).forEach { destination ->
                assertEquals(remembered, rememberedSectionAfterBack(destination, remembered))
            }
        }
    }

    @Test
    fun `each tab opens its own top-level screen`() {
        assertEquals(AppDestination.Chat, sectionDestination(AppSection.Assistant))
        assertEquals(AppDestination.LandList, sectionDestination(AppSection.Lands))
        assertEquals(AppDestination.CuadernoHome, sectionDestination(AppSection.Cuaderno))
        assertEquals(AppDestination.Settings, sectionDestination(AppSection.Settings))
    }

    @Test
    fun `top-level screens round-trip through their tab`() {
        availableSections(landsAvailable = true, cuadernoAvailable = true).forEach { section ->
            assertEquals(section, tabForDestination(sectionDestination(section), AppSection.Settings))
        }
    }

    @Test
    fun `detail routes keep the section they belong to`() {
        assertEquals(
            AppSection.Lands,
            tabForDestination(AppDestination.AddLand, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Lands,
            tabForDestination(AppDestination.EditLand, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Lands,
            tabForDestination(AppDestination.RemoveLand, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Lands,
            tabForDestination(AppDestination.RemovedLands, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Lands,
            tabForDestination(AppDestination.PermanentlyDeleteLand, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Settings,
            tabForDestination(AppDestination.LandBackup, AppSection.Assistant),
        )
        assertEquals(
            AppSection.Settings,
            tabForDestination(AppDestination.Coverage, AppSection.Assistant),
        )
    }

    @Test
    fun `privacy reports the section it was opened from`() {
        AppSection.entries.forEach { fallback ->
            assertEquals(fallback, tabForDestination(AppDestination.Privacy, fallback))
        }
    }

    @Test
    fun `a missing destination can never be selected`() {
        val sections = availableSections(landsAvailable = false, cuadernoAvailable = false)
        val landsIndex = sections.indexOf(AppSection.Lands)

        assertEquals(-1, landsIndex)
        assertEquals(-1, selectedDestinationIndex(sections.size, landsIndex))
    }

    @Test
    fun `the navigation bars show on the four tab screens only`() {
        val tabs = setOf(AppDestination.Chat, AppDestination.LandList, AppDestination.CuadernoHome, AppDestination.Settings)
        tabs.forEach {
            assertTrue(navigationVisible(it), it.name)
        }
        AppDestination.entries
            .filter { it !in tabs }
            .forEach { assertFalse(navigationVisible(it), it.name) }
    }

    @Test
    fun `every detail route has a top bar title and the tab screens have none`() {
        val tabs = setOf(AppDestination.Chat, AppDestination.LandList, AppDestination.CuadernoHome, AppDestination.Settings)
        AppDestination.entries.forEach { destination ->
            assertEquals(
                destination in tabs,
                screenTitleResource(destination) == null,
                destination.name,
            )
        }
    }

    @Test
    fun `assistant keeps the platform default instead of a back route`() {
        assertNull(backTarget(AppDestination.Chat, AppSection.Assistant, AppDestination.Chat))
    }

    @Test
    fun `lands and forms return to their parent without loops`() {
        val back = backTarget(AppDestination.LandList, AppSection.Lands, AppDestination.Chat)
        assertEquals(AppDestination.CuadernoHome, back)

        listOf(
            AppDestination.AddLand,
            AppDestination.EditLand,
            AppDestination.RemoveLand,
        ).forEach { form ->
            assertEquals(
                AppDestination.LandList,
                backTarget(form, AppSection.Lands, AppDestination.Chat),
            )
        }
    }

    @Test
    fun `the removed list returns to the lands list and its confirmation to the removed list`() {
        assertEquals(
            AppDestination.LandList,
            backTarget(AppDestination.RemovedLands, AppSection.Lands, AppDestination.Chat),
        )
        assertEquals(
            AppDestination.RemovedLands,
            backTarget(AppDestination.PermanentlyDeleteLand, AppSection.Lands, AppDestination.Chat),
        )
    }

    @Test
    fun `the gastos routes sit under lands and return to their own parent`() {
        listOf(
            AppDestination.Gastos,
            AppDestination.AddGasto,
            AppDestination.EditGasto,
        ).forEach { destination ->
            assertEquals(
                AppSection.Cuaderno,
                tabForDestination(destination, AppSection.Assistant),
                destination.name,
            )
            assertFalse(navigationVisible(destination), destination.name)
            assertEquals(
                AppSection.Cuaderno,
                rememberedSectionAfterBack(destination, AppSection.Cuaderno),
            )
        }

        assertEquals(
            AppDestination.CuadernoHome,
            backTarget(AppDestination.Gastos, AppSection.Cuaderno, AppDestination.Chat),
        )
        listOf(AppDestination.AddGasto, AppDestination.EditGasto).forEach { form ->
            assertEquals(
                AppDestination.Gastos,
                backTarget(form, AppSection.Lands, AppDestination.Chat),
                form.name,
            )
        }
    }

    @Test
    fun `the entregas and ingresos routes sit under lands and return to their own parent`() {
        listOf(
            AppDestination.Entregas,
            AppDestination.AddEntrega,
            AppDestination.EditEntrega,
            AppDestination.Ingresos,
            AppDestination.AddIngreso,
            AppDestination.EditIngreso,
        ).forEach { destination ->
            assertEquals(
                AppSection.Cuaderno,
                tabForDestination(destination, AppSection.Assistant),
                destination.name,
            )
            assertFalse(navigationVisible(destination), destination.name)
            assertEquals(
                AppSection.Cuaderno,
                rememberedSectionAfterBack(destination, AppSection.Cuaderno),
            )
        }

        listOf(AppDestination.Entregas, AppDestination.Ingresos).forEach { list ->
            assertEquals(
                AppDestination.CuadernoHome,
                backTarget(list, AppSection.Cuaderno, AppDestination.Chat),
                list.name,
            )
        }
        listOf(AppDestination.AddEntrega, AppDestination.EditEntrega).forEach { form ->
            assertEquals(
                AppDestination.Entregas,
                backTarget(form, AppSection.Lands, AppDestination.Chat),
                form.name,
            )
        }
        listOf(AppDestination.AddIngreso, AppDestination.EditIngreso).forEach { form ->
            assertEquals(
                AppDestination.Ingresos,
                backTarget(form, AppSection.Lands, AppDestination.Chat),
                form.name,
            )
        }
    }

    @Test
    fun `the resumen route sits under lands and returns to the lands list`() {
        assertEquals(
            AppSection.Cuaderno,
            tabForDestination(AppDestination.Resumen, AppSection.Assistant),
        )
        assertFalse(navigationVisible(AppDestination.Resumen))
        assertEquals(
            AppDestination.CuadernoHome,
            backTarget(AppDestination.Resumen, AppSection.Cuaderno, AppDestination.Chat),
        )
        assertEquals(
            AppSection.Cuaderno,
            rememberedSectionAfterBack(AppDestination.Resumen, AppSection.Cuaderno),
        )
        assertTrue(showsUpNavigation(AppDestination.Resumen))
        assertEquals(Res.string.resumen_title, screenTitleResource(AppDestination.Resumen))
    }

    @Test
    fun `the all lands routes sit under lands and return to their own parent`() {
        listOf(
            AppDestination.AllLandsDetail,
            AppDestination.AddSharedGasto,
            AppDestination.EditSharedGasto,
            AppDestination.AddSharedIngreso,
            AppDestination.EditSharedIngreso,
        ).forEach { destination ->
            assertEquals(
                AppSection.Cuaderno,
                tabForDestination(destination, AppSection.Assistant),
                destination.name,
            )
            assertFalse(navigationVisible(destination), destination.name)
            assertEquals(
                AppSection.Cuaderno,
                rememberedSectionAfterBack(destination, AppSection.Cuaderno),
            )
            assertTrue(showsUpNavigation(destination), destination.name)
        }

        assertEquals(
            AppDestination.CuadernoHome,
            backTarget(AppDestination.AllLandsDetail, AppSection.Cuaderno, AppDestination.Chat),
        )
        listOf(
            AppDestination.AddSharedGasto,
            AppDestination.EditSharedGasto,
            AppDestination.AddSharedIngreso,
            AppDestination.EditSharedIngreso,
        ).forEach { form ->
            assertEquals(
                AppDestination.AllLandsDetail,
                backTarget(form, AppSection.Lands, AppDestination.Chat),
                form.name,
            )
            assertEquals(
                AppDestination.CuadernoHome,
                backTarget(form, AppSection.Lands, AppDestination.Chat, sharedFormReturn = AppDestination.CuadernoHome),
                form.name,
            )
        }

        assertEquals(Res.string.all_lands_title, screenTitleResource(AppDestination.AllLandsDetail))
        assertEquals(Res.string.gastos_add_title, screenTitleResource(AppDestination.AddSharedGasto))
        assertEquals(Res.string.gastos_edit_title, screenTitleResource(AppDestination.EditSharedGasto))
        assertEquals(Res.string.ingresos_add_title, screenTitleResource(AppDestination.AddSharedIngreso))
        assertEquals(Res.string.ingresos_edit_title, screenTitleResource(AppDestination.EditSharedIngreso))
    }

    @Test
    fun `the backup screen is a settings detail route that hides the bars and returns to settings`() {
        assertEquals(
            AppDestination.Settings,
            backTarget(AppDestination.LandBackup, AppSection.Lands, AppDestination.Chat),
        )
        assertFalse(navigationVisible(AppDestination.LandBackup))
    }

    @Test
    fun `the inspector route sits under the assistant tab, hides the bars and returns to the chat`() {
        AppSection.entries.forEach { fallback ->
            assertEquals(AppSection.Assistant, tabForDestination(AppDestination.Inspector, fallback))
            assertEquals(
                AppDestination.Chat,
                backTarget(AppDestination.Inspector, fallback, AppDestination.Coverage),
            )
            assertEquals(fallback, rememberedSectionAfterBack(AppDestination.Inspector, fallback))
        }
        assertFalse(navigationVisible(AppDestination.Inspector))
    }

    @Test
    fun `the test-build connection route sits under settings, hides the bars and returns to help`() {
        AppSection.entries.forEach { fallback ->
            assertEquals(AppSection.Settings, tabForDestination(AppDestination.Connection, fallback))
            assertEquals(
                AppDestination.Coverage,
                backTarget(AppDestination.Connection, fallback, AppDestination.Chat),
            )
            assertEquals(fallback, rememberedSectionAfterBack(AppDestination.Coverage, fallback))
        }
        assertFalse(navigationVisible(AppDestination.Connection))
    }

    @Test
    fun `settings returns to the tab it was entered from`() {
        assertEquals(
            AppDestination.Chat,
            backTarget(AppDestination.Settings, AppSection.Assistant, AppDestination.Chat),
        )
        assertEquals(
            AppDestination.LandList,
            backTarget(AppDestination.Settings, AppSection.Lands, AppDestination.Chat),
        )
    }

    @Test
    fun `settings never returns to itself`() {
        assertEquals(
            AppDestination.Chat,
            backTarget(AppDestination.Settings, AppSection.Settings, AppDestination.Chat),
        )
    }

    @Test
    fun `help returns to where it was opened from`() {
        listOf(AppDestination.Settings, AppDestination.Chat, AppDestination.Privacy).forEach { origin ->
            assertEquals(
                origin,
                backTarget(AppDestination.Coverage, AppSection.Assistant, AppDestination.Chat, origin),
            )
        }
        assertEquals(AppSection.Settings, tabForDestination(AppDestination.Settings, AppSection.Lands))
        assertTrue(navigationVisible(AppDestination.Settings))
    }

    @Test
    fun `privacy returns exactly where it was opened from`() {
        assertEquals(
            AppDestination.Chat,
            backTarget(AppDestination.Privacy, AppSection.Assistant, AppDestination.Chat),
        )
        assertEquals(
            AppDestination.Coverage,
            backTarget(AppDestination.Privacy, AppSection.Settings, AppDestination.Coverage),
        )
    }

    @Test
    fun `the up arrow shows on every route except the four tab screens`() {
        val tabs = setOf(AppDestination.Chat, AppDestination.LandList, AppDestination.CuadernoHome, AppDestination.Settings)
        AppDestination.entries.forEach { destination ->
            assertEquals(destination !in tabs, showsUpNavigation(destination), destination.name)
        }
    }

    @Test
    fun `no back route points at the screen it leaves`() {
        AppDestination.entries.forEach { destination ->
            AppSection.entries.forEach { previousSection ->
                listOf(AppDestination.Chat, AppDestination.Coverage).forEach { privacyReturn ->
                    backTarget(destination, previousSection, privacyReturn)?.let { target ->
                        assertNotEquals(destination, target)
                    }
                }
            }
        }
    }
}

package com.jamarglex.manijero.screenshots

import androidx.compose.runtime.Composable
import com.jamarglex.manijero.AppSection
import com.jamarglex.manijero.AppShell
import com.jamarglex.manijero.ChatHomeState
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.chat.ChatHomeScreen
import com.jamarglex.manijero.settings.SettingsScreen
import com.jamarglex.manijero.coverage.CoverageScreen
import com.jamarglex.manijero.design.ManijeroTopBarMenuItem
import com.jamarglex.manijero.design.ManijeroTopBarAction
import com.jamarglex.manijero.design.ManijeroTopBarSearch
import com.jamarglex.manijero.lands.LandListScreen
import com.jamarglex.manijero.theme.ManijeroTheme
import kotlin.test.Test

/**
 * Pixel regression captures for the app shell: the brand top app bar, the compact bottom bar, and
 * the wide labelled rail around the real shared screens. The fixtures are code-owned, so no store,
 * clock, network, or backend is involved.
 *
 * These are host renders, not device or screen-reader evidence. The goldens of the individual
 * screens stay in their own test classes; only the four shell frames are recorded here.
 */
class AppShellScreenshotsTest : ScreenshotTestSupport() {

    @Test
    fun appShellAssistantCompactLight() =
        capture(
            name = "app_shell_assistant_compact_light",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
        ) {
            ManijeroTheme(darkTheme = false) { AssistantShell() }
        }

    /** Scenario 3: one answered question at 360x800 with both shell bars and the land bar. */
    @Test
    fun appShellAssistantAnsweredCompactLight() =
        capture(
            name = "app_shell_assistant_answered_compact_light",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
        ) {
            ManijeroTheme(darkTheme = false) {
                AssistantShell(
                    state = ScreenshotFixtures.answeredOneLandChat,
                    landContext = ScreenshotFixtures.twoLands.lands,
                )
            }
        }

    @Test
    fun appShellLandsRailDark() =
        capture(name = "app_shell_lands_rail_dark", width = 900, height = LAND_HEIGHT) {
            ManijeroTheme(darkTheme = true) { LandsShell() }
        }

    @Test
    fun appShellHelpRailLight() =
        capture(name = "app_shell_settings_rail_light", width = 900, height = LAND_HEIGHT) {
            ManijeroTheme(darkTheme = false) { SettingsShell() }
        }

    @Test
    fun appShellHelpCompactWithUpArrow() =
        capture(
            name = "app_shell_help_compact_up_light",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
        ) {
            ManijeroTheme(darkTheme = false) { HelpDetailShell() }
        }

    @Test
    fun appShellLandsSearchOpenCompact() =
        capture(
            name = "app_shell_lands_search_open_light",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
        ) {
            ManijeroTheme(darkTheme = false) { LandsShell(searchOpen = true) }
        }

    @Test
    fun appShellLandsCompactLight() =
        capture(name = "app_shell_lands_compact_light", width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            ManijeroTheme(darkTheme = false) { LandsShell() }
        }

    @Test
    fun appShellLandsCompactLargeText() =
        capture(
            name = "app_shell_lands_compact_large_text",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) { LandsShell() }
        }

    @Test
    fun appShellAssistantCompactLargeText() =
        capture(
            name = "app_shell_assistant_compact_large_text",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) { AssistantShell() }
        }

    @Test
    fun appShellCuadernoCompactLight() =
        capture(name = "app_shell_cuaderno_compact_light", width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            ManijeroTheme(darkTheme = false) { CuadernoShell() }
        }

    @Test
    fun appShellCuadernoCompactLargeText() =
        capture(
            name = "app_shell_cuaderno_compact_large_text",
            width = PHONE_WIDTH,
            height = PHONE_HEIGHT,
            fontScale = 2f,
        ) {
            ManijeroTheme(darkTheme = false) { CuadernoShell() }
        }
}

@Composable
private fun AssistantShell(
    state: ChatHomeState = ScreenshotFixtures.idleChat,
    landContext: List<Land>? = null,
) {
    ShellFrame(
        AppSection.Assistant,
        menuItems = listOf(ManijeroTopBarMenuItem("Privacidad y ayuda", onClick = {})),
    ) {
        ChatHomeScreen(state = state, onAction = {}, landContext = landContext)
    }
}

@Composable
private fun LandsShell(searchOpen: Boolean = false) {
    ShellFrame(
        AppSection.Lands,
        topBarAction = if (searchOpen) null else datTopBarActionFixture(),
        search = ManijeroTopBarSearch(
            open = searchOpen,
            query = if (searchOpen) "loma" else "",
            label = "Buscar terreno",
            hint = "Buscar por nombre, municipio o tipo…",
            clearDescription = "Borrar la búsqueda",
            closeDescription = "Cerrar la búsqueda",
            onOpen = {},
            onClose = {},
            onQueryChange = {},
        ),
    ) {
        LandListScreen(
            state = ScreenshotFixtures.twoLands,
            onAddLand = {},
            onEditLand = {},
            onRemoveLand = {},
            onRetry = {},
            onQueryChange = {},
            onAskAboutLand = {},
        )
    }
}

@Composable
private fun CuadernoShell() {
    ShellFrame(AppSection.Cuaderno, topBarAction = datTopBarActionFixture()) {
        androidx.compose.material3.Text("Cuaderno de campaña")
    }
}

private fun datTopBarActionFixture() = ManijeroTopBarAction(
    label = "DAT",
    description = "Abrir en el navegador la herramienta oficial del DAT de la Junta de Andalucía",
    onClick = {},
)

@Composable
private fun SettingsShell() {
    ShellFrame(AppSection.Settings) {
        SettingsScreen(onOpenHelp = {}, improvementEnabled = false, onImprovementChange = {}, onOpenBackup = {})
    }
}

@Composable
private fun HelpDetailShell() {
    ShellFrame(AppSection.Settings, onBack = {}, screenTitle = "Qué puedes preguntar", tabsVisible = false) {
        CoverageScreen(onPrivacyClick = {}, onBack = {})
    }
}

@Composable
private fun ShellFrame(
    section: AppSection,
    onBack: (() -> Unit)? = null,
    menuItems: List<ManijeroTopBarMenuItem> = emptyList(),
    screenTitle: String? = null,
    tabsVisible: Boolean = true,
    search: ManijeroTopBarSearch? = null,
    topBarAction: ManijeroTopBarAction? = null,
    content: @Composable () -> Unit,
) {
    AppShell(
        selectedSection = section,
        landsAvailable = true,
        cuadernoAvailable = true,
        navigationVisible = tabsVisible,
        onSectionSelect = {},
        onBack = onBack,
        screenTitle = screenTitle,
        search = search,
        menuItems = menuItems,
        topBarAction = topBarAction,
        content = content,
    )
}

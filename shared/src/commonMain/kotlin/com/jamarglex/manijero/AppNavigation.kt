package com.jamarglex.manijero

import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.add_land_title
import manijero.shared.generated.resources.all_lands_title
import manijero.shared.generated.resources.connection_title
import manijero.shared.generated.resources.coverage_title
import manijero.shared.generated.resources.edit_land_title
import manijero.shared.generated.resources.entregas_add_title
import manijero.shared.generated.resources.entregas_edit_title
import manijero.shared.generated.resources.entregas_title
import manijero.shared.generated.resources.gastos_add_title
import manijero.shared.generated.resources.gastos_edit_title
import manijero.shared.generated.resources.gastos_title
import manijero.shared.generated.resources.ingresos_add_title
import manijero.shared.generated.resources.ingresos_edit_title
import manijero.shared.generated.resources.ingresos_title
import manijero.shared.generated.resources.inspector_title
import manijero.shared.generated.resources.land_backup_title
import manijero.shared.generated.resources.permanently_delete_land_title
import manijero.shared.generated.resources.privacy_title
import manijero.shared.generated.resources.remove_land_title
import manijero.shared.generated.resources.removed_lands_title
import manijero.shared.generated.resources.resumen_title
import manijero.shared.generated.resources.settings_campaigns_title
import org.jetbrains.compose.resources.StringResource

/**
 * The top-level places the shell exposes as tabs, first tab first: `Mis terrenos`, `Cuaderno`,
 * `Asistente`, `Ajustes`.
 *
 * `Lands` and `Cuaderno` are absent from [availableSections] unless their stores are injected.
 */
internal enum class AppSection { Lands, Cuaderno, Assistant, Settings }

/**
 * Every screen the composition root can show. `Privacy`, `Terrenos eliminados`, and the land form
 * routes are detail routes, not tabs; the current [AppSection] stays selected underneath them.
 */
internal enum class AppDestination {
    Chat,
    LandList,
    CuadernoHome,
    AddLand,
    EditLand,
    RemoveLand,
    RemovedLands,
    PermanentlyDeleteLand,
    LandBackup,
    Privacy,

    /** The `Campañas` detail route under `Ajustes`: the cuaderno's campañas and their dates. */
    Campaigns,

    /** One land's `Resumen`, opened first from the cuaderno block on its card: a read-only total. */
    Resumen,

    /** One land's `Aceituna entregada` list, opened from the cuaderno block on its card. */
    Entregas,

    /** The `Apuntar una entrega` form under that land's list. */
    AddEntrega,

    /** The `Cambiar la entrega` form under that land's list. */
    EditEntrega,

    /** One land's `Dinero recibido` list, opened from the cuaderno block on its card. */
    Ingresos,

    /** The `Apuntar dinero recibido` form under that land's list. */
    AddIngreso,

    /** The `Cambiar el dinero recibido` form under that land's list. */
    EditIngreso,

    /** One land's `Gastos` list, opened from the cuaderno block on its card. */
    Gastos,

    /** The `Añadir un gasto` form under that land's list. */
    AddGasto,

    /** The `Cambiar el gasto` form under that land's list. */
    EditGasto,

    /** The all-lands `Cuaderno` detail, opened from the card at the top of `Mis terrenos`. */
    AllLandsDetail,

    /** The gasto form opened from the all-lands section or detail: lands ticked by the record's date. */
    AddSharedGasto,

    /** The `Cambiar el gasto` form of a gasto of several lands, opened from the all-lands detail. */
    EditSharedGasto,

    /** The dinero recibido form opened from the all-lands section or detail. */
    AddSharedIngreso,

    /** The `Cambiar el dinero recibido` form of an ingreso of several lands, from the detail. */
    EditSharedIngreso,

    /** The `Ajustes` tab: links to `Ayuda` and to `Copia en un archivo`. */
    Settings,

    /** The `Ayuda` detail route, opened from `Ajustes` or from the chat footer. */
    Coverage,

    /** The test-build `Conexión` route under `Ayuda`; it exists only when a host injects the tools. */
    Connection,

    /**
     * The development-only `Inspección de la respuesta` detail route under `Asistente`. It is
     * reachable only from an `Inspeccionar` link, which exists only for an entry that kept an
     * inspection in a local test build.
     */
    Inspector,
}

/** The destinations the shell may show, in tab order. */
internal fun availableSections(landsAvailable: Boolean, cuadernoAvailable: Boolean): List<AppSection> =
    AppSection.entries.filter {
        (landsAvailable || it != AppSection.Lands) &&
            (cuadernoAvailable || it != AppSection.Cuaderno)
    }

/**
 * The screen shown after launch. `Cuaderno` leads when its store exists; otherwise the app keeps
 * today's fallback to `Mis terrenos` when available and `Asistente` when neither store exists.
 */
internal fun initialDestination(landsAvailable: Boolean, cuadernoAvailable: Boolean): AppDestination =
    when {
        cuadernoAvailable -> AppDestination.CuadernoHome
        landsAvailable -> AppDestination.LandList
        else -> AppDestination.Chat
    }

/** The tab that must read as selected on the first frame. */
internal fun initialSection(landsAvailable: Boolean, cuadernoAvailable: Boolean): AppSection =
    tabForDestination(initialDestination(landsAvailable, cuadernoAvailable), AppSection.Assistant)

/** The top-level screen a tab opens. */
internal fun sectionDestination(section: AppSection): AppDestination = when (section) {
    AppSection.Assistant -> AppDestination.Chat
    AppSection.Lands -> AppDestination.LandList
    AppSection.Cuaderno -> AppDestination.CuadernoHome
    AppSection.Settings -> AppDestination.Settings
}

/**
 * The tab that must read as selected for [destination]. Detail routes keep the section they were
 * opened from; [fallback] is that remembered section.
 */
internal fun tabForDestination(destination: AppDestination, fallback: AppSection): AppSection =
    when (destination) {
        AppDestination.Chat,
        AppDestination.Inspector,
        -> AppSection.Assistant
        AppDestination.LandList,
        AppDestination.AddLand,
        AppDestination.EditLand,
        AppDestination.RemoveLand,
        AppDestination.RemovedLands,
        AppDestination.PermanentlyDeleteLand,
        -> AppSection.Lands

        AppDestination.CuadernoHome,
        AppDestination.Resumen,
        AppDestination.Entregas,
        AppDestination.AddEntrega,
        AppDestination.EditEntrega,
        AppDestination.Ingresos,
        AppDestination.AddIngreso,
        AppDestination.EditIngreso,
        AppDestination.Gastos,
        AppDestination.AddGasto,
        AppDestination.EditGasto,
        AppDestination.AllLandsDetail,
        AppDestination.AddSharedGasto,
        AppDestination.EditSharedGasto,
        AppDestination.AddSharedIngreso,
        AppDestination.EditSharedIngreso,
        -> AppSection.Cuaderno

        AppDestination.Settings,
        AppDestination.LandBackup,
        AppDestination.Campaigns,
        AppDestination.Coverage,
        AppDestination.Connection,
        -> AppSection.Settings
        AppDestination.Privacy -> fallback
    }

/**
 * The remembered section after a back press. Landing on a top-level tab makes it the tab a later
 * `Ajustes` returns to; every other route keeps the section it was already under.
 */
internal fun rememberedSectionAfterBack(
    destination: AppDestination,
    previousSection: AppSection,
): AppSection = when (destination) {
    AppDestination.Chat -> AppSection.Assistant
    AppDestination.LandList -> AppSection.Lands
    AppDestination.CuadernoHome -> AppSection.Cuaderno
    else -> previousSection
}

/**
 * The tab bar (or rail) belongs to the four available top-level screens only.
 * Every detail route, including the land forms and the deletion confirmation, hides it, so a stray
 * tab tap cannot abandon a draft or a pending decision and the way out is the top bar's up arrow.
 */
internal fun navigationVisible(destination: AppDestination): Boolean = !showsUpNavigation(destination)

/**
 * The title the top bar shows for a detail route, or `null` on the top-level screens (which
 * keep the brand mark and `Manijero`). Every route with an up arrow has a title, so a detail screen
 * never repeats it as a large heading in its content.
 */
internal fun screenTitleResource(destination: AppDestination): StringResource? = when (destination) {
    AppDestination.Chat,
    AppDestination.LandList,
    AppDestination.CuadernoHome,
    AppDestination.Settings,
    -> null

    AppDestination.AddLand -> Res.string.add_land_title
    AppDestination.EditLand -> Res.string.edit_land_title
    AppDestination.RemoveLand -> Res.string.remove_land_title
    AppDestination.RemovedLands -> Res.string.removed_lands_title
    AppDestination.PermanentlyDeleteLand -> Res.string.permanently_delete_land_title
    AppDestination.LandBackup -> Res.string.land_backup_title
    AppDestination.Campaigns -> Res.string.settings_campaigns_title
    AppDestination.Resumen -> Res.string.resumen_title
    AppDestination.Entregas -> Res.string.entregas_title
    AppDestination.AddEntrega -> Res.string.entregas_add_title
    AppDestination.EditEntrega -> Res.string.entregas_edit_title
    AppDestination.Ingresos -> Res.string.ingresos_title
    AppDestination.AddIngreso -> Res.string.ingresos_add_title
    AppDestination.EditIngreso -> Res.string.ingresos_edit_title
    AppDestination.Gastos -> Res.string.gastos_title
    AppDestination.AddGasto -> Res.string.gastos_add_title
    AppDestination.EditGasto -> Res.string.gastos_edit_title
    AppDestination.AllLandsDetail -> Res.string.all_lands_title
    AppDestination.AddSharedGasto -> Res.string.gastos_add_title
    AppDestination.EditSharedGasto -> Res.string.gastos_edit_title
    AppDestination.AddSharedIngreso -> Res.string.ingresos_add_title
    AppDestination.EditSharedIngreso -> Res.string.ingresos_edit_title
    AppDestination.Privacy -> Res.string.privacy_title
    AppDestination.Coverage -> Res.string.coverage_title
    AppDestination.Connection -> Res.string.connection_title
    AppDestination.Inspector -> Res.string.inspector_title
}

/**
 * Whether the top bar shows the up arrow. The top-level tab screens do not (the tabs are
 * their navigation); every other route does, and the arrow goes where system back goes.
 */
internal fun showsUpNavigation(destination: AppDestination): Boolean = when (destination) {
    AppDestination.Chat,
    AppDestination.LandList,
    AppDestination.CuadernoHome,
    AppDestination.Settings,
    -> false

    else -> true
}

/**
 * The route Android system back goes to, or `null` to let the host close the app.
 *
 * [previousSection] is the last section other than `Ajustes`; [privacyReturn] and [coverageReturn]
 * are the destinations privacy and `Ayuda` were opened from. `Ajustes` always returns to the tab it
 * was entered from, never to itself.
 */
internal fun backTarget(
    destination: AppDestination,
    previousSection: AppSection,
    privacyReturn: AppDestination,
    coverageReturn: AppDestination = AppDestination.Settings,
    cuadernoAvailable: Boolean = true,
    sharedFormReturn: AppDestination = AppDestination.AllLandsDetail,
): AppDestination? = when (destination) {
    AppDestination.Chat -> null
    AppDestination.CuadernoHome -> null
    AppDestination.LandList -> if (cuadernoAvailable) AppDestination.CuadernoHome else AppDestination.Chat
    AppDestination.AddLand,
    AppDestination.EditLand,
    AppDestination.RemoveLand,
    -> AppDestination.LandList

    AppDestination.RemovedLands -> AppDestination.LandList
    AppDestination.Resumen,
    AppDestination.Entregas,
    AppDestination.Ingresos,
    AppDestination.Gastos,
    AppDestination.AllLandsDetail,
    -> AppDestination.CuadernoHome

    AppDestination.AddEntrega,
    AppDestination.EditEntrega,
    -> AppDestination.Entregas

    AppDestination.AddIngreso,
    AppDestination.EditIngreso,
    -> AppDestination.Ingresos
    AppDestination.AddGasto,
    AppDestination.EditGasto,
    -> AppDestination.Gastos
    AppDestination.AddSharedGasto,
    AppDestination.EditSharedGasto,
    AppDestination.AddSharedIngreso,
    AppDestination.EditSharedIngreso,
    -> sharedFormReturn
    AppDestination.LandBackup -> AppDestination.Settings
    AppDestination.Campaigns -> AppDestination.Settings
    AppDestination.PermanentlyDeleteLand -> AppDestination.RemovedLands

    AppDestination.Settings -> {
        val previous = sectionDestination(previousSection)
        if (previous == AppDestination.Settings) AppDestination.Chat else previous
    }

    AppDestination.Coverage -> coverageReturn

    AppDestination.Privacy -> privacyReturn
    AppDestination.Connection -> AppDestination.Coverage
    AppDestination.Inspector -> AppDestination.Chat
}

package com.jamarglex.manijero

import com.jamarglex.manijero.design.ManijeroTopBarMenuItem
import com.jamarglex.manijero.design.ManijeroTopBarSearch
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.chat_home_privacy
import manijero.shared.generated.resources.shared_no_land_dismiss
import manijero.shared.generated.resources.shared_no_land_message
import manijero.shared.generated.resources.coverage_open
import manijero.shared.generated.resources.dat_link_open_failed
import manijero.shared.generated.resources.ic_add
import manijero.shared.generated.resources.ic_help
import manijero.shared.generated.resources.all_lands_add_gasto
import manijero.shared.generated.resources.all_lands_add_ingreso
import manijero.shared.generated.resources.ic_info
import manijero.shared.generated.resources.land_search_clear
import manijero.shared.generated.resources.land_search_close
import manijero.shared.generated.resources.land_search_hint
import manijero.shared.generated.resources.land_search_label
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.platform.LocalUriHandler
import com.jamarglex.manijero.chat.AnswerService
import com.jamarglex.manijero.chat.ChatHomeScreen
import com.jamarglex.manijero.chat.UnavailableAnswerService
import com.jamarglex.manijero.connection.ConnectionController
import com.jamarglex.manijero.connection.ConnectionScreen
import com.jamarglex.manijero.connection.ConnectionTools
import com.jamarglex.manijero.coverage.CoverageScreen
import com.jamarglex.manijero.dat.DAT_TOOL_URL
import com.jamarglex.manijero.dat.datTopBarAction
import com.jamarglex.manijero.cuaderno.CampaignsController
import com.jamarglex.manijero.cuaderno.CampaignChoice
import com.jamarglex.manijero.cuaderno.AllLandsAction
import com.jamarglex.manijero.cuaderno.AllLandsController
import com.jamarglex.manijero.cuaderno.AllLandsApiState
import com.jamarglex.manijero.cuaderno.CuadernoClock
import com.jamarglex.manijero.cuaderno.CuadernoRepository
import com.jamarglex.manijero.cuaderno.CuadernoFolds
import com.jamarglex.manijero.cuaderno.CuadernoHomeLand
import com.jamarglex.manijero.cuaderno.CuadernoHomeState
import com.jamarglex.manijero.cuaderno.CuadernoSection
import com.jamarglex.manijero.cuaderno.EntregaFormAction
import com.jamarglex.manijero.cuaderno.EntregasAction
import com.jamarglex.manijero.cuaderno.EntregasController
import com.jamarglex.manijero.cuaderno.GastoFormAction
import com.jamarglex.manijero.cuaderno.GastosAction
import com.jamarglex.manijero.cuaderno.GastosController
import com.jamarglex.manijero.cuaderno.IngresoFormAction
import com.jamarglex.manijero.cuaderno.IngresosAction
import com.jamarglex.manijero.cuaderno.IngresosController
import com.jamarglex.manijero.cuaderno.LandRecordCounts
import com.jamarglex.manijero.cuaderno.PermanentLandDeletion
import com.jamarglex.manijero.cuaderno.ProfitabilityController
import com.jamarglex.manijero.cuaderno.landRecordCounts
import com.jamarglex.manijero.cuaderno.ui.AllLandsDetailScreen
import com.jamarglex.manijero.cuaderno.ui.CampaignsScreen
import com.jamarglex.manijero.cuaderno.ui.CuadernoHomeScreen
import com.jamarglex.manijero.cuaderno.ui.CuadernoEntry
import com.jamarglex.manijero.cuaderno.ui.EntregaFormScreen
import com.jamarglex.manijero.cuaderno.ui.EntregasListScreen
import com.jamarglex.manijero.cuaderno.ui.GastoFormScreen
import com.jamarglex.manijero.cuaderno.ui.GastosListScreen
import com.jamarglex.manijero.cuaderno.ui.IngresoFormScreen
import com.jamarglex.manijero.cuaderno.ui.IngresosListScreen
import com.jamarglex.manijero.cuaderno.ui.ResumenScreen
import com.jamarglex.manijero.inspector.AnswerInspectorScreen
import com.jamarglex.manijero.welcome.WelcomeNotice
import com.jamarglex.manijero.welcome.WelcomeNoticeStore
import com.jamarglex.manijero.lands.AddLandAction
import com.jamarglex.manijero.lands.AddLandScreen
import com.jamarglex.manijero.lands.AddLandState
import com.jamarglex.manijero.lands.EditLandAction
import com.jamarglex.manijero.lands.EditLandFailure
import com.jamarglex.manijero.lands.EditLandScreen
import com.jamarglex.manijero.lands.EditLandState
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.lands.LandBackupController
import com.jamarglex.manijero.lands.LandBackupFiles
import com.jamarglex.manijero.lands.LandBackupScreen
import com.jamarglex.manijero.lands.LandLifecycleResult
import com.jamarglex.manijero.lands.LandListAction
import com.jamarglex.manijero.lands.LandListConfirmation
import com.jamarglex.manijero.lands.LandListScreen
import com.jamarglex.manijero.lands.LandListState
import com.jamarglex.manijero.lands.LandRepository
import com.jamarglex.manijero.lands.PermanentlyDeleteFailure
import com.jamarglex.manijero.lands.PermanentlyDeleteLandAction
import com.jamarglex.manijero.lands.PermanentlyDeleteLandScreen
import com.jamarglex.manijero.lands.PermanentlyDeleteLandState
import com.jamarglex.manijero.lands.RemovedLandsAction
import com.jamarglex.manijero.lands.RemovedLandsFailure
import com.jamarglex.manijero.lands.RemovedLandsScreen
import com.jamarglex.manijero.lands.RemovedLandsState
import com.jamarglex.manijero.lands.RemoveLandAction
import com.jamarglex.manijero.lands.RemoveLandFailure
import com.jamarglex.manijero.lands.RemoveLandScreen
import com.jamarglex.manijero.lands.RemoveLandState
import com.jamarglex.manijero.lands.reduce
import com.jamarglex.manijero.lands.toDraftOrNull
import com.jamarglex.manijero.lands.toEditLandState
import com.jamarglex.manijero.lands.toPermanentlyDeleteLandState
import com.jamarglex.manijero.lands.toRemoveLandState
import com.jamarglex.manijero.privacy.ImprovementConsent
import com.jamarglex.manijero.privacy.ImprovementConsentStore
import com.jamarglex.manijero.privacy.PrivacyScreen
import com.jamarglex.manijero.settings.SettingsScreen
import com.jamarglex.manijero.theme.ManijeroTheme

// The one-time launch hydration of the default lands list. It runs inside `remember` so repeated
// recomposition never reads again; later reads happen on entry, retry and after a save or an edit.
internal fun initialLandListState(repository: LandRepository?): LandListState =
    repository?.let { store ->
        runCatching { store.list() }.fold(
            onSuccess = { lands -> LandListState(lands = lands) },
            onFailure = { LandListState(loadFailed = true) },
        )
    } ?: LandListState()

/**
 * Composition root. The answer service is injected so transport and endpoint decisions
 * stay outside the UI; until the backend exposes `/ask` the default reports that no
 * answer service is configured instead of inventing an answer.
 *
 * [landRepository] is the single local land store, injected by each platform entry point. When it is
 * injected the app opens on `Mis terrenos`; when it is absent (the iOS scaffold and previews) the
 * lands destination is omitted instead of creating a platform-specific store in common code, and
 * the assistant is the launch screen.
 *
 * [landBackupFiles] is the platform file picker for the portable backup. `Copia en un archivo` is
 * offered only when both it and [landRepository] are injected (Android and Desktop).
 *
 * [connectionTools] is the test-build `Conexión` capability. Only Android debug builds and the
 * Desktop development `run` task inject it; when it is `null` the `Ayuda` test-tools card and the
 * `Conexión` route do not exist.
 *
 * [cuadernoRepository] is the local cuaderno store (campañas, gastos, entregas, ingresos). It makes a
 * permanent land deletion remove that land's records first, through [PermanentLandDeletion], and it
 * offers `Ajustes` → `Campañas` only together with [cuadernoClock]. When it is `null` a permanent
 * deletion only touches the land store, as before.
 *
 * [cuadernoClock] supplies the host's local day. Android and Desktop inject it with
 * [cuadernoRepository]; every date-backed cuaderno controller needs both. Shared code never reads
 * the platform clock. Hosts that inject a repository must inject its clock as well.
 *
 * Every destination renders inside the one [AppShell]; the route table itself is pure and lives in
 * `AppNavigation.kt`.
 */
@Suppress("DEPRECATION")
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun App(
    landRepository: LandRepository? = null,
    answerService: AnswerService = UnavailableAnswerService,
    landBackupFiles: LandBackupFiles? = null,
    connectionTools: ConnectionTools? = null,
    welcomeNotice: WelcomeNoticeStore? = null,
    improvementConsent: ImprovementConsentStore? = null,
    cuadernoRepository: CuadernoRepository? = null,
    cuadernoClock: CuadernoClock? = null,
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var datFailed by remember { mutableStateOf(false) }
    val openDat = {
        datFailed = runCatching { uriHandler.openUri(DAT_TOOL_URL) }.isFailure
    }
    // The first-use card exists only when a host injects its dismissed-flag store.
    val welcome = remember(welcomeNotice) { welcomeNotice?.let { store -> WelcomeNotice(store) } }
    // The chat reads the land list at submit time and again on every retry, so a land added, edited
    // or removed after the conversation started is reflected in the next request. With no repository
    // (the iOS scaffold and previews) the accepted `general` request is used.
    val conversation = remember(answerService, scope, landRepository) {
        ChatConversation(
            answerService = answerService,
            scope = scope,
            landsProvider = { landRepository?.list().orEmpty() },
        )
    }
    // The standing `Ayúdanos a mejorar` choice, read once from the device (off when unreadable or
    // absent) and carried into the conversation so every send uses the current value.
    val improvement = remember(improvementConsent) { ImprovementConsent(improvementConsent) }
    LaunchedEffect(conversation, improvement) {
        if (improvement.enabled != conversation.state.retainQuestions) {
            conversation.onAction(ChatHomeAction.RetentionChoiceChanged(improvement.enabled))
        }
    }
    // The one way to change it, from the chat checkbox or the `Ajustes` switch: the device value and
    // the conversation always move together.
    val setImprovement: (Boolean) -> Unit = { enabled ->
        improvement.update(enabled)
        conversation.onAction(ChatHomeAction.RetentionChoiceChanged(enabled))
    }
    val landsAvailable = landRepository != null
    val cuadernoAvailable = cuadernoRepository != null
    var destination by remember {
        mutableStateOf(initialDestination(landsAvailable, cuadernoAvailable))
    }
    // The last top-level section that is not Ajustes, so back from Ajustes returns to the tab it was
    // entered from instead of to itself. Detail routes (privacy, forms) keep their owning section.
    var previousSection by remember {
        mutableStateOf(initialSection(landsAvailable, cuadernoAvailable))
    }
    // Where the privacy notice's own `Volver` returns to. Privacy is a detail route, not a tab.
    var privacyReturn by remember {
        mutableStateOf(initialDestination(landsAvailable, cuadernoAvailable))
    }
    var focusLandId by remember { mutableStateOf<String?>(null) }
    // One-shot request to focus the chat question field after `Preguntar sobre este terreno`.
    var focusChatQuestion by remember { mutableStateOf(false) }
    // Where `Ayuda`'s own `Volver` returns to: `Ajustes`, the chat footer, or the privacy notice.
    var coverageReturn by remember { mutableStateOf(AppDestination.Settings) }
    // Where the gasto or dinero recibido form of several lands returns: the Cuaderno section it was
    // opened from, or the all-lands detail.
    var sharedFormReturn by remember { mutableStateOf(AppDestination.AllLandsDetail) }
    // The explanation shown when an add action is tapped with no active land: no form opens.
    var noLandPrompt by remember { mutableStateOf(false) }
    // The transcript entry whose `Inspeccionar` link was tapped. In memory only; never persisted.
    var inspected by remember { mutableStateOf<ChatMessage?>(null) }
    // The one campaña the cuaderno is reading, shared by every surface of this session: the Resumen
    // opens with it and reports a new choice back. In memory only, never `rememberSaveable`, never
    // stored, so a restart starts again from the campaña advised for today.
    var viewedCampaign by remember { mutableStateOf<CampaignChoice?>(null) }
    // Open or closed state of the two Cuaderno sections on a phone. Session-only, like
    // `viewedCampaign`: never `rememberSaveable`, never stored.
    var cuadernoFolds by remember { mutableStateOf(CuadernoFolds()) }
    // The land the `Resumen` route was opened for. The route reads the store once for exactly it.
    var resumenLand by remember { mutableStateOf<Land?>(null) }
    var addLandState by remember { mutableStateOf(AddLandState()) }
    // Hydrate the launch list once in memory so the default `Mis terrenos` frame never flashes the
    // empty state before a post-composition read can answer. The fold is the same guarded one used
    // by `readLands`; a failure keeps the list unreadable with its retry notice.
    var landListState by remember { mutableStateOf(initialLandListState(landRepository)) }
    // A store read that rebuilt the primary copy from an automatic copy is reported here once. It is
    // a recovered state, not a failure: the list below it is the restored data, and the notice is
    // dismissed by the person without writing anything.
    var landRecovery by remember { mutableStateOf(landRepository?.consumeRecovery()) }
    var editLandState by remember { mutableStateOf<EditLandState?>(null) }
    var removeLandState by remember { mutableStateOf<RemoveLandState?>(null) }
    var removedLandsState by remember { mutableStateOf(RemovedLandsState()) }
    var permanentlyDeleteLandState by remember {
        mutableStateOf<PermanentlyDeleteLandState?>(null)
    }
    var landConfirmation by remember { mutableStateOf<LandListConfirmation?>(null) }

    // The clarification chooser reads the local lands exactly once when a clarification appears, and
    // clears them otherwise. The read is guarded and never logged: a failure shows the fallback
    // notice instead of a fabricated land. `null` means the read has not resolved yet, so the chooser
    // renders its title and explanation only and never flashes the "no lands" fallback before the
    // local read can answer. The chooser filters this list to the ids the service returned, so a land
    // that is not stored locally can never be offered.
    var clarificationLands by remember { mutableStateOf<List<Land>?>(null) }
    val awaitingLandClarification = conversation.state.awaitingLandClarification
    LaunchedEffect(awaitingLandClarification) {
        clarificationLands = if (awaitingLandClarification) {
            runCatching { landRepository?.list().orEmpty() }.getOrElse { emptyList() }
        } else {
            null
        }
    }

    // The land context bar reads the active lands when the chat is entered and again when its
    // chooser opens, so a land added, renamed or removed elsewhere is reflected. The read is guarded
    // and never logged; a failure means no bar and the chat sends exactly what it did before. A chosen
    // land that is gone resets to all lands through `ActiveLandsRead`.
    var chatLands by remember { mutableStateOf<List<Land>?>(null) }
    val readChatLands: () -> Unit = {
        val read = runCatching { landRepository?.list() }.getOrNull()
        chatLands = read
        if (read != null) conversation.onAction(ChatHomeAction.ActiveLandsRead(read.map { it.id }))
    }
    LaunchedEffect(destination == AppDestination.Chat) {
        if (destination == AppDestination.Chat) readChatLands()
    }

    // The read-only all-lands picture. It exists with the same two dependencies as every cuaderno
    // surface, reads the store once per entry and writes nothing; the card and the detail mount it,
    // and its breakdown is derived so it cannot disagree with the per-land summaries.
    val allLands = remember(cuadernoRepository, cuadernoClock) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            AllLandsController(
                repository = repository,
                clock = clock,
                onCampaignChosen = { choice -> viewedCampaign = choice },
            )
        } else {
            null
        }
    }

    // The one guarded read of the whole picture: the active list the lands screen is showing, the
    // removed lands read fresh, and the shared campaña. A failed removed read adds no row instead of
    // an invented one; the lands screen hides the card entirely when its own read failed.
    val readAllLands: () -> Unit = {
        allLands?.let { controller ->
            val removed = runCatching { landRepository?.listRemoved().orEmpty() }
                .getOrElse { emptyList() }
                .map { it.land }
            controller.open(
                activeLands = landListState.lands,
                removedLands = removed,
                selected = viewedCampaign,
            )
        }
    }

    // Entering `Mis terrenos` re-reads the overview once, so a campaña chosen in the detail and a
    // land added, edited, removed or restored are reflected on return without anything being stored.
    // The one repeatable read of local lands: on entering the list, on retry, and after a save or
    // an edit. (The launch list is hydrated once by `initialLandListState` inside `remember`.) The
    // result is folded into a LandListAction so a failed read never looks empty and stale rows never
    // survive, and the throwable is neither logged nor shown. It is never invoked while composing,
    // so ordinary recomposition performs no read.
    val readLands: () -> Unit = {
        landListState = landListState.reduce(LandListAction.ReloadClicked)
        val repository = landRepository
        if (repository != null) {
            landListState = landListState.reduce(
                runCatching { repository.list() }.fold(
                    onSuccess = { LandListAction.LandsLoaded(it) },
                    onFailure = { LandListAction.LoadFailed },
                ),
            )
            // A read may have recovered the store; announce it once, and keep an older notice the
            // person has not dismissed yet.
            repository.consumeRecovery()?.let { landRecovery = it }
        }
    }

    LaunchedEffect(destination) {
        if (destination == AppDestination.CuadernoHome) {
            readLands()
            readAllLands()
        }
    }

    // The same guarded read for the removed list: on opening `Terrenos eliminados`, on retry, and
    // after a restore or a permanent deletion. A failed read shows the retry notice and never an
    // empty removed list, and the throwable is neither logged nor shown.
    val readRemovedLands: () -> Unit = {
        removedLandsState = removedLandsState.reduce(RemovedLandsAction.ReloadClicked)
        val repository = landRepository
        if (repository != null) {
            removedLandsState = removedLandsState.reduce(
                runCatching { repository.listRemoved() }.fold(
                    onSuccess = { RemovedLandsAction.LandsLoaded(it) },
                    onFailure = { RemovedLandsAction.LoadFailed },
                ),
            )
        }
    }

    // The portable backup flow: the lands and, when the host has a cuaderno store, the whole cuaderno.
    // After a confirmed restore both land lists are re-read, so `Mis terrenos` and `Terrenos eliminados`
    // show the restored data on `Volver`; the cuaderno screens read their store when opened.
    val landBackup = remember(landRepository, landBackupFiles, cuadernoRepository, scope) {
        val repository = landRepository
        val files = landBackupFiles
        if (repository != null && files != null) {
            LandBackupController(
                repository = repository,
                files = files,
                scope = scope,
                cuadernoRepository = cuadernoRepository,
                onRestored = {
                    readLands()
                    readRemovedLands()
                },
            )
        } else {
            null
        }
    }

    // The test-build connection check. It exists only when a host injects the tools.
    val connection = remember(connectionTools, scope) {
        connectionTools?.let { tools -> ConnectionController(tools.address, tools.checker, scope) }
    }

    // The `Campañas` screen under `Ajustes`. It exists only when both the cuaderno store and the host
    // clock are injected; it persists nothing but the dates the person explicitly saves.
    val campaigns = remember(cuadernoRepository, cuadernoClock, scope) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            CampaignsController(repository = repository, clock = clock, scope = scope)
        } else {
            null
        }
    }

    // One permanent land deletion spans both local stores: the cuaderno records go first, then the
    // land, through the one orchestrator that owns that order. Without a land store there is nothing
    // to delete, and without a cuaderno the deletion stays land-only, exactly as before.
    val permanentDeletion = remember(landRepository, cuadernoRepository) {
        landRepository?.let { lands -> PermanentLandDeletion(lands, cuadernoRepository) }
    }

    // One land's `Gastos`. It exists only when both the cuaderno store and the host clock are
    // injected, reads the store once per entry, and writes only on an explicit save or delete. A
    // confirmed save returns to the list route itself, so the save and the navigation cannot race.
    val gastos = remember(cuadernoRepository, cuadernoClock, scope) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            GastosController(
                repository = repository,
                clock = clock,
                scope = scope,
                // The checklist offers the land list the lands screen holds; `null` is an unreadable one.
                landsProvider = { if (landListState.loadFailed) null else landListState.lands },
                // A gasto opened from the all-lands section or detail returns to the screen it was
                // opened from; a land's own gasto returns to that land's list.
                onSaved = {
                    destination = when (destination) {
                        AppDestination.AddSharedGasto,
                        AppDestination.EditSharedGasto,
                        -> sharedFormReturn

                        else -> AppDestination.Gastos
                    }
                },
                // Every confirmed write re-reads the all-lands overview, so a shared gasto counts
                // there the moment it is saved or removed.
                onChanged = { allLands?.refresh() },
            )
        } else {
            null
        }
    }

    // One land's `Aceituna entregada` and `Dinero recibido`, on the same terms as `Gastos`: they
    // exist only with both the store and the host clock, and a confirmed save returns to the list.
    val entregas = remember(cuadernoRepository, cuadernoClock, scope) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            EntregasController(
                repository = repository,
                clock = clock,
                scope = scope,
                onSaved = { destination = AppDestination.Entregas },
            )
        } else {
            null
        }
    }
    val ingresos = remember(cuadernoRepository, cuadernoClock, scope) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            IngresosController(
                repository = repository,
                clock = clock,
                scope = scope,
                landsProvider = { if (landListState.loadFailed) null else landListState.lands },
                onSaved = {
                    destination = when (destination) {
                        AppDestination.AddSharedIngreso,
                        AppDestination.EditSharedIngreso,
                        -> sharedFormReturn

                        else -> AppDestination.Ingresos
                    }
                },
                onChanged = { allLands?.refresh() },
            )
        } else {
            null
        }
    }

    // One land's `Resumen`. It reads the store once per entry and writes nothing at all; the one
    // campaña choice it resolves is reported back into `viewedCampaign`, so a later entry of this or
    // any other cuaderno surface starts from the same campaña without anything being stored.
    val profitability = remember(cuadernoRepository, cuadernoClock) {
        val repository = cuadernoRepository
        val clock = cuadernoClock
        if (repository != null && clock != null) {
            ProfitabilityController(
                repository = repository,
                clock = clock,
                onCampaignChosen = { choice -> viewedCampaign = choice },
            )
        } else {
            null
        }
    }

    // Which tab reads as selected. Privacy keeps the section it was opened from (its own `Volver`
    // destination), so a detail route never drops or invents a selection.
    val selectedSection = tabForDestination(
        destination = if (destination == AppDestination.Privacy) privacyReturn else destination,
        fallback = previousSection,
    )

    // Opening a section from the bars. Re-selecting the current tab is a no-op, so it never reloads
    // the land list or clears a notice the person is still reading. Entering the land section keeps
    // the accepted guarded read: a failure shows the retry notice, never a false empty list.
    val openSection: (AppSection) -> Unit = { section ->
        val target = sectionDestination(section)
        if (target != destination) {
            if (section == AppSection.Lands) {
                landConfirmation = null
                readLands()
            }
            if (section == AppSection.Cuaderno) focusLandId = null
            destination = target
        }
        if (section != AppSection.Settings) previousSection = section
    }

    // System back applies the same route table as the visible controls. It is installed only when
    // there is somewhere to go, so the assistant tab keeps the platform default. Leaving a form
    // with back abandons the draft exactly like its own `Cancelar`.
    val systemBackTarget = backTarget(
        destination = destination,
        previousSection = previousSection,
        privacyReturn = privacyReturn,
        coverageReturn = coverageReturn,
        cuadernoAvailable = cuadernoAvailable,
        sharedFormReturn = sharedFormReturn,
    )
    // System back and the top bar's up arrow share one route step.
    val goBack: (AppDestination) -> Unit = { target ->
        if (target == AppDestination.LandList) {
            addLandState = AddLandState()
            editLandState = null
            removeLandState = null
            permanentlyDeleteLandState = null
        }
        if (target == AppDestination.RemovedLands) {
            permanentlyDeleteLandState = null
        }
        if (target == AppDestination.Entregas) {
            entregas?.cancelForm()
        }
        if (target == AppDestination.Ingresos) {
            ingresos?.cancelForm()
        }
        if (target == AppDestination.Gastos) {
            gastos?.cancelForm()
        }
        if (target == AppDestination.AllLandsDetail || target == AppDestination.CuadernoHome) {
            gastos?.cancelForm()
            ingresos?.cancelForm()
        }
        destination = target
        // Back to a top-level tab also makes it the remembered section, so a later `Ajustes`
        // return, and the selected tab, agree with the screen the person is actually on.
        previousSection = rememberedSectionAfterBack(target, previousSection)
    }
    if (systemBackTarget != null) {
        BackHandler { goBack(systemBackTarget) }
    }
    val upTarget = systemBackTarget?.takeIf { showsUpNavigation(destination) }
    // The land search lives in the top bar of `Mis terrenos`. Closing it, with its arrow, system back
    // or by leaving the screen, also clears the filter so the list never stays filtered unseen.
    var landSearchOpen by remember { mutableStateOf(false) }
    val closeLandSearch: () -> Unit = {
        landSearchOpen = false
        landListState = landListState.reduce(LandListAction.QueryChanged(""))
    }
    val landSearchAvailable =
        destination == AppDestination.LandList && landListState.lands.isNotEmpty() && !landListState.loadFailed
    LaunchedEffect(landSearchAvailable) {
        if (!landSearchAvailable && (landSearchOpen || landListState.query.isNotEmpty())) closeLandSearch()
    }
    BackHandler(enabled = landSearchOpen && landSearchAvailable) { closeLandSearch() }
    val landSearch = if (landSearchAvailable) {
        ManijeroTopBarSearch(
            open = landSearchOpen,
            query = landListState.query,
            label = stringResource(Res.string.land_search_label),
            hint = stringResource(Res.string.land_search_hint),
            clearDescription = stringResource(Res.string.land_search_clear),
            closeDescription = stringResource(Res.string.land_search_close),
            onOpen = { landSearchOpen = true },
            onClose = closeLandSearch,
            onQueryChange = { query ->
                landListState = landListState.reduce(LandListAction.QueryChanged(query))
            },
        )
    } else {
        null
    }
    val chatMenuItems = listOf(
        ManijeroTopBarMenuItem(
            label = stringResource(Res.string.chat_home_privacy),
            icon = Res.drawable.ic_info,
            onClick = {
                privacyReturn = AppDestination.Chat
                destination = AppDestination.Privacy
            },
        ),
        ManijeroTopBarMenuItem(
            label = stringResource(Res.string.coverage_open),
            icon = Res.drawable.ic_help,
            onClick = {
                coverageReturn = AppDestination.Chat
                destination = AppDestination.Coverage
            },
        ),
    )

    // The all-lands detail's two add actions, in its top bar's `⋮` menu. They need an active land to
    // tick and a readable store, like the buttons of the Cuaderno section.
    val sharedAddItems = if (
        destination == AppDestination.AllLandsDetail &&
        gastos != null && ingresos != null &&
        !landListState.loadFailed &&
        allLands?.state?.apiState != AllLandsApiState.UNREADABLE
    ) {
        listOf(
            ManijeroTopBarMenuItem(
                label = stringResource(Res.string.all_lands_add_gasto),
                icon = Res.drawable.ic_add,
                onClick = {
                    if (landListState.lands.isEmpty()) {
                        noLandPrompt = true
                        return@ManijeroTopBarMenuItem
                    }
                    gastos.onAction(GastosAction.StartAdd)
                    if (gastos.formState != null) {
                        sharedFormReturn = AppDestination.AllLandsDetail
                        destination = AppDestination.AddSharedGasto
                    }
                },
            ),
            ManijeroTopBarMenuItem(
                label = stringResource(Res.string.all_lands_add_ingreso),
                icon = Res.drawable.ic_add,
                onClick = {
                    if (landListState.lands.isEmpty()) {
                        noLandPrompt = true
                        return@ManijeroTopBarMenuItem
                    }
                    ingresos.onAction(IngresosAction.StartAdd)
                    if (ingresos.formState != null) {
                        sharedFormReturn = AppDestination.AllLandsDetail
                        destination = AppDestination.AddSharedIngreso
                    }
                },
            ),
        )
    } else {
        emptyList()
    }

    // One shared theme and one shell for every destination; the platform entry points stay
    // theme-free. The shell owns the bars, the section callbacks and the window insets.
    ManijeroTheme {
        if (noLandPrompt) {
            AlertDialog(
                onDismissRequest = { noLandPrompt = false },
                text = { Text(stringResource(Res.string.shared_no_land_message)) },
                confirmButton = {
                    TextButton(onClick = { noLandPrompt = false }) {
                        Text(stringResource(Res.string.shared_no_land_dismiss))
                    }
                },
            )
        }
        AppShell(
            selectedSection = selectedSection,
            landsAvailable = landsAvailable,
            cuadernoAvailable = cuadernoAvailable,
            navigationVisible = navigationVisible(destination),
            onSectionSelect = openSection,
            onBack = upTarget?.let { target -> { goBack(target) } },
            // The assistant's `⋮` menu: the privacy notice and what the app covers.
            menuItems = when (destination) {
                AppDestination.Chat -> chatMenuItems
                AppDestination.AllLandsDetail -> sharedAddItems
                else -> emptyList()
            },
            screenTitle = screenTitleResource(destination)?.let { stringResource(it) },
            search = landSearch,
            topBarAction = if (
                destination == AppDestination.LandList || destination == AppDestination.CuadernoHome
            ) {
                datTopBarAction(onOpen = openDat)
            } else {
                null
            },
            topBarNotice = if (datFailed) stringResource(Res.string.dat_link_open_failed) else null,
        ) {
            when (destination) {
                AppDestination.Chat -> ChatHomeScreen(
                    state = conversation.state,
                    onAction = { action ->
                        if (action is ChatHomeAction.RetentionChoiceChanged) {
                            setImprovement(action.allowed)
                        } else {
                            conversation.onAction(action)
                        }
                    },
                    onRetentionInfoClick = { openSection(AppSection.Settings) },
                    clarificationLands = clarificationLands,
                    landContext = chatLands,
                    onOpenLandChooser = readChatLands,
                    onAddLand = {
                        addLandState = AddLandState()
                        landConfirmation = null
                        destination = AppDestination.AddLand
                    },
                    onEditLands = { openSection(AppSection.Lands) },
                    focusQuestion = focusChatQuestion,
                    onQuestionFocusHandled = { focusChatQuestion = false },
                    showWelcome = welcome?.visible == true,
                    onDismissWelcome = { welcome?.dismiss() },
                    // `Inspeccionar` exists only for an entry that kept an inspection, which the
                    // answer service allows only for a test build's loopback address.
                    onInspect = { message ->
                        inspected = message
                        destination = AppDestination.Inspector
                    },
                )

                AppDestination.Inspector -> inspected?.inspection?.let { inspection ->
                    AnswerInspectorScreen(
                        inspection = inspection,
                        onBack = { destination = AppDestination.Chat },
                    )
                }

                // The notice needs no repository, so this destination is always reachable on
                // Android and Desktop; it reads no land and writes nothing.
                AppDestination.Privacy -> PrivacyScreen(
                    onBack = { destination = privacyReturn },
                    onCoverageClick = {
                        // Opened from `Ayuda`: go back to it rather than stacking a loop.
                        if (privacyReturn != AppDestination.Coverage) coverageReturn = AppDestination.Privacy
                        destination = AppDestination.Coverage
                    },
                )
                AppDestination.Settings -> SettingsScreen(
                    improvementEnabled = improvement.enabled,
                    onImprovementChange = setImprovement,
                    onOpenHelp = {
                        coverageReturn = AppDestination.Settings
                        destination = AppDestination.Coverage
                    },
                    onOpenBackup = landBackup?.let { controller ->
                        {
                            controller.reset()
                            destination = AppDestination.LandBackup
                        }
                    },
                    onOpenCampaigns = if (campaigns != null) {
                        { destination = AppDestination.Campaigns }
                    } else {
                        null
                    },
                )
                AppDestination.Coverage -> CoverageScreen(
                    onBack = { destination = coverageReturn },
                    onPrivacyClick = {
                        privacyReturn = AppDestination.Coverage
                        destination = AppDestination.Privacy
                    },
                    onShowWelcome = welcome?.let { notice ->
                        {
                            notice.showAgain()
                            previousSection = AppSection.Assistant
                            destination = AppDestination.Chat
                        }
                    },
                    onOpenTestTools = connection?.let { controller ->
                        {
                            controller.open()
                            destination = AppDestination.Connection
                        }
                    },
                )

                // Test builds only. Leaving the route, by `Volver`, back, or a tab, cancels a
                // running check; the saved address stays.
                AppDestination.Connection -> connection?.let { controller ->
                    DisposableEffect(controller) { onDispose { controller.leave() } }
                    ConnectionScreen(
                        state = controller.state,
                        onInputChange = controller::onInputChange,
                        onCheck = controller::check,
                        onReset = controller::resetToDefault,
                        onBack = { destination = AppDestination.Coverage },
                    )
                }

                AppDestination.CuadernoHome -> CuadernoHomeScreen(
                    state = CuadernoHomeState(
                        lands = landListState.lands.map { CuadernoHomeLand(it.id, it.name) },
                        landsFailed = landListState.loadFailed,
                        allLands = if (landListState.loadFailed) null else allLands?.state?.cardState,
                        cuadernoUnreadable = allLands?.state?.apiState == AllLandsApiState.UNREADABLE,
                        focusLandId = focusLandId,
                        folds = cuadernoFolds,
                    ),
                    entries = buildList {
                        if (profitability != null) add(CuadernoEntry.RESUMEN)
                        if (entregas != null) add(CuadernoEntry.ENTREGAS)
                        if (ingresos != null) add(CuadernoEntry.INGRESOS)
                        if (gastos != null) add(CuadernoEntry.GASTOS)
                    },
                    onAllLandsAction = { action -> allLands?.onAction(action) },
                    onOpenAllLands = {
                        val removed = runCatching { landRepository?.listRemoved().orEmpty() }
                            .getOrElse { emptyList() }
                            .map { it.land }
                        allLands?.open(landListState.lands, removed, viewedCampaign)
                        gastos?.openShared(viewedCampaign)
                        ingresos?.openShared(viewedCampaign)
                        destination = AppDestination.AllLandsDetail
                    },
                    onAddSharedGasto = {
                        if (landListState.lands.isEmpty()) noLandPrompt = true
                        else gastos?.let { controller ->
                            controller.startSharedAdd(viewedCampaign)
                            if (controller.formState != null) {
                                sharedFormReturn = AppDestination.CuadernoHome
                                destination = AppDestination.AddSharedGasto
                            }
                        }
                    },
                    onAddSharedIngreso = {
                        if (landListState.lands.isEmpty()) noLandPrompt = true
                        else ingresos?.let { controller ->
                            controller.startSharedAdd(viewedCampaign)
                            if (controller.formState != null) {
                                sharedFormReturn = AppDestination.CuadernoHome
                                destination = AppDestination.AddSharedIngreso
                            }
                        }
                    },
                    onOpenEntry = { id, name, entry ->
                        when (entry) {
                            CuadernoEntry.RESUMEN -> landListState.lands
                                .firstOrNull { it.id == id }
                                ?.let { land ->
                                    resumenLand = land
                                    destination = AppDestination.Resumen
                                }
                            CuadernoEntry.ENTREGAS -> entregas?.let { controller ->
                                controller.open(id, name)
                                destination = AppDestination.Entregas
                            }
                            CuadernoEntry.INGRESOS -> ingresos?.let { controller ->
                                controller.open(id, name)
                                destination = AppDestination.Ingresos
                            }
                            CuadernoEntry.GASTOS -> gastos?.let { controller ->
                                controller.open(id, name)
                                destination = AppDestination.Gastos
                            }
                        }
                    },
                    onFocusHandled = { focusLandId = null },
                    onRetryLands = readLands,
                    onToggleSection = { section -> cuadernoFolds = cuadernoFolds.toggled(section) },
                )

                AppDestination.LandList -> LandListScreen(
                    state = landListState,
                    confirmation = landConfirmation,
                    recovery = landRecovery,
                    onDismissRecovery = { landRecovery = null },
                    onAddLand = {
                        addLandState = AddLandState()
                        landConfirmation = null
                        destination = AppDestination.AddLand
                    },
                    onEditLand = { land ->
                        editLandState = land.toEditLandState()
                        landConfirmation = null
                        destination = AppDestination.EditLand
                    },
                    onRemoveLand = { land ->
                        removeLandState = land.toRemoveLandState()
                        landConfirmation = null
                        destination = AppDestination.RemoveLand
                    },
                    onRetry = readLands,
                    onQueryChange = { query ->
                        landListState = landListState.reduce(LandListAction.QueryChanged(query))
                    },
                    onOpenRemovedLands = {
                        landConfirmation = null
                        readRemovedLands()
                        destination = AppDestination.RemovedLands
                    },
                    onOpenCuaderno = { land ->
                        focusLandId = land.id
                        cuadernoFolds = cuadernoFolds.opened(CuadernoSection.PER_LAND)
                        previousSection = AppSection.Cuaderno
                        destination = AppDestination.CuadernoHome
                    },
                    onAskAboutLand = { land ->
                        conversation.onAction(ChatHomeAction.LandContextChosen(land.id))
                        focusChatQuestion = true
                        openSection(AppSection.Assistant)
                    },
                )

                // Export and restore through the platform picker. Choosing a file only previews it;
                // the replace-all write happens on the explicit confirmation and nowhere else.
                AppDestination.LandBackup -> landBackup?.let { controller ->
                    LandBackupScreen(
                        state = controller.state,
                        onExport = controller::export,
                        onChooseFile = controller::chooseFile,
                        onConfirmRestore = controller::confirmRestore,
                        onCancelPreview = controller::dismissPreview,
                        onBack = { destination = AppDestination.Settings },
                    )
                }

                // Read the campañas once on entry and edit only the dates of the one campaña the
                // editor names. The read is guarded inside the controller, which shows its own retry
                // state; nothing is created or written on open.
                AppDestination.Campaigns -> campaigns?.let { controller ->
                    // Entering the route reads the store once; leaving and coming back reads again,
                    // and no other composition or day change can write anything.
                    LaunchedEffect(controller) { controller.open() }
                    CampaignsScreen(
                        state = controller.state,
                        onAction = controller::onAction,
                    )
                }

                // One land's read-only summary. Entering the route reads the store once for the land
                // it was opened for; choosing another campaña re-reads the same land and reports the
                // choice back, and nothing is ever written. Until that read lands nothing is drawn,
                // so the screen can never show another land's figures.
                AppDestination.Resumen -> {
                    val land = resumenLand
                    val controller = profitability
                    if (land != null && controller != null) {
                        LaunchedEffect(controller, land) {
                            controller.open(land.id, land.name, viewedCampaign)
                        }
                        if (controller.state.landId == land.id) {
                            ResumenScreen(state = controller.state, onAction = controller::onAction)
                        }
                    }
                }

                // The all-lands detail: the figures of every land together, the per-land breakdown and
                // the general gastos section. Opening from the card already read the store, so this
                // route renders that state; its selector reports back here and to the general list so
                // one campaña choice governs card, detail, general list and the next `Resumen`.
                AppDestination.AllLandsDetail -> {
                    val controller = allLands
                    val gastosController = gastos
                    val ingresosController = ingresos
                    if (controller != null && gastosController != null && ingresosController != null) {
                        AllLandsDetailScreen(
                            state = controller.state,
                            sharedGastos = gastosController.listState,
                            sharedIngresos = ingresosController.listState,
                            onAction = { action ->
                                controller.onAction(action)
                                if (action is AllLandsAction.SelectCampaign) {
                                    gastosController.onAction(GastosAction.SelectCampaign(action.choice))
                                    ingresosController.onAction(IngresosAction.SelectCampaign(action.choice))
                                }
                            },
                            onGastosAction = { action ->
                                gastosController.onAction(action)
                                if (action is GastosAction.StartEdit && gastosController.formState != null) {
                                    sharedFormReturn = AppDestination.AllLandsDetail
                                    destination = AppDestination.EditSharedGasto
                                }
                            },
                            onIngresosAction = { action ->
                                ingresosController.onAction(action)
                                if (action is IngresosAction.StartEdit && ingresosController.formState != null) {
                                    sharedFormReturn = AppDestination.AllLandsDetail
                                    destination = AppDestination.EditSharedIngreso
                                }
                            },
                        )
                    }
                }

                // One land's records. Entering the route reads the store once through `open`; the
                // list reports its one form action here, and nothing is written until its save.
                AppDestination.Gastos -> gastos?.let { controller ->
                    GastosListScreen(
                        state = controller.listState,
                        onAction = { action ->
                            controller.onAction(action)
                            when (action) {
                                GastosAction.StartAdd -> if (controller.formState != null) {
                                    destination = AppDestination.AddGasto
                                }

                                is GastosAction.StartEdit -> if (controller.formState != null) {
                                    destination = AppDestination.EditGasto
                                }

                                else -> Unit
                            }
                        },
                    )
                }

                // The one gasto form. A missing draft (the store could not be read when the form was
                // asked for) falls back to the list instead of rendering an empty form.
                AppDestination.AddGasto,
                AppDestination.EditGasto,
                -> gastos?.let { controller ->
                    val form = controller.formState
                    if (form == null) {
                        LaunchedEffect(controller) { destination = AppDestination.Gastos }
                    } else {
                        GastoFormScreen(
                            state = form,
                            onAction = controller::onFormAction,
                            onSave = { controller.onFormAction(GastoFormAction.Save) },
                            onCancel = {
                                controller.cancelForm()
                                destination = AppDestination.Gastos
                            },
                        )
                    }
                }

                // The gasto form of several lands: the same form and write, opened from the all-lands
                // section or detail, so it returns to the screen it came from.
                AppDestination.AddSharedGasto,
                AppDestination.EditSharedGasto,
                -> gastos?.let { controller ->
                    val form = controller.formState
                    if (form == null) {
                        LaunchedEffect(controller) { destination = sharedFormReturn }
                    } else {
                        GastoFormScreen(
                            state = form,
                            onAction = controller::onFormAction,
                            onSave = { controller.onFormAction(GastoFormAction.Save) },
                            onCancel = {
                                controller.cancelForm()
                                destination = sharedFormReturn
                            },
                        )
                    }
                }

                AppDestination.AddSharedIngreso,
                AppDestination.EditSharedIngreso,
                -> ingresos?.let { controller ->
                    val form = controller.formState
                    if (form == null) {
                        LaunchedEffect(controller) { destination = sharedFormReturn }
                    } else {
                        IngresoFormScreen(
                            state = form,
                            onAction = controller::onFormAction,
                            onSave = { controller.onFormAction(IngresoFormAction.Save) },
                            onCancel = {
                                controller.cancelForm()
                                destination = sharedFormReturn
                            },
                        )
                    }
                }

                // One land's deliveries. The list reports its one form action here; the oldest
                // pending prueba and each row's `Poner la prueba` both open the same edit route.
                AppDestination.Entregas -> entregas?.let { controller ->
                    EntregasListScreen(
                        state = controller.listState,
                        onAction = { action ->
                            controller.onAction(action)
                            when (action) {
                                EntregasAction.StartAdd -> if (controller.formState != null) {
                                    destination = AppDestination.AddEntrega
                                }

                                is EntregasAction.StartEdit -> if (controller.formState != null) {
                                    destination = AppDestination.EditEntrega
                                }

                                EntregasAction.StartOldestPending -> if (controller.formState != null) {
                                    destination = AppDestination.EditEntrega
                                }

                                else -> Unit
                            }
                        },
                    )
                }

                AppDestination.AddEntrega,
                AppDestination.EditEntrega,
                -> entregas?.let { controller ->
                    val form = controller.formState
                    if (form == null) {
                        LaunchedEffect(controller) { destination = AppDestination.Entregas }
                    } else {
                        EntregaFormScreen(
                            state = form,
                            onAction = controller::onFormAction,
                            onSave = { controller.onFormAction(EntregaFormAction.Save) },
                            onCancel = {
                                controller.cancelForm()
                                destination = AppDestination.Entregas
                            },
                        )
                    }
                }

                // One land's money received. It records money on its own and never reads a delivery.
                AppDestination.Ingresos -> ingresos?.let { controller ->
                    IngresosListScreen(
                        state = controller.listState,
                        onAction = { action ->
                            controller.onAction(action)
                            when (action) {
                                IngresosAction.StartAdd -> if (controller.formState != null) {
                                    destination = AppDestination.AddIngreso
                                }

                                is IngresosAction.StartEdit -> if (controller.formState != null) {
                                    destination = AppDestination.EditIngreso
                                }

                                else -> Unit
                            }
                        },
                    )
                }

                AppDestination.AddIngreso,
                AppDestination.EditIngreso,
                -> ingresos?.let { controller ->
                    val form = controller.formState
                    if (form == null) {
                        LaunchedEffect(controller) { destination = AppDestination.Ingresos }
                    } else {
                        IngresoFormScreen(
                            state = form,
                            onAction = controller::onFormAction,
                            onSave = { controller.onFormAction(IngresoFormAction.Save) },
                            onCancel = {
                                controller.cancelForm()
                                destination = AppDestination.Ingresos
                            },
                        )
                    }
                }

                AppDestination.AddLand -> {
                    val repository = landRepository
                    AddLandScreen(
                        state = addLandState,
                        onAction = { action ->
                            val reduced = addLandState.reduce(action)
                            addLandState = reduced
                            if (action is AddLandAction.SaveClicked && repository != null) {
                                val draft = reduced.toDraftOrNull()
                                if (draft != null) {
                                    val saved = runCatching { repository.create(draft) }.isSuccess
                                    if (saved) {
                                        addLandState = AddLandState()
                                        landConfirmation = LandListConfirmation.ADDED
                                        readLands()
                                        destination = AppDestination.LandList
                                    } else {
                                        addLandState = reduced.reduce(AddLandAction.SaveFailed)
                                    }
                                }
                            }
                        },
                        onCancel = {
                            addLandState = AddLandState()
                            destination = AppDestination.LandList
                        },
                    )
                }

                // One record, and only that record: the update targets the edit state's own id. The
                // update is performed only on an explicit `SaveClicked`, never while composing. A null
                // result means the id is no longer stored, and a thrown failure means storage refused,
                // so neither is ever presented as saved; the values stay on screen for retry or cancel.
                AppDestination.EditLand -> editLandState?.let { renderedState ->
                    val repository = landRepository
                    EditLandScreen(
                        state = renderedState,
                        onAction = { action ->
                            val reduced = (editLandState ?: renderedState).reduce(action)
                            editLandState = reduced
                            if (action is EditLandAction.SaveClicked && repository != null) {
                                val draft = reduced.toDraftOrNull()
                                if (draft != null) {
                                    val result = runCatching {
                                        repository.update(reduced.landId, draft)
                                    }
                                    when {
                                        result.getOrNull() != null -> {
                                            editLandState = null
                                            landConfirmation = LandListConfirmation.UPDATED
                                            readLands()
                                            destination = AppDestination.LandList
                                        }

                                        result.isSuccess -> editLandState = reduced.reduce(
                                            EditLandAction.SaveFailed(EditLandFailure.LAND_MISSING),
                                        )

                                        else -> editLandState = reduced.reduce(
                                            EditLandAction.SaveFailed(EditLandFailure.WRITE_FAILED),
                                        )
                                    }
                                }
                            }
                        },
                        onCancel = {
                            editLandState = null
                            destination = AppDestination.LandList
                        },
                    )
                }

                // One record, and only that record: the removal targets the confirmation state's own id
                // and runs `moveToRemoved` only on the person's explicit `Quitar el terreno`. Opening or
                // cancelling the confirmation writes nothing. A `Missing` result means the id is no
                // longer active and a refused or thrown write means storage did not accept it, so neither
                // is ever presented as a removal: both keep the confirmation on screen with a distinct
                // plain-Spanish message. Nothing is deleted for good here; that second step lives in
                // `Terrenos eliminados`.
                AppDestination.RemoveLand -> removeLandState?.let { renderedState ->
                    val repository = landRepository
                    RemoveLandScreen(
                        state = renderedState,
                        onRemove = {
                            val cleared = (removeLandState ?: renderedState)
                                .reduce(RemoveLandAction.RemoveClicked)
                            removeLandState = cleared
                            if (repository != null) {
                                val result = runCatching {
                                    repository.moveToRemoved(cleared.landId)
                                }
                                when (result.getOrNull()) {
                                    is LandLifecycleResult.Done -> {
                                        removeLandState = null
                                        landConfirmation = LandListConfirmation.REMOVED
                                        readLands()
                                        destination = AppDestination.LandList
                                    }

                                    LandLifecycleResult.Missing -> removeLandState = cleared.reduce(
                                        RemoveLandAction.RemoveFailed(RemoveLandFailure.LAND_MISSING),
                                    )

                                    else -> removeLandState = cleared.reduce(
                                        RemoveLandAction.RemoveFailed(RemoveLandFailure.WRITE_FAILED),
                                    )
                                }
                            }
                        },
                        onCancel = {
                            removeLandState = null
                            destination = AppDestination.LandList
                        },
                    )
                }

                // The recoverable side of removal. Restoring returns exactly the named record to the
                // active list and re-reads both lists, so `Mis terrenos` already shows it on `Volver`.
                AppDestination.RemovedLands -> {
                    val repository = landRepository
                    RemovedLandsScreen(
                        state = removedLandsState,
                        onBack = { destination = AppDestination.LandList },
                        onRestore = { removed ->
                            removedLandsState =
                                removedLandsState.reduce(RemovedLandsAction.RestoreClicked)
                            if (repository != null) {
                                val result = runCatching { repository.restore(removed.land.id) }
                                when (result.getOrNull()) {
                                    is LandLifecycleResult.Done -> {
                                        readRemovedLands()
                                        readLands()
                                        removedLandsState =
                                            removedLandsState.reduce(RemovedLandsAction.Restored)
                                    }

                                    LandLifecycleResult.Missing ->
                                        removedLandsState = removedLandsState.reduce(
                                            RemovedLandsAction.RestoreFailed(
                                                RemovedLandsFailure.LAND_MISSING,
                                            ),
                                        )

                                    else -> removedLandsState = removedLandsState.reduce(
                                        RemovedLandsAction.RestoreFailed(
                                            RemovedLandsFailure.WRITE_FAILED,
                                        ),
                                    )
                                }
                            }
                        },
                        onDeletePermanently = { removed ->
                            // Read the record counts once, when the confirmation opens: `null` when
                            // the cuaderno cannot be read, zeros when no cuaderno store is injected.
                            val cuaderno = cuadernoRepository
                            val counts = if (cuaderno == null) {
                                LandRecordCounts()
                            } else {
                                runCatching {
                                    landRecordCounts(cuaderno.snapshot(), removed.land.id)
                                }.getOrNull()
                            }
                            permanentlyDeleteLandState =
                                removed.toPermanentlyDeleteLandState(counts)
                            destination = AppDestination.PermanentlyDeleteLand
                        },
                        onRetry = readRemovedLands,
                    )
                }

                // The second confirmation: the only path that removes a record from the device for
                // good. It targets the confirmation state's own id, so no other land can be touched,
                // and a missing record or a refused write keeps the confirmation with its own message.
                AppDestination.PermanentlyDeleteLand -> permanentlyDeleteLandState?.let { renderedState ->
                    val deletion = permanentDeletion
                    PermanentlyDeleteLandScreen(
                        state = renderedState,
                        onDelete = {
                            val cleared = (permanentlyDeleteLandState ?: renderedState)
                                .reduce(PermanentlyDeleteLandAction.DeleteClicked)
                            permanentlyDeleteLandState = cleared
                            if (deletion != null) {
                                val result = runCatching {
                                    deletion.permanentlyDelete(cleared.landId)
                                }
                                when (result.getOrNull()) {
                                    is LandLifecycleResult.Done -> {
                                        permanentlyDeleteLandState = null
                                        readRemovedLands()
                                        removedLandsState =
                                            removedLandsState.reduce(RemovedLandsAction.Deleted)
                                        destination = AppDestination.RemovedLands
                                    }

                                    LandLifecycleResult.Missing ->
                                        permanentlyDeleteLandState = cleared.reduce(
                                            PermanentlyDeleteLandAction.DeleteFailed(
                                                PermanentlyDeleteFailure.LAND_MISSING,
                                            ),
                                        )

                                    else -> permanentlyDeleteLandState = cleared.reduce(
                                        PermanentlyDeleteLandAction.DeleteFailed(
                                            PermanentlyDeleteFailure.WRITE_FAILED,
                                        ),
                                    )
                                }
                            }
                        },
                        onCancel = {
                            permanentlyDeleteLandState = null
                            destination = AppDestination.RemovedLands
                        },
                    )
                }
            }
        }
    }
}

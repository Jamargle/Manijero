package com.jamarglex.manijero.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.design.ManijeroChoiceCard
import com.jamarglex.manijero.design.WideWindowBreakpoint
import com.jamarglex.manijero.lands.Land
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroShapes
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.chat_land_bar_all
import manijero.shared.generated.resources.chat_land_bar_change
import manijero.shared.generated.resources.chat_land_bar_click_label
import manijero.shared.generated.resources.chat_land_bar_label
import manijero.shared.generated.resources.chat_land_chooser_add
import manijero.shared.generated.resources.chat_land_chooser_body
import manijero.shared.generated.resources.chat_land_chooser_close
import manijero.shared.generated.resources.chat_land_chooser_edit
import manijero.shared.generated.resources.chat_land_chooser_title
import manijero.shared.generated.resources.chat_land_scope_all_count
import manijero.shared.generated.resources.chat_land_scope_one
import manijero.shared.generated.resources.chat_land_scope_some_count
import manijero.shared.generated.resources.land_list_municipality
import manijero.shared.generated.resources.land_list_zone
import org.jetbrains.compose.resources.stringResource

/**
 * The scope one question was sent with, kept on its transcript entry so the line never changes when
 * the bar or a land changes later. [mode] is the `land_context.mode` the request carried; the
 * reducer shows the line only when it equals the response's `land_scope`.
 */
sealed interface AskedScope {
    val mode: LandContextMode

    /** One land, named by its saved name: a chosen land, a single land under all lands, or a one-land choice. */
    data class OneLand(val name: String, override val mode: LandContextMode) : AskedScope

    /** All active lands, two or more. */
    data class AllLands(val count: Int) : AskedScope {
        override val mode: LandContextMode get() = LandContextMode.all_active
    }

    /** A clarification choice of two or more lands. */
    data class SomeLands(val count: Int) : AskedScope {
        override val mode: LandContextMode get() = LandContextMode.selected
    }
}

/**
 * The scope [request] was sent with, resolved against the [lands] it was built from. A `general`
 * request (or one whose ids no longer resolve) has no scope line, so the accepted mode caption is
 * used instead. The land name is read locally and never sent.
 */
fun askedScopeFor(request: AskRequest, lands: List<Land>): AskedScope? {
    val context = request.land_context
    val sent = context.lands.mapNotNull { sentLand -> lands.firstOrNull { it.id == sentLand.id } }
    return when {
        context.mode == LandContextMode.general || sent.isEmpty() -> null
        sent.size == 1 -> AskedScope.OneLand(sent.single().name, context.mode)
        context.mode == LandContextMode.all_active -> AskedScope.AllLands(sent.size)
        else -> AskedScope.SomeLands(sent.size)
    }
}

/** What the bar shows: how many active lands exist and the chosen one, or null for all lands. */
data class LandContextBarModel(val count: Int, val chosen: Land?)

/** A choice whose id is not among [lands] shows as all lands, so the bar never names a removed land. */
fun landContextBarModel(lands: List<Land>, choice: String?): LandContextBarModel =
    LandContextBarModel(count = lands.size, chosen = lands.firstOrNull { it.id == choice })

/** The one scope line of an entry, from the scope it was sent with. */
@Composable
internal fun AskedScope.label(): String = when (this) {
    is AskedScope.OneLand -> stringResource(Res.string.chat_land_scope_one, name)
    is AskedScope.AllLands -> stringResource(Res.string.chat_land_scope_all_count, count)
    is AskedScope.SomeLands -> stringResource(Res.string.chat_land_scope_some_count, count)
}

/**
 * The full-width bar under the top bar: `Pregunto sobre`, the current choice and `Cambiar`, as one
 * button of at least 48 dp whose three texts are announced together in reading order. Text wraps at
 * large sizes; nothing is clipped.
 */
@Composable
internal fun LandContextBar(
    model: LandContextBarModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clickLabel = stringResource(Res.string.chat_land_bar_click_label)
    val value = model.chosen?.name ?: stringResource(Res.string.chat_land_bar_all, model.count)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ManijeroShapes.Large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ManijeroLayout.MinTouchTarget)
                .testTag(ChatTestTags.LAND_CONTEXT_BAR)
                .clickable(onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                .padding(horizontal = ManijeroSpacing.Comfortable, vertical = ManijeroSpacing.Compact),
            horizontalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.chat_land_bar_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = stringResource(Res.string.chat_land_bar_change),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * The chooser content shared by the bottom sheet and the side panel: the title (a heading), one
 * explanation, one radio group (`Todos mis terrenos (N)` then each land in list order), the two
 * land-screen shortcuts and `Cerrar`. Choosing a card only reports the choice; it never sends.
 */
@Composable
internal fun LandContextChooserContent(
    lands: List<Land>,
    choice: String?,
    onChoose: (String?) -> Unit,
    onAddLand: () -> Unit,
    onEditLands: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chosenId = landContextBarModel(lands, choice).chosen?.id
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = ManijeroLayout.ScreenPaddingHorizontal, vertical = ManijeroSpacing.Comfortable)
            .testTag(ChatTestTags.LAND_CONTEXT_CHOOSER),
        verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Small),
    ) {
        Text(
            text = stringResource(Res.string.chat_land_chooser_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(Res.string.chat_land_chooser_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Compact),
        ) {
            ManijeroChoiceCard(
                label = stringResource(Res.string.chat_land_bar_all, lands.size),
                selected = chosenId == null,
                onSelect = { onChoose(null) },
            )
            lands.forEach { land ->
                val zone = land.zone.takeIf { it.isNotBlank() }
                    ?.let { stringResource(Res.string.land_list_zone, it) }
                val municipality = land.municipality?.takeIf { it.isNotBlank() }
                    ?.let { stringResource(Res.string.land_list_municipality, it) }
                ManijeroChoiceCard(
                    label = land.name,
                    selected = chosenId == land.id,
                    onSelect = { onChoose(land.id) },
                    supportingText = listOfNotNull(zone, municipality).joinToString(" · ")
                        .takeIf { it.isNotEmpty() },
                )
            }
        }
        OutlinedButton(
            onClick = onAddLand,
            modifier = Modifier.fillMaxWidth().heightIn(min = ManijeroLayout.MinTouchTarget),
        ) { Text(stringResource(Res.string.chat_land_chooser_add)) }
        OutlinedButton(
            onClick = onEditLands,
            modifier = Modifier.fillMaxWidth().heightIn(min = ManijeroLayout.MinTouchTarget),
        ) { Text(stringResource(Res.string.chat_land_chooser_edit)) }
        TextButton(
            onClick = onClose,
            modifier = Modifier.fillMaxWidth().heightIn(min = ManijeroLayout.MinTouchTarget),
        ) { Text(stringResource(Res.string.chat_land_chooser_close)) }
    }
}

/** The side panel width from [WideWindowBreakpoint]. */
private val ChooserPanelWidth = 360.dp

/**
 * The chooser as a modal layer over the chat: a modal bottom sheet below [WideWindowBreakpoint], an
 * in-screen modal side panel (scrim plus an end-aligned 360 dp surface) from it. Material 3 has no
 * side sheet in Compose, so the panel is built here. It closes unchanged on `Cerrar`, a scrim tap,
 * Escape and system back. The caller makes the content behind it unreachable (see `ChatHomeScreen`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LandContextChooserLayer(
    lands: List<Land>,
    choice: String?,
    onChoose: (String?) -> Unit,
    onAddLand: () -> Unit,
    onEditLands: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val content: @Composable () -> Unit = {
            LandContextChooserContent(
                lands = lands,
                choice = choice,
                onChoose = onChoose,
                onAddLand = onAddLand,
                onEditLands = onEditLands,
                onClose = onDismiss,
            )
        }
        if (maxWidth >= WideWindowBreakpoint) {
            LandContextSidePanel(onDismiss = onDismiss, content = content)
        } else {
            ModalBottomSheet(
                onDismissRequest = onDismiss,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) { content() }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun LandContextSidePanel(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    onDismiss()
                    true
                } else {
                    false
                }
            },
    ) {
        // The scrim takes every touch outside the panel and closes it; it is not a control to
        // keyboard or screen-reader users, who have `Cerrar` and Escape.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        )
        Surface(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(ChooserPanelWidth)
                .fillMaxHeight()
                .focusRequester(focusRequester)
                .focusable(),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = ManijeroShapes.Large,
        ) { content() }
    }
}

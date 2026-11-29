package com.jamarglex.manijero.dat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroIcon
import com.jamarglex.manijero.design.ManijeroSectionHeader
import com.jamarglex.manijero.design.ManijeroTopBarAction
import com.jamarglex.manijero.theme.ManijeroIconSize
import com.jamarglex.manijero.theme.ManijeroLayout
import com.jamarglex.manijero.theme.ManijeroSpacing
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.dat_link_heading
import manijero.shared.generated.resources.dat_link_open
import manijero.shared.generated.resources.dat_link_open_description
import manijero.shared.generated.resources.dat_link_open_failed
import manijero.shared.generated.resources.dat_link_top_bar_label
import manijero.shared.generated.resources.dat_link_responsibility
import manijero.shared.generated.resources.dat_link_what
import manijero.shared.generated.resources.ic_external_link
import org.jetbrains.compose.resources.stringResource

/** Builds the one top-bar entry for the reviewed DAT address and its accessible name. */
@Composable
internal fun datTopBarAction(onOpen: () -> Unit): ManijeroTopBarAction = ManijeroTopBarAction(
    label = stringResource(Res.string.dat_link_top_bar_label),
    description = stringResource(Res.string.dat_link_open_description),
    onClick = onOpen,
)

/**
 * The Junta de Andalucía's telematic DAT tool, reviewed on 2026-11-28 (procedure 11839). Only this
 * address is offered: one button, one destination, no decision for someone who does not know the
 * tool. The informational page was reviewed with it and is not linked in the app.
 */
internal const val DAT_TOOL_URL =
    "https://ws142.juntadeandalucia.es/agriculturaypesca/dat/bienvenido.xhtml"

/**
 * The one card that says what the DAT is and offers the Junta's own tool, shown on
 * `Aceituna entregada` and on `Ayuda`. It is stateless: [failure] is the caller's verdict on its
 * last best-effort open, and [onOpen] is the platform's URI handler wrapped by the caller.
 *
 * The app only opens the page: nothing here creates, signs, stores, or validates a DAT, and the card
 * carries no figure, date, count, or success state. The two explanatory sentences are one merged
 * paragraph; the button is one focusable control with a 48 dp target; the failure line is a
 * `Caution` callout, already a polite live region, that never replaces the button.
 */
@Composable
internal fun DatLinkCard(
    failure: Boolean,
    onOpen: () -> Unit,
) {
    ManijeroCard(tone = ManijeroCardTone.Outlined) {
        ManijeroSectionHeader(
            title = stringResource(Res.string.dat_link_heading),
            heading = true,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(ManijeroSpacing.Micro),
        ) {
            Text(
                text = stringResource(Res.string.dat_link_what),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(Res.string.dat_link_responsibility),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val openDescription = stringResource(Res.string.dat_link_open_description)
        Button(
            onClick = onOpen,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ManijeroLayout.MinTouchTarget)
                .semantics { contentDescription = openDescription },
        ) {
            ManijeroIcon(
                resource = Res.drawable.ic_external_link,
                contentDescription = null,
                size = ManijeroIconSize.Inline,
            )
            Spacer(modifier = Modifier.width(ManijeroSpacing.Compact))
            Text(stringResource(Res.string.dat_link_open))
        }
        if (failure) {
            // `ManijeroCallout` marks its text as a polite live region, so the line is announced
            // where it appears and the button above keeps its focus.
            ManijeroCallout(
                text = stringResource(Res.string.dat_link_open_failed),
                tone = ManijeroCalloutTone.Caution,
            )
        }
    }
}

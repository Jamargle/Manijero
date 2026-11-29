package com.jamarglex.manijero.coverage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.jamarglex.manijero.dat.DAT_TOOL_URL
import com.jamarglex.manijero.dat.DatLinkCard
import com.jamarglex.manijero.design.ManijeroCallout
import com.jamarglex.manijero.design.ManijeroCalloutTone
import com.jamarglex.manijero.design.ManijeroCard
import com.jamarglex.manijero.design.ManijeroCardTone
import com.jamarglex.manijero.design.ManijeroScreen
import com.jamarglex.manijero.design.ManijeroSectionHeader
import com.jamarglex.manijero.theme.ManijeroTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import manijero.shared.generated.resources.Res
import manijero.shared.generated.resources.*

/**
 * The `Ayuda` screen, a detail route under `Ajustes` with its own `Volver` ([onBack]) when the
 * shell wires it. [onOpenTestTools] is non-null only in test builds that inject the connection
 * tools; then a `Herramientas de prueba` card ends the screen. Without it the screen is unchanged.
 *
 * After `Dónde pedir ayuda` and before `Ver bienvenida` the screen offers the Junta's DAT card: it
 * only opens the official page in the browser, so it is not a coverage section and does not enter
 * the disclosure model.
 */
@Composable
fun CoverageScreen(
    onPrivacyClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenTestTools: (() -> Unit)? = null,
    onShowWelcome: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
) {
    val uriHandler = LocalUriHandler.current
    var datOpenFailed by remember { mutableStateOf(false) }
    ManijeroScreen(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.coverage_intro), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ManijeroCard(tone = ManijeroCardTone.Outlined) {
            ManijeroSectionHeader(stringResource(Res.string.coverage_section_topics), heading = true)
            CoverageLines(listOf(Res.string.coverage_topic_application, Res.string.coverage_topic_sigpac, Res.string.coverage_topic_olive_aid, Res.string.coverage_topic_procedure, Res.string.coverage_topic_notifications))
        }
        ManijeroCallout(
            title = stringResource(Res.string.coverage_section_limits),
            text = coverageLimitsText(),
            tone = ManijeroCalloutTone.Info,
        )
        ManijeroCard(tone = ManijeroCardTone.Outlined) {
            ManijeroSectionHeader(stringResource(Res.string.coverage_section_help), heading = true)
            CoverageLines(listOf(Res.string.coverage_help_body))
            TextButton(onClick = onPrivacyClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.coverage_privacy_link)) }
        }
        DatLinkCard(
            failure = datOpenFailed,
            onOpen = { datOpenFailed = runCatching { uriHandler.openUri(DAT_TOOL_URL) }.isFailure },
        )
        if (onShowWelcome != null) {
            TextButton(onClick = onShowWelcome, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.coverage_show_welcome)) }
        }
        if (onOpenTestTools != null) {
            ManijeroCard(tone = ManijeroCardTone.Outlined) {
                ManijeroSectionHeader(stringResource(Res.string.connection_tools_title), heading = true)
                Text(stringResource(Res.string.connection_tools_note), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onOpenTestTools, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.connection_tools_open)) }
            }
        }
        if (onBack != null) {
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.coverage_back)) }
        }
    }
}

@Composable
private fun coverageLimitsText(): String {
    val resources = listOf(
        Res.string.coverage_no_coop,
        Res.string.coverage_no_personal,
        Res.string.coverage_no_outside,
        Res.string.coverage_no_unrelated,
        Res.string.coverage_not_yet_topics,
    )
    val lines = resources.map { "• ${stringResource(it)}" }
    return lines.joinToString("\n\n")
}

@Composable
private fun CoverageLines(lines: List<StringResource>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEach { Text("• " + stringResource(it), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Preview(name = "Coverage") @Composable private fun CoveragePreview() { ManijeroTheme { CoverageScreen({}) } }
@Preview(name = "Coverage dark") @Composable private fun CoverageDarkPreview() { ManijeroTheme(darkTheme = true) { CoverageScreen({}) } }
@Preview(name = "Coverage narrow, large text", widthDp = 320, fontScale = 2f) @Composable private fun CoverageLargePreview() { ManijeroTheme { CoverageScreen({}) } }
@Preview(name = "Coverage with welcome link") @Composable private fun CoverageWelcomeLinkPreview() { ManijeroTheme { CoverageScreen({}, onShowWelcome = {}) } }
@Preview(name = "Coverage with test tools (test builds only)") @Composable private fun CoverageTestToolsPreview() { ManijeroTheme { CoverageScreen({}, onOpenTestTools = {}) } }

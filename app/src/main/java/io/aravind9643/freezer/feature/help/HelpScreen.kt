package io.aravind9643.freezer.feature.help

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.CorePage
import io.aravind9643.core.ui.components.SettingsGroup
import io.aravind9643.core.ui.motion.Appear
import io.aravind9643.core.ui.motion.IconSwap
import io.aravind9643.freezer.ui.components.PageColumn

private val QUESTIONS = listOf(
    "What does freezing do?" to
        "A frozen app is disabled. It stays installed and keeps its data, but it can't run, use battery or notify you, and it disappears from your launcher until you defrost it.",
    "How do I open a frozen app?" to
        "Tap it in Freezer, or tap its home screen shortcut. Freezer defrosts it and opens it. With auto-freeze on, it goes back to sleep after the screen turns off.",
    "Which kind of access should I pick?" to
        "Shizuku suits most phones: no root and no reset. On most phones it has to be started again after a restart. Root needs nothing else if your phone already has it. Device owner survives restarts, but you need a computer to set it up.",
    "Why isn't auto-freeze working?" to
        "Check that Freezer still has access, then allow it to run without battery limits in Settings > Auto-freeze. If you use Shizuku, make sure its service is running.",
    "Can I update a frozen app?" to
        "Stores often skip disabled apps. Defrost it, update it, then freeze it again.",
    "Are system apps safe to freeze?" to
        "Some aren't. Freezer marks the ones your phone is likely to need and asks before freezing them. If you're not sure what one does, leave it alone.",
    "How do I uninstall Freezer?" to
        "Use Settings > Uninstall Freezer. It defrosts everything and gives up device owner first. Uninstalling another way can leave apps frozen.",
)

@Composable
fun HelpScreen(onBack: () -> Unit) {
    var open by rememberSaveable { mutableIntStateOf(0) }
    CorePage("Help", onBack) { padding -> PageColumn(padding) {
        SettingsGroup(null) {
            QUESTIONS.forEachIndexed { index, (question, answer) ->
                Question(index, question, answer, index == open) { open = if (open == index) -1 else index }
            }
        }
    } }
}

@Composable
private fun Question(index: Int, question: String, answer: String, open: Boolean, onClick: () -> Unit) {
    Surface(
        onClick,
        Modifier.fillMaxWidth().semantics { stateDescription = if (open) "Expanded" else "Collapsed" },
        shape = ListItemDefaults.segmentedShapes(index, QUESTIONS.size).shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(question, Modifier.weight(1f), style = MaterialTheme.typography.titleMediumEmphasized)
                IconSwap(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
            Appear(answer.takeIf { open }) {
                Text(
                    it, Modifier.padding(top = 8.dp, end = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

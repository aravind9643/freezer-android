package io.aravind9643.freezer.feature.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.ActionRow
import io.aravind9643.core.ui.components.SettingsGroup
import io.aravind9643.core.ui.motion.IconSwap
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.feature.home.HomeActions
import io.aravind9643.freezer.ui.components.FrostIcon
import kotlinx.coroutines.launch

/** What can be done with one app, from a long press on its tile. */
@Composable
fun AppSheet(app: AppInfo, actions: HomeActions, onClose: () -> Unit) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    fun then(action: (AppInfo) -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion {
            onClose()
            action(app)
        }
    }
    ModalBottomSheet(onClose, sheetState = sheet) { AppSheetContent(app, actions, ::then) }
}

@Composable
internal fun AppSheetContent(app: AppInfo, actions: HomeActions, then: ((AppInfo) -> Unit) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FrostIcon(app, size = 56.dp, frosted = false)
            Spacer(Modifier.size(16.dp))
            Column {
                Text(app.label, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (app.isFrozen) "Frozen" else "Active",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ then(actions.toggle) }, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp)) {
                IconSwap(if (app.isFrozen) Icons.Rounded.WbSunny else Icons.Rounded.AcUnit, null, Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (app.isFrozen) "Defrost" else "Freeze")
            }
            FilledTonalButton({ then(actions.open) }, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp)) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("Open")
            }
        }
        SettingsGroup(null) {
            ActionRow(Icons.AutoMirrored.Rounded.AddToHomeScreen, "Add to home screen", 0, 4) { then(actions.pin) }
            ActionRow(Icons.Rounded.Info, "App info", 1, 4) { then(actions.info) }
            ActionRow(Icons.Rounded.RemoveCircleOutline, "Remove from Freezer", 2, 4) { then(actions.remove) }
            ActionRow(
                Icons.Rounded.DeleteOutline, "Uninstall", 3, 4, titleColor = MaterialTheme.colorScheme.error,
                leading = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
            ) { then(actions.uninstall) }
        }
    }
}

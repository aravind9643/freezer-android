package io.aravind9643.freezer.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import io.aravind9643.freezer.BuildConfig
import io.aravind9643.freezer.data.Settings
import io.aravind9643.freezer.ui.components.Group
import io.aravind9643.freezer.ui.components.Page
import io.aravind9643.freezer.viewmodel.FreezerState
import io.aravind9643.core.ui.components.ActionRow
import io.aravind9643.core.ui.components.AppearanceSection
import io.aravind9643.core.ui.components.ConfirmDialog
import io.aravind9643.core.ui.theme.ThemeSettings
import io.aravind9643.core.update.AppUpdater
import io.aravind9643.core.update.UpdateRow
import io.aravind9643.core.update.UpdateState

class SettingsActions(
    val access: () -> Unit = {},
    val autoFreeze: () -> Unit = {},
    val shortcuts: () -> Unit = {},
    val help: () -> Unit = {},
    val backup: (Uri) -> Unit = {},
    val restore: (Uri) -> Unit = {},
    val defrostAll: () -> Unit = {},
    val removeAll: () -> Unit = {},
    val uninstall: () -> Unit = {},
)

private enum class Ask(val title: String, val text: String, val yes: String) {
    Defrost("Defrost every app?", "They can run in the background again until they're frozen. Useful before updating them.", "Defrost all"),
    Remove("Empty Freezer?", "Every app is defrosted and taken off the list. The apps stay installed.", "Remove all"),
    Uninstall("Uninstall Freezer?", "Every app is defrosted first, so nothing gets stuck.", "Uninstall"),
}

@Composable
fun SettingsScreen(
    state: FreezerState,
    settings: Settings,
    onBack: () -> Unit,
    actions: SettingsActions,
    theme: ThemeSettings = ThemeSettings(),
    onTheme: (ThemeSettings) -> Unit = {},
    updater: AppUpdater? = null,
    update: UpdateState = UpdateState.Idle,
) {
    var ask by rememberSaveable { mutableStateOf<Ask?>(null) }
    val save = rememberLauncherForActivityResult(CreateDocument("application/json")) { it?.let(actions.backup) }
    val load = rememberLauncherForActivityResult(OpenDocument()) { it?.let(actions.restore) }

    Page("Settings", onBack) {
        Group("Freezing") {
            ActionRow(Icons.Rounded.Key, "Access", 0, 3, subtitle = state.access?.mode?.label ?: "Not set up", onClick = actions.access)
            ActionRow(
                Icons.Rounded.Bedtime, "Auto-freeze", 1, 3, subtitle = if (settings.autoFreeze) "When the screen turns off" else "Off",
                onClick = actions.autoFreeze,
            )
            ActionRow(
                Icons.AutoMirrored.Rounded.AddToHomeScreen, "Home screen shortcuts", 2, 3, subtitle = settings.shortcutTap.title,
                onClick = actions.shortcuts,
            )
        }
        AppearanceSection(theme, onTheme)
        Group("Backup") {
            ActionRow(Icons.Rounded.FileUpload, "Save app list", 0, 2, subtitle = "To a file you choose") { save.launch("freezer_backup.json") }
            ActionRow(Icons.Rounded.FileDownload, "Restore app list", 1, 2, subtitle = "Adds and freezes the apps in the file") {
                load.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
        }
        Group("Reset") {
            ActionRow(Icons.Rounded.WbSunny, "Defrost all apps", 0, 3) { ask = Ask.Defrost }
            ActionRow(Icons.Rounded.RemoveCircleOutline, "Remove all from Freezer", 1, 3) { ask = Ask.Remove }
            ActionRow(
                Icons.Rounded.DeleteOutline, "Uninstall Freezer", 2, 3, titleColor = MaterialTheme.colorScheme.error,
                leading = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
            ) { ask = Ask.Uninstall }
        }
        Group("About") {
            val count = if (updater != null) 2 else 1
            ActionRow(Icons.AutoMirrored.Rounded.HelpOutline, "Help", 0, count, subtitle = "How freezing works", onClick = actions.help)
            if (updater != null) UpdateRow(updater, update, BuildConfig.VERSION_NAME, 1, count)
        }
    }

    ask?.let { question ->
        ConfirmDialog(question.title, question.text, question.yes, { ask = null }) {
            when (question) {
                Ask.Defrost -> actions.defrostAll()
                Ask.Remove -> actions.removeAll()
                Ask.Uninstall -> actions.uninstall()
            }
        }
    }
}

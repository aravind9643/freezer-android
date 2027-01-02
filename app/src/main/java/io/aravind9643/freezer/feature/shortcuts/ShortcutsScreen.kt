package io.aravind9643.freezer.feature.shortcuts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.Composable
import io.aravind9643.core.ui.components.ActionRow
import io.aravind9643.core.ui.components.CorePage
import io.aravind9643.core.ui.components.SettingsGroup
import io.aravind9643.core.ui.components.SwitchRow
import io.aravind9643.freezer.data.model.Settings
import io.aravind9643.freezer.data.model.ShortcutTap
import io.aravind9643.freezer.ui.components.PageColumn

@Composable
fun ShortcutsScreen(
    settings: Settings,
    onBack: () -> Unit,
    onChange: ((Settings) -> Settings) -> Unit,
    onPinAll: (freeze: Boolean) -> Unit,
) {
    CorePage("Home screen shortcuts", onBack) { padding -> PageColumn(padding) {
        SettingsGroup("When you tap an app shortcut") {
            ShortcutTap.entries.forEachIndexed { index, tap ->
                val selected = tap == settings.shortcutTap
                ActionRow(
                    null, tap.title, index, ShortcutTap.entries.size, subtitle = tap.detail, selected = selected,
                    trailing = { RadioButton(selected, null) },
                ) { onChange { it.copy(shortcutTap = tap) } }
            }
        }
        SettingsGroup("Add to home screen") {
            ActionRow(Icons.Rounded.AcUnit, "Freeze all", 0, 3) { onPinAll(true) }
            ActionRow(Icons.Rounded.WbSunny, "Defrost all", 1, 3) { onPinAll(false) }
            SwitchRow(
                Icons.AutoMirrored.Rounded.AddToHomeScreen, "Offer a shortcut for new apps", settings.autoAddShortcut, 2, 3,
                subtitle = "For a single app, hold it in Freezer",
            ) { on -> onChange { it.copy(autoAddShortcut = on) } }
        }
    } }
}

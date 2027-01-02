package io.aravind9643.freezer.feature.autofreeze

import android.content.Intent
import android.provider.Settings as SystemSettings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.aravind9643.core.ui.components.CorePage
import io.aravind9643.core.ui.components.NoticeCard
import io.aravind9643.core.ui.components.NoticeTone
import io.aravind9643.core.ui.components.SettingsGroup
import io.aravind9643.core.ui.components.SwitchRow
import io.aravind9643.core.ui.motion.Appear
import io.aravind9643.freezer.data.model.Settings
import io.aravind9643.freezer.ui.components.PageColumn
import io.aravind9643.freezer.util.batteryUnrestricted
import io.aravind9643.freezer.util.canReadNotifications
import io.aravind9643.freezer.util.canReadUsage
import io.aravind9643.freezer.util.tryStart

private val DELAYS = listOf(5_000L to "5 sec", 10_000L to "10 sec", 60_000L to "1 min", 300_000L to "5 min")

@Composable
fun AutoFreezeScreen(settings: Settings, onBack: () -> Unit, onChange: ((Settings) -> Settings) -> Unit) {
    val context = LocalContext.current
    var notifications by remember { mutableStateOf(context.canReadNotifications()) }
    var usage by remember { mutableStateOf(context.canReadUsage()) }
    var battery by remember { mutableStateOf(context.batteryUnrestricted()) }
    // These are changed in system settings, so look again on the way back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notifications = context.canReadNotifications()
        usage = context.canReadUsage()
        battery = context.batteryUnrestricted()
    }

    CorePage("Auto-freeze", onBack) { padding -> PageColumn(padding) {
        Spacer(Modifier.height(16.dp))
        MainSwitch(settings.autoFreeze) { on -> onChange { it.copy(autoFreeze = on) } }

        Appear(Unit.takeIf { settings.autoFreeze }) { Column {
            SettingsGroup("Wait after the screen turns off") {
                Surface(
                    Modifier.fillMaxWidth(), MaterialTheme.shapes.large, MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    FlowRow(
                        Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DELAYS.forEach { (ms, label) ->
                            ToggleButton(settings.delayMs == ms, { onChange { it.copy(delayMs = ms) } }) { Text(label) }
                        }
                    }
                }
            }
            SettingsGroup("Don't freeze") {
                SwitchRow(Icons.Rounded.BatteryChargingFull, "While charging", settings.skipCharging, 0, 3) { on ->
                    onChange { it.copy(skipCharging = on) }
                }
                SwitchRow(
                    Icons.Rounded.Notifications, "Apps with notifications", settings.skipNotifications, 1, 3,
                    subtitle = if (settings.skipNotifications && !notifications) "Needs notification access. Turn off and on to allow it." else null,
                ) { on ->
                    onChange { it.copy(skipNotifications = on) }
                    if (on && !notifications) context.tryStart(Intent(SystemSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                SwitchRow(
                    Icons.Rounded.Visibility, "The app you were just using", settings.skipForeground, 2, 3,
                    subtitle = if (settings.skipForeground && !usage) "Needs usage access. Turn off and on to allow it." else null,
                ) { on ->
                    onChange { it.copy(skipForeground = on) }
                    if (on && !usage) context.tryStart(Intent(SystemSettings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            }
            if (!battery) {
                Spacer(Modifier.height(24.dp))
                NoticeCard(
                    Icons.Rounded.BatterySaver, "Let Freezer keep running",
                    "Android may stop auto-freeze to save battery. Set Freezer to unrestricted or not optimized.",
                    tone = NoticeTone.Warning,
                    action = "Battery settings" to { context.tryStart(Intent(SystemSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) },
                )
            }
        } }
    } }
}

@Composable
private fun MainSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        checked, onChange, Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (checked) scheme.primaryContainer else scheme.surfaceContainerHighest,
    ) {
        Row(Modifier.padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 16.dp)) {
                Text("Freeze when the screen turns off", style = MaterialTheme.typography.titleMediumEmphasized)
                Text("Apps you opened go back to sleep on their own", style = MaterialTheme.typography.bodyMedium)
            }
            Switch(checked, null)
        }
    }
}

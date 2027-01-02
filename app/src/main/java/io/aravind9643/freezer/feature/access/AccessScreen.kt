package io.aravind9643.freezer.feature.access

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.aravind9643.core.ui.components.CorePage
import io.aravind9643.core.ui.intro.Emblem
import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.ui.components.PageColumn
import io.aravind9643.freezer.util.ShizukuUtils
import io.aravind9643.freezer.util.tryStart
import kotlinx.coroutines.launch

private const val OWNER_COMMAND =
    "adb shell dpm set-device-owner io.aravind9643.freezer/.admin.FreezerDeviceAdminReceiver"

@Composable
fun AccessScreen(access: Access?, onBack: () -> Unit, onGrantShizuku: () -> Unit, onRecheck: () -> Unit) {
    val context = LocalContext.current
    val state = access ?: Access()
    CorePage("Access", onBack, subtitle = state.mode?.let { "Working through ${it.label}" } ?: "Set up one of these") { padding -> PageColumn(padding) {
        Spacer(Modifier.height(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Method(
                Icons.Rounded.Terminal, "Shizuku", state.shizukuGranted,
                when {
                    state.shizukuGranted -> "Allowed"
                    state.shizukuRunning -> "Running. Freezer needs your permission."
                    state.shizukuInstalled -> "Installed, but not running. Open it and start the service."
                    else -> "Best for most phones. No root and no reset needed."
                },
            ) {
                when {
                    state.shizukuGranted -> Unit
                    state.shizukuRunning -> Button(onGrantShizuku, ButtonDefaults.shapes(), Modifier.heightIn(min = 48.dp)) { Text("Allow Freezer") }
                    state.shizukuInstalled -> Button({ context.openShizuku() }, ButtonDefaults.shapes(), Modifier.heightIn(min = 48.dp)) { Text("Open Shizuku") }
                    else -> Button({ context.open("https://shizuku.rikka.app/download/") }, ButtonDefaults.shapes(), Modifier.heightIn(min = 48.dp)) { Text("Get Shizuku") }
                }
            }
            Method(
                Icons.Rounded.Tag, "Root", state.root,
                if (state.root) "Allowed" else "For rooted phones. Allow Freezer in your root manager, then check again.",
            )
            Method(
                Icons.Rounded.AdminPanelSettings, "Device owner", state.deviceOwner,
                if (state.deviceOwner) "Active" else "Keeps working after a restart, but needs a computer and no accounts on the phone while you set it up.",
            ) { if (!state.deviceOwner) OwnerSteps() }
        }
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onRecheck, ButtonDefaults.shapes(), Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Icon(Icons.Rounded.Refresh, null, Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text("Check again")
        }
    } }
}

@Composable
private fun Method(
    icon: ImageVector,
    name: String,
    active: Boolean,
    detail: String,
    content: (@Composable () -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = if (active) scheme.primaryContainer else scheme.surfaceContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Emblem(
                    if (active) Icons.Rounded.Check else icon,
                    MaterialShapes.Cookie6Sided.toShape(),
                    56.dp,
                    container = if (active) scheme.primary else scheme.secondaryContainer,
                    content = if (active) scheme.onPrimary else scheme.onSecondaryContainer,
                )
                Spacer(Modifier.size(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (active) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    )
                }
            }
            content?.invoke()
        }
    }
}

@Composable
private fun OwnerSteps() {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "1. Remove every account in Settings > Accounts. You can add them back afterwards.\n" +
                "2. Turn on USB debugging in Developer options and connect to a computer.\n" +
                "3. Run this command:",
            style = MaterialTheme.typography.bodyMedium,
        )
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            SelectionContainer {
                Text(
                    OWNER_COMMAND, Modifier.fillMaxWidth().padding(16.dp),
                    style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
                )
            }
        }
        FilledTonalButton(
            { scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("ADB command", OWNER_COMMAND))) } },
            ButtonDefaults.shapes(), Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
            Spacer(Modifier.size(8.dp))
            Text("Copy command")
        }
    }
}

private fun Context.openShizuku() {
    packageManager.getLaunchIntentForPackage(ShizukuUtils.PACKAGE)?.let(::tryStart)
}

private fun Context.open(url: String) = tryStart(Intent(Intent.ACTION_VIEW, url.toUri()))

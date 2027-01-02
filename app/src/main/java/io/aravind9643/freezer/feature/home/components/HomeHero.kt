package io.aravind9643.freezer.feature.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.intro.Emblem
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.feature.home.HomeActions

/** How many apps are frozen, with Freeze all and Defrost all. */
@Composable
fun HomeHero(apps: List<AppInfo>, busy: Boolean, actions: HomeActions) {
    val frozen = apps.count { it.isFrozen }
    val active = apps.size - frozen
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.primaryContainer) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$frozen frozen", style = MaterialTheme.typography.displaySmallEmphasized)
                    Text(
                        when (active) {
                            0 -> "Nothing in here can run in the background"
                            1 -> "1 app can still run in the background"
                            else -> "$active apps can still run in the background"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Spacer(Modifier.size(16.dp))
                Box(Modifier.size(72.dp), Alignment.Center) {
                    if (busy) LoadingIndicator(Modifier.size(72.dp), scheme.primary)
                    else Emblem(Icons.Rounded.AcUnit, MaterialShapes.Cookie6Sided.toShape(), 72.dp, scheme.primary, scheme.onPrimary)
                }
            }
            Spacer(Modifier.height(20.dp))
            // Large text leaves no room for both side by side.
            val perRow = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
            FlowRow(maxItemsInEachRow = perRow, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (active > 0) {
                    Button(actions.freezeAll, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp), enabled = !busy) {
                        Icon(Icons.Rounded.AcUnit, null, Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Freeze all", maxLines = 1)
                    }
                }
                if (frozen > 0) {
                    OutlinedButton(
                        actions.defrostAll, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp), enabled = !busy,
                        border = BorderStroke(1.dp, scheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.onPrimaryContainer),
                    ) {
                        Icon(Icons.Rounded.WbSunny, null, Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Defrost all", maxLines = 1)
                    }
                }
            }
        }
    }
}

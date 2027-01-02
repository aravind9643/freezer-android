package io.aravind9643.freezer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.intro.Emblem
import io.aravind9643.core.ui.motion.Appear
import io.aravind9643.freezer.data.model.AppInfo

/** An app in Freezer: its icon, frosted with a snowflake while frozen. Tap opens it, a long press offers more. */
@Composable
fun AppTile(app: AppInfo, onOpen: () -> Unit, onMore: () -> Unit, modifier: Modifier = Modifier, openLabel: String = "Open") {
    val scheme = MaterialTheme.colorScheme
    val state = if (app.isFrozen) "Frozen" else "Active"
    val container by animateColorAsState(if (app.isFrozen) scheme.surfaceContainerLow else scheme.surfaceContainerHigh, label = "tile")
    Surface(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .combinedClickable(onClickLabel = openLabel, onLongClickLabel = "More options", onLongClick = onMore, onClick = onOpen)
            .semantics(mergeDescendants = true) { stateDescription = state },
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                FrostIcon(app, size = 52.dp)
                Appear(Unit.takeIf { app.isFrozen }, Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp)) {
                    Emblem(Icons.Rounded.AcUnit, MaterialShapes.Cookie6Sided.toShape(), 24.dp, scheme.primary, scheme.onPrimary)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                app.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (app.isFrozen) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

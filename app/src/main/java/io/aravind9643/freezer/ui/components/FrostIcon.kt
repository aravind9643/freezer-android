package io.aravind9643.freezer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.AppIcon
import io.aravind9643.core.ui.theme.LocalReduceMotion
import io.aravind9643.freezer.data.model.AppInfo

/** Greys content out by [amount], 0 for none and 1 for fully frozen. */
fun Modifier.frost(amount: Float): Modifier = if (amount <= 0f) this else drawWithContent {
    val paint = Paint().apply {
        colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1f - 0.88f * amount) })
        alpha = 1f - 0.25f * amount
    }
    drawIntoCanvas { canvas ->
        canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
        drawContent()
        canvas.restore()
    }
}

/** The app's icon from android-core. It frosts over as the app freezes and thaws as it is defrosted. */
@Composable
fun FrostIcon(app: AppInfo, modifier: Modifier = Modifier, size: Dp = 48.dp, frosted: Boolean = app.isFrozen) {
    val still = LocalReduceMotion.current
    val amount by animateFloatAsState(if (frosted) 1f else 0f, label = "frost")
    AppIcon(app.packageName, modifier.frost(if (still) (if (frosted) 1f else 0f) else amount), size)
}

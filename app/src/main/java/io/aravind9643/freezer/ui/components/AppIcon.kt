package io.aravind9643.freezer.ui.components

import android.content.Context
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.aravind9643.freezer.model.AppInfo
import io.aravind9643.freezer.utils.AppManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads app icons as they scroll into view and remembers the recent ones. */
interface IconSource {
    fun cached(packageName: String): ImageBitmap?
    suspend fun load(packageName: String): ImageBitmap?
}

class AppIcons(context: Context) : IconSource {
    private val manager = AppManager(context)
    private val cache = LruCache<String, ImageBitmap>(200)

    override fun cached(packageName: String): ImageBitmap? = cache[packageName]

    override suspend fun load(packageName: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            manager.icon(packageName)?.toBitmap(144, 144)?.asImageBitmap()?.also { cache.put(packageName, it) }
        } catch (_: Exception) {
            null // A broken icon shouldn't take the list down with it.
        }
    }
}

val LocalIcons = staticCompositionLocalOf<IconSource> { error("No icon source") }

private val Frosted = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.12f) })

@Composable
fun AppIcon(app: AppInfo, modifier: Modifier = Modifier, size: Dp = 48.dp, frosted: Boolean = app.isFrozen) {
    val icons = LocalIcons.current
    val icon by produceState(icons.cached(app.packageName), app.packageName) {
        if (value == null) value = icons.load(app.packageName)
    }
    Box(modifier.size(size)) {
        icon?.let {
            Image(it, null, Modifier.fillMaxSize(), alpha = if (frosted) 0.75f else 1f, colorFilter = if (frosted) Frosted else null)
        } ?: Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape))
    }
}

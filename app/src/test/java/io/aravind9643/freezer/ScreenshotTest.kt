package io.aravind9643.freezer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.aravind9643.freezer.data.Settings
import io.aravind9643.freezer.model.Access
import io.aravind9643.freezer.model.AppInfo
import io.aravind9643.freezer.ui.components.IconSource
import io.aravind9643.freezer.ui.components.LocalIcons
import io.aravind9643.freezer.ui.screens.AccessScreen
import io.aravind9643.freezer.ui.screens.AddAppsScreen
import io.aravind9643.freezer.ui.screens.AppSheetContent
import io.aravind9643.freezer.ui.screens.AutoFreezeScreen
import io.aravind9643.freezer.ui.screens.HelpScreen
import io.aravind9643.freezer.ui.screens.HomeActions
import io.aravind9643.freezer.ui.screens.HomeScreen
import io.aravind9643.freezer.ui.screens.SettingsActions
import io.aravind9643.freezer.ui.screens.SettingsScreen
import io.aravind9643.freezer.ui.screens.ShortcutsScreen
import io.aravind9643.freezer.ui.screens.WelcomeScreen
import io.aravind9643.freezer.viewmodel.FreezerState
import io.aravind9643.core.ui.theme.CoreTheme
import io.aravind9643.core.ui.theme.ThemeMode
import io.aravind9643.core.ui.theme.ThemeSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val STORE = "w411dp-h822dp-420dpi"

/** Draws the screens with made-up apps. Pictures land in app/build/outputs/roborazzi. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = STORE)
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val names = listOf(
        "Atlas" to 0xFF2E9E6B, "Bistro" to 0xFFE4572E, "Clips" to 0xFFD7263D, "Fare" to 0xFF1D1F2A,
        "Jotter" to 0xFFF2A900, "Kite Mail" to 0xFF3D7DFF, "Lingo" to 0xFF53B848, "Mosaic" to 0xFF8E44EC,
        "Pocket Bank" to 0xFF0F766E, "Roam" to 0xFFFF6B9A, "Tempo" to 0xFF14B8D4, "Voltage" to 0xFF5B5BD6,
    )
    private val awake = setOf("Bistro", "Kite Mail", "Tempo")
    private val apps = names.map { (name, _) -> AppInfo(id(name), name, name !in awake, false) }
    private val ready = FreezerState(Access(shizukuInstalled = true, shizukuRunning = true, shizukuGranted = true), apps)

    private fun id(name: String) = "app.sample." + name.lowercase().replace(" ", "")

    private val icons = object : IconSource {
        private val drawn = names.associate { (name, color) -> id(name) to draw(name, color.toInt()) }
        override fun cached(packageName: String) = drawn[packageName] ?: draw(packageName.substringAfterLast('.').uppercase(), 0xFF607D8B.toInt())
        override suspend fun load(packageName: String) = cached(packageName)
    }

    private fun draw(name: String, color: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRoundRect(RectF(0f, 0f, 192f, 192f), 56f, 56f, paint)
        paint.apply { this.color = Color.WHITE; textSize = 112f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        canvas.drawText(name.take(1), 96f, 96f - (paint.ascent() + paint.descent()) / 2, paint)
        return bitmap.asImageBitmap()
    }

    private fun shot(name: String, dark: Boolean = false, act: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent {
            CoreTheme(ThemeSettings(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                CompositionLocalProvider(LocalIcons provides icons) { Surface(content = content) }
            }
        }
        act()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun home() = shot("1-home") { HomeScreen(ready, HomeActions()) }
    @Test fun homeDark() = shot("5-home-dark", dark = true) { HomeScreen(ready, HomeActions()) }
    @Test fun noAccess() = shot("x-no-access") { HomeScreen(ready.copy(access = Access()), HomeActions()) }
    @Test fun empty() = shot("x-empty") { HomeScreen(ready.copy(apps = emptyList()), HomeActions()) }

    @Test fun add() = shot("2-add", act = {
        listOf("Atlas", "Fare", "Jotter").forEach { compose.onNodeWithText(it).performClick() }
    }) { AddAppsScreen(apps.map { it.copy(isFrozen = false) }, {}, {}) }

    @Test fun addCritical() = shot("x-add-system", act = { compose.onNodeWithText("System apps").performClick() }) {
        AddAppsScreen(listOf(AppInfo("com.android.systemui", "System UI", false, true), AppInfo("app.sample.radio", "Radio", true, true)), {}, {})
    }

    @Test fun autoFreeze() = shot("3-auto-freeze") {
        AutoFreezeScreen(Settings(delayMs = 10_000, skipCharging = true), {}, {})
    }

    @Test fun access() = shot("4-access") { AccessScreen(ready.access, {}, {}, {}) }
    @Test fun accessNone() = shot("x-access-none", dark = true) { AccessScreen(Access(), {}, {}, {}) }
    @Test fun settings() = shot("x-settings") { SettingsScreen(ready, Settings(), {}, SettingsActions()) }
    @Test fun shortcuts() = shot("x-shortcuts") { ShortcutsScreen(Settings(), {}, {}, {}) }
    @Test fun settingsDark() = shot("x-settings-dark", dark = true) { SettingsScreen(ready, Settings(), {}, SettingsActions()) }
    @Test fun help() = shot("x-help") { HelpScreen {} }
    @Test fun welcome() = shot("0-welcome") { WelcomeScreen {} }

    @Test fun sheet() = shot("x-sheet") {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Box(Modifier.padding(top = 24.dp)) { AppSheetContent(apps[0], HomeActions()) {} }
        }
    }

    @Test @Config(qualifiers = "w411dp-h822dp-420dpi", fontScale = 2f)
    fun homeLargeText() = shot("x-home-large-text") { HomeScreen(ready, HomeActions()) }

    @Test @Config(qualifiers = "w1000dp-h700dp-xhdpi")
    fun homeTablet() = shot("x-home-tablet") { HomeScreen(ready, HomeActions()) }
}

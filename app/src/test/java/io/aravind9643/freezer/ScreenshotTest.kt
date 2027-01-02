package io.aravind9643.freezer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.aravind9643.core.ui.theme.CoreTheme
import io.aravind9643.core.ui.theme.ThemeMode
import io.aravind9643.core.ui.theme.ThemeSettings
import io.aravind9643.freezer.app.FreezerState
import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.data.model.Settings
import io.aravind9643.freezer.feature.access.AccessScreen
import io.aravind9643.freezer.feature.add.AddAppsScreen
import io.aravind9643.freezer.feature.autofreeze.AutoFreezeScreen
import io.aravind9643.freezer.feature.help.HelpScreen
import io.aravind9643.freezer.feature.home.HomeActions
import io.aravind9643.freezer.feature.home.HomeScreen
import io.aravind9643.freezer.feature.home.components.AppSheetContent
import io.aravind9643.freezer.feature.settings.SettingsActions
import io.aravind9643.freezer.feature.settings.SettingsScreen
import io.aravind9643.freezer.feature.shortcuts.ShortcutsScreen
import io.aravind9643.freezer.feature.intro.IntroScreen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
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

    /** Installs the made-up apps with drawn icons, so android-core's AppIcon finds them like real ones. */
    @Before fun installApps() {
        val context = RuntimeEnvironment.getApplication()
        val packages = shadowOf(context.packageManager)
        (names + ("System UI" to 0xFF607D8BL) + ("Radio" to 0xFF607D8BL)).forEach { (name, color) ->
            val id = if (name == "System UI") "com.android.systemui" else if (name == "Radio") "app.sample.radio" else id(name)
            packages.installPackage(PackageInfo().apply { packageName = id; applicationInfo = ApplicationInfo().apply { packageName = id } })
            packages.setApplicationIcon(id, BitmapDrawable(context.resources, draw(name, color.toInt())))
        }
    }

    private fun draw(name: String, color: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRoundRect(RectF(0f, 0f, 192f, 192f), 56f, 56f, paint)
        paint.apply { this.color = Color.WHITE; textSize = 112f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
        canvas.drawText(name.take(1), 96f, 96f - (paint.ascent() + paint.descent()) / 2, paint)
        return bitmap
    }

    private fun shot(name: String, dark: Boolean = false, act: () -> Unit = {}, content: @Composable () -> Unit) {
        compose.setContent {
            CoreTheme(ThemeSettings(mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT)) {
                Surface(content = content)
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
    @Test fun intro() = shot("0-intro") { IntroScreen(null, {}, {}) }
    @Test fun introDemo() = shot("0-intro-demo", act = { compose.onNodeWithText("Try me").performClick() }) { IntroScreen(null, {}, {}) }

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

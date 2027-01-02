package io.aravind9643.freezer

import android.content.Context
import io.aravind9643.core.ui.theme.ThemeMode
import io.aravind9643.core.ui.theme.ThemeSettings
import io.aravind9643.core.ui.theme.ThemeStore
import io.aravind9643.freezer.data.local.readBackup
import io.aravind9643.freezer.data.local.writeBackup
import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.data.model.AccessMode
import io.aravind9643.freezer.data.model.ShortcutTap
import io.aravind9643.freezer.data.prefs.SettingsStore
import io.aravind9643.freezer.util.isCritical
import io.aravind9643.freezer.util.isPackageName
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DataTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val prefs = context.getSharedPreferences("freezer_prefs", Context.MODE_PRIVATE)

    @Test fun `only plain package names reach the shell`() {
        listOf("android", "com.example.app", "com.Example_1.app2").forEach { assertTrue(it, isPackageName(it)) }
        listOf("", "com.a; reboot", "com.a\nreboot", "com.a && id", "\$(id)", "com.a`id`", "-r", "com..a", "com.a ", "com.a\n")
            .forEach { assertFalse(it, isPackageName(it)) }
    }

    @Test fun `system apps that matter are flagged`() {
        assertTrue(isCritical("com.android.systemui"))
        assertTrue(isCritical("com.google.android.gms.policy"))
        assertFalse(isCritical("com.androidx.notes"))
        assertFalse(isCritical("com.android.phonebook"))
    }

    @Test fun `a backup reads back and older files still work`() {
        val packages = setOf("com.b", "com.a")
        assertEquals(packages, readBackup(writeBackup(packages)))
        assertEquals(setOf("com.a"), readBackup("""["com.a","com.b; rm -rf /"]"""))
        assertThrows(JSONException::class.java) { readBackup("not a backup") }
    }

    @Test fun `older settings carry over`() {
        prefs.edit().putString("auto_freeze_when", "Screen Off").putLong("delay", 60_000).putString("theme", "Dark")
            .putString("double_click_shortcut", "Click to freeze, Double click to open").putBoolean("is_first_launch", false)
            .putStringSet("frozen_packages", setOf("com.a")).commit()
        val store = SettingsStore.fresh(context)
        with(store.settings.value) {
            assertTrue(autoFreeze)
            assertEquals(60_000, delayMs)
            assertEquals(ShortcutTap.FreezeThenOpen, shortcutTap)
            assertFalse(firstLaunch)
        }
        assertEquals(setOf("com.a"), store.packages)
        assertEquals(ThemeSettings(mode = ThemeMode.DARK, dynamicColor = true), store.oldTheme())
    }

    @Test fun `the old theme choice seeds the shared theme store`() {
        prefs.edit().putString("theme", "Light").putBoolean("dynamic_color", false).commit()
        val theme = ThemeStore(context, SettingsStore.fresh(context).oldTheme()).settings.value
        assertEquals(ThemeMode.LIGHT, theme.mode)
        assertFalse(theme.dynamicColor)
    }

    @Test fun `home button triggers that never worked read as off`() {
        prefs.edit().putString("auto_freeze_when", "Tap Home Button").commit()
        assertFalse(SettingsStore.fresh(context).settings.value.autoFreeze)
    }

    @Test fun `changes survive a restart`() {
        SettingsStore.fresh(context).update { it.copy(autoFreeze = false, skipCharging = true) }
        with(SettingsStore.fresh(context).settings.value) {
            assertFalse(autoFreeze)
            assertTrue(skipCharging)
        }
    }

    @Test fun `device owner is preferred and a waiting Shizuku is not access`() {
        assertEquals(AccessMode.DeviceOwner, Access(deviceOwner = true, root = true, shizukuGranted = true).mode)
        assertNull(Access(shizukuInstalled = true, shizukuRunning = true).mode)
    }
}

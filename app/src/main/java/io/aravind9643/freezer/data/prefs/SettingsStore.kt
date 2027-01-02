package io.aravind9643.freezer.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.aravind9643.core.ui.theme.ThemeMode
import io.aravind9643.core.ui.theme.ThemeSettings
import io.aravind9643.core.ui.theme.ThemeStore
import io.aravind9643.freezer.data.model.Settings
import io.aravind9643.freezer.data.model.ShortcutTap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Keeps the first builds' file and keys, so updating the app loses nothing. */
class SettingsStore private constructor(private val prefs: SharedPreferences) {
    private val state = MutableStateFlow(read())
    val settings: StateFlow<Settings> = state.asStateFlow()

    var packages: Set<String>
        get() = prefs.getStringSet("frozen_packages", emptySet()).orEmpty().toSet()
        set(value) = prefs.edit { putStringSet("frozen_packages", value) }

    @Synchronized
    fun update(change: (Settings) -> Settings) {
        val next = change(state.value)
        prefs.edit {
            putString("auto_freeze_when", if (next.autoFreeze) SCREEN_OFF else "Never")
            putLong("delay", next.delayMs)
            putBoolean("except_charging", next.skipCharging)
            putBoolean("except_notifications", next.skipNotifications)
            putBoolean("except_foreground", next.skipForeground)
            putBoolean("auto_add_shortcut", next.autoAddShortcut)
            putString("double_click_shortcut", next.shortcutTap.stored)
            putBoolean("is_first_launch", next.firstLaunch)
        }
        state.value = next
    }

    private fun read(): Settings {
        val base = Settings()
        val tap = prefs.getString("double_click_shortcut", null)
        return Settings(
            // The first builds also offered two home button triggers that never did anything. They read as off.
            autoFreeze = (prefs.getString("auto_freeze_when", null) ?: SCREEN_OFF) == SCREEN_OFF,
            delayMs = prefs.getLong("delay", base.delayMs),
            skipCharging = prefs.getBoolean("except_charging", false),
            skipNotifications = prefs.getBoolean("except_notifications", false),
            skipForeground = prefs.getBoolean("except_foreground", false),
            autoAddShortcut = prefs.getBoolean("auto_add_shortcut", false),
            shortcutTap = ShortcutTap.entries.find { it.stored == tap } ?: base.shortcutTap,
            firstLaunch = prefs.getBoolean("is_first_launch", true),
        )
    }

    /** The look chosen before it moved to the shared [ThemeStore], so the first start after updating keeps it. */
    fun oldTheme() = ThemeSettings(
        mode = when (prefs.getString("theme", null)) {
            "Light" -> ThemeMode.LIGHT
            "Dark" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        },
        dynamicColor = prefs.getBoolean("dynamic_color", true),
    )

    companion object {
        private const val SCREEN_OFF = "Screen Off"
        @Volatile private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(
                context.applicationContext.getSharedPreferences("freezer_prefs", Context.MODE_PRIVATE),
            ).also { instance = it }
        }

        internal fun fresh(context: Context) =
            SettingsStore(context.getSharedPreferences("freezer_prefs", Context.MODE_PRIVATE))
    }
}

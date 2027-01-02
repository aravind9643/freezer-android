package io.aravind9643.freezer.data

import android.content.Context
import io.aravind9643.core.lock.AppLock
import io.aravind9643.core.ui.theme.ThemeStore
import io.aravind9643.core.update.AppUpdater
import io.aravind9643.freezer.BuildConfig

/** The look, the lock and the updater come from android-core. Each exists once per process. */
object Shared {
    @Volatile private var theme: ThemeStore? = null
    @Volatile private var updater: AppUpdater? = null
    @Volatile private var lock: AppLock? = null

    fun theme(context: Context): ThemeStore = theme ?: synchronized(this) {
        theme ?: ThemeStore(context, SettingsStore.get(context).oldTheme()).also { theme = it }
    }

    fun updater(context: Context): AppUpdater = updater ?: synchronized(this) {
        updater ?: AppUpdater(context, "aravind9643/freezer-android", "Freezer", BuildConfig.VERSION_NAME).also { updater = it }
    }

    fun lock(context: Context): AppLock = lock ?: synchronized(this) {
        lock ?: AppLock(context).also { lock = it }
    }
}

package io.aravind9643.freezer.app

import android.content.Context
import io.aravind9643.core.lock.AppLock
import io.aravind9643.core.ui.intro.IntroStore
import io.aravind9643.core.ui.theme.ThemeStore
import io.aravind9643.core.update.AppUpdater
import io.aravind9643.freezer.BuildConfig
import io.aravind9643.freezer.FreezerApplication
import io.aravind9643.freezer.data.prefs.SettingsStore

/** The things that exist once per process. The look, the lock, the tour and the updater come from android-core. */
class AppGraph(context: Context) {
    val settings = SettingsStore.get(context)
    val theme = ThemeStore(context, settings.oldTheme())
    val updater = AppUpdater(context, "aravind9643/freezer-android", "Freezer", BuildConfig.VERSION_NAME)
    val lock = AppLock(context)
    val intro = IntroStore(context)
}

val Context.graph: AppGraph get() = (applicationContext as FreezerApplication).graph

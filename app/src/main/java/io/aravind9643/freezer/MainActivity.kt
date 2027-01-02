package io.aravind9643.freezer

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.aravind9643.core.lock.LockScreen
import io.aravind9643.core.ui.notify.canPostNotifications
import io.aravind9643.core.ui.theme.CoreTheme
import io.aravind9643.core.ui.theme.isDark
import io.aravind9643.freezer.data.Shared
import io.aravind9643.freezer.service.AutoFreezeService
import io.aravind9643.freezer.ui.FreezerApp
import io.aravind9643.freezer.viewmodel.FreezerViewModel

/** A FragmentActivity, because the app lock's prompt needs one. */
class MainActivity : FragmentActivity() {
    private val viewModel: FreezerViewModel by viewModels()
    private val lock by lazy { Shared.lock(this) }
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AutoFreezeService.sync(this)

        setContent {
            val themeStore = remember { Shared.theme(applicationContext) }
            val theme by themeStore.settings.collectAsStateWithLifecycle()
            val locking by lock.enabled.collectAsStateWithLifecycle()
            val locked by lock.isLocked.collectAsStateWithLifecycle()
            val dark = isDark(theme.mode)
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            // With the lock on, the recent apps screen shows no picture of which apps are frozen.
            LaunchedEffect(locking) {
                if (locking) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                viewModel.refresh()
            }
            CoreTheme(theme, dark) {
                if (locked) LockScreen(onUnlock = lock::unlock, message = "Unlock to see your frozen apps")
                else FreezerApp(viewModel, themeStore, Shared.updater(applicationContext), lock, onWelcomeDone = ::askForNotifications)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lock.onStart()
    }

    override fun onStop() {
        lock.onStop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkAccess()
        viewModel.refresh()
    }

    /** Auto-freeze shows a notification while it waits. Freezing works either way. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !canPostNotifications(this)) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

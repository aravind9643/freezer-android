package io.aravind9643.freezer

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.aravind9643.freezer.data.Shared
import io.aravind9643.freezer.service.AutoFreezeService
import io.aravind9643.freezer.ui.FreezerApp
import io.aravind9643.freezer.ui.components.AppIcons
import io.aravind9643.freezer.ui.components.LocalIcons
import io.aravind9643.freezer.viewmodel.FreezerViewModel
import io.aravind9643.core.ui.theme.CoreTheme
import io.aravind9643.core.ui.theme.isDark

class MainActivity : ComponentActivity() {
    private val viewModel: FreezerViewModel by viewModels()
    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        AutoFreezeService.sync(this)

        setContent {
            val themeStore = remember { Shared.theme(applicationContext) }
            val theme by themeStore.settings.collectAsStateWithLifecycle()
            val dark = isDark(theme.mode)
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
                onDispose {}
            }
            val icons = remember { AppIcons(applicationContext) }
            CoreTheme(theme, dark) {
                CompositionLocalProvider(LocalIcons provides icons) {
                    FreezerApp(viewModel, themeStore, Shared.updater(applicationContext), onWelcomeDone = ::askForNotifications)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkAccess()
        viewModel.refresh()
    }

    /** Auto-freeze shows a notification while it waits. Freezing works either way. */
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

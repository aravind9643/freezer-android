package io.aravind9643.freezer.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import io.aravind9643.core.lock.AppLock
import io.aravind9643.core.ui.intro.IntroStore
import io.aravind9643.core.ui.motion.Motion
import io.aravind9643.core.ui.theme.LocalReduceMotion
import io.aravind9643.core.ui.theme.ThemeStore
import io.aravind9643.core.update.AppUpdater
import io.aravind9643.core.update.UpdateCard
import io.aravind9643.core.update.UpdateDialog
import io.aravind9643.freezer.feature.access.AccessScreen
import io.aravind9643.freezer.feature.add.AddAppsScreen
import io.aravind9643.freezer.feature.autofreeze.AutoFreezeScreen
import io.aravind9643.freezer.feature.help.HelpScreen
import io.aravind9643.freezer.feature.home.HomeActions
import io.aravind9643.freezer.feature.home.HomeScreen
import io.aravind9643.freezer.feature.settings.SettingsActions
import io.aravind9643.freezer.feature.settings.SettingsScreen
import io.aravind9643.freezer.feature.shortcuts.ShortcutsScreen
import io.aravind9643.freezer.feature.intro.IntroScreen

private object Route {
    const val HOME = "home"
    const val ADD = "add"
    const val ACCESS = "access"
    const val SETTINGS = "settings"
    const val AUTO_FREEZE = "auto-freeze"
    const val SHORTCUTS = "shortcuts"
    const val HELP = "help"
}

@Composable
fun AppRoot(viewModel: FreezerViewModel, themeStore: ThemeStore, updater: AppUpdater, lock: AppLock, intro: IntroStore, onIntroDone: () -> Unit) {
    val nav = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val theme by themeStore.settings.collectAsStateWithLifecycle()
    val update by updater.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showIntro by rememberSaveable { mutableStateOf(intro.shouldShow) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(it)
        }
    }

    fun go(route: String) = nav.navigate(route) { launchSingleTop = true }
    val back: () -> Unit = { if (nav.previousBackStackEntry != null) nav.popBackStack() }
    val toAccess = { go(Route.ACCESS) }

    fun finishIntro() {
        intro.markSeen()
        showIntro = false
        onIntroDone()
    }

    /** Freezing needs access, so without it lead there instead of failing. */
    fun withAccess(action: () -> Unit) = if (state.ready) action() else toAccess()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        if (showIntro) {
            IntroScreen(state.access, ::finishIntro) {
                finishIntro()
                toAccess()
            }
            return@Surface
        }
        Box {
            val still = LocalReduceMotion.current
            NavHost(
                nav, Route.HOME,
                enterTransition = { Motion.forward(still) },
                exitTransition = { Motion.forwardGone(still) },
                popEnterTransition = { Motion.back(still) },
                popExitTransition = { Motion.backGone(still) },
            ) {
                composable(Route.HOME) {
                    HomeScreen(
                        state,
                        HomeActions(
                            open = { if (it.isFrozen) withAccess { viewModel.open(it) } else viewModel.open(it) },
                            toggle = { withAccess { viewModel.toggle(it) } },
                            freezeAll = { withAccess(viewModel::freezeAll) },
                            defrostAll = { withAccess(viewModel::defrostAll) },
                            remove = { if (it.isFrozen) withAccess { viewModel.remove(it) } else viewModel.remove(it) },
                            pin = viewModel::pin,
                            info = viewModel::showAppInfo,
                            uninstall = viewModel::uninstall,
                            add = { go(Route.ADD) },
                            access = toAccess,
                            settings = { go(Route.SETTINGS) },
                        ),
                    ) { UpdateCard(updater, update) }
                }
                composable(Route.ADD) {
                    LaunchedEffect(Unit) { viewModel.loadCandidates() }
                    AddAppsScreen(state.candidates, back) { chosen ->
                        withAccess {
                            viewModel.add(chosen)
                            back()
                        }
                    }
                }
                composable(Route.ACCESS) {
                    AccessScreen(state.access, back, viewModel::requestShizuku) { viewModel.checkAccess(recheckRoot = true) }
                }
                composable(Route.SETTINGS) {
                    SettingsScreen(
                        state, settings, back,
                        SettingsActions(
                            access = toAccess,
                            autoFreeze = { go(Route.AUTO_FREEZE) },
                            shortcuts = { go(Route.SHORTCUTS) },
                            help = { go(Route.HELP) },
                            tour = { showIntro = true },
                            backup = viewModel::backup,
                            restore = { uri -> withAccess { viewModel.restore(uri) } },
                            defrostAll = { withAccess(viewModel::defrostAll) },
                            removeAll = { withAccess(viewModel::removeAll) },
                            uninstall = viewModel::uninstallFreezer,
                        ),
                        theme, { new -> themeStore.update { new } },
                        updater, update, lock,
                    )
                }
                composable(Route.AUTO_FREEZE) { AutoFreezeScreen(settings, back, viewModel::update) }
                composable(Route.SHORTCUTS) { ShortcutsScreen(settings, back, viewModel::update, viewModel::pinAll) }
                composable(Route.HELP) { HelpScreen(back) }
            }
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 80.dp))
            UpdateDialog(updater, update)
        }
    }
}

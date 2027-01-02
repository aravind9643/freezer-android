package io.aravind9643.freezer

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import io.aravind9643.freezer.data.model.ShortcutTap
import io.aravind9643.freezer.data.prefs.SettingsStore
import io.aravind9643.freezer.data.repository.AppManager
import io.aravind9643.freezer.service.AutoFreezeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Runs home screen shortcuts without showing anything. Pinned shortcuts name this class, so it stays where it is. */
class ShortcutActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent.getStringExtra(ACTION)
        val target = intent.getStringExtra(PACKAGE)
        when {
            action == FREEZE_ALL || action == DEFROST_ALL -> {
                AutoFreezeService.run(this, action)
                finish()
            }
            target.isNullOrEmpty() -> finish()
            else -> tapped(target)
        }
    }

    private fun tapped(target: String) {
        val tap = SettingsStore.get(this).settings.value.shortcutTap
        if (tap == ShortcutTap.Open || intent.getBooleanExtra(FORCE_LAUNCH, false)) {
            // Stay open until the app is defrosted: Android may stop a finished app from opening another.
            scope.launch {
                open(this@ShortcutActivity, target)
                finish()
            }
            return
        }

        val second = pending?.isActive == true && pendingTarget == target
        pending?.cancel()
        pending = null
        val openNow = (tap == ShortcutTap.OpenThenFreeze) != second
        val app = applicationContext
        val job = scope.launch {
            if (!second) delay(DOUBLE_TAP_MS)
            // Past the wait the choice is made, so a late tap must not cancel it halfway.
            pending = null
            if (openNow) open(app, target) else freeze(app, target)
        }
        if (!second) {
            pending = job
            pendingTarget = target
        }
        // Close straight away so a second tap reaches the launcher.
        finish()
    }

    companion object {
        const val ACTION = "action_type"
        const val PACKAGE = "package_name"
        const val FORCE_LAUNCH = "force_launch"
        const val FREEZE_ALL = "freeze_all"
        const val DEFROST_ALL = "defrost_all"
        private const val DOUBLE_TAP_MS = 400L

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var pending: Job? = null
        private var pendingTarget: String? = null

        private suspend fun open(context: Context, target: String) {
            val opened = withContext(Dispatchers.IO) { AppManager(context).launch(context, target) }
            AppManager.changed.tryEmit(Unit)
            if (!opened) toast(context, "Couldn't open this app. Check Freezer's access.")
        }

        private suspend fun freeze(context: Context, target: String) {
            val message = withContext(Dispatchers.IO) {
                val manager = AppManager(context)
                val label = manager.appInfo(target)?.label ?: target
                val listed = target in SettingsStore.get(context).packages
                if (listed && manager.freeze(target)) "$label is frozen" else "Couldn't freeze $label"
            }
            AppManager.changed.tryEmit(Unit)
            toast(context, message)
        }

        private fun toast(context: Context, message: String) =
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

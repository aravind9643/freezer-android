package io.aravind9643.freezer.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.aravind9643.freezer.MainActivity
import io.aravind9643.freezer.R
import io.aravind9643.freezer.ShortcutActivity
import io.aravind9643.freezer.data.SettingsStore
import io.aravind9643.freezer.utils.AppManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext

/** Waits for the screen to turn off, then freezes. Also runs the "all" shortcuts. */
class AutoFreezeService : Service() {
    private lateinit var manager: AppManager
    private lateinit var store: SettingsStore
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var freezeJob: Job? = null
    private var batches = 0

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            freezeJob?.cancel()
            if (intent.action == Intent.ACTION_SCREEN_OFF) freezeJob = scope.launch { screenOff() }
        }
    }

    override fun onCreate() {
        super.onCreate()
        manager = AppManager(this)
        store = SettingsStore.get(this)
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        showNotification()
        when (intent?.action) {
            ShortcutActivity.FREEZE_ALL -> batch("Frozen", "Everything is already frozen") { manager.freezeAll() }
            ShortcutActivity.DEFROST_ALL -> batch("Defrosted", "Nothing is frozen") { manager.defrostAll() }
            else -> stopIfIdle()
        }
        return if (store.settings.value.autoFreeze) START_STICKY else START_NOT_STICKY
    }

    private fun batch(verb: String, nothing: String, work: () -> AppManager.Outcome) {
        batches++
        scope.launch {
            val (done, failed) = withContext(Dispatchers.IO) { work() }
            val message = when {
                failed > 0 -> "$verb $done, $failed didn't work. Check Freezer's access."
                done == 0 -> nothing
                else -> "$verb $done ${if (done == 1) "app" else "apps"}"
            }
            Toast.makeText(this@AutoFreezeService, message, Toast.LENGTH_SHORT).show()
            batches--
            stopIfIdle()
        }
    }

    private fun stopIfIdle() {
        if (batches == 0 && !store.settings.value.autoFreeze) stopSelf()
    }

    private suspend fun screenOff() {
        val settings = store.settings.value
        if (!settings.autoFreeze || settings.skipCharging && isCharging()) return

        val wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Freezer:AutoFreeze")
        wakeLock.setReferenceCounted(false)
        wakeLock.acquire(settings.delayMs + 5 * 60_000)
        try {
            // Read now: by the end of the wait something else may have been in front.
            val inFront = if (settings.skipForeground) withContext(Dispatchers.IO) { manager.foregroundPackage() } else null
            delay(settings.delayMs)
            if (settings.skipCharging && isCharging()) return
            runInterruptible(Dispatchers.IO) {
                manager.freezeAll { app ->
                    app.packageName == inFront ||
                        settings.skipNotifications && manager.hasActiveNotifications(app.packageName)
                }
            }
        } finally {
            wakeLock.release()
        }
    }

    private fun isCharging(): Boolean =
        (registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0

    private fun showNotification() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Auto-freeze", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while Freezer waits for the screen to turn off"
                setShowBadge(false)
            },
        )
        val auto = store.settings.value.autoFreeze
        val notification = NotificationCompat.Builder(this, CHANNEL)
            .setContentTitle(if (auto) "Auto-freeze is on" else "Updating your apps")
            .setContentText(if (auto) "Your apps freeze after the screen turns off" else null)
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .setContentIntent(
                PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE),
            )
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, 1, notification, type)
    }

    override fun onDestroy() {
        unregisterReceiver(screenReceiver)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL = "AutoFreezeServiceChannel"

        /** Starts or stops the service to match the auto-freeze setting. */
        fun sync(context: Context) {
            val intent = Intent(context, AutoFreezeService::class.java)
            if (SettingsStore.get(context).settings.value.autoFreeze) start(context, intent) else context.stopService(intent)
        }

        fun run(context: Context, action: String) =
            start(context, Intent(context, AutoFreezeService::class.java).setAction(action))

        private fun start(context: Context, intent: Intent) {
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: IllegalStateException) {
                Log.w("Freezer", "Android didn't allow the service to start", e)
            }
        }
    }
}

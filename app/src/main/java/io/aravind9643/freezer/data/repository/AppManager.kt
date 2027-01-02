package io.aravind9643.freezer.data.repository

import android.app.admin.DevicePolicyManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import android.util.Log
import io.aravind9643.freezer.admin.FreezerDeviceAdminReceiver
import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.data.model.AccessMode
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.data.prefs.SettingsStore
import io.aravind9643.freezer.service.FreezerNotificationListener
import io.aravind9643.freezer.util.ShellUtils
import io.aravind9643.freezer.util.ShizukuUtils
import io.aravind9643.freezer.util.Shortcuts
import io.aravind9643.freezer.util.isPackageName
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

/** Reads and changes which apps are frozen. Everything here can block, so call it off the main thread. */
class AppManager(context: Context) {
    private val context = context.applicationContext
    private val pm = this.context.packageManager
    private val dpm = this.context.getSystemService(DevicePolicyManager::class.java)
    private val admin = ComponentName(this.context, FreezerDeviceAdminReceiver::class.java)
    private val store = SettingsStore.get(this.context)
    val shortcuts = Shortcuts(this.context)

    private val isDeviceOwner get() = dpm.isDeviceOwnerApp(context.packageName)

    // region access
    fun access(recheckRoot: Boolean = false) = Access(
        deviceOwner = isDeviceOwner,
        root = ShellUtils.isRootAvailable(recheckRoot),
        shizukuInstalled = ShizukuUtils.isInstalled(context),
        shizukuRunning = ShizukuUtils.isRunning(),
        shizukuGranted = ShizukuUtils.isGranted(),
    )

    private fun mode(): AccessMode? = when {
        isDeviceOwner -> AccessMode.DeviceOwner
        ShellUtils.isRootAvailable() -> AccessMode.Root
        ShizukuUtils.isGranted() -> AccessMode.Shizuku
        else -> null
    }

    private fun shell(cmd: String): Boolean = when {
        ShellUtils.isRootAvailable() -> ShellUtils.execRootCmd(cmd)
        else -> ShizukuUtils.exec(cmd)
    }

    /** Hands device owner back, which Android requires before Freezer can be uninstalled. */
    @Suppress("DEPRECATION")
    fun releaseDeviceOwner() {
        if (isDeviceOwner) dpm.clearDeviceOwnerApp(context.packageName)
    }
    // endregion

    // region reading apps
    fun freezerApps(): List<AppInfo> = store.packages.mapNotNull(::appInfo).sortedBy { it.label.lowercase() }

    /** Every app that could be added. Freezer and Shizuku are left out: freezing either would lock the user out. */
    fun installedApps(): List<AppInfo> = pm.getInstalledPackages(FLAGS)
        .filter { it.packageName != context.packageName && it.packageName != ShizukuUtils.PACKAGE }
        .mapNotNull { info -> info.applicationInfo?.let(::toAppInfo) }
        .sortedBy { it.label.lowercase() }

    fun appInfo(packageName: String): AppInfo? = try {
        toAppInfo(pm.getApplicationInfo(packageName, FLAGS))
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun toAppInfo(info: ApplicationInfo): AppInfo? {
        val hidden = isDeviceOwner && dpm.isApplicationHidden(admin, info.packageName)
        // Uninstalled apps that left data behind are listed too, because hidden ones look the same.
        if (!hidden && info.flags and ApplicationInfo.FLAG_INSTALLED == 0) return null
        return AppInfo(
            packageName = info.packageName,
            label = info.loadLabel(pm).toString(),
            isFrozen = hidden || !info.enabled,
            isSystem = info.flags and ApplicationInfo.FLAG_SYSTEM != 0,
        )
    }

    fun icon(packageName: String): Drawable? = try {
        pm.getApplicationInfo(packageName, FLAGS).loadIcon(pm)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    fun hasActiveNotifications(packageName: String): Boolean =
        FreezerNotificationListener.hasNotifications(packageName) ||
            isPackageName(packageName) && shell("dumpsys notification --noredact | grep -qF \"pkg=$packageName \"")

    /** The app that was on screen last, when the user has allowed usage access. */
    fun foregroundPackage(): String? {
        val now = System.currentTimeMillis()
        return context.getSystemService(UsageStatsManager::class.java)
            .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000, now)
            ?.maxByOrNull { it.lastTimeUsed }?.packageName
    }
    // endregion

    // region freezing
    fun freeze(packageName: String) = setFrozen(packageName, true)

    fun defrost(packageName: String) = setFrozen(packageName, false)

    private fun setFrozen(packageName: String, frozen: Boolean): Boolean {
        if (!isPackageName(packageName)) return false
        val cmd = if (frozen) "pm disable-user $packageName" else "pm enable $packageName"
        val done = try {
            when (mode()) {
                AccessMode.DeviceOwner -> dpm.setApplicationHidden(admin, packageName, frozen)
                AccessMode.Root -> ShellUtils.execRootCmd(cmd)
                AccessMode.Shizuku -> ShizukuUtils.exec(cmd)
                null -> false
            }
        } catch (e: Exception) {
            Log.w("Freezer", "Couldn't change $packageName", e)
            false
        }
        if (done) appInfo(packageName)?.let { shortcuts.refresh(it.copy(isFrozen = frozen), icon(packageName)) }
        return done
    }

    /** Freezes every app that isn't yet, except those [skip] picks. Returns how many worked and how many didn't. */
    fun freezeAll(skip: (AppInfo) -> Boolean = { false }): Outcome =
        run(freezerApps().filter { !it.isFrozen && !skip(it) }) { freeze(it) }

    fun defrostAll(): Outcome = run(freezerApps().filter { it.isFrozen }) { defrost(it) }

    fun add(packages: Collection<String>): Outcome {
        val fresh = packages.filter { isPackageName(it) && it !in store.packages && appInfo(it) != null }
        store.packages += fresh
        val (frozen, awake) = fresh.mapNotNull(::appInfo).partition { it.isFrozen }
        val outcome = run(awake) { freeze(it) }.let { it.copy(done = it.done + frozen.size) }
        if (store.settings.value.autoAddShortcut) {
            fresh.mapNotNull(::appInfo).forEach { shortcuts.pin(it, icon(it.packageName)) }
        }
        return outcome
    }

    /** Keeps an app listed when it can't be defrosted. Otherwise it would stay frozen with no way back. */
    fun remove(packageName: String): Boolean {
        if (appInfo(packageName)?.isFrozen == true && !defrost(packageName)) return false
        store.packages -= packageName
        return true
    }

    private fun run(apps: List<AppInfo>, action: (String) -> Boolean): Outcome {
        val done = apps.count { action(it.packageName) }
        changed.tryEmit(Unit)
        return Outcome(done, apps.size - done)
    }

    fun launch(from: Context, packageName: String): Boolean {
        if (appInfo(packageName)?.isFrozen == true && !defrost(packageName)) return false
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        return open(from, intent)
    }
    // endregion

    // region system screens
    fun openUninstall(packageName: String) = open(context, Intent(Intent.ACTION_DELETE, packageUri(packageName)))

    fun openAppInfo(packageName: String) =
        open(context, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri(packageName)))

    private fun packageUri(packageName: String) = Uri.fromParts("package", packageName, null)

    private fun open(from: Context, intent: Intent): Boolean = try {
        from.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        Log.w("Freezer", "Couldn't open $intent", e)
        false
    }
    // endregion

    data class Outcome(val done: Int, val failed: Int)

    companion object {
        private const val FLAGS = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES

        /** Fires when apps were frozen or defrosted outside the screen that shows them. */
        val changed = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    }
}

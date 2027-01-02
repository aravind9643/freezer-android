package io.aravind9643.freezer.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.aravind9643.freezer.ShortcutActivity
import io.aravind9643.freezer.data.Settings
import io.aravind9643.freezer.data.SettingsStore
import io.aravind9643.freezer.data.Shared
import io.aravind9643.core.format.countOf
import io.aravind9643.freezer.data.readBackup
import io.aravind9643.freezer.data.writeBackup
import io.aravind9643.freezer.model.Access
import io.aravind9643.freezer.model.AppInfo
import io.aravind9643.freezer.service.AutoFreezeService
import io.aravind9643.freezer.utils.AppManager
import io.aravind9643.freezer.utils.ShizukuUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class FreezerState(
    /** Null until the first look at the phone has finished. */
    val access: Access? = null,
    val apps: List<AppInfo>? = null,
    /** Apps not in Freezer yet. Loaded when the add screen opens. */
    val candidates: List<AppInfo>? = null,
    /** True while apps are being frozen or defrosted. */
    val busy: Boolean = false,
) {
    val ready get() = access?.mode != null
}

class FreezerViewModel(private val app: Application) : AndroidViewModel(app) {
    private val manager = AppManager(app)
    private val store = SettingsStore.get(app)
    private val lock = Shared.lock(app)
    private val work = Mutex()

    private val _state = MutableStateFlow(FreezerState())
    val state: StateFlow<FreezerState> = _state.asStateFlow()
    val settings: StateFlow<Settings> = store.settings

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private val onBinder = Shizuku.OnBinderReceivedListener { checkAccess() }
    private val onBinderDead = Shizuku.OnBinderDeadListener { checkAccess() }
    private val onPermission = Shizuku.OnRequestPermissionResultListener { _, _ -> checkAccess() }

    init {
        Shizuku.addBinderReceivedListenerSticky(onBinder)
        Shizuku.addBinderDeadListener(onBinderDead)
        Shizuku.addRequestPermissionResultListener(onPermission)
        viewModelScope.launch { AppManager.changed.collect { refresh() } }
    }

    override fun onCleared() {
        Shizuku.removeBinderReceivedListener(onBinder)
        Shizuku.removeBinderDeadListener(onBinderDead)
        Shizuku.removeRequestPermissionResultListener(onPermission)
    }

    // region reading
    fun checkAccess(recheckRoot: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val access = manager.access(recheckRoot)
            _state.update { it.copy(access = access) }
        }
    }

    fun refresh() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = manager.freezerApps()
            _state.update { it.copy(apps = apps) }
            // With the app lock on, the launcher's shortcuts shouldn't show which apps are in here either.
            manager.shortcuts.updateDynamic(if (lock.enabled.value) emptyList() else apps, manager::icon)
        }
    }

    fun loadCandidates() {
        viewModelScope.launch(Dispatchers.IO) {
            val listed = store.packages
            val candidates = manager.installedApps().filter { it.packageName !in listed }
            _state.update { it.copy(candidates = candidates) }
        }
    }
    // endregion

    // region apps
    /** Runs one change at a time, and tells the user how it went when [block] returns something to say. */
    private fun change(block: () -> String?) {
        viewModelScope.launch {
            work.withLock {
                _state.update { it.copy(busy = true) }
                try {
                    withContext(Dispatchers.IO) { block() }?.let { _messages.send(it) }
                } finally {
                    _state.update { it.copy(busy = false) }
                }
            }
            refresh()
        }
    }

    fun open(target: AppInfo) = change {
        if (manager.launch(app, target.packageName)) null else "Couldn't open ${target.label}"
    }

    fun toggle(target: AppInfo) = change {
        val done = if (target.isFrozen) manager.defrost(target.packageName) else manager.freeze(target.packageName)
        when {
            !done -> "Couldn't ${if (target.isFrozen) "defrost" else "freeze"} ${target.label}"
            target.isFrozen -> "${target.label} is ready to use"
            else -> "${target.label} is frozen"
        }
    }

    fun freezeAll() = change { manager.freezeAll().describe("Frozen") }

    fun defrostAll() = change { manager.defrostAll().describe("Defrosted") }

    fun add(packages: Set<String>) = change { manager.add(packages).describe("Added and frozen") }

    fun remove(target: AppInfo) = change {
        if (manager.remove(target.packageName)) "${target.label} removed from Freezer"
        else "${target.label} is still frozen, so it stays in the list"
    }

    fun removeAll() = change {
        val (gone, stuck) = manager.freezerApps().partition { manager.remove(it.packageName) }
        AppManager.Outcome(gone.size, stuck.size).describe("Removed")
    }

    private fun AppManager.Outcome.describe(verb: String): String? = when {
        failed > 0 -> "$verb $done, but $failed didn't work"
        done > 0 -> "$verb ${apps(done)}"
        else -> null
    }

    fun uninstall(target: AppInfo) { manager.openUninstall(target.packageName) }

    fun showAppInfo(target: AppInfo) { manager.openAppInfo(target.packageName) }

    /** Defrosts everything first. Frozen apps would have no way back once Freezer is gone. */
    fun uninstallFreezer() = change {
        val (_, failed) = manager.defrostAll()
        if (failed > 0) {
            "${apps(failed)} couldn't be defrosted, so Freezer wasn't uninstalled"
        } else {
            manager.releaseDeviceOwner()
            manager.openUninstall(app.packageName)
            null
        }
    }
    // endregion

    // region shortcuts
    fun pin(target: AppInfo) {
        viewModelScope.launch {
            val asked = withContext(Dispatchers.IO) { manager.shortcuts.pin(target, manager.icon(target.packageName)) }
            if (!asked) _messages.send("Your launcher doesn't support shortcuts")
        }
    }

    fun pinAll(freeze: Boolean) {
        val action = if (freeze) ShortcutActivity.FREEZE_ALL else ShortcutActivity.DEFROST_ALL
        if (!manager.shortcuts.pinAction(action)) _messages.trySend("Your launcher doesn't support shortcuts")
    }
    // endregion

    // region settings
    fun update(change: (Settings) -> Settings) {
        val before = store.settings.value.autoFreeze
        store.update(change)
        if (store.settings.value.autoFreeze != before) AutoFreezeService.sync(app)
    }

    fun requestShizuku() = ShizukuUtils.requestPermission()

    fun backup(uri: Uri) = change {
        try {
            val packages = store.packages
            val out = app.contentResolver.openOutputStream(uri, "wt") ?: error("No stream")
            out.use { it.write(writeBackup(packages).toByteArray()) }
            "Saved ${apps(packages.size)}"
        } catch (_: Exception) {
            "Couldn't save the backup"
        }
    }

    fun restore(uri: Uri) = change {
        val packages = try {
            app.contentResolver.openInputStream(uri)?.use { readBackup(it.reader().readText()) }
        } catch (_: Exception) {
            null
        }
        if (packages == null) "That file isn't a Freezer backup"
        else manager.add(packages).describe("Restored") ?: "Nothing new to restore"
    }
    // endregion

    private fun apps(count: Int) = countOf(count, "app")
}

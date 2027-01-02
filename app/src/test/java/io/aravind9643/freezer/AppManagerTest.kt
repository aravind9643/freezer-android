package io.aravind9643.freezer

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import io.aravind9643.freezer.admin.FreezerDeviceAdminReceiver
import io.aravind9643.freezer.data.prefs.SettingsStore
import io.aravind9643.freezer.data.repository.AppManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/** Freezes for real through device owner, the one kind of access Robolectric can stand in for. */
@RunWith(RobolectricTestRunner::class)
class AppManagerTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val dpm = context.getSystemService(DevicePolicyManager::class.java)
    private val store = SettingsStore.get(context)
    private val manager = AppManager(context)

    @Before fun setUp() {
        store.packages = emptySet()
        listOf("com.a", "com.b").forEach { name ->
            shadowOf(context.packageManager).installPackage(
                PackageInfo().apply {
                    packageName = name
                    applicationInfo = ApplicationInfo().apply {
                        packageName = name
                        this.name = name
                        flags = ApplicationInfo.FLAG_INSTALLED
                    }
                },
            )
        }
    }

    private fun becomeOwner() =
        shadowOf(dpm).setDeviceOwner(ComponentName(context, FreezerDeviceAdminReceiver::class.java))

    @Test fun `add freezes, defrost all brings back, remove takes off the list`() {
        becomeOwner()
        assertEquals(AppManager.Outcome(2, 0), manager.add(listOf("com.a", "com.b", "com.missing", "x; id")))
        assertEquals(setOf("com.a", "com.b"), store.packages)
        assertTrue(manager.freezerApps().all { it.isFrozen })
        assertEquals(AppManager.Outcome(2, 0), manager.defrostAll())
        assertEquals(AppManager.Outcome(1, 0), manager.freezeAll { it.packageName == "com.b" })
        assertTrue(manager.remove("com.a"))
        assertFalse(manager.appInfo("com.a")!!.isFrozen)
        assertEquals(setOf("com.b"), store.packages)
    }

    @Test fun `without access nothing changes and a frozen app stays listed`() {
        assertEquals(AppManager.Outcome(0, 1), manager.add(listOf("com.a")))
        context.packageManager.getApplicationInfo("com.a", 0)
        shadowOf(context.packageManager).getInternalMutablePackageInfo("com.a").applicationInfo!!.enabled = false
        assertTrue(manager.appInfo("com.a")!!.isFrozen)
        assertFalse(manager.remove("com.a"))
        assertEquals(setOf("com.a"), store.packages)
    }
}

package io.aravind9643.freezer.utils

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import rikka.shizuku.Shizuku

object ShizukuUtils {
    const val PACKAGE = "moe.shizuku.privileged.api"
    const val REQUEST_CODE = 1001

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun isRunning(): Boolean = try {
        Shizuku.pingBinder()
    } catch (_: Exception) {
        false
    }

    fun isGranted(): Boolean = try {
        isRunning() && !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (_: Exception) {
        false
    }

    fun requestPermission() {
        try {
            if (isRunning()) Shizuku.requestPermission(REQUEST_CODE)
        } catch (e: Exception) {
            Log.w("Freezer", "Shizuku permission request failed", e)
        }
    }

    /** Shizuku 13.1.5 hides newProcess but still ships it. proguard-rules.pro keeps it. */
    private val newProcess by lazy {
        Shizuku::class.java.getDeclaredMethod(
            "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java,
        ).apply { isAccessible = true }
    }

    fun exec(cmd: String): Boolean {
        if (!isGranted()) return false
        return try {
            val process = newProcess.invoke(null, arrayOf("sh", "-c", "$cmd 2>&1"), null, null) as Process
            process.inputStream.use { it.readBytes() }
            process.waitFor() == 0
        } catch (e: Exception) {
            Log.w("Freezer", "Shizuku command failed", e)
            false
        }
    }
}

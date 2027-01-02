package io.aravind9643.freezer.data

import org.json.JSONArray

private val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)*")

/** Package names end up in shell commands, so anything that isn't plainly one is refused. */
fun isPackageName(name: String): Boolean = name.length <= 255 && PACKAGE_NAME.matches(name)

private val CRITICAL = listOf(
    "android",
    "com.android.systemui",
    "com.android.phone",
    "com.android.settings",
    "com.android.vending",
    "com.google.android.gms",
    "com.google.android.gsf",
    "com.android.bluetooth",
    "com.android.nfc",
    "com.android.networkstack",
)

/** Apps the phone may not work properly without. */
fun isCritical(packageName: String): Boolean =
    CRITICAL.any { packageName == it || packageName.startsWith("$it.") }

fun writeBackup(packages: Collection<String>): String = JSONArray(packages.sorted()).toString()

/** Throws [org.json.JSONException] when [text] isn't a Freezer backup. */
fun readBackup(text: String): Set<String> {
    val array = JSONArray(text)
    return (0 until array.length()).map { array.getString(it) }.filter(::isPackageName).toSet()
}

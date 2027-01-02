package io.aravind9643.freezer.data.local

import io.aravind9643.freezer.util.isPackageName
import org.json.JSONArray

fun writeBackup(packages: Collection<String>): String = JSONArray(packages.sorted()).toString()

/** Throws [org.json.JSONException] when [text] isn't a Freezer backup. */
fun readBackup(text: String): Set<String> {
    val array = JSONArray(text)
    return (0 until array.length()).map { array.getString(it) }.filter(::isPackageName).toSet()
}

package io.aravind9643.freezer.utils

object ShellUtils {
    @Volatile private var granted: Boolean? = null

    /** Asking starts `su`, which can prompt the user, so the answer is kept until [recheck]. */
    fun isRootAvailable(recheck: Boolean = false): Boolean {
        granted?.let { if (it || !recheck) return it }
        return execRootCmd("true").also { granted = it }
    }

    fun execRootCmd(cmd: String): Boolean = try {
        val process = ProcessBuilder("su").redirectErrorStream(true).start()
        process.outputStream.bufferedWriter().use { it.write("$cmd\nexit\n") }
        // An unread pipe fills up and blocks the command.
        process.inputStream.use { it.readBytes() }
        process.waitFor() == 0
    } catch (_: Exception) {
        false
    }
}

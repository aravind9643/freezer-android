package io.aravind9643.freezer.data.model

/** The ways Freezer can be allowed to freeze apps, in the order it prefers them. */
enum class AccessMode(val label: String) {
    DeviceOwner("Device owner"),
    Root("Root"),
    Shizuku("Shizuku"),
}

data class Access(
    val deviceOwner: Boolean = false,
    val root: Boolean = false,
    val shizukuInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuGranted: Boolean = false,
) {
    val mode: AccessMode?
        get() = when {
            deviceOwner -> AccessMode.DeviceOwner
            root -> AccessMode.Root
            shizukuGranted -> AccessMode.Shizuku
            else -> null
        }
}

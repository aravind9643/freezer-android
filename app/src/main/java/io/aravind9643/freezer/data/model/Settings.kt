package io.aravind9643.freezer.data.model

/** What a home screen shortcut does. The stored text is what the first builds wrote, so old choices carry over. */
enum class ShortcutTap(val stored: String, val title: String, val detail: String) {
    Open("None", "Tap to open", "Opens the app right away"),
    OpenThenFreeze("Click to open, Double click to freeze", "Tap to open, double-tap to freeze", "Opening waits a moment for a second tap"),
    FreezeThenOpen("Click to freeze, Double click to open", "Tap to freeze, double-tap to open", "Freezing waits a moment for a second tap"),
}

data class Settings(
    val autoFreeze: Boolean = true,
    val delayMs: Long = 5_000,
    val skipCharging: Boolean = false,
    val skipNotifications: Boolean = false,
    val skipForeground: Boolean = false,
    val autoAddShortcut: Boolean = false,
    val shortcutTap: ShortcutTap = ShortcutTap.Open,
    val firstLaunch: Boolean = true,
)

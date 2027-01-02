package io.aravind9643.freezer.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(
    val packageName: String,
    val label: String,
    val isFrozen: Boolean,
    val isSystem: Boolean,
)

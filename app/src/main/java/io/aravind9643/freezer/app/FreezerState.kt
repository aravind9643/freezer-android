package io.aravind9643.freezer.app

import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.data.model.AppInfo

/** What the screens show, from [FreezerViewModel]. */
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

package io.aravind9643.freezer

import android.app.Application
import io.aravind9643.freezer.app.AppGraph
import io.aravind9643.freezer.app.graph

class FreezerApplication : Application() {
    val graph by lazy { AppGraph(this) }
}

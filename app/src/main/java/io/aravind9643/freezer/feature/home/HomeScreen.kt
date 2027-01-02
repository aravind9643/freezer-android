package io.aravind9643.freezer.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.CorePage
import io.aravind9643.core.ui.components.EmptyState
import io.aravind9643.core.ui.components.NoticeCard
import io.aravind9643.core.ui.components.NoticeTone
import io.aravind9643.core.ui.motion.arrive
import io.aravind9643.freezer.app.FreezerState
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.feature.home.components.AppSheet
import io.aravind9643.freezer.feature.home.components.HomeHero
import io.aravind9643.freezer.ui.components.AppTile
import io.aravind9643.freezer.ui.components.plus

class HomeActions(
    val open: (AppInfo) -> Unit = {},
    val toggle: (AppInfo) -> Unit = {},
    val freezeAll: () -> Unit = {},
    val defrostAll: () -> Unit = {},
    val remove: (AppInfo) -> Unit = {},
    val pin: (AppInfo) -> Unit = {},
    val info: (AppInfo) -> Unit = {},
    val uninstall: (AppInfo) -> Unit = {},
    val add: () -> Unit = {},
    val access: () -> Unit = {},
    val settings: () -> Unit = {},
)

private enum class Filter(val label: String) { All("All"), Frozen("Frozen"), Active("Active") }

/** The list of apps in Freezer. [notice] sits on top, for the update card. */
@Composable
fun HomeScreen(state: FreezerState, actions: HomeActions, notice: @Composable () -> Unit = {}) {
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val apps = state.apps

    CorePage(
        "Freezer", onBack = null,
        actions = {
            IconButton(actions.settings, shapes = IconButtonDefaults.shapes()) {
                Icon(Icons.Rounded.Settings, "Settings")
            }
        },
        floatingActionButton = {
            if (!apps.isNullOrEmpty()) {
                ExtendedFloatingActionButton(actions.add) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.size(12.dp))
                    Text("Add apps")
                }
            }
        },
    ) { padding ->
        when {
            apps == null || state.access == null -> Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) {
                LoadingIndicator(Modifier.size(64.dp))
            }
            apps.isEmpty() -> Box(Modifier.padding(padding)) {
                EmptyState(
                    Icons.Rounded.AcUnit, "Nothing in Freezer yet",
                    "Add the apps you rarely use. They stay installed but can't run until you open them.",
                    if (state.ready) "Add apps" else "Set up access", if (state.ready) actions.add else actions.access,
                )
            }
            else -> {
                val shown = when (filter) {
                    Filter.All -> apps
                    Filter.Frozen -> apps.filter { it.isFrozen }
                    Filter.Active -> apps.filter { !it.isFrozen }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(100.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = padding.plus(bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "notice", span = { GridItemSpan(maxLineSpan) }) { notice() }
                    item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                        if (state.ready) {
                            HomeHero(apps, state.busy, actions)
                        } else {
                            NoticeCard(
                                Icons.Rounded.Key, "Freezer needs access",
                                "Set up Shizuku, root or device owner. Until then nothing can be frozen or defrosted.",
                                tone = NoticeTone.Error, action = "Set up access" to actions.access,
                            )
                        }
                    }
                    item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
                        Filters(filter) { filter = it }
                    }
                    if (shown.isEmpty()) item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                        if (filter == Filter.Frozen) {
                            EmptyState(Icons.Rounded.WbSunny, "Nothing is frozen right now", "Freeze an app from its tile, or all of them at once.", fill = false)
                        } else {
                            EmptyState(Icons.Rounded.AcUnit, "Everything is frozen", "Tap an app to defrost and open it.", fill = false)
                        }
                    }
                    itemsIndexed(shown, key = { _, app -> app.packageName }) { index, app ->
                        AppTile(app, { actions.open(app) }, { selected = app.packageName }, Modifier.animateItem().arrive(index))
                    }
                }
            }
        }
    }

    apps?.find { it.packageName == selected }?.let { app -> AppSheet(app, actions) { selected = null } }
}

@Composable
private fun Filters(selected: Filter, onSelect: (Filter) -> Unit) {
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Filter.entries.forEach { filter ->
            ToggleButton(filter == selected, { onSelect(filter) }) { Text(filter.label) }
        }
    }
}

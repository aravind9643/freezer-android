package io.aravind9643.freezer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.aravind9643.freezer.model.AppInfo
import io.aravind9643.freezer.ui.components.AppIcon
import io.aravind9643.freezer.ui.components.Emblem
import io.aravind9643.freezer.ui.components.Group
import io.aravind9643.freezer.ui.components.plus
import io.aravind9643.freezer.viewmodel.FreezerState
import io.aravind9643.core.ui.components.ActionRow
import io.aravind9643.core.ui.components.CoreTopBar
import io.aravind9643.core.ui.components.EmptyState
import io.aravind9643.core.ui.motion.IconSwap
import kotlinx.coroutines.launch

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

@Composable
fun HomeScreen(state: FreezerState, actions: HomeActions) {
    val scroll = TopAppBarDefaults.pinnedScrollBehavior()
    var filter by rememberSaveable { mutableStateOf(Filter.All) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val apps = state.apps

    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            CoreTopBar("Freezer", scroll) {
                IconButton(actions.settings, shapes = IconButtonDefaults.shapes()) {
                    Icon(Icons.Rounded.Settings, "Settings")
                }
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
            apps.isEmpty() -> Empty(state.ready, actions, Modifier.padding(padding))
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
                    item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                        if (state.ready) Hero(apps, state.busy, actions) else NoAccess(actions.access)
                    }
                    item(key = "filter", span = { GridItemSpan(maxLineSpan) }) {
                        Filters(filter, { filter = it })
                    }
                    if (shown.isEmpty()) item(key = "none", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            if (filter == Filter.Frozen) "Nothing is frozen right now" else "Everything is frozen",
                            Modifier.fillMaxWidth().padding(32.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    items(shown, key = { it.packageName }) { app ->
                        AppTile(app, { actions.open(app) }, { selected = app.packageName }, Modifier.animateItem())
                    }
                }
            }
        }
    }

    apps?.find { it.packageName == selected }?.let { app -> AppSheet(app, actions) { selected = null } }
}

@Composable
private fun Hero(apps: List<AppInfo>, busy: Boolean, actions: HomeActions) {
    val frozen = apps.count { it.isFrozen }
    val active = apps.size - frozen
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$frozen frozen", style = MaterialTheme.typography.displaySmallEmphasized)
                    Text(
                        when (active) {
                            0 -> "Nothing in here can run in the background"
                            1 -> "1 app can still run in the background"
                            else -> "$active apps can still run in the background"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Spacer(Modifier.size(16.dp))
                Box(Modifier.size(72.dp), Alignment.Center) {
                    if (busy) LoadingIndicator(Modifier.size(72.dp), MaterialTheme.colorScheme.primary)
                    else Emblem(Icons.Rounded.AcUnit, MaterialShapes.Cookie6Sided.toShape(), 72.dp)
                }
            }
            Spacer(Modifier.height(20.dp))
            // Large text leaves no room for both side by side.
            val perRow = if (LocalDensity.current.fontScale > 1.3f) 1 else 2
            FlowRow(maxItemsInEachRow = perRow, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (active > 0) {
                    Button(
                        actions.freezeAll, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp), enabled = !busy,
                    ) {
                        Icon(Icons.Rounded.AcUnit, null, Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Freeze all", maxLines = 1)
                    }
                }
                if (frozen > 0) {
                    OutlinedButton(
                        actions.defrostAll, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp), enabled = !busy,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    ) {
                        Icon(Icons.Rounded.WbSunny, null, Modifier.size(20.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Defrost all", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun NoAccess(onSetUp: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(Modifier.padding(24.dp)) {
            Text("Freezer needs access", style = MaterialTheme.typography.headlineSmallEmphasized)
            Spacer(Modifier.height(4.dp))
            Text(
                "Set up Shizuku, root or device owner. Until then nothing can be frozen or defrosted.",
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onSetUp, ButtonDefaults.shapes(), Modifier.heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError),
            ) { Text("Set up access") }
        }
    }
}

@Composable
private fun Filters(selected: Filter, onSelect: (Filter) -> Unit) {
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Filter.entries.forEach { filter ->
            ToggleButton(filter == selected, { onSelect(filter) }) { Text(filter.label) }
        }
    }
}

@Composable
private fun AppTile(app: AppInfo, onOpen: () -> Unit, onMore: () -> Unit, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    val state = if (app.isFrozen) "Frozen" else "Active"
    Surface(
        modifier.fillMaxWidth().clip(MaterialTheme.shapes.large)
            .combinedClickable(onClickLabel = "Open", onLongClickLabel = "More options", onLongClick = onMore, onClick = onOpen)
            .semantics(mergeDescendants = true) { stateDescription = state },
        shape = MaterialTheme.shapes.large,
        color = if (app.isFrozen) scheme.surfaceContainerLow else scheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box {
                AppIcon(app, size = 52.dp)
                if (app.isFrozen) {
                    Emblem(
                        Icons.Rounded.AcUnit, MaterialShapes.Cookie6Sided.toShape(), 24.dp,
                        modifier = Modifier.align(Alignment.BottomEnd).offset(6.dp, 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                app.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (app.isFrozen) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun Empty(ready: Boolean, actions: HomeActions, modifier: Modifier) {
    Box(modifier) {
        EmptyState(
            Icons.Rounded.AcUnit, "Nothing in Freezer yet",
            "Add the apps you rarely use. They stay installed but can't run until you open them.",
            if (ready) "Add apps" else "Set up access", if (ready) actions.add else actions.access,
        )
    }
}

@Composable
private fun AppSheet(app: AppInfo, actions: HomeActions, onClose: () -> Unit) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    fun then(action: (AppInfo) -> Unit) {
        scope.launch { sheet.hide() }.invokeOnCompletion {
            onClose()
            action(app)
        }
    }
    ModalBottomSheet(onClose, sheetState = sheet) { AppSheetContent(app, actions, ::then) }
}

@Composable
internal fun AppSheetContent(app: AppInfo, actions: HomeActions, then: ((AppInfo) -> Unit) -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app, size = 56.dp, frosted = false)
            Spacer(Modifier.size(16.dp))
            Column {
                Text(app.label, style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    if (app.isFrozen) "Frozen" else "Active",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ then(actions.toggle) }, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp)) {
                IconSwap(if (app.isFrozen) Icons.Rounded.WbSunny else Icons.Rounded.AcUnit, null, Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(if (app.isFrozen) "Defrost" else "Freeze")
            }
            FilledTonalButton({ then(actions.open) }, ButtonDefaults.shapes(), Modifier.weight(1f).heightIn(min = 56.dp)) {
                Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text("Open")
            }
        }
        Group {
            ActionRow(Icons.AutoMirrored.Rounded.AddToHomeScreen, "Add to home screen", 0, 4) { then(actions.pin) }
            ActionRow(Icons.Rounded.Info, "App info", 1, 4) { then(actions.info) }
            ActionRow(Icons.Rounded.RemoveCircleOutline, "Remove from Freezer", 2, 4) { then(actions.remove) }
            ActionRow(
                Icons.Rounded.DeleteOutline, "Uninstall", 3, 4, titleColor = MaterialTheme.colorScheme.error,
                leading = { Icon(Icons.Rounded.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
            ) { then(actions.uninstall) }
        }
    }
}

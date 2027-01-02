package io.aravind9643.freezer.feature.add

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.ConfirmDialog
import io.aravind9643.core.ui.components.CoreTopBar
import io.aravind9643.core.ui.components.EmptyState
import io.aravind9643.core.ui.components.SearchBox
import io.aravind9643.core.ui.components.rowColors
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.ui.components.FrostIcon
import io.aravind9643.freezer.util.isCritical

@Composable
fun AddAppsScreen(candidates: List<AppInfo>?, onBack: () -> Unit, onAdd: (Set<String>) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var system by rememberSaveable { mutableStateOf(false) }
    var chosen by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var confirm by rememberSaveable { mutableStateOf(false) }

    val background = MaterialTheme.colorScheme.surface
    Scaffold(
        topBar = {
            Column(Modifier.background(background)) {
                CoreTopBar("Add apps", onBack = onBack)
                SearchBox(query, { query = it }, "Search apps", Modifier.padding(horizontal = 16.dp))
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleButton(!system, { system = false }) { Text("Your apps") }
                    ToggleButton(system, { system = true }) { Text("System apps") }
                }
            }
        },
        bottomBar = {
            if (chosen.isNotEmpty()) Surface(color = background) {
                Button(
                    { if (chosen.any(::isCritical)) confirm = true else onAdd(chosen.toSet()) },
                    ButtonDefaults.shapes(),
                    Modifier.navigationBarsPadding().imePadding().padding(16.dp).fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(if (chosen.size == 1) "Freeze 1 app" else "Freeze ${chosen.size} apps") }
            }
        },
    ) { padding ->
        if (candidates == null) {
            Box(Modifier.fillMaxSize().padding(padding), Alignment.Center) { LoadingIndicator(Modifier.size(64.dp)) }
            return@Scaffold
        }
        val shown = remember(candidates, query, system) {
            val text = query.trim()
            candidates.filter {
                it.isSystem == system && (it.label.contains(text, true) || it.packageName.contains(text, true))
            }
        }
        if (shown.isEmpty()) {
            Box(Modifier.padding(padding)) {
                if (query.isBlank()) EmptyState(Icons.Rounded.AcUnit, "All added", "Every app here is already in Freezer")
                else EmptyState(Icons.Rounded.SearchOff, "No matches", "No apps match “${query.trim()}”")
            }
            return@Scaffold
        }
        Box(Modifier.fillMaxSize().padding(padding), Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                itemsIndexed(shown, key = { _, app -> app.packageName }) { index, app ->
                    val checked = app.packageName in chosen
                    val critical = isCritical(app.packageName)
                    SegmentedListItem(
                        checked = checked,
                        onCheckedChange = { chosen = if (it) chosen + app.packageName else chosen - app.packageName },
                        shapes = ListItemDefaults.segmentedShapes(index, shown.size),
                        leadingContent = { FrostIcon(app, size = 40.dp) },
                        trailingContent = { Checkbox(checked, null) },
                        supportingContent = {
                            Text(
                                when {
                                    critical -> "Your phone may need this"
                                    app.isFrozen -> "Already disabled"
                                    else -> app.packageName
                                },
                                color = if (critical) MaterialTheme.colorScheme.error else Color.Unspecified,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = rowColors(),
                    ) { Text(app.label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }
    }

    if (confirm) {
        val names = candidates.orEmpty().filter { it.packageName in chosen && isCritical(it.packageName) }.joinToString { it.label }
        ConfirmDialog(
            "Freeze system apps?", "Your phone may stop working properly without $names.", "Freeze anyway", { confirm = false },
            icon = Icons.Rounded.Warning, destructive = true,
        ) { onAdd(chosen.toSet()) }
    }
}

package io.aravind9643.freezer.feature.intro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.aravind9643.core.ui.components.ActionRow
import io.aravind9643.core.ui.intro.Intro
import io.aravind9643.core.ui.intro.IntroPage
import io.aravind9643.freezer.data.model.Access
import io.aravind9643.freezer.data.model.AppInfo
import io.aravind9643.freezer.ui.components.AppTile

/**
 * The tour Freezer opens with the first time, and again from Settings. It ends by leading into access, the one thing
 * Freezer can't work without: [onSetUp] finishes it and opens the access screen.
 */
@Composable
fun IntroScreen(access: Access?, onFinish: () -> Unit, onSetUp: () -> Unit) {
    val ready = access?.mode != null
    Intro(
        listOf(
            IntroPage(
                "Put apps on ice",
                "Freeze the apps you rarely use. They stay installed, but can't run, notify you or use battery. Tap the app above to try it.",
                visual = { FreezeDemo() },
            ),
            IntroPage(
                "Open them as usual",
                "Tap a frozen app and it opens. When the screen turns off, it freezes again by itself.",
                Icons.Rounded.Bedtime,
            ),
            IntroPage(
                "Hold for more",
                "Hold an app to put it on your home screen, see its details or take it out of Freezer. Settings can lock Freezer too.",
                Icons.Rounded.TouchApp,
            ),
            IntroPage(
                "One thing to set up",
                "Android only lets trusted tools disable apps. Freezer works through Shizuku, root or device owner.",
                Icons.Rounded.Key,
                content = {
                    if (ready) {
                        ActionRow(Icons.Rounded.Check, "Access is set up", 0, 1, subtitle = "Working through ${access.mode?.label}", onClick = onFinish)
                    } else {
                        ActionRow(Icons.Rounded.Key, "Set up access", 0, 1, subtitle = "Choose Shizuku, root or device owner", onClick = onSetUp)
                    }
                },
            ),
        ),
        onFinish = onFinish,
        finishLabel = if (ready) "Get started" else "Later",
    )
}

/** A real app tile that freezes and thaws as it is tapped, with a word on what just happened. */
@Composable
private fun FreezeDemo() {
    val context = LocalContext.current
    var frozen by rememberSaveable { mutableStateOf(false) }
    // Freezer's own icon stands in for an app, so the demo needs nothing installed.
    val app = AppInfo(context.packageName, "Try me", frozen, false)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row { AppTile(app, { frozen = !frozen }, { frozen = !frozen }, Modifier.width(140.dp), openLabel = if (frozen) "Defrost" else "Freeze") }
        Text(
            if (frozen) "Frozen: it can't run until you open it" else "Active: it can run in the background",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

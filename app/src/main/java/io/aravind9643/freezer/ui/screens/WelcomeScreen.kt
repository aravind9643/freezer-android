package io.aravind9643.freezer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.aravind9643.freezer.ui.components.Emblem
import kotlinx.coroutines.launch

private class Step(val title: String, val text: String, val icon: ImageVector)

private val STEPS = listOf(
    Step("Put apps on ice", "Freeze the apps you rarely use. They stay installed, but can't run, notify you or use battery.", Icons.Rounded.AcUnit),
    Step("Open them as usual", "Tap a frozen app and it opens. When the screen turns off, it freezes again by itself.", Icons.Rounded.Bedtime),
    Step("One thing to set up", "Android only lets trusted tools disable apps. Freezer works through Shizuku, root or device owner. You choose next.", Icons.Rounded.Key),
)

@Composable
fun WelcomeScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { STEPS.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == STEPS.lastIndex
    fun show(page: Int) { scope.launch { pager.animateScrollToPage(page) } }
    BackHandler(pager.currentPage > 0) { show(pager.currentPage - 1) }

    Scaffold(
        bottomBar = {
            Column(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Dots(pager.currentPage)
                Spacer(Modifier.height(24.dp))
                Button(
                    { if (last) onDone() else show(pager.currentPage + 1) },
                    ButtonDefaults.shapes(),
                    Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(if (last) "Get started" else "Next") }
                TextButton(onDone, ButtonDefaults.shapes(), Modifier.heightIn(min = 48.dp), enabled = !last) {
                    Text(if (last) "" else "Skip")
                }
            }
        },
    ) { padding ->
        HorizontalPager(pager, Modifier.fillMaxSize().padding(padding)) { page ->
            val step = STEPS[page]
            val (shape, container, content) = look(page)
            Box(Modifier.fillMaxSize(), Alignment.Center) {
                Column(
                    Modifier.widthIn(max = 480.dp).verticalScroll(rememberScrollState()).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Emblem(step.icon, shape, 208.dp, container, content)
                    Spacer(Modifier.height(48.dp))
                    Text(step.title, style = MaterialTheme.typography.displaySmallEmphasized, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        step.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun look(page: Int): Triple<Shape, Color, Color> {
    val scheme = MaterialTheme.colorScheme
    return when (page) {
        0 -> Triple(MaterialShapes.Cookie12Sided.toShape(), scheme.primaryContainer, scheme.onPrimaryContainer)
        1 -> Triple(MaterialShapes.Sunny.toShape(), scheme.tertiaryContainer, scheme.onTertiaryContainer)
        else -> Triple(MaterialShapes.Cookie6Sided.toShape(), scheme.secondaryContainer, scheme.onSecondaryContainer)
    }
}

@Composable
private fun Dots(current: Int) {
    Row(
        Modifier.semantics { contentDescription = "Page ${current + 1} of ${STEPS.size}" },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        STEPS.indices.forEach { index ->
            Surface(
                Modifier.height(8.dp).width(if (index == current) 32.dp else 8.dp),
                CircleShape,
                if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ) {}
        }
    }
}

package com.sennagiapp.mgaide.ui.mine

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import android.graphics.Point
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.padding
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.CopyOnWriteArrayList
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MineWidgetEditorTest {
    private val automation get() = InstrumentationRegistry.getInstrumentation().uiAutomation

    // The animated sheet has its own window. Use the visible Android accessibility tree.
    private fun center(label: String): Point? {
        fun find(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null) return null
            if (node.isVisibleToUser && (node.text?.toString() == label || node.contentDescription?.toString() == label)) return node
            for (index in 0 until node.childCount) {
                find(node.getChild(index))?.let { return it }
            }
            return null
        }
        val node = find(automation.rootInActiveWindow) ?: return null
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        return if (bounds.isEmpty) null else Point(bounds.centerX(), bounds.centerY())
    }

    private fun await(description: String, ready: () -> Boolean) {
        val deadline = SystemClock.elapsedRealtime() + 15_000
        while (!ready()) {
            check(SystemClock.elapsedRealtime() < deadline) { description }
            SystemClock.sleep(80)
        }
    }

    private fun position(label: String): Point {
        await("Missing label: $label") { center(label) != null }
        return checkNotNull(center(label))
    }

    private fun input(command: String) {
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand("input $command")).use { it.readBytes() }
    }

    private fun tap(label: String) {
        val p = position(label)
        input("tap ${p.x} ${p.y}")
    }

    @Test fun draggingSavesOrderAndReopeningRestoresIt() {
        val saved = AtomicReference(listOf(0, 1))
        val visible = mutableStateOf(true)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    MGAideTheme {
                        if (visible.value) {
                            val cells: List<@Composable () -> Unit> = listOf(
                                { Box(Modifier.fillMaxSize()) { BasicText("first cell") } },
                                { Box(Modifier.fillMaxSize()) { BasicText("second cell") } },
                            )
                            Box(Modifier.padding(top = 64.dp)) {
                                MineAdaptiveWidgetGrid(
                                    availableWidth = 400.dp, cells = cells, cellIds = listOf("a", "b"),
                                    persistKey = "editor-test", readOrder = { saved.get() }, writeOrder = saved::set,
                                    editing = true,
                                )
                            }
                        }
                    }
                }
            }
            val from = position("first cell")
            val to = position("second cell")
            input("draganddrop ${from.x} ${from.y} ${to.x} ${to.y} 650")
            await("Drag did not persist the new order") { saved.get() == listOf(1, 0) }
            scenario.onActivity { visible.value = false }
            await("Grid did not leave composition") { center("first cell") == null }
            scenario.onActivity { visible.value = true }
            assertTrue(position("second cell").x < position("first cell").x)
        }
    }

    @Test fun choosingWidgetNotifiesHostOnlyAfterAdding() {
        val added = CopyOnWriteArrayList<String>()
        lateinit var host: ComponentActivity
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                host = activity
                activity.setContent {
                    MGAideTheme {
                        MineWidgetAddSheet(show = true, onDismiss = {}, onWidgetAdded = { added += it.id })
                    }
                }
            }
            try {
                tap("全部")
                position("返回")
                // The preview has a transparent touch layer. Its caption is below the card.
                val caption = position("音频 · 听歌记录")
                val density = host.resources.displayMetrics.density
                val cardY = caption.y - (64 * density).toInt()
                await("Category transition did not expose the preview") {
                    val point = center("音频 · 听歌记录")
                    point != null && point.x <= host.resources.displayMetrics.widthPixels / 2
                }
                val point = position("音频 · 听歌记录")
                input("tap ${point.x} $cardY")
                position("添加到组件")
                assertTrue(added.isEmpty())
                tap("添加到组件")
                await("Missing addition callback") { added.isNotEmpty() }
                assertEquals(listOf("history"), added.toList())
            } finally {
                // Dismiss the animated dialog before ActivityScenario waits for an idle main queue.
                InstrumentationRegistry.getInstrumentation().runOnMainSync {
                    host.setContentView(android.view.View(host))
                }
            }
        }
    }
}

package io.antigravity.zhhelper.service

import android.content.Context
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ApplicationProvider
import io.antigravity.zhhelper.engine.DictionaryLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NodeTreeScannerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val engine = DictionaryLoader.loadEngine(context)

    @Test
    fun scansAntigravityTreeAndIsolatesNonUiContent() {
        val root = createNode(
            text = null,
            bounds = Rect(0, 0, 1080, 2400),
            className = "android.widget.FrameLayout"
        )

        val header = createNode("Remote Agents", Rect(40, 120, 420, 190))
        val approveBtn = createNode("Approve", Rect(600, 1800, 960, 1900))
        val dupApproveBtn = createNode("Approve", Rect(600, 1800, 960, 1900))
        val dynamicBadge = createNode("3 files changed", Rect(40, 220, 380, 280))
        val iconWithDesc = createNode(
            text = null,
            bounds = Rect(920, 120, 1020, 200),
            contentDescription = "Scan QR code"
        )
        val invisibleNode = createNode("Settings", Rect(40, 300, 300, 360), visible = false)
        val editText = createNode(
            text = "Approve",
            bounds = Rect(40, 2000, 900, 2120),
            className = "android.widget.EditText",
            editable = true
        )
        val diffViewer = createNode(
            text = "Approve",
            bounds = Rect(40, 400, 1000, 900),
            viewId = "com.google.android.apps.antigravity:id/diff_viewer"
        )
        val aiChatBody = createNode(
            text = "I have refactored the repository and verified all integration tests pass on Android 14 devices.",
            bounds = Rect(40, 950, 1000, 1150)
        )
        val unknownButton = createNode("Launch Canary Preview", Rect(40, 1200, 500, 1280))

        addChildren(
            root,
            header,
            approveBtn,
            dupApproveBtn,
            dynamicBadge,
            iconWithDesc,
            invisibleNode,
            editText,
            diffViewer,
            aiChatBody,
            unknownButton
        )

        val collected = mutableListOf<String>()
        val labels = NodeTreeScanner.scan(
            root = root,
            targetPackage = AntigravityAccessibilityService.TARGET_PACKAGE,
            engine = engine,
            collectUntranslated = true,
            onUntranslatedCandidate = { collected.add(it) }
        )

        val translatedBySource = labels.associate { it.sourceText to it.translatedText }
        assertEquals(4, labels.size)
        assertEquals("云端智能体", translatedBySource["Remote Agents"])
        assertEquals("批准", translatedBySource["Approve"])
        assertEquals("3 个文件已更改", translatedBySource["3 files changed"])
        assertEquals("扫描二维码", translatedBySource["Scan QR code"])

        assertEquals(listOf("Launch Canary Preview"), collected)
    }

    @Test
    fun ignoresOtherPackages() {
        val foreignRoot = createNode(
            text = "Settings",
            bounds = Rect(40, 120, 300, 180),
            pkg = "com.android.settings"
        )

        val labels = NodeTreeScanner.scan(
            root = foreignRoot,
            targetPackage = AntigravityAccessibilityService.TARGET_PACKAGE,
            engine = engine,
            collectUntranslated = true
        )

        assertTrue(labels.isEmpty())
    }

    private fun createNode(
        text: String?,
        bounds: Rect,
        pkg: String = AntigravityAccessibilityService.TARGET_PACKAGE,
        className: String = "android.widget.TextView",
        contentDescription: String? = null,
        viewId: String? = null,
        visible: Boolean = true,
        editable: Boolean = false
    ): AccessibilityNodeInfo {
        val node = AccessibilityNodeInfo()
        node.packageName = pkg
        node.className = className
        node.text = text
        node.contentDescription = contentDescription
        node.viewIdResourceName = viewId
        node.isVisibleToUser = visible
        node.isEditable = editable
        @Suppress("DEPRECATION")
        node.setBoundsInScreen(bounds)
        return node
    }

    private fun addChildren(parent: AccessibilityNodeInfo, vararg children: AccessibilityNodeInfo) {
        val shadow = shadowOf(parent)
        for (child in children) {
            shadow.addChild(child)
        }
    }
}

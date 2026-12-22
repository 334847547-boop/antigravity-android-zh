package io.antigravity.zhhelper.service

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import io.antigravity.zhhelper.engine.ContentGuard
import io.antigravity.zhhelper.engine.TranslationEngine

/**
 * Traverses an Android AccessibilityNodeInfo hierarchy for the target app,
 * isolates safe UI text nodes, translates them offline, and deduplicates bounds.
 */
object NodeTreeScanner {

    private const val MAX_TREE_DEPTH = 32
    private const val MAX_VISITED_NODES = 400
    private const val MIN_NODE_WIDTH_PX = 16
    private const val MIN_NODE_HEIGHT_PX = 12

    fun scan(
        root: AccessibilityNodeInfo?,
        targetPackage: String,
        engine: TranslationEngine,
        collectUntranslated: Boolean,
        onUntranslatedCandidate: (String) -> Unit = {}
    ): List<OverlayLabel> {
        if (root == null) return emptyList()
        if (root.packageName?.toString() != targetPackage) return emptyList()

        val labels = ArrayList<OverlayLabel>(32)
        val seenRectKeys = HashSet<String>(64)
        var visitedCount = 0

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > MAX_TREE_DEPTH || visitedCount >= MAX_VISITED_NODES) return
            visitedCount++

            if (!node.isVisibleToUser) return
            if (node.isEditable) return

            val className = node.className?.toString()
            if (ContentGuard.isBlockedClassName(className)) return
            if (ContentGuard.isBlockedViewId(node.viewIdResourceName)) return

            val rawText = node.text?.toString()?.takeIf { it.isNotBlank() }
                ?: node.contentDescription?.toString()?.takeIf { it.isNotBlank() && node.childCount == 0 }

            if (rawText != null) {
                val rect = Rect()
                node.getBoundsInScreen(rect)
                if (rect.width() >= MIN_NODE_WIDTH_PX && rect.height() >= MIN_NODE_HEIGHT_PX) {
                    val translated = engine.translateOrNull(rawText)
                    if (translated != null) {
                        val key = "${rect.left},${rect.top},${rect.right},${rect.bottom}"
                        if (seenRectKeys.add(key)) {
                            labels.add(
                                OverlayLabel(
                                    sourceText = rawText,
                                    translatedText = translated,
                                    screenBounds = rect
                                )
                            )
                        }
                    } else if (collectUntranslated && ContentGuard.isSafeUiCandidate(rawText)) {
                        onUntranslatedCandidate(rawText)
                    }
                }
            }

            val childCount = node.childCount
            for (i in 0 until childCount) {
                if (visitedCount >= MAX_VISITED_NODES) break
                traverse(node.getChild(i), depth + 1)
            }
        }

        traverse(root, 0)
        return labels
    }
}

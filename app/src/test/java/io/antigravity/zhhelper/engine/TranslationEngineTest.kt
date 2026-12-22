package io.antigravity.zhhelper.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TranslationEngineTest {

    private val engine = TranslationEngine(
        staticDictionary = mapOf(
            "Review Changes" to "查看更改",
            "Remote Agents" to "云端智能体",
            "Approve" to "批准"
        ),
        dynamicRules = listOf(
            DynamicRule(Regex("^(\\d+)\\s+files?\\s+changed$"), "$1 个文件已更改"),
            DynamicRule(Regex("^Step\\s+(\\d+)\\s+of\\s+(\\d+)$"), "第 $1 / $2 步"),
            DynamicRule(Regex("^(\\d+)\\s*m\\s+ago$"), "$1 分钟前")
        ),
        customOverrides = mapOf(
            "Approve" to "同意执行",
            "Remote Agents" to ""
        )
    )

    @Test
    fun translatesExactAndNormalizedStaticStrings() {
        assertEquals("查看更改", engine.translateOrNull("Review Changes"))
        assertEquals("查看更改", engine.translateOrNull("  review   changes  "))
    }

    @Test
    fun respectsCustomOverridesAndOptOuts() {
        assertEquals("同意执行", engine.translateOrNull("Approve"))
        assertNull(engine.translateOrNull("Remote Agents"))
    }

    @Test
    fun appliesDynamicRules() {
        assertEquals("3 个文件已更改", engine.translateOrNull("3 files changed"))
        assertEquals("1 个文件已更改", engine.translateOrNull("1 file changed"))
        assertEquals("第 2 / 5 步", engine.translateOrNull("Step 2 of 5"))
        assertEquals("12 分钟前", engine.translateOrNull("12m ago"))
    }

    @Test
    fun returnsNullForBlockedOrUnknownStrings() {
        assertNull(engine.translateOrNull("git status"))
        assertNull(engine.translateOrNull("Unknown Button"))
    }
}

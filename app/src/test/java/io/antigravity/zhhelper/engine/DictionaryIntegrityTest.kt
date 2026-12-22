package io.antigravity.zhhelper.engine

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DictionaryIntegrityTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        DictionaryLoader.getCustomOverrideFile(context).delete()
    }

    @After
    fun tearDown() {
        DictionaryLoader.getCustomOverrideFile(context).delete()
    }

    @Test
    fun allBundledStaticEntriesPassContentGuardAndResolve() {
        val raw = context.assets.open("dictionaries/zh_cn.json").bufferedReader().use { it.readText() }
        val json = JSONObject(raw)
        val engine = DictionaryLoader.loadEngine(context)

        assertTrue("Dictionary should have at least 80 entries", engine.staticEntryCount >= 80)

        val lowerSeen = HashMap<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val expected = json.getString(key)

            assertTrue("Key '$key' must have non-blank translation", expected.isNotBlank())
            assertTrue("Key '$key' was unexpectedly rejected by ContentGuard", ContentGuard.isSafeUiCandidate(key))
            assertEquals("Key '$key' failed exact translation lookup", expected, engine.translateOrNull(key))

            val lower = key.trim().lowercase()
            val prev = lowerSeen.putIfAbsent(lower, expected)
            if (prev != null) {
                assertEquals("Conflicting case-insensitive translation for '$key'", prev, expected)
            }
        }
    }

    @Test
    fun allBundledDynamicRulesCompileAndTranslateSamples() {
        val raw = context.assets.open("dictionaries/dynamic_rules.json").bufferedReader().use { it.readText() }
        val array = JSONArray(raw)
        val engine = DictionaryLoader.loadEngine(context)

        assertEquals(array.length(), engine.dynamicRuleCount)
        assertEquals("4 个文件已更改", engine.translateOrNull("4 files changed"))
        assertEquals("已完成 3 步", engine.translateOrNull("3 steps completed"))
        assertEquals("第 2 / 6 步", engine.translateOrNull("Step 2 of 6"))
        assertEquals("15 分钟前", engine.translateOrNull("15m ago"))
        assertEquals("已连接 · 直连", engine.translateOrNull("Connected · Direct"))
        assertEquals("允许 git push？", engine.translateOrNull("Allow git push?"))
        assertEquals("2 个运行中", engine.translateOrNull("2 active"))
    }

    @Test
    fun customOverridesPersistAndSupportOptOut() {
        DictionaryLoader.saveCustomOverride(context, "Approve", "立即批准")
        DictionaryLoader.saveCustomOverride(context, "Terminal", "")

        val reloaded = DictionaryLoader.loadEngine(context)
        assertEquals(2, reloaded.customEntryCount)
        assertEquals("立即批准", reloaded.translateOrNull("Approve"))
        assertNull("Empty override should exempt English term", reloaded.translateOrNull("Terminal"))
        assertNotNull(reloaded.translateOrNull("Settings"))
    }
}

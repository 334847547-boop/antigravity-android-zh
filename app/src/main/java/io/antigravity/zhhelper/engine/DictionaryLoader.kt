package io.antigravity.zhhelper.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Loads bundled offline dictionaries from assets and optional user overrides from internal storage.
 */
object DictionaryLoader {

    private const val STATIC_ASSET_PATH = "dictionaries/zh_cn.json"
    private const val RULES_ASSET_PATH = "dictionaries/dynamic_rules.json"
    private const val CUSTOM_OVERRIDE_FILE = "custom_dict.json"

    fun loadEngine(context: Context): TranslationEngine {
        val staticDict = loadStaticMap(context)
        val rules = loadDynamicRules(context)
        val overrides = loadCustomOverrides(context)
        return TranslationEngine(
            staticDictionary = staticDict,
            dynamicRules = rules,
            customOverrides = overrides
        )
    }

    fun getCustomOverrideFile(context: Context): File {
        return File(context.filesDir, CUSTOM_OVERRIDE_FILE)
    }

    fun saveCustomOverride(context: Context, sourceText: String, translatedText: String) {
        val file = getCustomOverrideFile(context)
        val json = if (file.exists()) {
            runCatching { JSONObject(file.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
        } else {
            JSONObject()
        }
        json.put(sourceText.trim(), translatedText.trim())
        file.writeText(json.toString(2), Charsets.UTF_8)
    }

    private fun loadStaticMap(context: Context): Map<String, String> {
        return runCatching {
            val raw = context.assets.open(STATIC_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            parseStringMap(raw)
        }.getOrDefault(emptyMap())
    }

    private fun loadDynamicRules(context: Context): List<DynamicRule> {
        return runCatching {
            val raw = context.assets.open(RULES_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val pattern = item.optString("pattern").takeIf { it.isNotBlank() } ?: continue
                    val replacement = item.optString("replacement")
                    runCatching { Regex(pattern) }.getOrNull()?.let { regex ->
                        add(DynamicRule(regex = regex, replacement = replacement))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun loadCustomOverrides(context: Context): Map<String, String> {
        val file = getCustomOverrideFile(context)
        if (!file.exists()) return emptyMap()
        return runCatching {
            parseStringMap(file.readText(Charsets.UTF_8))
        }.getOrDefault(emptyMap())
    }

    private fun parseStringMap(jsonText: String): Map<String, String> {
        val obj = JSONObject(jsonText)
        val map = LinkedHashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = obj.optString(key, "")
        }
        return map
    }
}

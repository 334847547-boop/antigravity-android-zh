package io.antigravity.zhhelper.data

import org.json.JSONObject
import java.util.Collections

/**
 * In-memory opt-in collector for short untranslated UI strings encountered in Antigravity.
 * Disabled by default; never persists or transmits user conversations.
 */
object UntranslatedCollector {

    private const val MAX_COLLECTED_ENTRIES = 300
    private const val MAX_COLLECTED_LENGTH = 56

    private val entries: MutableSet<String> = Collections.synchronizedSet(LinkedHashSet())

    fun record(candidate: String) {
        val cleaned = candidate.trim()
        if (cleaned.length !in 2..MAX_COLLECTED_LENGTH) return
        synchronized(entries) {
            if (entries.size < MAX_COLLECTED_ENTRIES) {
                entries.add(cleaned)
            }
        }
    }

    fun snapshot(): List<String> {
        synchronized(entries) {
            return entries.toList()
        }
    }

    fun count(): Int = synchronized(entries) { entries.size }

    fun clear() {
        synchronized(entries) {
            entries.clear()
        }
    }

    fun exportAsJsonTemplate(): String {
        val json = JSONObject()
        for (term in snapshot()) {
            json.put(term, "")
        }
        return json.toString(2)
    }
}

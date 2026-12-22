package io.antigravity.zhhelper.engine

/**
 * Offline UI translation engine combining:
 * 1. User custom overrides (highest priority)
 * 2. Bundled exact static dictionary (O(1) lookup)
 * 3. Case-normalized static lookup
 * 4. Parameterized dynamic regex rules
 */
class TranslationEngine(
    private val staticDictionary: Map<String, String>,
    private val dynamicRules: List<DynamicRule>,
    private val customOverrides: Map<String, String> = emptyMap()
) {
    private val lowerCaseIndex: Map<String, String> = buildMap(staticDictionary.size) {
        for ((k, v) in staticDictionary) {
            putIfAbsent(k.trim().lowercase(), v)
        }
    }

    private val customLowerCaseIndex: Map<String, String> = buildMap(customOverrides.size) {
        for ((k, v) in customOverrides) {
            putIfAbsent(k.trim().lowercase(), v)
        }
    }

    val staticEntryCount: Int
        get() = staticDictionary.size

    val dynamicRuleCount: Int
        get() = dynamicRules.size

    val customEntryCount: Int
        get() = customOverrides.size

    /**
     * Translates [rawText] into Simplified Chinese if it passes [ContentGuard] and matches
     * either an override, static entry, or dynamic rule. Returns null if no translation applies.
     *
     * Note: Setting a custom override value to "" explicitly exempts that English term.
     */
    fun translateOrNull(rawText: String): String? {
        if (!ContentGuard.isSafeUiCandidate(rawText)) return null
        val normalized = normalizeWhitespace(rawText)

        // 1. Custom overrides (empty value means explicit opt-out / keep English)
        val exactOverride = customOverrides[normalized]
            ?: customLowerCaseIndex[normalized.lowercase()]
        if (exactOverride != null) {
            return exactOverride.ifEmpty { null }
        }

        // 2. Exact static lookup
        staticDictionary[normalized]?.let { return it }

        // 3. Case-insensitive fallback for short UI labels
        lowerCaseIndex[normalized.lowercase()]?.let { return it }

        // 4. Parameterized dynamic regex rules
        for (rule in dynamicRules) {
            rule.applyOrNull(normalized)?.let { return it }
        }

        return null
    }

    private fun normalizeWhitespace(input: String): String {
        return input.trim().replace(MULTI_SPACE_REGEX, " ")
    }

    companion object {
        private val MULTI_SPACE_REGEX = Regex("\\s+")
    }
}

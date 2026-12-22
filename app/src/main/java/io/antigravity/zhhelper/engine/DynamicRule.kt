package io.antigravity.zhhelper.engine

/**
 * A compiled regular-expression rule for parameterized UI labels
 * (for example, "3 files changed" -> "3 个文件已更改").
 */
data class DynamicRule(
    val regex: Regex,
    val replacement: String
) {
    fun applyOrNull(input: String): String? {
        if (!regex.matches(input)) return null
        return regex.replace(input, replacement)
    }
}

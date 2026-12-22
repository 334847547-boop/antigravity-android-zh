package io.antigravity.zhhelper.engine

/**
 * Pure Kotlin filter that protects user messages, AI responses, code snippets,
 * file paths, shell commands, URLs, and already-localized strings from accidental translation.
 */
object ContentGuard {

    private const val MAX_UI_TEXT_LENGTH = 88
    private const val MAX_LINE_BREAKS = 1

    private val CJK_REGEX = Regex("[\\u4E00-\\u9FFF\\u3400-\\u4DBF]")
    private val HAS_ASCII_LETTER = Regex("[A-Za-z]")
    private val URL_OR_EMAIL_REGEX = Regex("(https?://|www\\.|mailto:|\\S+@\\S+\\.\\S+)", RegexOption.IGNORE_CASE)
    private val PATH_LIKE_REGEX = Regex("(^|/)([A-Za-z0-9_.-]+/){2,}[A-Za-z0-9_.-]*|[A-Za-z]:\\\\\\S+")
    private val CODE_SYNTAX_REGEX = Regex("[{}\\[\\];=<>]|->|=>|::|\\$\\{")
    private val IDENTIFIER_REGEX = Regex("^[a-z][a-zA-Z0-9]*_[a-zA-Z0-9_]+$|^[a-z]+[A-Z][a-zA-Z0-9]*$")
    private val CLI_COMMAND_REGEX = Regex("^(git|npm|pnpm|yarn|node|python3?|pip|gradle|./gradlew|docker|adb|curl|cd|ls|rm|mkdir|cat|rg|grep)\\s+")
    private val HEX_HASH_REGEX = Regex("^[0-9a-fA-F]{7,40}$")

    /**
     * Returns true only if [rawText] looks like a short UI label safe to check against
     * the offline UI dictionary.
     */
    fun isSafeUiCandidate(rawText: String): Boolean {
        val text = rawText.trim()
        if (text.length < 2 || text.length > MAX_UI_TEXT_LENGTH) return false
        if (text.count { it == '\n' } > MAX_LINE_BREAKS) return false
        if (!HAS_ASCII_LETTER.containsMatchIn(text)) return false
        if (CJK_REGEX.containsMatchIn(text)) return false
        if (URL_OR_EMAIL_REGEX.containsMatchIn(text)) return false
        if (PATH_LIKE_REGEX.containsMatchIn(text)) return false
        if (CODE_SYNTAX_REGEX.containsMatchIn(text)) return false
        if (CLI_COMMAND_REGEX.containsMatchIn(text)) return false
        if (HEX_HASH_REGEX.matches(text)) return false
        if (IDENTIFIER_REGEX.matches(text)) return false
        return true
    }

    /**
     * Checks whether an Android View/Compose class name indicates an input or web container
     * that must never be overlaid with translated labels.
     */
    fun isBlockedClassName(className: String?): Boolean {
        if (className.isNullOrBlank()) return false
        return className.contains("EditText", ignoreCase = true) ||
            className.contains("WebView", ignoreCase = true) ||
            className.contains("AutoComplete", ignoreCase = true)
    }

    /**
     * Checks whether a view resource ID hints at code, diff, terminal, or message body containers.
     */
    fun isBlockedViewId(viewIdResourceName: String?): Boolean {
        if (viewIdResourceName.isNullOrBlank()) return false
        val lower = viewIdResourceName.lowercase()
        return lower.contains("code") ||
            lower.contains("diff") ||
            lower.contains("terminal") ||
            lower.contains("editor") ||
            lower.contains("markdown") ||
            lower.contains("message_body") ||
            lower.contains("composer")
    }
}

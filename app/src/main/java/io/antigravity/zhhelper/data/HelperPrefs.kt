package io.antigravity.zhhelper.data

import android.content.Context
import android.content.SharedPreferences

enum class DisplayMode(val key: String) {
    /** Draws a themed surface chip over the original English label. */
    COVER("cover"),

    /** Draws a compact Chinese badge beside/below the English label without hiding it. */
    BILINGUAL("bilingual");

    companion object {
        fun fromKey(key: String?): DisplayMode {
            return entries.firstOrNull { it.key == key } ?: COVER
        }
    }
}

class HelperPrefs(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isTranslationEnabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var displayMode: DisplayMode
        get() = DisplayMode.fromKey(prefs.getString(KEY_DISPLAY_MODE, DisplayMode.COVER.key))
        set(value) = prefs.edit().putString(KEY_DISPLAY_MODE, value.key).apply()

    var showFloatingToggle: Boolean
        get() = prefs.getBoolean(KEY_FLOATING_TOGGLE, true)
        set(value) = prefs.edit().putBoolean(KEY_FLOATING_TOGGLE, value).apply()

    var collectUntranslated: Boolean
        get() = prefs.getBoolean(KEY_COLLECT_UNTRANSLATED, false)
        set(value) = prefs.edit().putBoolean(KEY_COLLECT_UNTRANSLATED, value).apply()

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "antigravity_zh_helper_prefs"
        private const val KEY_ENABLED = "translation_enabled"
        private const val KEY_DISPLAY_MODE = "display_mode"
        private const val KEY_FLOATING_TOGGLE = "show_floating_toggle"
        private const val KEY_COLLECT_UNTRANSLATED = "collect_untranslated"
    }
}

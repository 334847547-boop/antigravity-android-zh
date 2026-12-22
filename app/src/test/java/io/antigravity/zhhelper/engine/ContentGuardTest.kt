package io.antigravity.zhhelper.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentGuardTest {

    @Test
    fun acceptsShortEnglishUiLabels() {
        assertTrue(ContentGuard.isSafeUiCandidate("Review Changes"))
        assertTrue(ContentGuard.isSafeUiCandidate("3 files changed"))
        assertTrue(ContentGuard.isSafeUiCandidate("Connected · Direct"))
        assertTrue(ContentGuard.isSafeUiCandidate("Allow once"))
    }

    @Test
    fun rejectsCodePathsUrlsCommandsAndLongBodies() {
        assertFalse(ContentGuard.isSafeUiCandidate("https://antigravity.google/docs"))
        assertFalse(ContentGuard.isSafeUiCandidate("app/src/main/java/MainActivity.kt"))
        assertFalse(ContentGuard.isSafeUiCandidate("git commit -m 'fix'"))
        assertFalse(ContentGuard.isSafeUiCandidate("val x = mapOf(1 to 2)"))
        assertFalse(ContentGuard.isSafeUiCandidate("isTranslationEnabled"))
        assertFalse(ContentGuard.isSafeUiCandidate("translation_enabled"))
        assertFalse(ContentGuard.isSafeUiCandidate("3a4b5c6d7e"))
        assertFalse(ContentGuard.isSafeUiCandidate("已经是中文"))
        assertFalse(
            ContentGuard.isSafeUiCandidate(
                "This is a very long AI response paragraph explaining how the refactor works across multiple files and modules."
            )
        )
    }

    @Test
    fun blocksEditableAndCodeContainers() {
        assertTrue(ContentGuard.isBlockedClassName("android.widget.EditText"))
        assertTrue(ContentGuard.isBlockedClassName("android.webkit.WebView"))
        assertFalse(ContentGuard.isBlockedClassName("android.widget.TextView"))

        assertTrue(ContentGuard.isBlockedViewId("com.google.android.apps.antigravity:id/diff_viewer"))
        assertTrue(ContentGuard.isBlockedViewId("com.google.android.apps.antigravity:id/terminal_output"))
        assertFalse(ContentGuard.isBlockedViewId("com.google.android.apps.antigravity:id/settings_title"))
    }
}

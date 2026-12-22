package io.antigravity.zhhelper.ui

import android.content.ClipboardManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.TextView
import com.google.android.material.materialswitch.MaterialSwitch
import io.antigravity.zhhelper.R
import io.antigravity.zhhelper.data.DisplayMode
import io.antigravity.zhhelper.data.HelperPrefs
import io.antigravity.zhhelper.data.UntranslatedCollector
import io.antigravity.zhhelper.engine.DictionaryLoader
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainActivityTest {

    @Before
    fun setUp() {
        UntranslatedCollector.clear()
    }

    @After
    fun tearDown() {
        UntranslatedCollector.clear()
    }

    @Test
    fun controlsUpdatePrefsOverridesAndCollectorClipboard() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        val prefs = HelperPrefs(activity)

        val tvStatus = activity.findViewById<TextView>(R.id.tvServiceStatus)
        val tvStats = activity.findViewById<TextView>(R.id.tvDictStats)
        assertTrue(tvStatus.text.toString().contains("未开启"))
        assertTrue(tvStats.text.toString().contains("内置静态词条"))

        // Toggle main switches
        val switchEnable = activity.findViewById<MaterialSwitch>(R.id.switchEnableTranslation)
        switchEnable.isChecked = false
        assertFalse(prefs.isTranslationEnabled)

        val rbBilingual = activity.findViewById<RadioButton>(R.id.rbBilingualMode)
        rbBilingual.isChecked = true
        assertEquals(DisplayMode.BILINGUAL, prefs.displayMode)

        // Add custom override through UI
        activity.findViewById<EditText>(R.id.etSourceText).setText("Custom Action")
        activity.findViewById<EditText>(R.id.etTargetText).setText("自定义操作")
        activity.findViewById<Button>(R.id.btnSaveOverride).performClick()

        val reloaded = DictionaryLoader.loadEngine(activity)
        assertEquals("自定义操作", reloaded.translateOrNull("Custom Action"))

        // Test collector export & clear
        UntranslatedCollector.record("Beta Feature")
        activity.findViewById<Button>(R.id.btnCopyCollected).performClick()
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copied.contains("Beta Feature"))

        activity.findViewById<Button>(R.id.btnClearCollected).performClick()
        assertEquals(0, UntranslatedCollector.count())

        DictionaryLoader.getCustomOverrideFile(activity).delete()
        controller.pause().stop().destroy()
    }
}

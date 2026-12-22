package io.antigravity.zhhelper.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import io.antigravity.zhhelper.R
import io.antigravity.zhhelper.data.DisplayMode
import io.antigravity.zhhelper.data.HelperPrefs
import io.antigravity.zhhelper.data.UntranslatedCollector
import io.antigravity.zhhelper.databinding.ActivityMainBinding
import io.antigravity.zhhelper.engine.DictionaryLoader
import io.antigravity.zhhelper.service.AntigravityAccessibilityService

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: HelperPrefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = HelperPrefs(this)
        bindControls()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun bindControls() {
        binding.btnOpenAccessibility.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        binding.switchEnableTranslation.isChecked = prefs.isTranslationEnabled
        binding.switchEnableTranslation.setOnCheckedChangeListener { _, isChecked ->
            prefs.isTranslationEnabled = isChecked
        }

        binding.switchFloatingToggle.isChecked = prefs.showFloatingToggle
        binding.switchFloatingToggle.setOnCheckedChangeListener { _, isChecked ->
            prefs.showFloatingToggle = isChecked
        }

        when (prefs.displayMode) {
            DisplayMode.COVER -> binding.rbCoverMode.isChecked = true
            DisplayMode.BILINGUAL -> binding.rbBilingualMode.isChecked = true
        }
        binding.rgDisplayMode.setOnCheckedChangeListener { _, checkedId ->
            prefs.displayMode = if (checkedId == R.id.rbBilingualMode) {
                DisplayMode.BILINGUAL
            } else {
                DisplayMode.COVER
            }
        }

        binding.btnSaveOverride.setOnClickListener {
            val source = binding.etSourceText.text?.toString()?.trim().orEmpty()
            val target = binding.etTargetText.text?.toString()?.trim().orEmpty()
            if (source.isBlank()) {
                Toast.makeText(this, getString(R.string.toast_source_required), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            DictionaryLoader.saveCustomOverride(this, source, target)
            AntigravityAccessibilityService.instance?.reloadEngine()
            binding.etSourceText.text?.clear()
            binding.etTargetText.text?.clear()
            refreshStatus()
            val msg = if (target.isEmpty()) {
                getString(R.string.toast_override_blocked, source)
            } else {
                getString(R.string.toast_override_saved, source, target)
            }
            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        }

        binding.switchCollector.isChecked = prefs.collectUntranslated
        binding.switchCollector.setOnCheckedChangeListener { _, isChecked ->
            prefs.collectUntranslated = isChecked
        }

        binding.btnCopyCollected.setOnClickListener {
            val json = UntranslatedCollector.exportAsJsonTemplate()
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("antigravity_untranslated_ui", json))
            Toast.makeText(
                this,
                getString(R.string.toast_copied_format, UntranslatedCollector.count()),
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.btnClearCollected.setOnClickListener {
            UntranslatedCollector.clear()
            refreshStatus()
            Toast.makeText(this, getString(R.string.toast_cleared), Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshStatus() {
        val running = AntigravityAccessibilityService.isServiceRunning()
        binding.tvServiceStatus.text = getString(
            if (running) R.string.status_running else R.string.status_stopped
        )

        val engine = DictionaryLoader.loadEngine(this)
        binding.tvDictStats.text = getString(
            R.string.dict_stats_format,
            engine.staticEntryCount,
            engine.dynamicRuleCount,
            engine.customEntryCount
        )

        binding.tvCollectedCount.text = getString(
            R.string.collected_count_format,
            UntranslatedCollector.count()
        )
    }
}

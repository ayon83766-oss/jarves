package com.ayon.jarves.ui

import android.os.Bundle
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ayon.jarves.databinding.ActivitySettingsBinding
import com.ayon.jarves.memory.SharedPrefsMemoryStore
import com.ayon.jarves.settings.JarvesSettings
import com.ayon.jarves.settings.JarvesSettingsValues

/**
 * v2.0.0 — Jarves Settings screen.
 *
 * Name / father's name (also updates the remembered memories, so
 * "আমার নাম কি?" keeps working), language, TTS speed / pitch / loud,
 * continuous voice mode, wake word, and the Gemini API key.
 *
 * The API key is stored only in this phone's SharedPreferences — it is
 * never hardcoded, never logged, and never leaves the phone except as
 * the auth header of a Gemini request the user asked for.
 */
class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var settings: JarvesSettings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        settings = JarvesSettings(applicationContext)

        val values = settings.load()
        binding.nameEdit.setText(values.userName)
        binding.fatherEdit.setText(values.fatherName)
        if (values.language == "en") binding.enRadio.isChecked = true
        else binding.bnRadio.isChecked = true
        binding.rateSeek.progress = ((values.ttsRate - 0.5f) * 100).toInt().coerceIn(0, 150)
        binding.pitchSeek.progress = ((values.ttsPitch - 0.5f) * 100).toInt().coerceIn(0, 150)
        binding.loudSwitch.isChecked = values.ttsLoud
        binding.continuousSwitch.isChecked = values.continuousVoice
        binding.wakeWordSwitch.isChecked = values.wakeWord
        binding.apiKeyEdit.setText(values.geminiApiKey)
        updateLabels()

        val labelUpdater = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                updateLabels()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        }
        binding.rateSeek.setOnSeekBarChangeListener(labelUpdater)
        binding.pitchSeek.setOnSeekBarChangeListener(labelUpdater)

        binding.saveButton.setOnClickListener {
            val newValues = JarvesSettingsValues(
                userName = binding.nameEdit.text?.toString().orEmpty(),
                fatherName = binding.fatherEdit.text?.toString().orEmpty(),
                language = if (binding.enRadio.isChecked) "en" else "bn",
                ttsRate = 0.5f + binding.rateSeek.progress / 100f,
                ttsPitch = 0.5f + binding.pitchSeek.progress / 100f,
                ttsLoud = binding.loudSwitch.isChecked,
                continuousVoice = binding.continuousSwitch.isChecked,
                wakeWord = binding.wakeWordSwitch.isChecked,
                geminiApiKey = binding.apiKeyEdit.text?.toString().orEmpty()
            )
            settings.save(newValues)
            // Keep the remembered name / father's name in sync, so recall
            // ("আমার নাম কি?") answers with the edited names.
            val memoryStore = SharedPrefsMemoryStore(applicationContext)
            memoryStore.put("নাম", newValues.userName)
            memoryStore.put("বাবার নাম", newValues.fatherName)
            Toast.makeText(this, "সেটিংস সংরক্ষণ করা হয়েছে স্যার।", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    private fun updateLabels() {
        val rate = 0.5f + binding.rateSeek.progress / 100f
        val pitch = 0.5f + binding.pitchSeek.progress / 100f
        binding.rateLabel.text = "কথা বলার গতি: ${"%.1f".format(rate)}×"
        binding.pitchLabel.text = "কণ্ঠের সুর: ${"%.1f".format(pitch)}×"
    }
}

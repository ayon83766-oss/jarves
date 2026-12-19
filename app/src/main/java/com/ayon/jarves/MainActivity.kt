package com.ayon.jarves

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.ayon.jarves.databinding.ActivityMainBinding
import com.ayon.jarves.settings.JarvesSettings
import com.ayon.jarves.ui.ChatAdapter
import com.ayon.jarves.ui.MainViewModel
import com.ayon.jarves.ui.SettingsActivity
import com.ayon.jarves.voice.SpeechManager
import com.ayon.jarves.voice.WakeWordHelper
import com.ayon.jarves.voice.WakeWordService

/**
 * Jarves — single-activity chat UI (v2.0.0).
 * Mic button: one tap starts listening; SpeechRecognizer keeps listening
 * until the user finishes speaking (onEndOfSpeech). Errors are SHOWN in
 * the chat, never swallowed. Every assistant reply is spoken via TTS.
 *
 * v2.0.0 additions:
 * - Settings button (name, language, TTS speed/pitch/loud, Gemini key,
 *   continuous voice, wake word).
 * - "কথা বলুন" button: continuous voice mode — after each spoken reply
 *   the app listens again by itself, like a phone call, until "থামান".
 * - Wake word: in a continuous session with wake word on, Jarves stays
 *   asleep until it hears "হেই জার্ভিস" / "hey jarvis".
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var speechManager: SpeechManager
    private lateinit var settings: JarvesSettings
    private val adapter = ChatAdapter()
    private val mainHandler = Handler(Looper.getMainLooper())

    /** True once "হেই জার্ভিস" was heard in this continuous session. */
    private var awake = false
    private var wakeHintShown = false
    private var consecutiveListenErrors = 0
    private var pendingContinuousStart = false
    /** First-launch auto-start of continuous talk (Settings toggle on). */
    private var autoStartContinuousOnLaunch = false

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (pendingContinuousStart) {
                pendingContinuousStart = false
                startContinuousTalk()
            } else {
                startVoiceListening()
            }
        } else {
            pendingContinuousStart = false
            Toast.makeText(
                this,
                "মাইক্রোফোনের অনুমতি ছাড়া ভয়েস শুনতে পারব না স্যার।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val requestAllPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        // First launch with "একটানা কথা বলা" enabled in Settings:
        // auto-start the continuous session once the mic is granted.
        // (Done here — not in onCreate — so the mic permission is only
        // asked once instead of two parallel dialogs.)
        if (autoStartContinuousOnLaunch &&
            results[Manifest.permission.RECORD_AUDIO] == true
        ) {
            autoStartContinuousOnLaunch = false
            startContinuousTalk()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        settings = JarvesSettings(applicationContext)

        speechManager = SpeechManager(this).apply {
            listener = object : SpeechManager.Listener {
                override fun onPartialText(text: String) {
                    binding.inputText.setText(text)
                }

                override fun onFinalText(text: String) {
                    handleVoiceText(text)
                }

                override fun onError(message: String) {
                    viewModel.setListening(false)
                    if (speechManager.continuousActive) {
                        // Continuous mode: a missed phrase / brief glitch
                        // should not end the call — retry a few times.
                        // (Permission errors also land here; the retry cap
                        // below stops an endless loop.)
                        consecutiveListenErrors++
                        if (consecutiveListenErrors <= MAX_CONTINUOUS_RETRIES) {
                            mainHandler.postDelayed(
                                { if (speechManager.continuousActive) startVoiceListening() },
                                800
                            )
                        } else {
                            stopContinuousTalk()
                            viewModel.showError(
                                "দুঃখিত স্যার, একটানা শোনা বন্ধ করে দিলাম। " +
                                    "আবার 'কথা বলুন' চাপুন।"
                            )
                        }
                    } else {
                        viewModel.showError(message)
                    }
                }

                override fun onListeningStarted() {
                    viewModel.setListening(true)
                }

                override fun onListeningEnded() {
                    viewModel.setListening(false)
                }

                override fun onSpeechFinished() {
                    // UtteranceProgressListener runs off the main thread.
                    mainHandler.post {
                        if (speechManager.continuousActive) startVoiceListening()
                    }
                }
            }
        }

        binding.chatRecycler.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        binding.chatRecycler.adapter = adapter

        viewModel.messages.observe(this) { messages ->
            adapter.submitList(messages.toList()) {
                binding.chatRecycler.scrollToPosition(messages.size - 1)
            }
        }
        viewModel.speaking.observe(this) { text ->
            text?.let { speechManager.speak(it) }
        }
        viewModel.listening.observe(this) { listening ->
            binding.micButton.text = if (listening) "⏹" else "🎤"
            binding.micButton.contentDescription =
                if (listening) "শোনা বন্ধ করুন" else "ভয়েসে বলুন"
        }

        // Welcome message is already in the ViewModel's message list.
        // Speak it once on first launch — unless continuous talk is about
        // to auto-start (mic already granted): then the mic would open
        // while the greeting is still playing and hear its own voice.
        val micAlreadyGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val autoStartNow = savedInstanceState == null &&
            settings.continuousVoiceEnabled && micAlreadyGranted
        if (savedInstanceState == null && !autoStartNow) {
            speechManager.speak(viewModel.greetingMessage())
        }

        binding.sendButton.setOnClickListener {
            val text = binding.inputText.text?.toString().orEmpty()
            if (text.isNotBlank()) {
                binding.inputText.text?.clear()
                viewModel.handleInput(text)
            }
        }

        binding.micButton.setOnClickListener {
            if (viewModel.listening.value == true) {
                speechManager.stopListening()
            } else {
                requestMicrophoneAndListen()
            }
        }

        binding.settingsButton.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.continuousButton.setOnClickListener {
            if (speechManager.continuousActive) {
                stopContinuousTalk()
            } else {
                requestMicrophoneAndStartContinuous()
            }
        }

        applySettingsToSpeech()
        requestRuntimePermissions()

        // Settings toggle = auto-start continuous talk on launch. If the
        // mic permission is already granted, start at once (autoStartNow
        // was computed above); otherwise the bulk permission callback
        // above starts it after the grant.
        if (autoStartNow) {
            startContinuousTalk()
        } else if (savedInstanceState == null && settings.continuousVoiceEnabled) {
            autoStartContinuousOnLaunch = true
        }
    }

    override fun onResume() {
        super.onResume()
        // A Gemini key / voice setting saved in Settings takes effect
        // without restarting the app.
        viewModel.refreshGeminiProvider()
        applySettingsToSpeech()
        updateContinuousButton()
    }

    /** Voice input, with the wake-word gate for continuous sessions. */
    private fun handleVoiceText(text: String) {
        viewModel.setListening(false)
        if (text.isBlank()) return
        binding.inputText.text?.clear()

        if (speechManager.continuousActive && settings.wakeWordEnabled && !awake) {
            if (WakeWordHelper.containsWakeWord(text)) {
                awake = true
                val rest = WakeWordHelper.stripWakeWord(text)
                if (rest.isBlank()) {
                    speechManager.speak(WakeWordHelper.WAKE_GREETING)
                } else {
                    consecutiveListenErrors = 0
                    viewModel.handleInput(rest)
                }
            } else if (!wakeHintShown) {
                wakeHintShown = true
                Toast.makeText(this, WakeWordHelper.SLEEPING_HINT, Toast.LENGTH_LONG).show()
            }
            return
        }

        consecutiveListenErrors = 0
        viewModel.handleInput(text)
    }

    private fun applySettingsToSpeech() {
        val values = settings.load()
        speechManager.continuousMode = values.continuousVoice
        speechManager.applySettings(values.language, values.ttsRate, values.ttsPitch, values.ttsLoud)
    }

    private fun requestMicrophoneAndListen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startVoiceListening()
        } else {
            pendingContinuousStart = false
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun requestMicrophoneAndStartContinuous() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startContinuousTalk()
        } else {
            pendingContinuousStart = true
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startVoiceListening() {
        if (!speechManager.isSpeechRecognitionAvailable()) {
            viewModel.showError("দুঃখিত স্যার, এই ফোনে ভয়েস রিকগনিশন পাওয়া যাচ্ছে না।")
            return
        }
        speechManager.startListening()
    }

    /** Start a call-like continuous-talk session. */
    private fun startContinuousTalk() {
        if (!speechManager.isSpeechRecognitionAvailable()) {
            viewModel.showError("দুঃখিত স্যার, এই ফোনে ভয়েস রিকগনিশন পাওয়া যাচ্ছে না।")
            return
        }
        speechManager.continuousMode = true
        awake = !settings.wakeWordEnabled // no wake word -> awake at once
        wakeHintShown = false
        consecutiveListenErrors = 0
        speechManager.startContinuous()
        if (settings.wakeWordEnabled) {
            // Keeps the session alive while the app is open; see
            // WakeWordService for the honest limits.
            ContextCompat.startForegroundService(this, Intent(this, WakeWordService::class.java))
        }
        updateContinuousButton()
        Toast.makeText(this, "একটানা কথা বলা চালু হলো স্যার।", Toast.LENGTH_SHORT).show()
    }

    /** Stop a continuous-talk session. */
    private fun stopContinuousTalk() {
        speechManager.stopContinuous()
        stopService(Intent(this, WakeWordService::class.java))
        updateContinuousButton()
    }

    private fun updateContinuousButton() {
        binding.continuousButton.text =
            if (speechManager.continuousActive) "⏹ থামান" else "📞 কথা বলুন"
        binding.continuousButton.contentDescription =
            if (speechManager.continuousActive) "একটানা কথা বলা থামান"
            else "একটানা কথা বলা শুরু করুন"
    }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.CAMERA
        }
        requestAllPermissions.launch(permissions.toTypedArray())
    }

    override fun onDestroy() {
        stopService(Intent(this, WakeWordService::class.java))
        speechManager.destroy()
        super.onDestroy()
    }

    companion object {
        /** Max auto-retries after a listening error inside one call-like
         *  session before giving up (prevents an endless retry loop). */
        const val MAX_CONTINUOUS_RETRIES = 5
    }
}

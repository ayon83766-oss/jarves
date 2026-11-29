package com.ayon.jarves

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.ayon.jarves.databinding.ActivityMainBinding
import com.ayon.jarves.ui.ChatAdapter
import com.ayon.jarves.ui.MainViewModel
import com.ayon.jarves.voice.SpeechManager

/**
 * Jarves — single-activity chat UI.
 * Mic button: one tap starts listening; SpeechRecognizer keeps listening
 * until the user finishes speaking (onEndOfSpeech). Errors are SHOWN in
 * the chat, never swallowed. Every assistant reply is spoken via TTS.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var speechManager: SpeechManager
    private val adapter = ChatAdapter()

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceListening()
        } else {
            Toast.makeText(
                this,
                "মাইক্রোফোনের অনুমতি ছাড়া ভয়েস শুনতে পারব না স্যার।",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val requestAllPermissions = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* results are best-effort; each feature degrades gracefully */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        speechManager = SpeechManager(this).apply {
            listener = object : SpeechManager.Listener {
                override fun onPartialText(text: String) {
                    binding.inputText.setText(text)
                }

                override fun onFinalText(text: String) {
                    viewModel.setListening(false)
                    if (text.isNotBlank()) viewModel.handleInput(text)
                    binding.inputText.text?.clear()
                }

                override fun onError(message: String) {
                    viewModel.setListening(false)
                    // Show the error in the chat instead of closing silently.
                    viewModel.showError(message)
                }

                override fun onListeningStarted() {
                    viewModel.setListening(true)
                }

                override fun onListeningEnded() {
                    viewModel.setListening(false)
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

        // Welcome message is already in the ViewModel's message list;
        // speak it once on first launch.
        if (savedInstanceState == null) {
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

        requestRuntimePermissions()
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

    private fun requestMicrophoneAndListen() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            startVoiceListening()
        } else {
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

    override fun onDestroy() {
        speechManager.destroy()
        super.onDestroy()
    }
}

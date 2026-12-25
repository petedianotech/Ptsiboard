package com.example.ime

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class VoiceTypingController(
    private val context: Context,
    private val onFinalText: (String) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private val _state = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun start() {
        if (!hasMicPermission()) {
            _state.value = VoiceUiState.Error("Enable microphone permission in ptsiboard to use voice typing.")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceUiState.Error("Google speech recognition is not installed on this device.")
            return
        }
        stop()

        val speech = runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        if (speech == null) {
            _state.value = VoiceUiState.Error("Voice typing is unavailable on this device right now.")
            return
        }
        recognizer = speech
        speech.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _state.value = VoiceUiState.Listening
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                val snippet = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!snippet.isNullOrEmpty()) {
                    _state.value = VoiceUiState.Partial(snippet)
                }
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!text.isNullOrEmpty()) {
                    onFinalText(text)
                }
                _state.value = VoiceUiState.Idle
            }

            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard. Tap to try again."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network error during voice typing."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        "Microphone permission required."
                    else -> "Voice typing stopped. Try again."
                }
                _state.value = VoiceUiState.Error(msg)
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
        val started = runCatching { speech.startListening(intent) }.isSuccess
        if (started) {
            _state.value = VoiceUiState.Listening
        } else {
            stop()
            _state.value = VoiceUiState.Error("Could not start voice typing. Try again.")
        }
    }

    fun stop() {
        runCatching {
            recognizer?.stopListening()
            recognizer?.destroy()
        }
        recognizer = null
        if (_state.value is VoiceUiState.Listening || _state.value is VoiceUiState.Partial) {
            _state.value = VoiceUiState.Idle
        }
    }

    fun dismissError() {
        if (_state.value is VoiceUiState.Error) {
            _state.value = VoiceUiState.Idle
        }
    }
}

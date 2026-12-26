package com.kavya.live

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private val transcript = mutableStateOf("")
    private val voiceStatus = mutableStateOf("Checking on-device voice support…")
    private val listening = mutableStateOf(false)
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startOnDeviceListening() else voiceStatus.value = "Microphone permission was not granted."
    }
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        voiceStatus.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            "On-device speech recognition is available."
        } else {
            "This Android build does not report an on-device speech recognizer. No cloud recognizer will be used."
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF090B12)) {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text("KAVYA LIVE", color = Color.White, fontSize = 13.sp, letterSpacing = 4.sp)
                        Text("Your AI companion", color = Color.LightGray, fontSize = 13.sp)
                        Spacer(Modifier.height(12.dp))
                        Box(
                            Modifier.size(190.dp).background(
                                Brush.radialGradient(listOf(Color(0xFF76546C), Color(0xFF302633), Color(0xFF17151E))),
                                CircleShape
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("K", color = Color(0xFFF5E8EF), fontSize = 84.sp, fontWeight = FontWeight.Light)
                        }
                        Text("Kavya", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Medium)
                        Text("Voice system test", color = Color(0xFFC5B7C1), fontSize = 13.sp)
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF191923))) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("VOICE STATUS", color = Color(0xFFDCA7C0), fontSize = 11.sp, letterSpacing = 2.sp)
                                Text(voiceStatus.value, color = Color.White, fontSize = 13.sp)
                                Text("Speech recognition is configured to use Android's on-device recognizer only. If unavailable, Kavya will not silently switch to a cloud service.", color = Color(0xFFAAA5B1), fontSize = 11.sp)
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    startOnDeviceListening()
                                } else {
                                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !listening.value,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(if (listening.value) Icons.Default.Mic else Icons.Default.MicOff, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (listening.value) "Listening…" else "Speak to Kavya")
                        }
                        OutlinedTextField(
                            value = transcript.value,
                            onValueChange = { transcript.value = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Recognized speech") },
                            minLines = 2,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = Color(0xFFB86B91), unfocusedBorderColor = Color(0xFF625866),
                                focusedLabelColor = Color(0xFFDCA7C0), unfocusedLabelColor = Color.LightGray
                            )
                        )
                        OutlinedButton(
                            onClick = {
                                if (ttsReady && transcript.value.isNotBlank()) {
                                    tts?.speak(transcript.value, TextToSpeech.QUEUE_FLUSH, null, "kavya-voice-test")
                                    voiceStatus.value = "Speaking recognized text using the installed Android voice."
                                } else {
                                    voiceStatus.value = "Text-to-speech is not ready yet, or there is no text to speak."
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Play voice test")
                        }
                        Text("Prototype 0.2 · On-device voice foundation · AI engine not yet connected", color = Color(0xFF817A88), fontSize = 10.sp)
                    }
                }
            }
        }
    }

    private fun startOnDeviceListening() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            voiceStatus.value = "On-device recognition is unavailable on this device configuration. Cloud fallback is disabled."
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this).also { speech ->
                speech.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        listening.value = true
                        voiceStatus.value = "Listening on-device…"
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening.value = false }
                    override fun onError(error: Int) {
                        listening.value = false
                        voiceStatus.value = "Speech recognition ended (code $error). Try again or check the offline language pack."
                    }
                    override fun onResults(results: Bundle?) {
                        listening.value = false
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (!text.isNullOrBlank()) {
                            transcript.value = text
                            voiceStatus.value = "Speech captured locally. This prototype does not send it to an AI service."
                        } else {
                            voiceStatus.value = "No speech was recognized."
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                        if (!text.isNullOrBlank()) transcript.value = text
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening.value = false
            voiceStatus.value = "Could not start the on-device recognizer: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            ttsReady = false
            voiceStatus.value = "Android text-to-speech could not initialize."
            return
        }
        val language = Locale.getDefault().language
        val offlineVoice = tts?.voices?.firstOrNull {
            !it.isNetworkConnectionRequired && it.locale.language == language
        }
        if (offlineVoice != null) {
            tts?.voice = offlineVoice
            ttsReady = true
            voiceStatus.value = "On-device speech output is ready."
        } else {
            ttsReady = false
            voiceStatus.value = "No installed offline voice was found for your language. Install an offline voice in Android text-to-speech settings."
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        recognizer = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        super.onDestroy()
    }
}

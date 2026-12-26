package com.kavya.live

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private data class ChatLine(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private val transcript = mutableStateOf("")
    private val listening = mutableStateOf(false)
    private val voiceStatus = mutableStateOf("Voice ready")
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startOnDeviceListening() else voiceStatus.value = "Microphone permission was not granted."
    }
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFFDDA6C1),
                secondary = Color(0xFFC58DA9),
                surface = Color(0xFF191923),
                background = Color(0xFF090B12)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF090B12)) {
                    KavyaScreen(
                        transcript = transcript.value,
                        onTranscriptChange = { transcript.value = it },
                        listening = listening.value,
                        voiceStatus = voiceStatus.value,
                        onListen = {
                            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                startOnDeviceListening()
                            } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onSpeak = { text ->
                            if (ttsReady) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "kavya-reply")
                            else voiceStatus.value = "Install an offline voice in Android Text-to-speech settings."
                        },
                        onAsk = { key, history, onResult ->
                            lifecycleScope.launch {
                                try {
                                    val reply = askGemini(key, history)
                                    onResult(reply, null)
                                } catch (e: Exception) {
                                    onResult(null, e.message ?: "Could not reach Gemini. Check internet and API key.")
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    private suspend fun askGemini(apiKey: String, history: List<ChatLine>): String = withContext(Dispatchers.IO) {
        val contents = JSONArray()
        history.forEach { line ->
            contents.put(JSONObject()
                .put("role", if (line.fromUser) "user" else "model")
                .put("parts", JSONArray().put(JSONObject().put("text", line.text))))
        }
        val body = JSONObject()
            .put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put(
                "text",
                "You are Kavya, Gaurav's warm, intelligent AI companion. Be natural, thoughtful, emotionally aware and concise. Speak in the language Gaurav uses, including Hindi or Hinglish. Never claim to be human."
            ))))
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.8).put("maxOutputTokens", 1200))
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val connection = (URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$encodedKey").openConnection() as HttpURLConnection)
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 45000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream.bufferedReader().use { it.readText() }
            val json = JSONObject(response)
            if (status !in 200..299) {
                val message = json.optJSONObject("error")?.optString("message")
                throw IllegalStateException(message?.takeIf { it.isNotBlank() } ?: "Gemini request failed (HTTP $status).")
            }
            val candidates = json.optJSONArray("candidates")
            val parts = candidates?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
            val text = buildString {
                if (parts != null) for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (part.isNotBlank()) { if (isNotEmpty()) append("\n"); append(part) }
                }
            }
            text.ifBlank { "I received an empty reply. Please try again." }
        } finally {
            connection.disconnect()
        }
    }

    private fun startOnDeviceListening() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || !SpeechRecognizer.isOnDeviceRecognitionAvailable(this)) {
            voiceStatus.value = "On-device speech recognition is unavailable. No cloud speech fallback is used."
            return
        }
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createOnDeviceSpeechRecognizer(this).also { speech ->
                speech.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { listening.value = true; voiceStatus.value = "Listening… speak naturally." }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() { listening.value = false; voiceStatus.value = "Processing your words…" }
                    override fun onError(error: Int) { listening.value = false; voiceStatus.value = "Speech recognition error ($error). Check your offline language pack." }
                    override fun onResults(results: Bundle?) {
                        listening.value = false
                        results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let {
                            transcript.value = it
                            voiceStatus.value = "Speech captured. Tap Send to talk to Kavya."
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { transcript.value = it }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toLanguageTag())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            listening.value = false
            voiceStatus.value = "Could not start microphone: ${e.localizedMessage ?: "unknown error"}"
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (ttsReady) {
            val locale = Locale.getDefault()
            val result = tts?.setLanguage(locale) ?: TextToSpeech.ERROR
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsReady = false
                voiceStatus.value = "No installed voice supports ${locale.displayLanguage}. Add one in Android TTS settings."
            } else {
                voiceStatus.value = "Voice output ready."
                tts?.speak("Hello Gaurav. I am Kavya. Welcome back. Connect my live AI brain and let us talk.", TextToSpeech.QUEUE_FLUSH, null, "kavya-welcome")
            }
        } else voiceStatus.value = "Android text-to-speech could not initialize."
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun KavyaScreen(
    transcript: String,
    onTranscriptChange: (String) -> Unit,
    listening: Boolean,
    voiceStatus: String,
    onListen: () -> Unit,
    onSpeak: (String) -> Unit,
    onAsk: (String, List<ChatLine>, (String?, String?) -> Unit) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var apiKey by remember { mutableStateOf("") }
    var connected by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(transcript) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Connect your live AI brain to begin.") }
    val messages = remember { mutableStateListOf<ChatLine>() }
    val scroll = rememberScrollState()

    LaunchedEffect(transcript) { if (transcript.isNotBlank()) draft = transcript }
    LaunchedEffect(messages.size, busy) { scroll.animateScrollTo(scroll.maxValue) }

    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("K A V Y A   L I V E", color = Color.White, fontSize = 13.sp, letterSpacing = 3.sp, fontWeight = FontWeight.SemiBold)
        Text("A real conversation starts here", color = Color(0xFFBDB5C3), fontSize = 12.sp)

        // Talking Avatar (MIT) renders a 3D face and audio-driven lip sync in this WebView.
        // This is a temporary stock development avatar; the owner's portrait is not in the repo.
        val context = LocalContext.current
        AndroidView(
            modifier = Modifier.fillMaxWidth().height(250.dp),
            factory = { viewContext ->
                WebView(viewContext).apply {
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    val page = viewContext.assets.open("avatar/index.html").bufferedReader().use { it.readText() }
                    loadDataWithBaseURL(
                        "https://appassets.androidplatform.net/assets/avatar/",
                        page,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        )
        Text("Kavya", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Medium)
        Text("Your AI companion", color = Color(0xFFC5B7C1), fontSize = 12.sp)

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF191923))) {
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LIVE AI CONNECTION", color = Color(0xFFDCA7C0), fontSize = 11.sp, letterSpacing = 1.6.sp)
                Text("Gemini 2.5 Flash · Internet required", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it; connected = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Gemini API key") },
                    placeholder = { Text("Paste your key for this session") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { connected = apiKey.trim().isNotEmpty(); status = if (connected) "Key added for this session. Send a message to test the live connection." else "Enter a Gemini API key first." },
                        enabled = apiKey.isNotBlank()
                    ) { Text("Connect") }
                    TextButton(onClick = { apiKey = ""; connected = false; status = "Disconnected. The key is not saved." }) { Text("Clear key") }
                }
                TextButton(onClick = { uriHandler.openUri("https://aistudio.google.com/apikey") }) { Text("Get a Gemini API key") }
                Text("Your key stays in app memory and is not written to disk. Google AI Studio free-tier availability and limits depend on account and region.", color = Color(0xFF9E98A6), fontSize = 10.sp)
            }
        }

        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF191923))) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CONVERSATION", color = Color(0xFFDCA7C0), fontSize = 11.sp, letterSpacing = 1.6.sp)
                if (messages.isEmpty()) Text("Hi Gaurav. I'm Kavya. Connect the live AI above and say hello.", color = Color.White, fontSize = 14.sp)
                messages.forEach { line ->
                    Surface(
                        color = if (line.fromUser) Color(0xFF493344) else Color(0xFF282631),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(Modifier.fillMaxWidth().padding(11.dp)) {
                            Text(if (line.fromUser) "YOU" else "KAVYA", color = Color(0xFFDCA7C0), fontSize = 9.sp, letterSpacing = 1.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(line.text, color = Color.White, fontSize = 14.sp)
                            if (!line.fromUser) {
                                TextButton(onClick = { onSpeak(line.text) }) {
                                    Icon(Icons.Default.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp)); Text("Speak")
                                }
                            }
                        }
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it; onTranscriptChange(it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Message Kavya") },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onListen, enabled = !listening, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Mic, contentDescription = null); Spacer(Modifier.width(5.dp)); Text(if (listening) "Listening…" else "Speak")
                    }
                    Button(
                        onClick = {
                            val prompt = draft.trim()
                            if (prompt.isNotEmpty() && connected && !busy) {
                                messages.add(ChatLine(prompt, true))
                                draft = ""
                                busy = true
                                status = "Kavya is thinking…"
                                onAsk(apiKey, messages.toList()) { reply, error ->
                                    busy = false
                                    if (reply != null) {
                                        messages.add(ChatLine(reply, false))
                                        status = "Live AI connected · Reply received."
                                    } else {
                                        messages.add(ChatLine("I couldn't reach the AI service: ${error ?: "unknown error"}", false))
                                        status = error ?: "Connection failed."
                                    }
                                }
                            } else if (!connected) status = "Connect Gemini above before sending."
                        },
                        enabled = connected && !busy && draft.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Icon(Icons.Default.Send, contentDescription = null); Spacer(Modifier.width(5.dp)); Text("Send") }
                }
            }
        }
        Text("VOICE · $voiceStatus", color = Color(0xFFB8AEBB), fontSize = 10.sp)
        Text(status, color = Color(0xFFDCA7C0), fontSize = 11.sp)
        Text("Prototype 0.3 · Live Gemini text conversation · Voice input/output foundation", color = Color(0xFF817A88), fontSize = 9.sp)
        Text("Avatar photo and expressive 3D animation are not yet included.", color = Color(0xFF817A88), fontSize = 9.sp)
    }
}

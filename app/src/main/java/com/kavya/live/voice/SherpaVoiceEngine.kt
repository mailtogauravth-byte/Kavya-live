package com.kavya.live.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsCallback
import java.util.HashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Supertonic 3 multilingual neural voice for Kavya.
 * The INT8 voice pack is downloaded once; synthesis and playback are on-device.
 * Runtime: sherpa-onnx (Apache-2.0). Model: Supertonic 3 (OpenRAIL-M).
 *
 * F4 / speaker id 3 is the selected female voice style. Hindi and English use
 * the same speaker identity; language is selected from the text's script.
 */
class SherpaVoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    @Volatile private var tts: OfflineTts? = null
    private var track: AudioTrack? = null

    suspend fun speak(text: String) = mutex.withLock {
        require(text.isNotBlank()) { "Nothing to speak." }
        withContext(Dispatchers.IO) {
            val engine = ensureEngine()
            val hasDevanagari = text.any { it in '\\u0900'..'\\u097F' }
            val romanHindiWords = Regex(
                "(?i)\\b(aur|hai|hain|ho|kya|kaise|kyun|nahi|nahin|mujhe|tum|aap|mera|meri|mere|kar|karo|karna|tha|thi|the|achha|accha|haan|ji|bahut|abhi|kal|aaj|chalo|dekho|batao|suno|matlab)\\b"
            )
            val language = if (hasDevanagari || romanHindiWords.containsMatchIn(text)) "hi" else "en"
            val generation = GenerationConfig().apply {
                setSid(3)
                setNumSteps(8)
                setSpeed(0.98f)
                setExtra(HashMap<String, String>().apply { put("lang", language) })
            }
            val audio = engine.generateWithConfigAndCallback(
                text,
                generation,
                object : OfflineTtsCallback {
                    override fun invoke(samples: FloatArray): Int = 1
                }
            )
            playPcm(audio.getSamples(), audio.getSampleRate())
        }
    }

    private fun ensureEngine(): OfflineTts {
        tts?.let { return it }
        val root = File(appContext.filesDir, "kavya-voice")
        val modelFolder = File(root, "sherpa-onnx-supertonic-3-tts-int8-2026-05-11")
        val required = listOf(
            "duration_predictor.int8.onnx",
            "text_encoder.int8.onnx",
            "vector_estimator.int8.onnx",
            "vocoder.int8.onnx",
            "tts.json",
            "unicode_indexer.bin",
            "voice.bin"
        )
        if (required.any { !File(modelFolder, it).exists() }) {
            root.mkdirs()
            val archive = File(root, "supertonic-3-int8.tar.bz2")
            downloadModel(archive)
            extractSafely(archive, root)
            archive.delete()
        }
        check(required.all { File(modelFolder, it).exists() }) {
            "Kavya's multilingual neural voice model could not be installed."
        }
        val supertonic = OfflineTtsSupertonicModelConfig.builder()
            .setDurationPredictor(File(modelFolder, "duration_predictor.int8.onnx").absolutePath)
            .setTextEncoder(File(modelFolder, "text_encoder.int8.onnx").absolutePath)
            .setVectorEstimator(File(modelFolder, "vector_estimator.int8.onnx").absolutePath)
            .setVocoder(File(modelFolder, "vocoder.int8.onnx").absolutePath)
            .setTtsJson(File(modelFolder, "tts.json").absolutePath)
            .setUnicodeIndexer(File(modelFolder, "unicode_indexer.bin").absolutePath)
            .setVoiceStyle(File(modelFolder, "voice.bin").absolutePath)
            .build()
        val modelConfig = OfflineTtsModelConfig.builder()
            .setSupertonic(supertonic)
            .setNumThreads(2)
            .setDebug(false)
            .build()
        val config = OfflineTtsConfig.builder().setModel(modelConfig).build()
        return OfflineTts(config).also { tts = it }
    }

    private fun downloadModel(destination: File) {
        val url = URL(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/" +
                "sherpa-onnx-supertonic-3-tts-int8-2026-05-11.tar.bz2"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 120_000
            instanceFollowRedirects = true
        }
        try {
            connection.connect()
            check(connection.responseCode in 200..299) {
                "Voice download failed (HTTP ${connection.responseCode})."
            }
            connection.inputStream.use { input ->
                FileOutputStream(destination).use { output -> input.copyTo(output) }
            }
            check(destination.length() > 1_000_000L) { "Downloaded voice model is incomplete." }
        } finally {
            connection.disconnect()
        }
    }

    private fun extractSafely(archive: File, destination: File) {
        val base = destination.canonicalFile
        TarArchiveInputStream(
            BZip2CompressorInputStream(BufferedInputStream(FileInputStream(archive)))
        ).use { tar ->
            var entry = tar.nextTarEntry
            while (entry != null) {
                val output = File(destination, entry.name).canonicalFile
                check(output.path.startsWith(base.path + File.separator) || output == base) {
                    "Invalid voice model archive path."
                }
                if (entry.isDirectory) {
                    output.mkdirs()
                } else {
                    output.parentFile?.mkdirs()
                    FileOutputStream(output).use { stream ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            val count = tar.read(buffer)
                            if (count < 0) break
                            stream.write(buffer, 0, count)
                        }
                    }
                }
                entry = tar.nextTarEntry
            }
        }
    }

    private fun playPcm(samples: FloatArray, sampleRate: Int) {
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(minBuffer)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track = audioTrack
        val pcm = ShortArray(samples.size) { index ->
            (samples[index].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        try {
            audioTrack.play()
            var offset = 0
            while (offset < pcm.size) {
                val written = audioTrack.write(pcm, offset, minOf(4096, pcm.size - offset))
                check(written > 0) { "Audio playback stopped unexpectedly." }
                offset += written
            }
            while (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING &&
                audioTrack.playbackHeadPosition < pcm.size) {
                Thread.sleep(20)
            }
        } finally {
            runCatching { audioTrack.stop() }
            audioTrack.release()
            track = null
        }
    }

    fun close() {
        runCatching { track?.pause(); track?.flush(); track?.release() }
        track = null
        tts?.release()
        tts = null
    }
}

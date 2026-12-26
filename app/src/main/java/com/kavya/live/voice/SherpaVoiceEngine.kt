package com.kavya.live.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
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
 * Local Hindi neural voice for Kavya. The ~64 MB voice pack is downloaded once,
 * then synthesis and playback happen entirely on-device.
 *
 * Runtime: sherpa-onnx (Apache-2.0)
 * Voice: Piper hi_IN-priyamvada-medium (model/dataset terms are retained with the model).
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
            val generation = GenerationConfig(sid = 0, speed = 0.96f, silenceScale = 0.25f)
            val audio = engine.generateWithConfigAndCallback(text, generation) { 1 }
            playPcm(audio.samples, audio.sampleRate)
        }
    }

    private fun ensureEngine(): OfflineTts {
        tts?.let { return it }
        val root = File(appContext.filesDir, "kavya-voice")
        val modelFolder = File(root, "vits-piper-hi_IN-priyamvada-medium")
        val modelFile = File(modelFolder, "hi_IN-priyamvada-medium.onnx")
        val tokensFile = File(modelFolder, "tokens.txt")
        if (!modelFile.exists() || !tokensFile.exists()) {
            root.mkdirs()
            val archive = File(root, "priyamvada-medium.tar.bz2")
            downloadModel(archive)
            extractSafely(archive, root)
            archive.delete()
        }
        check(modelFile.exists() && tokensFile.exists()) {
            "Kavya's Hindi voice model could not be installed."
        }
        val model = OfflineTtsVitsModelConfig(
            model = modelFile.absolutePath,
            tokens = tokensFile.absolutePath,
            dataDir = File(modelFolder, "espeak-ng-data").absolutePath
        )
        val modelConfig = OfflineTtsModelConfig(
            vits = model,
            numThreads = 2,
            debug = false
        )
        val config = OfflineTtsConfig(model = modelConfig, maxNumSentences = 1)
        return OfflineTts(config).also { tts = it }
    }

    private fun downloadModel(destination: File) {
        val url = URL(
            "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/" +
                "vits-piper-hi_IN-priyamvada-medium.tar.bz2"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 90_000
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

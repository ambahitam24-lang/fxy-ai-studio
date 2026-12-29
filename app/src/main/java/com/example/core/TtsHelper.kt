package com.example.core

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.io.File
import java.util.Locale

class VoiceTtsController(
    private val context: Context,
    private val onReady: (Boolean) -> Unit,
    private val onSpeakingChanged: (Boolean) -> Unit,
    private val onSynthesisComplete: (File?, String?) -> Unit = { _, _ -> }
) {
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var isInitialized = false
    private var pendingSynthFiles = mutableMapOf<String, File>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            isInitialized = (status == TextToSpeech.SUCCESS)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    onSpeakingChanged(true)
                }

                override fun onDone(utteranceId: String?) {
                    onSpeakingChanged(false)
                    val file = utteranceId?.let { pendingSynthFiles.remove(it) }
                    if (file != null) {
                        onSynthesisComplete(if (file.exists() && file.length() > 0L) file else null, null)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onSpeakingChanged(false)
                    val file = utteranceId?.let { pendingSynthFiles.remove(it) }
                    if (file != null) {
                        onSynthesisComplete(null, "Gagal mensintesis file audio di perangkat.")
                    }
                }
            })
            onReady(isInitialized)
        }
    }

    private fun configureVoice(engine: TextToSpeech, languageTag: String, pitch: Float, speechRate: Float) {
        val locale = Locale.forLanguageTag(languageTag)
        val langResult = engine.setLanguage(locale)
        if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setPitch(pitch.coerceIn(0.6f, 1.6f))
        engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
    }

    fun speak(
        text: String,
        languageTag: String,
        pitch: Float = 1.0f,
        speechRate: Float = 1.0f
    ): Boolean {
        val engine = tts ?: return false
        if (!isInitialized || text.isBlank()) return false
        stopPlayback()
        configureVoice(engine, languageTag, pitch, speechRate)
        val res = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "fxy_tts_${System.currentTimeMillis()}")
        return res == TextToSpeech.SUCCESS
    }

    fun synthesizeToWav(
        text: String,
        languageTag: String,
        pitch: Float = 1.0f,
        speechRate: Float = 1.0f,
        label: String = "fxy_voice"
    ): Boolean {
        val engine = tts ?: return false
        if (!isInitialized || text.isBlank()) return false
        val dir = File(context.cacheDir, "audio_exports").apply { mkdirs() }
        val safeName = label.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "fxy_voice" }
        val outFile = File(dir, "${safeName}_${System.currentTimeMillis()}.wav")
        val utteranceId = "fxy_synth_${System.currentTimeMillis()}"
        pendingSynthFiles[utteranceId] = outFile
        configureVoice(engine, languageTag, pitch, speechRate)
        val res = engine.synthesizeToFile(text, null, outFile, utteranceId)
        if (res != TextToSpeech.SUCCESS) {
            pendingSynthFiles.remove(utteranceId)
            return false
        }
        return true
    }

    fun playFile(file: File, onFinished: () -> Unit = {}): Boolean {
        return try {
            stop()
            val player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    onSpeakingChanged(false)
                    onFinished()
                }
                prepare()
                start()
            }
            mediaPlayer = player
            onSpeakingChanged(true)
            true
        } catch (_: Exception) {
            onSpeakingChanged(false)
            false
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun stop() {
        tts?.stop()
        stopPlayback()
        onSpeakingChanged(false)
    }

    fun shutdown() {
        stopPlayback()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}

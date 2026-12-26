package com.lexicon.dictionary.data

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.lexicon.dictionary.model.PronunciationAccent
import com.lexicon.dictionary.model.SpeechRatePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * On-device Android TextToSpeech service. Never streams audio remotely.
 * Ranks highest-quality offline voices (high/very-high quality, non-network-required) first.
 */
class SpeechService(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false

    private val _activeWord = MutableStateFlow<String?>(null)
    val activeWord: StateFlow<String?> = _activeWord.asStateFlow()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        _activeWord.value = null
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _activeWord.value = null
                    }
                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        _activeWord.value = null
                    }
                })
            }
        }
    }

    fun speak(
        word: String,
        accent: PronunciationAccent,
        ratePreset: SpeechRatePreset = SpeechRatePreset.NATURAL
    ) {
        val cleaned = word.trim()
        val engine = tts ?: return
        if (!ready || cleaned.isEmpty()) return

        if (_activeWord.value == cleaned && engine.isSpeaking) {
            engine.stop()
            _activeWord.value = null
            return
        }

        val locale = if (accent == PronunciationAccent.UK) Locale.UK else Locale.US
        bestOfflineVoice(engine, locale)?.let { voice ->
            engine.voice = voice
        } ?: run {
            engine.language = locale
        }
        engine.setSpeechRate(ratePreset.rate)
        engine.setPitch(1.0f)

        _activeWord.value = cleaned
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        tts?.stop()
        _activeWord.value = null
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private fun bestOfflineVoice(engine: TextToSpeech, target: Locale): Voice? {
        val voices = try { engine.voices } catch (_: Throwable) { null } ?: return null
        return voices
            .filter { voice ->
                !voice.isNetworkConnectionRequired &&
                    voice.locale.language.equals(target.language, ignoreCase = true) &&
                    voice.locale.country.equals(target.country, ignoreCase = true)
            }
            .maxByOrNull { voice ->
                var score = voice.quality * 10
                val n = voice.name.lowercase()
                if (n.contains("local") || n.contains("neural") || n.contains("wavenet")) score += 50
                score -= voice.latency
                score
            }
    }
}

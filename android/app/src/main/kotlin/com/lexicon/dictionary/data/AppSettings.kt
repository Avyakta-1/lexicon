package com.lexicon.dictionary.data

import android.content.Context
import android.content.SharedPreferences
import com.lexicon.dictionary.model.AppAppearance
import com.lexicon.dictionary.model.PronunciationAccent
import com.lexicon.dictionary.model.SpeechRatePreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsState(
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val accent: PronunciationAccent = PronunciationAccent.US,
    val useSerifHeadwords: Boolean = true,
    val showExamplesExpanded: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val saveSearchHistory: Boolean = true,
    val dailyGoal: Int = 10,
    val speechRatePreset: SpeechRatePreset = SpeechRatePreset.NATURAL
)

class AppSettings(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("lexicon_settings", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(load())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    private fun load(): SettingsState = SettingsState(
        appearance = AppAppearance.entries.firstOrNull { it.name == prefs.getString("appearance", null) }
            ?: AppAppearance.SYSTEM,
        accent = PronunciationAccent.entries.firstOrNull { it.name == prefs.getString("accent", null) }
            ?: PronunciationAccent.US,
        useSerifHeadwords = prefs.getBoolean("serif", true),
        showExamplesExpanded = prefs.getBoolean("examples", true),
        hapticsEnabled = prefs.getBoolean("haptics", true),
        saveSearchHistory = prefs.getBoolean("history", true),
        dailyGoal = prefs.getInt("daily_goal", 10).coerceIn(5, 50),
        speechRatePreset = SpeechRatePreset.entries.firstOrNull { it.name == prefs.getString("speech_rate", null) }
            ?: SpeechRatePreset.NATURAL
    )

    fun setAppearance(value: AppAppearance) = update("appearance", value.name) { it.copy(appearance = value) }
    fun setAccent(value: PronunciationAccent) = update("accent", value.name) { it.copy(accent = value) }
    fun setUseSerifHeadwords(value: Boolean) = updateBool("serif", value) { it.copy(useSerifHeadwords = value) }
    fun setShowExamplesExpanded(value: Boolean) = updateBool("examples", value) { it.copy(showExamplesExpanded = value) }
    fun setHapticsEnabled(value: Boolean) = updateBool("haptics", value) { it.copy(hapticsEnabled = value) }
    fun setSaveSearchHistory(value: Boolean) = updateBool("history", value) { it.copy(saveSearchHistory = value) }
    fun setSpeechRatePreset(value: SpeechRatePreset) = update("speech_rate", value.name) { it.copy(speechRatePreset = value) }
    fun setDailyGoal(value: Int) {
        val clamped = value.coerceIn(5, 50)
        prefs.edit().putInt("daily_goal", clamped).apply()
        _state.value = _state.value.copy(dailyGoal = clamped)
    }

    private fun update(key: String, value: String, transform: (SettingsState) -> SettingsState) {
        prefs.edit().putString(key, value).apply()
        _state.value = transform(_state.value)
    }

    private fun updateBool(key: String, value: Boolean, transform: (SettingsState) -> SettingsState) {
        prefs.edit().putBoolean(key, value).apply()
        _state.value = transform(_state.value)
    }
}

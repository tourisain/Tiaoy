package com.tourisain.tiaoy.model

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("tiaoy.settings", Context.MODE_PRIVATE)

    var a4 by mutableIntStateOf(prefs.getInt(KEY_A4, 440).coerceIn(430, 450))
        private set
    var instrumentId by mutableStateOf(prefs.getString(KEY_INSTRUMENT, "guitar") ?: "guitar")
        private set
    var tuningIndex by mutableIntStateOf(prefs.getInt(KEY_TUNING, 0))
        private set
    var bpm by mutableIntStateOf(prefs.getInt(KEY_BPM, 120).coerceIn(30, 300))
        private set
    var beatsPerBar by mutableIntStateOf(prefs.getInt(KEY_BEATS, 4).coerceIn(2, 6))
        private set

    fun updateA4(value: Int) {
        a4 = value.coerceIn(430, 450)
        prefs.edit().putInt(KEY_A4, a4).apply()
    }

    fun setInstrument(id: String, tuning: Int) {
        instrumentId = id
        tuningIndex = tuning
        prefs.edit().putString(KEY_INSTRUMENT, id).putInt(KEY_TUNING, tuning).apply()
    }

    fun setTuning(index: Int) {
        tuningIndex = index
        prefs.edit().putInt(KEY_TUNING, index).apply()
    }

    fun updateBpm(value: Int) {
        bpm = value.coerceIn(30, 300)
        prefs.edit().putInt(KEY_BPM, bpm).apply()
    }

    fun updateBeatsPerBar(value: Int) {
        beatsPerBar = value.coerceIn(2, 6)
        prefs.edit().putInt(KEY_BEATS, beatsPerBar).apply()
    }

    private companion object {
        const val KEY_A4 = "a4"
        const val KEY_INSTRUMENT = "instrument"
        const val KEY_TUNING = "tuning"
        const val KEY_BPM = "bpm"
        const val KEY_BEATS = "beats"
    }
}
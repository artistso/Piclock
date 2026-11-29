package com.piclock.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore("pi_settings")

class SettingsRepository(private val context: Context) {
    private val K_DIAL = stringPreferencesKey("dial_mode")
    private val K_SLICE = intPreferencesKey("slice_len")

    val settings: Flow<PiSettings> = context.settingsStore.data.map { p ->
        PiSettings(
            dialMode = runCatching { DialMode.valueOf(p[K_DIAL] ?: "") }
                .getOrDefault(DialMode.Classic),
            digitSliceLength = (p[K_SLICE] ?: 6).coerceIn(3, 12),
        )
    }

    suspend fun setDialMode(m: DialMode) {
        context.settingsStore.edit { it[K_DIAL] = m.name }
    }

    suspend fun setSliceLength(len: Int) {
        context.settingsStore.edit { it[K_SLICE] = len.coerceIn(3, 12) }
    }

    suspend fun apply(s: PiSettings) {
        context.settingsStore.edit {
            it[K_DIAL] = s.dialMode.name
            it[K_SLICE] = s.digitSliceLength
        }
    }
}
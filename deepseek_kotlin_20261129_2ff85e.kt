package com.piclock.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.piclock.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PiClockViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepository(app)

    val settings: StateFlow<PiSettings> = repo.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, PiSettings())

    private val _digits = MutableStateFlow(PiDigits.FALLBACK)
    val digits: StateFlow<String> = _digits

    init {
        viewModelScope.launch {
            val pool = withContext(Dispatchers.Default) { PiSpigot.decimals(3_000) }
            _digits.value = pool
        }
    }

    fun setDialMode(m: DialMode) = viewModelScope.launch { repo.setDialMode(m) }

    fun setSliceLength(n: Int) = viewModelScope.launch { repo.setSliceLength(n) }

    fun applyPresetJson(json: String, onResult: (Boolean) -> Unit) {
        val parsed = PresetCodec.decode(json)
        if (parsed == null) { onResult(false); return }
        viewModelScope.launch { repo.apply(parsed); onResult(true) }
    }

    fun generateMore(count: Int) {
        if (_digits.value.length >= count) return
        viewModelScope.launch {
            val pool = withContext(Dispatchers.Default) { PiSpigot.decimals(count) }
            _digits.value = pool
        }
    }
}
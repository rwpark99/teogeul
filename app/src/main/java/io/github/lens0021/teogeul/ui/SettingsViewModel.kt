package io.github.lens0021.teogeul.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.lens0021.teogeul.config.SettingsDefaults
import io.github.lens0021.teogeul.config.SettingsKeys
import io.github.lens0021.teogeul.config.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel
    @Inject
    constructor(
        private val repository: SettingsRepository,
    ) : ViewModel() {
        // Hardware keyboard preferences
        val hardwareHangulLayout: StateFlow<String> =
            repository.hardwareHangulLayout.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.HARDWARE_HANGUL_LAYOUT,
            )

        val hardwareAlphabetLayout: StateFlow<String> =
            repository.hardwareAlphabetLayout.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.HARDWARE_ALPHABET_LAYOUT,
            )

        val hardwareUseMoachigi: StateFlow<Boolean> =
            repository.hardwareUseMoachigi.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.HARDWARE_USE_MOACHIGI,
            )

        val hardwareFullMoachigi: StateFlow<Boolean> =
            repository.hardwareFullMoachigi.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.HARDWARE_FULL_MOACHIGI,
            )

        val hardwareFullMoachingiDelay: StateFlow<Int> =
            repository.hardwareFullMoachigiDelay.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.HARDWARE_FULL_MOACHIGI_DELAY,
            )

        // System preferences
        val systemUseStandardJamo: StateFlow<Boolean> =
            repository.systemUseStandardJamo.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_USE_STANDARD_JAMO,
            )

        val systemStartHangulMode: StateFlow<String> =
            repository.systemStartHangulMode.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_START_HANGUL_MODE,
            )

        val systemHardwareLangKeyStroke: StateFlow<String> =
            repository.systemHardwareLangKeyStroke.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_HARDWARE_LANG_KEY_STROKE,
            )

        val systemKeyMappings: StateFlow<String> =
            repository.systemKeyMappings.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_KEY_MAPPINGS,
            )

        val systemShiftSpaceToggle: StateFlow<Boolean> =
            repository.systemShiftSpaceToggle.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_SHIFT_SPACE_TOGGLE,
            )

        val systemRightAltToggle: StateFlow<Boolean> =
            repository.systemRightAltToggle.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_RIGHT_ALT_TOGGLE,
            )

        val systemAutoSwitchIme: StateFlow<Boolean> =
            repository.systemAutoSwitchIme.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_AUTO_SWITCH_IME,
            )

        val systemDebugKeycode: StateFlow<Boolean> =
            repository.systemDebugKeycode.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.SYSTEM_DEBUG_KEYCODE,
            )

        val phonePickerToast: StateFlow<Boolean> =
            repository.phonePickerToast.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                SettingsDefaults.PHONE_PICKER_TOAST,
            )

        fun updatePreference(
            key: String,
            value: Any,
        ) {
            viewModelScope.launch {
                when (value) {
                    is Boolean ->
                        when (key) {
                            "hardware_use_moachigi" -> repository.updateBoolean(SettingsKeys.hardwareUseMoachigi, value)
                            "hardware_full_moachigi" ->
                                repository.updateBoolean(
                                    SettingsKeys.hardwareFullMoachigi,
                                    value,
                                )
                            "system_shift_space_toggle" ->
                                repository.updateBoolean(SettingsKeys.systemShiftSpaceToggle, value)
                            "system_right_alt_toggle" ->
                                repository.updateBoolean(SettingsKeys.systemRightAltToggle, value)
                            "system_auto_switch_ime" ->
                                repository.updateBoolean(SettingsKeys.systemAutoSwitchIme, value)
                            "phone_picker_toast" ->
                                repository.updateBoolean(SettingsKeys.phonePickerToast, value)
                            "system_debug_keycode" ->
                                repository.updateBoolean(SettingsKeys.systemDebugKeycode, value)
                            "system_use_standard_jamo" ->
                                repository.updateBoolean(
                                    SettingsKeys.systemUseStandardJamo,
                                    value,
                                )
                            else -> Unit
                        }
                    is String ->
                        when (key) {
                            "hardware_hangul_layout" ->
                                repository.updateString(
                                    SettingsKeys.hardwareHangulLayout,
                                    value,
                                )
                            "hardware_alphabet_layout" ->
                                repository.updateString(
                                    SettingsKeys.hardwareAlphabetLayout,
                                    value,
                                )
                            "system_start_hangul_mode" ->
                                repository.updateString(SettingsKeys.systemStartHangulMode, value)
                            "system_hardware_lang_key_stroke" ->
                                repository.updateString(SettingsKeys.systemHardwareLangKeyStroke, value)
                            "system_key_mappings" ->
                                repository.updateString(SettingsKeys.systemKeyMappings, value)
                            else -> Unit
                        }
                    is Int ->
                        when (key) {
                            "hardware_full_moachigi_delay" ->
                                repository.updateInt(SettingsKeys.hardwareFullMoachigiDelay, value)
                            else -> Unit
                        }
                    else -> Unit
                }
            }
        }
    }

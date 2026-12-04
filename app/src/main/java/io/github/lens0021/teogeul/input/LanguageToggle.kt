package io.github.lens0021.teogeul.input

import android.view.KeyEvent
import io.github.lens0021.teogeul.config.SettingsValues
import io.github.lens0021.teogeul.korean.EngineMode

/**
 * 한/영 전환 키 판정과 시작 언어 결정 로직.
 * 안드로이드 기기·키보드마다 한/영 키가 서로 다른 키코드로 들어오므로
 * 흔히 쓰이는 키코드를 모두 한/영 전환으로 처리합니다.
 */
data class LanguageToggleOptions(
    val shiftSpaceToggle: Boolean = true,
    val rightAltToggle: Boolean = false,
)

object LanguageToggle {
    /** 별도 설정 없이 항상 한/영 전환으로 처리하는 키코드 */
    val TOGGLE_KEY_CODES: Set<Int> =
        setOf(
            KeyEvent.KEYCODE_LANGUAGE_SWITCH, // 204
            KeyEvent.KEYCODE_KANA, // 218
            KeyEvent.KEYCODE_HENKAN, // 214
            KeyEvent.KEYCODE_MUHENKAN, // 213
            KeyEvent.KEYCODE_EISU, // 212
            KeyEvent.KEYCODE_KATAKANA_HIRAGANA, // 215
        )

    private const val OTHER_MODIFIERS =
        KeyEvent.META_CTRL_ON or KeyEvent.META_ALT_ON or KeyEvent.META_META_ON

    /** 키다운 이벤트 정보로 한/영 전환 키인지 판정합니다. */
    fun isToggleKey(
        keyCode: Int,
        metaState: Int,
        options: LanguageToggleOptions,
    ): Boolean {
        if (keyCode in TOGGLE_KEY_CODES) return true
        if (options.rightAltToggle && keyCode == KeyEvent.KEYCODE_ALT_RIGHT) return true
        if (options.shiftSpaceToggle &&
            keyCode == KeyEvent.KEYCODE_SPACE &&
            (metaState and KeyEvent.META_SHIFT_ON) != 0 &&
            (metaState and OTHER_MODIFIERS) == 0
        ) {
            return true
        }
        return false
    }

    /** 키업 이벤트도 소비해야 하는 키인지 판정합니다(시스템으로 새어 나가 이중 전환되는 것 방지). */
    fun isToggleKeyUp(
        keyCode: Int,
        options: LanguageToggleOptions,
    ): Boolean = keyCode in TOGGLE_KEY_CODES || (options.rightAltToggle && keyCode == KeyEvent.KEYCODE_ALT_RIGHT)

    fun toggled(language: Int): Int = if (language == EngineMode.LANG_EN) EngineMode.LANG_KO else EngineMode.LANG_EN

    /**
     * 입력 시작 시 사용할 언어를 결정합니다.
     * keep_last(기본값)면 현재(=저장된 마지막) 언어를 그대로 유지합니다.
     */
    fun startLanguage(
        mode: String,
        current: Int,
    ): Int =
        when (mode) {
            SettingsValues.START_HANGUL_MODE_START_HANGUL -> EngineMode.LANG_KO
            SettingsValues.START_HANGUL_MODE_START_ENGLISH -> EngineMode.LANG_EN
            "new_input",
            "always",
            -> EngineMode.LANG_KO
            else -> current
        }

    /** 저장된 값을 안전하게 언어 값으로 바꿉니다(값이 없거나 이상하면 한글). */
    fun restoreLanguage(stored: Int?): Int = if (stored == EngineMode.LANG_EN) EngineMode.LANG_EN else EngineMode.LANG_KO
}

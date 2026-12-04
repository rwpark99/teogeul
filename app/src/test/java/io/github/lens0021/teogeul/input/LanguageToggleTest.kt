package io.github.lens0021.teogeul.input

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.BaseInputConnection
import io.github.lens0021.teogeul.config.SettingsValues
import io.github.lens0021.teogeul.korean.EngineMode
import io.github.lens0021.teogeul.korean.HangulEngine
import io.github.lens0021.teogeul.model.KeyMappings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class LanguageToggleTest {
    private val defaults = LanguageToggleOptions()

    @Test
    fun hangulKeyCodesAreToggleKeys() {
        for (code in listOf(204, 218, 214, 213, 212, 215)) {
            assertTrue("keyCode $code", LanguageToggle.isToggleKey(code, 0, defaults))
        }
        assertFalse(LanguageToggle.isToggleKey(KeyEvent.KEYCODE_A, 0, defaults))
    }

    @Test
    fun shiftSpaceToggleIsOptional() {
        val shift = KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        assertTrue(LanguageToggle.isToggleKey(KeyEvent.KEYCODE_SPACE, shift, defaults))
        assertFalse(LanguageToggle.isToggleKey(KeyEvent.KEYCODE_SPACE, 0, defaults))
        assertFalse(
            LanguageToggle.isToggleKey(KeyEvent.KEYCODE_SPACE, shift or KeyEvent.META_CTRL_ON, defaults),
        )
        assertFalse(
            LanguageToggle.isToggleKey(KeyEvent.KEYCODE_SPACE, shift, LanguageToggleOptions(shiftSpaceToggle = false)),
        )
    }

    @Test
    fun rightAltToggleIsOffByDefault() {
        assertFalse(LanguageToggle.isToggleKey(KeyEvent.KEYCODE_ALT_RIGHT, 0, defaults))
        assertTrue(
            LanguageToggle.isToggleKey(KeyEvent.KEYCODE_ALT_RIGHT, 0, LanguageToggleOptions(rightAltToggle = true)),
        )
        assertTrue(LanguageToggle.isToggleKeyUp(KeyEvent.KEYCODE_LANGUAGE_SWITCH, defaults))
        assertFalse(LanguageToggle.isToggleKeyUp(KeyEvent.KEYCODE_ALT_RIGHT, defaults))
    }

    @Test
    fun toggleAlternates() {
        assertEquals(EngineMode.LANG_EN, LanguageToggle.toggled(EngineMode.LANG_KO))
        assertEquals(EngineMode.LANG_KO, LanguageToggle.toggled(EngineMode.LANG_EN))
    }

    @Test
    fun startLanguageKeepsLastByDefault() {
        assertEquals(
            EngineMode.LANG_EN,
            LanguageToggle.startLanguage(SettingsValues.START_HANGUL_MODE_KEEP_LAST, EngineMode.LANG_EN),
        )
        assertEquals(
            EngineMode.LANG_KO,
            LanguageToggle.startLanguage(SettingsValues.START_HANGUL_MODE_START_HANGUL, EngineMode.LANG_EN),
        )
        assertEquals(
            EngineMode.LANG_EN,
            LanguageToggle.startLanguage(SettingsValues.START_HANGUL_MODE_START_ENGLISH, EngineMode.LANG_KO),
        )
    }

    @Test
    fun restoreLanguageFromStoredValue() {
        assertEquals(EngineMode.LANG_EN, LanguageToggle.restoreLanguage(EngineMode.LANG_EN))
        assertEquals(EngineMode.LANG_KO, LanguageToggle.restoreLanguage(EngineMode.LANG_KO))
        assertEquals(EngineMode.LANG_KO, LanguageToggle.restoreLanguage(null))
        assertEquals(EngineMode.LANG_KO, LanguageToggle.restoreLanguage(42))
    }

    @Test
    fun languageSwitchKeyTogglesEveryPressAndIgnoresRepeat() {
        var language = EngineMode.LANG_KO
        val handler = buildHandler(KeyMappings.EMPTY) { language = LanguageToggle.toggled(language) }

        assertTrue(handler.processKeyEvent(down(KeyEvent.KEYCODE_LANGUAGE_SWITCH)))
        assertEquals(EngineMode.LANG_EN, language)
        assertTrue(handler.processKeyEvent(down(KeyEvent.KEYCODE_LANGUAGE_SWITCH, repeat = 1)))
        assertEquals(EngineMode.LANG_EN, language)
        assertTrue(handler.processKeyEvent(down(KeyEvent.KEYCODE_LANGUAGE_SWITCH)))
        assertEquals(EngineMode.LANG_KO, language)
        assertTrue(handler.processKeyEvent(down(KeyEvent.KEYCODE_HENKAN)))
        assertEquals(EngineMode.LANG_EN, language)
    }

    @Test
    fun userMappingOnModifierKeyIsHonored() {
        var toggles = 0
        val handler = buildHandler(KeyMappings.parse("58|toggle_language")) { toggles++ }
        assertTrue(handler.processKeyEvent(down(KeyEvent.KEYCODE_ALT_RIGHT)))
        assertEquals(1, toggles)
        // 매핑 없는 수식키는 시스템에 넘깁니다.
        assertFalse(handler.processKeyEvent(down(KeyEvent.KEYCODE_ALT_LEFT)))
        assertEquals(1, toggles)
    }

    private fun down(
        code: Int,
        repeat: Int = 0,
    ) = KeyEvent(0L, 0L, KeyEvent.ACTION_DOWN, code, repeat, 0)

    private fun buildHandler(
        mappings: KeyMappings,
        toggle: () -> Unit,
    ): KeyEventHandler {
        val hangulEngine = HangulEngine()
        val inputConnection = BaseInputConnection(View(RuntimeEnvironment.getApplication()), true)
        return KeyEventHandler(
            layoutConverter = LayoutConverter(),
            inputConnectionProvider = { inputConnection },
            hangulEngineProvider = { hangulEngine },
            directInputModeProvider = { false },
            alphabetLayoutProvider = { "keyboard_alphabet_qwerty" },
            hardLangKeyProvider = { null },
            keyMappingsProvider = { mappings },
            currentLanguageProvider = { EngineMode.LANG_KO },
            toggleLanguage = toggle,
            resetCharComposition = { hangulEngine.resetComposition() },
            currentInputEditorInfoProvider = { null },
            sendDefaultEditorAction = {},
            markInput = {},
            sendKeyEvent = {},
            openIMEPicker = {},
        )
    }
}

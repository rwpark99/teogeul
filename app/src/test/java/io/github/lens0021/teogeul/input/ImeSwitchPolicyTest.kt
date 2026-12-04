package io.github.lens0021.teogeul.input

import android.content.res.Configuration
import android.view.InputDevice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeSwitchPolicyTest {
    private val btKeyboard =
        ImeSwitchPolicy.KeyboardDevice(
            id = 7,
            isVirtual = false,
            keyboardType = InputDevice.KEYBOARD_TYPE_ALPHABETIC,
            sources = InputDevice.SOURCE_KEYBOARD,
        )
    private val virtualKeyboard = btKeyboard.copy(id = -1, isVirtual = true)
    private val nonAlphabetic = btKeyboard.copy(id = 3, keyboardType = InputDevice.KEYBOARD_TYPE_NON_ALPHABETIC)
    private val noKeyboardSource = btKeyboard.copy(id = 4, sources = InputDevice.SOURCE_TOUCHSCREEN)

    @Test
    fun physicalAlphabeticKeyboardIsDetected() {
        assertTrue(ImeSwitchPolicy.hasPhysicalAlphabeticKeyboard(listOf(virtualKeyboard, btKeyboard)))
    }

    @Test
    fun virtualNonAlphabeticOrNonKeyboardDevicesAreIgnored() {
        assertFalse(ImeSwitchPolicy.hasPhysicalAlphabeticKeyboard(emptyList()))
        assertFalse(ImeSwitchPolicy.hasPhysicalAlphabeticKeyboard(listOf(virtualKeyboard)))
        assertFalse(ImeSwitchPolicy.hasPhysicalAlphabeticKeyboard(listOf(nonAlphabetic)))
        assertFalse(ImeSwitchPolicy.hasPhysicalAlphabeticKeyboard(listOf(noKeyboardSource)))
    }

    @Test
    fun configRequiresKeyboardPresentAndNotHidden() {
        assertTrue(
            ImeSwitchPolicy.configSaysHardwareKeyboard(
                Configuration.KEYBOARD_QWERTY,
                Configuration.HARDKEYBOARDHIDDEN_NO,
            ),
        )
        assertFalse(
            ImeSwitchPolicy.configSaysHardwareKeyboard(
                Configuration.KEYBOARD_NOKEYS,
                Configuration.HARDKEYBOARDHIDDEN_NO,
            ),
        )
        assertFalse(
            ImeSwitchPolicy.configSaysHardwareKeyboard(
                Configuration.KEYBOARD_QWERTY,
                Configuration.HARDKEYBOARDHIDDEN_YES,
            ),
        )
    }

    @Test
    fun attachedIfEitherDevicesOrConfigSaysSo() {
        // 장치 목록에는 있는데 설정이 낡은 경우 → 있다고 본다(전환하지 않음)
        assertTrue(
            ImeSwitchPolicy.isPhysicalKeyboardAttached(
                listOf(btKeyboard),
                Configuration.KEYBOARD_NOKEYS,
                Configuration.HARDKEYBOARDHIDDEN_YES,
            ),
        )
        // 장치 목록은 비었는데 설정은 있다고 하는 경우도 있다고 본다
        assertTrue(
            ImeSwitchPolicy.isPhysicalKeyboardAttached(
                emptyList(),
                Configuration.KEYBOARD_QWERTY,
                Configuration.HARDKEYBOARDHIDDEN_NO,
            ),
        )
        assertFalse(
            ImeSwitchPolicy.isPhysicalKeyboardAttached(
                listOf(virtualKeyboard),
                Configuration.KEYBOARD_NOKEYS,
                Configuration.HARDKEYBOARDHIDDEN_YES,
            ),
        )
    }

    @Test
    fun switchesAwayOnlyWhenEnabledCurrentAndNoKeyboard() {
        assertTrue(ImeSwitchPolicy.shouldSwitchAway(true, true, false))
        assertFalse(ImeSwitchPolicy.shouldSwitchAway(false, true, false)) // 옵션 꺼짐
        assertFalse(ImeSwitchPolicy.shouldSwitchAway(true, false, false)) // 터글이 현재 입력기가 아님
        assertFalse(ImeSwitchPolicy.shouldSwitchAway(true, true, true)) // 물리 키보드 있음
    }

    @Test
    fun debounceIsAboutHalfASecond() {
        assertEquals(500L, ImeSwitchPolicy.DEBOUNCE_MS)
    }
}

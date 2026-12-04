package io.github.lens0021.teogeul.input

import android.content.res.Configuration
import android.view.InputDevice

/**
 * 터글이 다른 입력기로 넘어가야 하는지 판단하는 순수 로직.
 * 입력창이 숨겨졌다는 사실만으로는 절대 전환하지 않고,
 * 실제로 물리 알파벳 키보드가 하나도 없을 때만 전환합니다.
 */
object ImeSwitchPolicy {
    /** 재확인 지연(ms): 블루투스 키보드 연결/해제가 흔들리는 동안 오판을 막습니다. */
    const val DEBOUNCE_MS = 500L

    data class KeyboardDevice(
        val id: Int,
        val isVirtual: Boolean,
        val keyboardType: Int,
        val sources: Int,
    )

    /** 가상이 아니고, 알파벳 키보드이며, 키보드 소스를 가진 장치가 있는가? */
    fun hasPhysicalAlphabeticKeyboard(devices: List<KeyboardDevice>): Boolean =
        devices.any {
            !it.isVirtual &&
                it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC &&
                (it.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
        }

    fun configSaysHardwareKeyboard(
        keyboard: Int,
        hardKeyboardHidden: Int,
    ): Boolean =
        keyboard != Configuration.KEYBOARD_NOKEYS &&
            hardKeyboardHidden == Configuration.HARDKEYBOARDHIDDEN_NO

    /**
     * 장치 목록과 설정 중 하나라도 물리 키보드가 있다고 하면 "있다"로 봅니다.
     * (애매하면 전환하지 않는 쪽으로 판단)
     */
    fun isPhysicalKeyboardAttached(
        devices: List<KeyboardDevice>,
        keyboard: Int,
        hardKeyboardHidden: Int,
    ): Boolean =
        hasPhysicalAlphabeticKeyboard(devices) ||
            configSaysHardwareKeyboard(keyboard, hardKeyboardHidden)

    /** 옵션이 켜져 있고, 터글이 현재 입력기이며, 물리 키보드가 없을 때만 전환합니다. */
    fun shouldSwitchAway(
        autoSwitchEnabled: Boolean,
        teogeulIsCurrentIme: Boolean,
        keyboardAttached: Boolean,
    ): Boolean = autoSwitchEnabled && teogeulIsCurrentIme && !keyboardAttached
}

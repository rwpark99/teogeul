package io.github.lens0021.teogeul.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImeSwitchHelperTest {
    private val teogeul = ImeSwitchHelper.EnabledIme("io.github.lens0021.teogeul/.IMEService", "io.github.lens0021.teogeul")
    private val samsung = ImeSwitchHelper.EnabledIme("com.samsung.android.honeyboard/.service.HoneyBoardService", "com.samsung.android.honeyboard")
    private val legacySamsung = ImeSwitchHelper.EnabledIme("com.sec.android.inputmethod/.SamsungKeypad", "com.sec.android.inputmethod")
    private val swiftKey = ImeSwitchHelper.EnabledIme("com.touchtype.swiftkey/.SwiftKeyKeyboard", "com.touchtype.swiftkey")

    @Test
    fun prefersLastNonSelfImeWhenStillEnabled() {
        val last = swiftKey.id
        assertEquals(
            last,
            ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, samsung, swiftKey), last),
        )
    }

    @Test
    fun ignoresLastNonSelfIfItIsCurrentOrDisabled() {
        assertEquals(
            samsung.id,
            ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, samsung, swiftKey), teogeul.id),
        )
        assertEquals(
            samsung.id,
            ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, samsung), "com.missing/.Ime"),
        )
    }

    @Test
    fun prefersSamsungOverOtherEnabledImeWhenNoLast() {
        assertEquals(
            samsung.id,
            ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, swiftKey, samsung)),
        )
        assertEquals(
            legacySamsung.id,
            ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, swiftKey, legacySamsung)),
        )
    }

    @Test
    fun returnsNullWhenNoSamsungAndNoLast() {
        assertNull(ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul, swiftKey)))
        assertNull(ImeSwitchHelper.fallbackImeId(teogeul.id, listOf(teogeul)))
    }
}

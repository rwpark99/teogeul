package io.github.lens0021.teogeul.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImeStatusHelperTest {
    private val teogeul =
        ImeStatusHelper.InstalledIme(
            "io.github.lens0021.teogeul/.IMEService",
            "io.github.lens0021.teogeul",
            "터글",
        )
    private val samsung =
        ImeStatusHelper.InstalledIme(
            "com.samsung.android.honeyboard/.service.HoneyBoardService",
            "com.samsung.android.honeyboard",
            "삼성 키보드",
        )

    @Test
    fun detectsWhetherTeogeulIsEnabled() {
        assertTrue(ImeStatusHelper.isImeEnabled(teogeul.packageName, listOf(teogeul, samsung)))
        assertFalse(ImeStatusHelper.isImeEnabled(teogeul.packageName, listOf(samsung)))
    }

    @Test
    fun resolvesDefaultImeIdToLabel() {
        assertEquals("터글", ImeStatusHelper.currentImeLabel(teogeul.id, listOf(teogeul, samsung)))
        assertEquals("삼성 키보드", ImeStatusHelper.currentImeLabel(samsung.id, listOf(teogeul, samsung)))
        assertNull(ImeStatusHelper.currentImeLabel(null, listOf(teogeul)))
        assertNull(ImeStatusHelper.currentImeLabel("com.missing/.Ime", listOf(teogeul, samsung)))
    }

    @Test
    fun resolvesLabelByPackagePrefixIfExactIdMissing() {
        assertEquals(
            "삼성 키보드",
            ImeStatusHelper.currentImeLabel(
                "com.samsung.android.honeyboard/.other.Service",
                listOf(samsung),
            ),
        )
    }
}

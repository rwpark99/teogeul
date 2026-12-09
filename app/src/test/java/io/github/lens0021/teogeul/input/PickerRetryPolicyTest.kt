package io.github.lens0021.teogeul.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerRetryPolicyTest {
    @Test
    fun retriesOnceWhenFocusNeverLeft() {
        assertTrue(PickerRetryPolicy.shouldRetry(1, false))
    }

    @Test
    fun doesNotRetryWhenPickerTookFocus() {
        assertFalse(PickerRetryPolicy.shouldRetry(1, true))
    }

    @Test
    fun doesNotRetryBeforeFirstCallOrAfterMax() {
        assertFalse(PickerRetryPolicy.shouldRetry(0, false))
        assertFalse(PickerRetryPolicy.shouldRetry(PickerRetryPolicy.MAX_ATTEMPTS, false))
    }

    @Test
    fun pickerClosedWhenFocusReturnsAfterLoss() {
        assertTrue(PickerRetryPolicy.pickerClosed(1, true, true))
    }

    @Test
    fun pickerNotClosedWhileFocusIsAway() {
        assertFalse(PickerRetryPolicy.pickerClosed(1, true, false))
    }

    @Test
    fun pickerNotClosedIfFocusNeverLeft() {
        assertFalse(PickerRetryPolicy.pickerClosed(1, false, true))
        assertFalse(PickerRetryPolicy.pickerClosed(0, true, true))
    }

    @Test
    fun activityOutlivesTheRetryCheck() {
        assertTrue(PickerRetryPolicy.LIFETIME_MS > PickerRetryPolicy.RETRY_CHECK_DELAY_MS * 10)
    }
}

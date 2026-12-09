package io.github.lens0021.teogeul.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PickerRetryPolicyTest {
    @Test
    fun retriesWhileWindowStillHasFocusAndAttemptsRemain() {
        assertTrue(PickerRetryPolicy.shouldRetry(1, true))
        assertTrue(PickerRetryPolicy.shouldRetry(PickerRetryPolicy.MAX_ATTEMPTS - 1, true))
    }

    @Test
    fun stopsWhenFocusMovedToThePicker() {
        assertFalse(PickerRetryPolicy.shouldRetry(1, false))
    }

    @Test
    fun stopsAfterMaxAttempts() {
        assertFalse(PickerRetryPolicy.shouldRetry(PickerRetryPolicy.MAX_ATTEMPTS, true))
    }
}

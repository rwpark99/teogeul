package io.github.lens0021.teogeul.input

import io.github.lens0021.teogeul.input.PhonePickerPlan.Action
import org.junit.Assert.assertEquals
import org.junit.Test

class PhonePickerPlanTest {
    @Test
    fun screenOnAndUnlockedShowsPickerDirectly() {
        assertEquals(Action.DIRECT, PhonePickerPlan.decide(true, false, true))
        assertEquals(Action.DIRECT, PhonePickerPlan.decide(true, false, false))
    }

    @Test
    fun screenOffUsesNotification() {
        assertEquals(Action.NOTIFICATION, PhonePickerPlan.decide(false, false, true))
    }

    @Test
    fun lockedUsesNotification() {
        assertEquals(Action.NOTIFICATION, PhonePickerPlan.decide(true, true, true))
    }

    @Test
    fun noNotificationPermissionFallsBackToDirect() {
        assertEquals(
            Action.DIRECT_NO_NOTIFICATION_PERMISSION,
            PhonePickerPlan.decide(false, true, false),
        )
    }
}

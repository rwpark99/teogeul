package io.github.lens0021.teogeul.input

/**
 * '휴대폰에서 입력 방식 선택' 추천 버튼이 무엇을 할지 정하는 순수 로직.
 * - 화면이 켜져 있고 잠금이 아니면 선택 창을 바로 띄웁니다(오래 유지되는 쪽이 낫기 때문).
 * - 꺼져 있거나 잠겨 있으면 알림을 보냅니다.
 * - 알림을 못 보내면(권한 없음) 그래도 선택 창을 직접 띄워 봅니다.
 */
object PhonePickerPlan {
    enum class Action { DIRECT, NOTIFICATION, DIRECT_NO_NOTIFICATION_PERMISSION }

    fun decide(
        screenInteractive: Boolean,
        keyguardLocked: Boolean,
        notificationsEnabled: Boolean,
    ): Action =
        when {
            screenInteractive && !keyguardLocked -> Action.DIRECT
            notificationsEnabled -> Action.NOTIFICATION
            else -> Action.DIRECT_NO_NOTIFICATION_PERMISSION
        }
}

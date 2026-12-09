package io.github.lens0021.teogeul.input

/**
 * 입력 방식 선택 창 호출 타이밍을 정하는 순수 로직.
 *
 * - 선택 창은 한 번만 띄웁니다. 우리 창이 포커스를 잃었으면(=선택 창이 포커스를 가져갔으면) 뜬 것으로 보고 다시 부르지 않습니다.
 * - 포커스를 한 번도 잃지 않았을 때만(시스템이 호출을 무시했을 가능성) 한 번 더 시도합니다.
 * - 선택 창이 닫히기 전에 투명 액티비티를 끝내면 시스템이 선택 창을 같이 닫으므로,
 *   포커스가 돌아오거나(닫힘) 입력기가 바뀌거나 [LIFETIME_MS]가 지나기 전에는 끝내지 않습니다.
 */
object PickerRetryPolicy {
    const val MAX_ATTEMPTS = 2
    const val FIRST_DELAY_MS = 250L
    const val RETRY_CHECK_DELAY_MS = 1500L
    const val CLOSE_DELAY_MS = 300L

    /** 선택 창을 띄운 뒤 투명 액티비티를 살려 두는 최대 시간. */
    const val LIFETIME_MS = 60_000L

    /** 잠금 해제 등을 기다리느라 선택 창을 못 띄우고 있을 때의 최대 대기 시간. */
    const val NEVER_STARTED_LIFETIME_MS = 120_000L

    /** [attemptsDone]번 부른 뒤 다시 부를지 여부. */
    fun shouldRetry(
        attemptsDone: Int,
        windowLostFocusSinceCall: Boolean,
    ): Boolean = attemptsDone in 1 until MAX_ATTEMPTS && !windowLostFocusSinceCall

    /** 호출 뒤 포커스를 잃었다가 되찾았다면 선택 창이 닫힌 것으로 본다. */
    fun pickerClosed(
        attemptsDone: Int,
        windowLostFocusSinceCall: Boolean,
        windowHasFocus: Boolean,
    ): Boolean = attemptsDone > 0 && windowLostFocusSinceCall && windowHasFocus
}

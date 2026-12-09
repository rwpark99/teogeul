package io.github.lens0021.teogeul.input

/**
 * 입력 방식 선택 창 호출을 몇 번, 언제 다시 시도할지 정하는 순수 로직.
 * 선택 창은 창이 포커스를 얻은 직후에 부르면 시스템이 무시하는 경우가 있어
 * 잠깐 기다렸다가 부르고, 아직 우리 창에 포커스가 남아 있으면(=선택 창이 안 뜬 듯하면) 다시 시도합니다.
 */
object PickerRetryPolicy {
    const val MAX_ATTEMPTS = 3
    const val FIRST_DELAY_MS = 250L
    const val RETRY_DELAY_MS = 900L

    /** [attemptsDone]번 시도한 뒤 다시 시도해야 하는가? */
    fun shouldRetry(
        attemptsDone: Int,
        windowStillHasFocus: Boolean,
    ): Boolean = attemptsDone < MAX_ATTEMPTS && windowStillHasFocus
}

package io.github.lens0021.teogeul.input

/**
 * 물리 키보드가 없을 때 터글이 넘길 입력기를 고릅니다.
 * [switchToPreviousInputMethod]는 호출 쪽에서 먼저 시도하고,
 * 그게 실패했을 때만 이 헬퍼의 폴백 ID를 사용합니다.
 */
object ImeSwitchHelper {
    val SAMSUNG_KEYBOARD_PACKAGES: Set<String> =
        setOf(
            "com.samsung.android.honeyboard",
            "com.sec.android.inputmethod",
        )

    data class EnabledIme(
        val id: String,
        val packageName: String,
    )

    /**
     * 직전에 쓰던 입력기(아직 활성화되어 있고 터글이 아닌 경우)를 우선하고,
     * 없으면 삼성 키보드, 그것도 없으면 null(호출 쪽이 다음 입력기로 넘김)을 반환합니다.
     */
    fun fallbackImeId(
        currentImeId: String?,
        enabled: List<EnabledIme>,
        lastNonSelfImeId: String? = null,
    ): String? {
        fun isSelf(id: String): Boolean = currentImeId != null && id == currentImeId

        if (lastNonSelfImeId != null &&
            !isSelf(lastNonSelfImeId) &&
            enabled.any { it.id == lastNonSelfImeId }
        ) {
            return lastNonSelfImeId
        }

        return enabled
            .firstOrNull { it.packageName in SAMSUNG_KEYBOARD_PACKAGES && !isSelf(it.id) }
            ?.id
    }
}

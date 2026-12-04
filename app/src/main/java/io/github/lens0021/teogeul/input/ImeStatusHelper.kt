package io.github.lens0021.teogeul.input

/** 시스템 입력기 목록에서 터글 활성 여부와 현재 선택된 입력기 이름을 고릅니다. */
object ImeStatusHelper {
    data class InstalledIme(
        val id: String,
        val packageName: String,
        val label: String,
    )

    fun isImeEnabled(
        packageName: String,
        enabled: List<InstalledIme>,
    ): Boolean = enabled.any { it.packageName == packageName }

    /** DEFAULT_INPUT_METHOD ID를 표시 이름(loadLabel)으로 바꿉니다. */
    fun currentImeLabel(
        currentImeId: String?,
        installed: List<InstalledIme>,
    ): String? {
        if (currentImeId.isNullOrEmpty()) return null
        return installed.firstOrNull { it.id == currentImeId }?.label
            ?: installed.firstOrNull { currentImeId.startsWith(it.packageName + "/") }?.label
    }
}

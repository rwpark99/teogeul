package io.github.lens0021.teogeul.ui

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.inputmethod.InputMethodManager

/**
 * 입력 방식 선택 창을 휴대폰(기본 디스플레이) 화면에서 띄우기 위한 투명 액티비티.
 * DeX 확장 화면에서 선택 창에 삼성 키보드만 보일 때의 우회용입니다.
 */
class PickerOnPhoneActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var shown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !shown) {
            shown = true
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showInputMethodPicker()
            handler.postDelayed({ finish() }, 1500L)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

package io.github.lens0021.teogeul.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import io.github.lens0021.teogeul.input.PickerRetryPolicy

/**
 * 입력 방식 선택 창을 휴대폰(기본 디스플레이) 화면에서 띄우기 위한 투명 액티비티.
 * Samsung DeX 확장 화면에서 선택 창에 삼성 키보드만 보일 때의 우회용입니다.
 *
 * - 창이 포커스를 얻고(잠금 해제 포함) 잠깐 기다린 뒤 선택 창을 부릅니다.
 * - 아직 우리 창에 포커스가 남아 있으면 선택 창이 안 뜬 것으로 보고 짧게 다시 시도합니다.
 */
class PickerOnPhoneActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var attempts = 0
    private var keyguardReady = false
    private var hasFocus = false
    private var started = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wakeScreen()
        // 잠금화면 위에도 이 투명 창을 띄워야 잠금 해제 요청과 선택 창이 동작합니다.
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        if (keyguard.isKeyguardLocked) {
            // 잠금 상태면 해제된 뒤에 선택 창을 띄웁니다.
            keyguard.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        keyguardReady = true
                        startIfReady()
                    }

                    override fun onDismissCancelled() {
                        finish()
                    }

                    override fun onDismissError() {
                        finish()
                    }
                },
            )
        } else {
            keyguardReady = true
        }
    }

    @Suppress("DEPRECATION")
    private fun wakeScreen() {
        if (Build.VERSION.SDK_INT >= 27) {
            setTurnScreenOn(true)
        } else {
            window.addFlags(WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        this.hasFocus = hasFocus
        if (hasFocus) {
            startIfReady()
        }
    }

    private fun startIfReady() {
        if (started || !keyguardReady || !hasFocus) return
        started = true
        handler.postDelayed({ attempt() }, PickerRetryPolicy.FIRST_DELAY_MS)
    }

    private fun attempt() {
        if (isFinishing || isDestroyed) return
        attempts++
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
        handler.postDelayed({
            if (PickerRetryPolicy.shouldRetry(attempts, this.hasFocus)) {
                attempt()
            } else {
                // 우리 창에서 포커스가 빠져나갔으면 선택 창이 뜬 것으로 보고 알림을 지웁니다.
                if (!this.hasFocus) {
                    PickerNotification.cancel(this)
                }
                finish()
            }
        }, PickerRetryPolicy.RETRY_DELAY_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

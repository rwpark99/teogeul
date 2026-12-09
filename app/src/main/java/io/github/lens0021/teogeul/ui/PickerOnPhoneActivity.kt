package io.github.lens0021.teogeul.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import io.github.lens0021.teogeul.R
import io.github.lens0021.teogeul.input.PickerRetryPolicy

/**
 * 입력 방식 선택 창을 휴대폰(기본 디스플레이) 화면에서 띄우기 위한 투명 액티비티.
 * Samsung DeX 확장 화면에서 선택 창에 삼성 키보드만 보일 때의 우회용입니다.
 *
 * rw12: 선택 창을 한 번만 띄우고, 선택 창이 닫히거나 입력기가 바뀌거나 [PickerRetryPolicy.LIFETIME_MS]가
 * 지날 때까지 이 액티비티를 끝내지 않습니다. (AOSP는 포커스를 가진 창의 클라이언트가 바뀌거나 창이 사라지면
 * 선택 창을 같이 닫으므로, rw10/rw11처럼 1초 남짓 뒤에 finish()하면 선택 창이 금방 닫힙니다.)
 */
class PickerOnPhoneActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var showToast = false
    private var attempts = 0
    private var keyguardReady = false
    private var hasFocus = false
    private var started = false
    private var lostFocusSinceCall = false
    private var finishing = false

    private val defaultImeObserver =
        object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                if (attempts == 0) return
                PhonePicker.toast(this@PickerOnPhoneActivity, showToast, R.string.picker_toast_ime_changed)
                finishSoon()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showToast = intent.getBooleanExtra(PhonePicker.EXTRA_SHOW_TOAST, false)
        wakeScreen()

        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD),
            false,
            defaultImeObserver,
        )
        // 잠금 해제 등으로 끝내 선택 창을 못 띄우는 경우를 위한 안전장치.
        handler.postDelayed({ if (attempts == 0) finish() }, PickerRetryPolicy.NEVER_STARTED_LIFETIME_MS)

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
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        this.hasFocus = hasFocus
        if (!hasFocus) {
            // 선택 창을 부른 뒤 포커스가 빠졌다면 선택 창이 포커스를 가져간 것으로 봅니다.
            if (attempts > 0) lostFocusSinceCall = true
            return
        }
        if (PickerRetryPolicy.pickerClosed(attempts, lostFocusSinceCall, true)) {
            PhonePicker.toast(this, showToast, R.string.picker_toast_picker_closed)
            finishSoon()
        } else {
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
        lostFocusSinceCall = false
        PhonePicker.toast(
            this,
            showToast,
            if (attempts == 1) R.string.picker_toast_picker_called else R.string.picker_toast_picker_retry,
        )
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
        // 선택 창을 띄웠으니 알림은 지웁니다.
        PickerNotification.cancel(this)

        // 포커스를 한 번도 잃지 않았다면 시스템이 호출을 무시했을 수 있으므로 한 번만 다시 시도합니다.
        handler.postDelayed({
            if (PickerRetryPolicy.shouldRetry(attempts, lostFocusSinceCall)) attempt()
        }, PickerRetryPolicy.RETRY_CHECK_DELAY_MS)
        // 선택 창은 넉넉히 살려 두고, 그 뒤에 정리합니다.
        handler.postDelayed({ finish() }, PickerRetryPolicy.LIFETIME_MS)
    }

    private fun finishSoon() {
        if (finishing) return
        finishing = true
        handler.postDelayed({ finish() }, PickerRetryPolicy.CLOSE_DELAY_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        contentResolver.unregisterContentObserver(defaultImeObserver)
        super.onDestroy()
    }
}

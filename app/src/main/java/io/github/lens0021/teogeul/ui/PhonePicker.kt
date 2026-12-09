package io.github.lens0021.teogeul.ui

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.view.Display
import android.widget.Toast
import androidx.annotation.StringRes
import io.github.lens0021.teogeul.BuildConfig
import io.github.lens0021.teogeul.R
import io.github.lens0021.teogeul.input.PhonePickerPlan

/** '휴대폰에서 입력 방식 선택' 버튼들이 공통으로 쓰는 동작과 진단 토스트. */
object PhonePicker {
    const val EXTRA_SHOW_TOAST = "show_toast"

    /** 진단용 토스트. 어느 버전/어느 경로가 실행됐는지 알 수 있게 버전을 앞에 붙입니다. */
    fun toast(
        context: Context,
        enabled: Boolean,
        @StringRes message: Int,
    ) {
        if (!enabled) return
        Toast
            .makeText(context, "[${BuildConfig.VERSION_NAME}] " + context.getString(message), Toast.LENGTH_LONG)
            .show()
    }

    /** 투명 액티비티를 기본 디스플레이(휴대폰 화면, 0)에서 열어 선택 창을 띄웁니다. */
    fun launchDirect(
        context: Context,
        showToast: Boolean,
        @StringRes toastMessage: Int,
    ) {
        toast(context, showToast, toastMessage)
        val intent =
            Intent(context, PickerOnPhoneActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_SHOW_TOAST, showToast)
        try {
            val options = ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY)
            context.startActivity(intent, options.toBundle())
        } catch (_: Exception) {
            context.startActivity(intent)
        }
    }

    /** 화면 상태에 따라 직접 띄우거나 알림을 보냅니다. */
    fun smartLaunch(
        context: Context,
        showToast: Boolean,
    ) {
        val power = context.getSystemService(PowerManager::class.java)
        val keyguard = context.getSystemService(KeyguardManager::class.java)
        val action =
            PhonePickerPlan.decide(
                screenInteractive = power?.isInteractive ?: true,
                keyguardLocked = keyguard?.isKeyguardLocked ?: false,
                notificationsEnabled = PickerNotification.canPost(context),
            )
        when (action) {
            PhonePickerPlan.Action.DIRECT ->
                launchDirect(context, showToast, R.string.picker_toast_direct)
            PhonePickerPlan.Action.NOTIFICATION -> {
                PickerNotification.send(context, showToast)
                toast(context, showToast, R.string.picker_toast_notification_sent_screen_off)
            }
            PhonePickerPlan.Action.DIRECT_NO_NOTIFICATION_PERMISSION ->
                launchDirect(context, showToast, R.string.picker_toast_direct_no_permission)
        }
    }
}

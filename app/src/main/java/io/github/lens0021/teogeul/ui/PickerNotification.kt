package io.github.lens0021.teogeul.ui

import android.app.ActivityOptions
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.view.Display
import io.github.lens0021.teogeul.R

/**
 * 휴대폰에 "입력 방식 선택" 알림을 보냅니다.
 * 알림을 누르면 기본 디스플레이(휴대폰 화면)에서 투명 액티비티가 열려 선택 창을 띄웁니다.
 * 알림 → 브로드캐스트/서비스 → 액티비티 같은 트램펄린을 쓰지 않고 PendingIntent.getActivity로 바로 엽니다.
 *
 * rw11: 알림은 알림창·잠금화면에 계속 남고(ongoing, 자동 삭제 안 함) [TIMEOUT_MS] 뒤에 자동으로 사라집니다.
 * fullScreenIntent를 함께 달면 AOSP 기준으로 화면이 켜져 있을 때는 위쪽 팝업(heads-up)이
 * 사용자가 치우거나 알림이 사라질 때까지 남고, 화면이 꺼졌거나 잠겨 있으면 액티비티를 바로 띄웁니다.
 */
object PickerNotification {
    const val CHANNEL_ID = "ime_picker_phone"
    const val NOTIFICATION_ID = 0x7E01

    /** 누르지 않아도 알림이 자동으로 사라지는 시간 (2분). */
    const val TIMEOUT_MS = 2 * 60 * 1000L

    fun canPost(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled()
    }

    fun send(
        context: Context,
        showToast: Boolean = false,
    ) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context, manager)

        val intent =
            Intent(context, PickerOnPhoneActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(PhonePicker.EXTRA_SHOW_TOAST, showToast)
        // DeX 알림창에서 눌러도 휴대폰(기본 디스플레이)에서 열리도록 지정합니다.
        val options = ActivityOptions.makeBasic().setLaunchDisplayId(Display.DEFAULT_DISPLAY)
        val pendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                options.toBundle(),
            )

        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.picker_notification_title))
                .setContentText(context.getString(R.string.picker_notification_text))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(pendingIntent)
                // 위쪽 팝업을 오래 띄우고, 꺼진/잠긴 화면에서는 바로 열기 위한 설정입니다.
                .setFullScreenIntent(pendingIntent, true)
                .setOngoing(true)
                .setAutoCancel(false)
                .setTimeoutAfter(TIMEOUT_MS)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    /** 선택 창을 띄운 뒤 알림을 지웁니다. */
    fun cancel(context: Context) {
        context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    private fun ensureChannel(
        context: Context,
        manager: NotificationManager,
    ) {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.picker_notification_channel),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.picker_notification_channel_description)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 250, 150, 250)
            }
        manager.createNotificationChannel(channel)
    }
}

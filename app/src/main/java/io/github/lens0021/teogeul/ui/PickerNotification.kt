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
 */
object PickerNotification {
    const val CHANNEL_ID = "ime_picker_phone"
    const val NOTIFICATION_ID = 0x7E01

    fun canPost(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled()
    }

    fun send(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(context, manager)

        val intent =
            Intent(context, PickerOnPhoneActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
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
                .setAutoCancel(true)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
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

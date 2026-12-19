package com.nguyenminhson.yoheoha.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.nguyenminhson.yoheoha.MainActivity
import com.nguyenminhson.yoheoha.R

object TaskNotificationHelper {

    const val CHANNEL_MAIN_TASKS = "yohe_oha_task_reminders"
    const val CHANNEL_MINI_EVENTS = "yohe_oha_mini_events"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val mainChannel = NotificationChannel(
            CHANNEL_MAIN_TASKS,
            "Nhắc lịch nhiệm vụ hàng ngày",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Nhắc trước khung giờ nhiệm vụ 15 phút để check-in x2 điểm."
            enableVibration(true)
        }

        val miniEventChannel = NotificationChannel(
            CHANNEL_MINI_EVENTS,
            "Mini Event bất ngờ & Quỹ Lì xì",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo ngay khi có Mini Event bất ngờ lành mạnh."
            enableVibration(true)
        }

        manager.createNotificationChannel(mainChannel)
        manager.createNotificationChannel(miniEventChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun showMainTaskNotification(
        context: Context,
        notificationId: Int,
        title: String,
        startTime: String,
        endTime: String,
        tip: String?
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val shortTip = tip?.trim()?.takeIf { it.isNotEmpty() }?.let { " $it" } ?: ""
        val contentText = "Check-in khung $startTime–$endTime để nhận x2 điểm!$shortTip"

        val notification = NotificationCompat.Builder(context, CHANNEL_MAIN_TASKS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Sắp đến giờ: $title ($startTime)")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(buildOpenAppIntent(context, notificationId))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showMiniEventNotification(
        context: Context,
        notificationId: Int,
        title: String,
        durationMinutes: Int,
        basePoints: Int,
        tip: String?
    ) {
        if (!hasNotificationPermission(context)) return
        createNotificationChannels(context)

        val shortTip = tip?.trim()?.takeIf { it.isNotEmpty() }?.let { " $it" } ?: ""
        val contentText = "$title ($durationMinutes phút • +$basePoints điểm Quỹ Lì xì).$shortTip"

        val notification = NotificationCompat.Builder(context, CHANNEL_MINI_EVENTS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Mini Event bất ngờ vừa xuất hiện!")
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setContentIntent(buildOpenAppIntent(context, notificationId))
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun dismissNotification(context: Context, notificationId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    private fun buildOpenAppIntent(context: Context, requestCode: Int): PendingIntent {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

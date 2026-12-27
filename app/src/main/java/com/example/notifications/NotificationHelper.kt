package com.example.notifications

import android.Manifest
import android.app.AlarmManager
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
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    const val CHANNEL_ID = "liqaa_meetings_channel"
    const val CHANNEL_DM_ID = "madasadaf_dm_channel"
    const val CHANNEL_CALL_ID = "madasadaf_call_channel"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_ROOM_CODE = "extra_room_code"
    const val EXTRA_OPEN_PEER_ID = "extra_open_peer_id"
    const val EXTRA_CALL_IS_VIDEO = "extra_call_is_video"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val meetingsChannel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                enableVibration(true)
            }
            val dmChannel = NotificationChannel(
                CHANNEL_DM_ID,
                "رسائل مَدَى سَدْف الخاصة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات فورية للرسائل الخاصة والردود الجديدة"
                enableVibration(true)
            }
            val callChannel = NotificationChannel(
                CHANNEL_CALL_ID,
                "مكالمات مَدَى سَدْف الواردة",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "تنبيهات المكالمات الصوتية والمرئية الواردة"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 400L, 250L, 400L, 250L, 400L)
            }
            manager.createNotificationChannel(meetingsChannel)
            manager.createNotificationChannel(dmChannel)
            manager.createNotificationChannel(callChannel)
        }
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun showInstantNotification(
        context: Context,
        title: String,
        body: String,
        roomCode: String? = null
    ) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (roomCode != null) {
                putExtra(EXTRA_ROOM_CODE, roomCode)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % 100000).toInt(), notification)
        }
    }

    fun showDirectMessageNotification(
        context: Context,
        peerId: Long,
        senderName: String,
        preview: String
    ) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PEER_ID, peerId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("dm_$peerId").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_DM_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("رسالة جديدة من $senderName")
            .setContentText(preview)
            .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((200000 + (peerId % 50000)).toInt(), notification)
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callerName: String,
        roomCode: String,
        isVideo: Boolean
    ) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val callKind = if (isVideo) "مكالمة فيديو واردة" else "مكالمة صوتية واردة"
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ROOM_CODE, roomCode)
            putExtra(EXTRA_CALL_IS_VIDEO, isVideo)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            ("call_$roomCode").hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_CALL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("$callKind • $callerName")
            .setContentText("اضغط للرد والانضمام فوراً إلى غرفة الاتصال ($roomCode)")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, "الرد والانضمام", pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((300000 + (roomCode.hashCode() and 0x7FFF)), notification)
        }
    }

    fun scheduleMeetingReminder(
        context: Context,
        meetingId: Long,
        title: String,
        roomCode: String,
        triggerAtMillis: Long
    ) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, MeetingReminderReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, "تذكير باجتماع: $title")
            putExtra(EXTRA_BODY, "حان وقت الجلسة! رمز الغرفة: $roomCode — اضغط للانضمام الآن.")
            putExtra(EXTRA_ROOM_CODE, roomCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            meetingId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }
}

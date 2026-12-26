package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MeetingReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE)
            ?: "تذكير بموعد اجتماع"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY)
            ?: "لديك جلسة مجدولة على منصة مَدَى سَدْف تبدأ الآن."
        val roomCode = intent.getStringExtra(NotificationHelper.EXTRA_ROOM_CODE)
        NotificationHelper.showInstantNotification(
            context = context,
            title = title,
            body = body,
            roomCode = roomCode
        )
    }
}

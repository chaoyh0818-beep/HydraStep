package com.cookandroid.dailyhealthcare

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

class HydrationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Android 13+ 알림 퍼미션 체크
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        // 1) 알림 표시 (기존 그대로)
        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("물 마실 시간 💧")
            .setContentText("물을 한 잔 마셔보세요!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        NotificationManagerCompat.from(context)
            .notify(System.currentTimeMillis().toInt(), builder.build())

        // 2) 다음 알람 재등록 (간격 기반)
        val prefs = context.getSharedPreferences("interval_alarm", Context.MODE_PRIVATE)
        val fromIntent = intent?.getLongExtra("interval_ms", -1L) ?: -1L
        val intervalMs = if (fromIntent > 0L) fromIntent else prefs.getLong("interval_ms", 0L)
        if (intervalMs <= 0L) return

        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val nextTrigger = System.currentTimeMillis() + intervalMs

        val nextIntent = Intent(context, HydrationReceiver::class.java).apply {
            putExtra("interval_ms", intervalMs)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            1001,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // ✅ Android 12+ 권한 체크 + 예외 처리
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            // 정확 알람 권한이 없으면 폴백(정확도↓)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pi)
            return
        }

        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pi)
        } catch (se: SecurityException) {
            // 혹시라도 런타임에 막히면 폴백
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTrigger, pi)
        }
    }
}


package com.cookandroid.dailyhealthcare

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.cookandroid.dailyhealthcare.databinding.ActivityAlarmIntervalBinding

class AlarmIntervalActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAlarmIntervalBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAlarmIntervalBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.timePicker.setIs24HourView(true)

        binding.timePicker.setOnTimeChangedListener { _, h, m ->
            binding.tvPreview.text = String.format("%02d시간 %02d분마다 알림이 울립니다", h, m)
        }

        binding.btnSetAlarm.setOnClickListener {
            val h = binding.timePicker.hour
            val m = binding.timePicker.minute
            if (h == 0 && m == 0) {
                Toast.makeText(this, "1분 이상으로 설정해주세요.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val intervalMs = h * 60 * 60 * 1000L + m * 60 * 1000L
            scheduleHydrationReminder(intervalMs)
            Toast.makeText(this,
                String.format("%02d시간 %02d분마다 알림이 설정되었습니다.", h, m),
                Toast.LENGTH_SHORT
            ).show()
            finish()
        }
    }

    private fun scheduleHydrationReminder(intervalMillis: Long) {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, HydrationReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            this, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + intervalMillis
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            intervalMillis,
            pi
        )
    }
}

package com.cookandroid.dailyhealthcare

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.animation.OvershootInterpolator
import android.widget.Toast
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.cookandroid.dailyhealthcare.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    companion object {
        const val CHANNEL_ID = "hydration_reminders"
        private const val REQ_CODE_REMINDER = 1001
    }

    private lateinit var binding: ActivityMainBinding
    private var goal = 0
    private var progress = 0
    private var selectedDrinkMl = 100
    private var fillAnimator: ValueAnimator? = null

    private val requestNotifPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 필요 시 처리 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        createNotificationChannel()
        requestPostNotificationsIfNeeded()

        binding.progressBar.max = 100

        // 알람 설정 버튼 (FloatingActionButton)
        binding.fabSetAlarm.setOnClickListener {
            startActivity(Intent(this, AlarmIntervalActivity::class.java))
        }

        // 목표 설정 버튼
        binding.btnSetGoal.setOnClickListener {
            val input = binding.etGoal.text.toString()
            if (input.isNotEmpty()) {
                goal = input.toInt()
                progress = 0
                updateProgressBar()
                updateStatusPanel()
                Toast.makeText(this, "목표가 ${goal}ml로 설정되었습니다.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "목표(ml)를 입력하세요.", Toast.LENGTH_SHORT).show()
            }
        }

        // SeekBar 초기화
        selectedDrinkMl = 0
        binding.sliderDrink.max = 3000
        binding.sliderDrink.progress = 0

        binding.sliderDrink.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val snapped = (progress / 100) * 100     // 100mL 단위
                    if (snapped != progress) binding.sliderDrink.progress = snapped
                    selectedDrinkMl = snapped
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

// 기록 후 리셋
        binding.btnDrink.setOnClickListener {
            if (goal == 0) {
                Toast.makeText(this, "먼저 목표를 설정해주세요!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            progress += selectedDrinkMl
            updateProgressBar(); updateStatusPanel()
            if (progress >= goal) { showGoalAchievedDialog(); cancelHydrationReminder() }
            binding.sliderDrink.progress = 0
            selectedDrinkMl = 0
        }
    }

    // 물 채워지는 애니메이션
    private fun updateBodyFill() {
        val fillDrawable = binding.imgBodyFill.drawable as? android.graphics.drawable.ClipDrawable
        if (fillDrawable == null) return

        // 목표 없으면 비우기
        if (goal <= 0) {
            fillAnimator?.cancel()
            fillDrawable.level = 0
            return
        }

        val targetLevel = ((progress.toFloat() / goal).coerceIn(0f, 1f) * 10000).toInt()
        if (fillDrawable.level == targetLevel) return

        // 이전 애니메이션 정리
        fillAnimator?.cancel()

        fillAnimator = ValueAnimator.ofInt(fillDrawable.level, targetLevel).apply {
            duration = 600L
            interpolator = OvershootInterpolator(0.8f)
            addUpdateListener { anim ->
                fillDrawable.level = anim.animatedValue as Int
            }
            // 끝나고 살짝 물결 효과
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    val wobbleFrom = (targetLevel - 150).coerceAtLeast(0)
                    val wobbleTo = (targetLevel + 150).coerceAtMost(10000)
                    ValueAnimator.ofInt(wobbleFrom, wobbleTo, targetLevel).apply {
                        duration = 350L
                        addUpdateListener { w ->
                            fillDrawable.level = w.animatedValue as Int
                        }
                    }.start()
                }
            })
        }
        fillAnimator?.start()
    }


    // 진행바 & 몸 업데이트
    private fun updateProgressBar() {
        if (goal == 0) {
            binding.progressBar.progress = 0
            updateBodyFill()
            return
        }

        val percent = ((progress * 100f) / goal).toInt().coerceIn(0, 100)
        binding.progressBar.setProgress(percent, true)
        updateBodyFill()
    }

    // 오른쪽 상태 표시
    private fun updateStatusPanel() {
        val percent = if (goal > 0) ((progress * 100f) / goal).toInt().coerceIn(0, 100) else 0
        binding.tvAchievePercent.text = "${percent}% 달성!"
        val goalL = mlToLString(goal)
        val progL = mlToLString(progress)
        binding.tvVolumeSummary.text = "${goalL} 중 ${progL} 마셨어요."
    }

    private fun mlToLString(ml: Int): String {
        return String.format("%.1fL", ml / 1000f)
    }

    private fun showGoalAchievedDialog() {
        AlertDialog.Builder(this)
            .setTitle("🎉 축하합니다! 🎉")
            .setMessage("하루 물 섭취 목표를 달성했습니다!")
            .setPositiveButton("확인", null)
            .show()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Hydration Reminders"
            val descriptionText = "물 섭취 알림을 위한 채널"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun scheduleHydrationReminder(intervalMillis: Long) {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, HydrationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            REQ_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAt = System.currentTimeMillis() + intervalMillis
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            intervalMillis,
            pendingIntent
        )
    }

    private fun cancelHydrationReminder() {
        val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, HydrationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            REQ_CODE_REMINDER,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    override fun onDestroy() {
        fillAnimator?.cancel()
        fillAnimator = null
        super.onDestroy()
    }
}

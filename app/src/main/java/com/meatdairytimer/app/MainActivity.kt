package com.meatdairytimer.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatusPill: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvFinishTime: TextView
    private lateinit var etCustomHours: EditText
    private lateinit var etCustomMinutes: EditText

    private var countDownTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatusPill = findViewById(R.id.tvStatusPill)
        tvCountdown = findViewById(R.id.tvCountdown)
        tvFinishTime = findViewById(R.id.tvFinishTime)
        etCustomHours = findViewById(R.id.etCustomHours)
        etCustomMinutes = findViewById(R.id.etCustomMinutes)

        requestNotificationPermissionIfNeeded()

        findViewById<Button>(R.id.btnChicken).setOnClickListener {
            startWaitTimer(4 * 3600_000L, "עוף (4 שעות)")
        }

        findViewById<Button>(R.id.btnBeef).setOnClickListener {
            startWaitTimer(6 * 3600_000L, "בקר (6 שעות)")
        }

        findViewById<Button>(R.id.btnCustomStart).setOnClickListener {
            val h = etCustomHours.text.toString().toLongOrNull() ?: 0L
            val m = etCustomMinutes.text.toString().toLongOrNull() ?: 0L
            val totalMs = ((h * 60L) + m) * 60_000L
            if (totalMs > 0) {
                startWaitTimer(totalMs, "זמן מותאם")
            }
        }

        findViewById<Button>(R.id.btnStopAlarm).setOnClickListener {
            stopService(Intent(this, AlarmService::class.java))
        }

        findViewById<Button>(R.id.btnCancel).setOnClickListener {
            cancelTimer()
        }
    }

    override fun onResume() {
        super.onResume()
        val endMs = TimerPrefs.getEndTimeMs(this)
        val remaining = endMs - System.currentTimeMillis()
        if (remaining > 0) {
            showRunningUi(endMs, TimerPrefs.getLabel(this))
        } else {
            showIdleUi()
        }
    }

    private fun startWaitTimer(durationMs: Long, label: String) {
        stopService(Intent(this, AlarmService::class.java))
        val endMs = System.currentTimeMillis() + durationMs
        TimerPrefs.saveTimer(this, endMs, label)
        AlarmScheduler.schedule(this, endMs, label)
        showRunningUi(endMs, label)
    }

    private fun cancelTimer() {
        countDownTimer?.cancel()
        AlarmScheduler.cancel(this)
        TimerPrefs.clearTimer(this)
        stopService(Intent(this, AlarmService::class.java))
        showIdleUi()
    }

    private fun showRunningUi(endMs: Long, label: String) {
        countDownTimer?.cancel()
        tvStatusPill.text = "בשרי כרגע — $label"
        val fmt = SimpleDateFormat("EEEE, dd.MM.yyyy בשעה HH:mm", Locale("he", "IL"))
        tvFinishTime.text = "מותר חלבי ב:\n${fmt.format(Date(endMs))}"

        val remaining = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
        countDownTimer = object : CountDownTimer(remaining, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSec = millisUntilFinished / 1000L
                val hrs = totalSec / 3600L
                val mins = (totalSec % 3600L) / 60L
                val secs = totalSec % 60L
                tvCountdown.text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
            }

            override fun onFinish() {
                tvCountdown.text = "00:00:00"
                tvStatusPill.text = "מותר חלבי!"
            }
        }.start()
    }

    private fun showIdleUi() {
        countDownTimer?.cancel()
        tvStatusPill.text = "ממתין לבחירה"
        tvCountdown.text = "00:00:00"
        tvFinishTime.text = "מתי מותר חלבי: —"
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    100
                )
            }
        }
    }
}

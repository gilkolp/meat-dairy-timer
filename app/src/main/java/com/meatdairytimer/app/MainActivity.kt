package com.meatdairytimer.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var clockDial: ClockDialView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvStatusPill: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var tvMealSub: TextView
    private lateinit var tvFinishTime: TextView
    private lateinit var tvChickenBadge: TextView
    private lateinit var tvChickenSub: TextView
    private lateinit var tvBeefBadge: TextView
    private lateinit var tvBeefSub: TextView
    private lateinit var tvOffsetBadge: TextView
    private lateinit var alarmBanner: LinearLayout
    private lateinit var panelEditTimes: LinearLayout
    private lateinit var btnPauseResume: Button

    private lateinit var etChickenHours: EditText
    private lateinit var etChickenMins: EditText
    private lateinit var etBeefHours: EditText
    private lateinit var etBeefMins: EditText
    private lateinit var etCustomHours: EditText
    private lateinit var etCustomMins: EditText
    private lateinit var etCustomSecs: EditText

    private var offsetMinutes: Int = 0
    private var countDownTimer: CountDownTimer? = null
    private lateinit var offsetButtons: List<Pair<Button, Int>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        clockDial = findViewById(R.id.clockDial)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvStatusPill = findViewById(R.id.tvStatusPill)
        tvCountdown = findViewById(R.id.tvCountdown)
        tvMealSub = findViewById(R.id.tvMealSub)
        tvFinishTime = findViewById(R.id.tvFinishTime)
        tvChickenBadge = findViewById(R.id.tvChickenBadge)
        tvChickenSub = findViewById(R.id.tvChickenSub)
        tvBeefBadge = findViewById(R.id.tvBeefBadge)
        tvBeefSub = findViewById(R.id.tvBeefSub)
        tvOffsetBadge = findViewById(R.id.tvOffsetBadge)
        alarmBanner = findViewById(R.id.alarmBanner)
        panelEditTimes = findViewById(R.id.panelEditTimes)
        btnPauseResume = findViewById(R.id.btnPauseResume)

        etChickenHours = findViewById(R.id.etChickenHours)
        etChickenMins = findViewById(R.id.etChickenMins)
        etBeefHours = findViewById(R.id.etBeefHours)
        etBeefMins = findViewById(R.id.etBeefMins)
        etCustomHours = findViewById(R.id.etCustomHours)
        etCustomMins = findViewById(R.id.etCustomMins)
        etCustomSecs = findViewById(R.id.etCustomSecs)

        offsetButtons = listOf(
            findViewById<Button>(R.id.btnOffset0) to 0,
            findViewById<Button>(R.id.btnOffset15) to 15,
            findViewById<Button>(R.id.btnOffset30) to 30,
            findViewById<Button>(R.id.btnOffset60) to 60
        )

        requestNotificationPermissionIfNeeded()
        refreshMealCardsText()

        findViewById<LinearLayout>(R.id.cardChicken).setOnClickListener {
            val mins = TimerPrefs.getChickenMinutes(this)
            startWaitTimer(mins * 60_000L, "chicken", "עוף (${formatDuration(mins)})")
        }

        findViewById<LinearLayout>(R.id.cardBeef).setOnClickListener {
            val mins = TimerPrefs.getBeefMinutes(this)
            startWaitTimer(mins * 60_000L, "beef", "בקר (${formatDuration(mins)})")
        }

        findViewById<TextView>(R.id.btnToggleEditTimes).setOnClickListener {
            panelEditTimes.visibility =
                if (panelEditTimes.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        findViewById<Button>(R.id.btnSaveMealTimes).setOnClickListener {
            val ch = (etChickenHours.text.toString().toIntOrNull() ?: 0).coerceIn(0, 24)
            val cm = (etChickenMins.text.toString().toIntOrNull() ?: 0).coerceIn(0, 59)
            val bh = (etBeefHours.text.toString().toIntOrNull() ?: 0).coerceIn(0, 24)
            val bm = (etBeefMins.text.toString().toIntOrNull() ?: 0).coerceIn(0, 59)

            val chickenTotal = (ch * 60 + cm).coerceAtLeast(1)
            val beefTotal = (bh * 60 + bm).coerceAtLeast(1)

            TimerPrefs.saveMealDurations(this, chickenTotal, beefTotal)
            refreshMealCardsText()
            panelEditTimes.visibility = View.GONE
            Toast.makeText(this, "זמני עוף ובקר נשמרו", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnCustomStart).setOnClickListener {
            val h = etCustomHours.text.toString().toLongOrNull() ?: 0L
            val m = etCustomMins.text.toString().toLongOrNull() ?: 0L
            val s = etCustomSecs.text.toString().toLongOrNull() ?: 0L
            val totalMs = ((h * 3600L) + (m * 60L) + s) * 1000L
            if (totalMs > 0L) {
                panelEditTimes.visibility = View.GONE
                startWaitTimer(totalMs, "custom", "זמן מותאם")
            }
        }

        offsetButtons.forEach { (btn, mins) ->
            btn.setOnClickListener {
                offsetMinutes = mins
                updateOffsetButtonsUi()
            }
        }
        updateOffsetButtonsUi()

        btnPauseResume.setOnClickListener {
            val endMs = TimerPrefs.getEndTimeMs(this)
            val pausedRem = TimerPrefs.getPausedRemainingMs(this)
            if (endMs > System.currentTimeMillis()) {
                pauseActiveTimer(endMs)
            } else if (pausedRem > 0L) {
                resumePausedTimer(pausedRem)
            }
        }

        findViewById<Button>(R.id.btnCancel).setOnClickListener {
            cancelTimer()
        }

        findViewById<Button>(R.id.btnBannerStop).setOnClickListener {
            stopService(Intent(this, AlarmService::class.java))
            alarmBanner.visibility = View.GONE
            showIdleUi()
        }

        findViewById<Button>(R.id.btnBannerSnooze).setOnClickListener {
            stopService(Intent(this, AlarmService::class.java))
            alarmBanner.visibility = View.GONE
            startWaitTimer(5 * 60_000L, "custom", "נודניק (5 דק׳)")
        }
    }

    override fun onResume() {
        super.onResume()
        val endMs = TimerPrefs.getEndTimeMs(this)
        val pausedRem = TimerPrefs.getPausedRemainingMs(this)
        val totalMs = TimerPrefs.getTotalMs(this)
        val mealType = TimerPrefs.getMealType(this)
        val label = TimerPrefs.getLabel(this)

        when {
            endMs > System.currentTimeMillis() -> showRunningUi(endMs, totalMs, mealType, label)
            pausedRem > 0L -> showPausedUi(pausedRem, totalMs, label)
            else -> showIdleUi()
        }
    }

    private fun refreshMealCardsText() {
        val cMin = TimerPrefs.getChickenMinutes(this)
        val bMin = TimerPrefs.getBeefMinutes(this)
        etChickenHours.setText((cMin / 60).toString())
        etChickenMins.setText((cMin % 60).toString())
        etBeefHours.setText((bMin / 60).toString())
        etBeefMins.setText((bMin % 60).toString())

        val cText = formatDuration(cMin)
        val bText = formatDuration(bMin)
        tvChickenBadge.text = cText
        tvChickenSub.text = "התחל ספירה של $cText"
        tvBeefBadge.text = bText
        tvBeefSub.text = "התחל ספירה של $bText"
    }

    private fun formatDuration(totalMinutes: Int): String {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return when {
            h > 0 && m > 0 -> "$h ש׳ ו-$m דק׳"
            h > 0 -> "$h שעות"
            else -> "$m דק׳"
        }
    }

    private fun updateOffsetButtonsUi() {
        offsetButtons.forEach { (btn, mins) ->
            val selected = mins == offsetMinutes
            btn.backgroundTintList = ColorStateList.valueOf(
                Color.parseColor(if (selected) "#D97706" else "#1E293B")
            )
            btn.setTextColor(Color.parseColor(if (selected) "#FFFFFF" else "#CBD5E1"))
        }
        tvOffsetBadge.text = if (offsetMinutes == 0) "התחלה מעכשיו" else "סיום לפני $offsetMinutes דק׳"
    }

    private fun startWaitTimer(durationMs: Long, mealType: String, label: String) {
        stopService(Intent(this, AlarmService::class.java))
        alarmBanner.visibility = View.GONE

        val offsetMs = if (mealType == "custom") 0L else offsetMinutes * 60_000L
        val endMs = System.currentTimeMillis() + durationMs - offsetMs

        if (endMs <= System.currentTimeMillis()) {
            TimerPrefs.clearTimer(this)
            AlarmScheduler.schedule(this, System.currentTimeMillis() + 500L, label)
            showDoneUi()
            return
        }

        TimerPrefs.saveRunningTimer(this, endMs, durationMs, mealType, label)
        AlarmScheduler.schedule(this, endMs, label)
        showRunningUi(endMs, durationMs, mealType, label)
    }

    private fun pauseActiveTimer(endMs: Long) {
        countDownTimer?.cancel()
        AlarmScheduler.cancel(this)
        val rem = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalMs = TimerPrefs.getTotalMs(this)
        val mealType = TimerPrefs.getMealType(this)
        val label = TimerPrefs.getLabel(this)
        TimerPrefs.savePausedTimer(this, rem, totalMs, mealType, label)
        showPausedUi(rem, totalMs, label)
    }

    private fun resumePausedTimer(remainingMs: Long) {
        val totalMs = TimerPrefs.getTotalMs(this)
        val mealType = TimerPrefs.getMealType(this)
        val label = TimerPrefs.getLabel(this)
        val endMs = System.currentTimeMillis() + remainingMs
        TimerPrefs.saveRunningTimer(this, endMs, totalMs, mealType, label)
        AlarmScheduler.schedule(this, endMs, label)
        showRunningUi(endMs, totalMs, mealType, label)
    }

    private fun cancelTimer() {
        countDownTimer?.cancel()
        AlarmScheduler.cancel(this)
        TimerPrefs.clearTimer(this)
        stopService(Intent(this, AlarmService::class.java))
        alarmBanner.visibility = View.GONE
        showIdleUi()
    }

    private fun showRunningUi(endMs: Long, totalMs: Long, mealType: String, label: String) {
        countDownTimer?.cancel()
        val dialColor = when (mealType) {
            "chicken" -> "#F59E0B"
            "beef" -> "#F43F5E"
            else -> "#6366F1"
        }

        tvStatusPill.text = "בשרי כרגע"
        tvStatusPill.setTextColor(Color.parseColor("#FDA4AF"))
        tvMealSub.text = "ממתין — $label"
        tvSubtitle.text = "הספירה פעילה ברקע גם כשהאפליקציה סגורה"

        val fmt = SimpleDateFormat("EEEE, dd.MM.yyyy בשעה HH:mm", Locale("he", "IL"))
        tvFinishTime.text = fmt.format(Date(endMs))
        tvFinishTime.setTextColor(Color.parseColor("#FCD34D"))

        btnPauseResume.isEnabled = true
        btnPauseResume.text = "השהה"
        btnPauseResume.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D97706"))
        btnPauseResume.setTextColor(Color.WHITE)

        val safeTotal = totalMs.coerceAtLeast(1L)
        val remaining = (endMs - System.currentTimeMillis()).coerceAtLeast(0L)

        countDownTimer = object : CountDownTimer(remaining, 500L) {
            override fun onTick(millisUntilFinished: Long) {
                val totalSec = millisUntilFinished / 1000L
                val hrs = totalSec / 3600L
                val mins = (totalSec % 3600L) / 60L
                val secs = totalSec % 60L
                tvCountdown.text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
                clockDial.setDialState(millisUntilFinished.toFloat() / safeTotal.toFloat(), dialColor)
            }

            override fun onFinish() {
                showDoneUi()
            }
        }.start()
    }

    private fun showPausedUi(remainingMs: Long, totalMs: Long, label: String) {
        countDownTimer?.cancel()
        val totalSec = remainingMs / 1000L
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L

        tvStatusPill.text = "מושהה (בשרי)"
        tvStatusPill.setTextColor(Color.parseColor("#FCD34D"))
        tvCountdown.text = String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
        tvMealSub.text = "מושהה — $label"
        tvFinishTime.text = "מושהה (המשך כדי לחשב שעת סיום)"
        tvFinishTime.setTextColor(Color.parseColor("#CBD5E1"))

        val safeTotal = totalMs.coerceAtLeast(1L)
        clockDial.setDialState(remainingMs.toFloat() / safeTotal.toFloat(), "#F59E0B")

        btnPauseResume.isEnabled = true
        btnPauseResume.text = "המשך ספירה"
        btnPauseResume.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#4F46E5"))
        btnPauseResume.setTextColor(Color.WHITE)
    }

    private fun showDoneUi() {
        tvCountdown.text = "00:00:00"
        tvStatusPill.text = "מותר חלבי!"
        tvStatusPill.setTextColor(Color.parseColor("#6EE7B7"))
        tvMealSub.text = "הזמן הסתיים"
        tvFinishTime.text = "הסתיים כעת — מותר חלבי!"
        tvFinishTime.setTextColor(Color.parseColor("#6EE7B7"))
        clockDial.setDialState(1f, "#10B981")
        alarmBanner.visibility = View.VISIBLE

        btnPauseResume.isEnabled = false
        btnPauseResume.text = "השהה"
        btnPauseResume.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
        btnPauseResume.setTextColor(Color.parseColor("#64748B"))
    }

    private fun showIdleUi() {
        countDownTimer?.cancel()
        tvStatusPill.text = "ממתין לבחירה"
        tvStatusPill.setTextColor(Color.parseColor("#CBD5E1"))
        tvCountdown.text = "00:00:00"
        tvMealSub.text = "בחר עוף או בקר למעלה"
        tvSubtitle.text = "בחר סוג ארוחה כדי להתחיל ספירה"
        tvFinishTime.text = "—"
        tvFinishTime.setTextColor(Color.WHITE)
        clockDial.setDialState(0f, "#475569")

        btnPauseResume.isEnabled = false
        btnPauseResume.text = "השהה"
        btnPauseResume.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#1E293B"))
        btnPauseResume.setTextColor(Color.parseColor("#64748B"))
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

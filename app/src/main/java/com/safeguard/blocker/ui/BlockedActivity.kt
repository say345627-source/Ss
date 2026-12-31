package com.safeguard.blocker.ui

import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class BlockedActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_REASON = "block_reason"
        const val EXTRA_COOLDOWN_SEC = "cooldown_seconds"
    }

    private var timer: CountDownTimer? = null
    private var canDismiss = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val reason = intent.getStringExtra(EXTRA_REASON)
        val cooldownSec = intent.getIntExtra(EXTRA_COOLDOWN_SEC, 0)

        val message = if (reason == "settings_guard") {
            "إعدادات الحماية مقفلة حالياً لمنع التجاوز."
        } else {
            "تم إغلاق الصفحة تلقائياً لحمايتك.\nخذ نفساً عميقاً وتابع يومك."
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
            setBackgroundColor(0xFFF1F8F5.toInt())
        }

        val titleView = TextView(this).apply {
            text = "🛡️ تم تفعيل الحماية"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(0xFF1B5E20.toInt())
        }

        val bodyView = TextView(this).apply {
            text = message
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 32, 0, 48)
            setTextColor(0xFF333333.toInt())
        }

        val closeBtn = Button(this).apply {
            text = "العودة"
            setOnClickListener {
                if (canDismiss) finish()
            }
        }

        layout.addView(titleView)
        layout.addView(bodyView)
        layout.addView(closeBtn)
        setContentView(layout)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (canDismiss) finish()
            }
        })

        if (cooldownSec > 0) {
            canDismiss = false
            closeBtn.isEnabled = false
            timer = object : CountDownTimer(cooldownSec * 1000L, 1000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val sec = (millisUntilFinished / 1000L) + 1
                    closeBtn.text = "انتظر $sec ثانية..."
                }

                override fun onFinish() {
                    canDismiss = true
                    closeBtn.isEnabled = true
                    closeBtn.text = "العودة"
                }
            }.start()
        }
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }
}

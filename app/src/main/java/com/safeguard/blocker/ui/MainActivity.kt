package com.safeguard.blocker.ui

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.blocker.admin.SafeGuardDeviceAdmin
import com.safeguard.blocker.core.KeywordRepository
import com.safeguard.blocker.core.LockManager
import com.safeguard.blocker.service.SafeGuardAccessibilityService

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var adminStatusText: TextView
    private lateinit var repository: KeywordRepository
    private lateinit var lockManager: LockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = KeywordRepository(this)
        lockManager = LockManager(this)

        val scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(0xFFF1F8F5.toInt())
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(48, 48, 48, 48)
        }

        val appTitle = TextView(this).apply {
            text = "🛡️ حارس الشاشة (SafeGuard)"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFF1B5E20.toInt())
            setPadding(0, 0, 0, 24)
        }

        statusText = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 16)
        }

        adminStatusText = TextView(this).apply {
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val accessibilityBtn = Button(this).apply {
            text = "1. تفعيل خدمة إمكانية الوصول"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val adminBtn = Button(this).apply {
            text = "2. تفعيل مسؤول الجهاز (منع التثبيت)"
            setOnClickListener {
                val component = ComponentName(this@MainActivity, SafeGuardDeviceAdmin::class.java)
                val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                    putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component)
                    putExtra(
                        DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        "تفعيل هذه الصلاحية يمنع حذف التطبيق بسهولة أثناء وضع القفل أو وقت الحماية."
                    )
                }
                startActivity(intent)
            }
        }

        val keywordsBtn = Button(this).apply {
            text = "إدارة الكلمات المحظورة"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, KeywordsActivity::class.java))
            }
        }

        val strictLockBtn = Button(this).apply {
            text = "القفل الصارم ورمز PIN"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, StrictLockActivity::class.java))
            }
        }

        val excludedAppsBtn = Button(this).apply {
            text = "التطبيقات المستثناة (الآمنة)"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, ExcludedAppsActivity::class.java))
            }
        }

        val guideText = TextView(this).apply {
            text = "💡 ملاحظة لأجهزة شاومي/ريدمي/هواوي:\nيرجى السماح للتطبيق بالعمل في الخلفية (Autostart) وإلغاء تحسين البطارية لضمان عمل الحارس بلا توقف."
            textSize = 13f
            setPadding(0, 48, 0, 0)
            gravity = Gravity.CENTER
            setTextColor(0xFF555555.toInt())
        }

        layout.addView(appTitle)
        layout.addView(statusText)
        layout.addView(adminStatusText)
        layout.addView(accessibilityBtn)
        layout.addView(adminBtn)
        layout.addView(keywordsBtn)
        layout.addView(strictLockBtn)
        layout.addView(excludedAppsBtn)
        layout.addView(guideText)

        scrollView.addView(layout)
        setContentView(scrollView)
    }

    override fun onResume() {
        super.onResume()
        val active = isAccessibilityServiceEnabled()
        statusText.text = if (active) {
            "✅ خدمة إمكانية الوصول: فعّالة وتعمل بانتظام"
        } else {
            "⚠️ خدمة إمكانية الوصول: متوقفة — يرجى تفعيلها من الإعدادات"
        }
        statusText.setTextColor(if (active) 0xFF2E7D32.toInt() else 0xFFD32F2F.toInt())

        val dpm = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val adminComponent = ComponentName(this, SafeGuardDeviceAdmin::class.java)
        val isAdminActive = dpm.isAdminActive(adminComponent)
        adminStatusText.text = if (isAdminActive) {
            "✅ مسؤول الجهاز: مُفعّل (يحمي التطبيق من الحذف)"
        } else {
            "⚠️ مسؤول الجهاز: غير مُفعّل"
        }
        adminStatusText.setTextColor(if (isAdminActive) 0xFF2E7D32.toInt() else 0xFFD32F2F.toInt())
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = "$packageName/${SafeGuardAccessibilityService::class.java.name}"
        val enabledServices = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
                return true
            }
        }
        return false
    }
}

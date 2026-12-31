package com.safeguard.blocker.ui

import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.blocker.core.LockManager

class StrictLockActivity : AppCompatActivity() {

    private lateinit var lockManager: LockManager
    private lateinit var statusTextView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lockManager = LockManager(this)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val titleView = TextView(this).apply {
            text = "🔒 القفل الصارم ورمز الحماية"
            textSize = 24f
            setTextColor(0xFF1B5E20.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        statusTextView = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 32)
        }

        val lock24hBtn = Button(this).apply {
            text = "تفعيل القفل الصارم (24 ساعة)"
            setOnClickListener { confirmAndStartLock(24L, "24 ساعة") }
        }

        val lock3dBtn = Button(this).apply {
            text = "تفعيل القفل الصارم (3 أيام)"
            setOnClickListener { confirmAndStartLock(72L, "3 أيام") }
        }

        val lock7dBtn = Button(this).apply {
            text = "تفعيل القفل الصارم (7 أيام)"
            setOnClickListener { confirmAndStartLock(168L, "7 أيام") }
        }

        val setPinBtn = Button(this).apply {
            text = "تعيين أو تغيير رمز PIN"
            setOnClickListener { showSetPinDialog() }
        }

        layout.addView(titleView)
        layout.addView(statusTextView)
        layout.addView(lock24hBtn)
        layout.addView(lock3dBtn)
        layout.addView(lock7dBtn)
        layout.addView(setPinBtn)

        setContentView(layout)
        updateStatus()
    }

    private fun updateStatus() {
        if (lockManager.isStrictLockActive()) {
            val remainMs = lockManager.getStrictLockRemainingMs()
            val hours = remainMs / (1000 * 60 * 60)
            val minutes = (remainMs / (1000 * 60)) % 60
            statusTextView.text = "⚠️ القفل الصارم نشط!\nمتبقي حتى الانتهاء: $hours ساعة و $minutes دقيقة.\nلا يمكن إلغاء الحماية أبداً حتى ينتهي الوقت."
            statusTextView.setTextColor(0xFFD32F2F.toInt())
        } else {
            val hasPin = lockManager.hasPin()
            statusTextView.text = if (hasPin) {
                "حالة القفل: محمي بواسطة رمز PIN (القفل الصارم غير مفعل حالياً)."
            } else {
                "حالة القفل: غير محمي بكلمة مرور PIN (يوصى بتفعيل القفل الصارم أو تعيين رمز)."
            }
            statusTextView.setTextColor(0xFF2E7D32.toInt())
        }
    }

    private fun confirmAndStartLock(hours: Long, label: String) {
        AlertDialog.Builder(this)
            .setTitle("تأكيد القفل الصارم ($label)")
            .setMessage("تحذير: بمجرد تفعيل القفل الصارم، لن تتمكن بأي شكل من الأشكال من إلغائه أو تعديل الكلمات حتى ينتهي الوقت تماماً. هل أنت متأكد؟")
            .setPositiveButton("نفعّل الآن") { _, _ ->
                lockManager.startStrictLock(hours)
                Toast.makeText(this, "تم تفعيل القفل الصارم بنجاح لمدة $label", Toast.LENGTH_LONG).show()
                updateStatus()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun showSetPinDialog() {
        val edit = EditText(this).apply {
            hint = "أدخل رمز PIN الجديد (أو اتركه فارغاً للإلغاء)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("إعداد رمز PIN")
            .setView(edit)
            .setPositiveButton("حفظ") { _, _ ->
                val pin = edit.text.toString()
                lockManager.setPin(pin)
                Toast.makeText(this, "تم تحديث رمز PIN بنجاح", Toast.LENGTH_SHORT).show()
                updateStatus()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}

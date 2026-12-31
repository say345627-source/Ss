package com.safeguard.blocker.ui

import android.os.Bundle
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.safeguard.blocker.core.KeywordRepository
import com.safeguard.blocker.core.LockManager

class KeywordsActivity : AppCompatActivity() {

    private lateinit var repository: KeywordRepository
    private lateinit var lockManager: LockManager
    private lateinit var listView: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private val keywordsList = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = KeywordRepository(this)
        lockManager = LockManager(this)

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val titleView = android.widget.TextView(this).apply {
            text = "إدارة الكلمات المحظورة"
            textSize = 22f
            setPadding(0, 0, 0, 24)
            setTextColor(0xFF1B5E20.toInt())
            gravity = Gravity.CENTER
        }

        val inputLayout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }

        val inputEdit = EditText(this).apply {
            hint = "أدخل كلمة جديدة للحجب..."
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val addBtn = Button(this).apply {
            text = "إضافة"
            setOnClickListener {
                if (lockManager.isSettingsLocked()) {
                    showPinPrompt {
                        addKeywordAction(inputEdit)
                    }
                } else {
                    addKeywordAction(inputEdit)
                }
            }
        }

        inputLayout.addView(inputEdit)
        inputLayout.addView(addBtn)

        listView = ListView(this).apply {
            layoutParams = android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, keywordsList)
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val word = keywordsList[position]
            AlertDialog.Builder(this)
                .setTitle("حذف الكلمة")
                .setMessage("هل تريد حقاً إزالة الكلمة '$word' من قائمة الحجب؟")
                .setPositiveButton("حذف") { _, _ ->
                    if (lockManager.isSettingsLocked()) {
                        showPinPrompt {
                            repository.removeKeyword(word)
                            loadKeywords()
                            Toast.makeText(this, "تم الحذف", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        repository.removeKeyword(word)
                        loadKeywords()
                        Toast.makeText(this, "تم الحذف", Toast.LENGTH_SHORT).show()
                    }
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        layout.addView(titleView)
        layout.addView(inputLayout)
        layout.addView(listView)

        setContentView(layout)
        loadKeywords()
    }

    private fun addKeywordAction(inputEdit: EditText) {
        val word = inputEdit.text.toString().trim()
        if (word.isNotBlank()) {
            repository.addKeyword(word)
            inputEdit.setText("")
            loadKeywords()
            Toast.makeText(this, "تمت الإضافة بنجاح", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "الرجاء إدخال كلمة صحيحة", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadKeywords() {
        keywordsList.clear()
        keywordsList.addAll(repository.getOriginalKeywords().sorted())
        adapter.notifyDataSetChanged()
    }

    private fun showPinPrompt(onSuccess: () -> Unit) {
        if (lockManager.isStrictLockActive()) {
            val remainHours = lockManager.getStrictLockRemainingMs() / (1000 * 60 * 60) + 1
            Toast.makeText(this, "القفل الصارم مفعّل! متبقي حوالي $remainHours ساعة. لا يمكن التعديل الآن.", Toast.LENGTH_LONG).show()
            return
        }

        if (!lockManager.hasPin()) {
            onSuccess()
            return
        }

        val edit = EditText(this).apply {
            hint = "أدخل رمز PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }

        AlertDialog.Builder(this)
            .setTitle("مطلوب رمز PIN")
            .setView(edit)
            .setPositiveButton("تحقق") { _, _ ->
                val pin = edit.text.toString()
                if (lockManager.verifyPin(pin)) {
                    lockManager.unlockTemporarily()
                    onSuccess()
                } else {
                    Toast.makeText(this, "الرمز غير صحيح", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }
}

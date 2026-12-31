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

class ExcludedAppsActivity : AppCompatActivity() {

    private lateinit var repository: KeywordRepository
    private lateinit var listView: ListView
    private lateinit var adapter: ArrayAdapter<String>
    private val excludedList = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = KeywordRepository(this)

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val titleView = android.widget.TextView(this).apply {
            text = "تطبيقات مستثناة لا يتم فحصها (آمنة)"
            textSize = 20f
            setPadding(0, 0, 0, 24)
            setTextColor(0xFF1B5E20.toInt())
            gravity = Gravity.CENTER
        }

        val inputLayout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 24)
        }

        val inputEdit = EditText(this).apply {
            hint = "أدخل حزمة التطبيق (مثل com.example.quran)"
            layoutParams = android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val addBtn = Button(this).apply {
            text = "إضافة"
            setOnClickListener {
                val pkg = inputEdit.text.toString().trim()
                if (pkg.isNotBlank()) {
                    val current = repository.getExcludedApps().toMutableSet()
                    current.add(pkg)
                    repository.setExcludedApps(current)
                    inputEdit.setText("")
                    loadExcludedApps()
                    Toast.makeText(this@ExcludedAppsActivity, "تمت إضافة الاستثناء", Toast.LENGTH_SHORT).show()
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

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, excludedList)
        listView.adapter = adapter

        listView.setOnItemClickListener { _, _, position, _ ->
            val pkg = excludedList[position]
            if (pkg.startsWith("com.android.") || pkg == packageName) {
                Toast.makeText(this, "لا يمكن حذف الاستثناءات الأساسية للنظام", Toast.LENGTH_SHORT).show()
                return@setOnItemClickListener
            }

            AlertDialog.Builder(this)
                .setTitle("حذف الاستثناء")
                .setMessage("هل تريد إزالة التطبيق '$pkg' من قائمة الاستثناءات؟")
                .setPositiveButton("حذف") { _, _ ->
                    val current = repository.getExcludedApps().toMutableSet()
                    current.remove(pkg)
                    repository.setExcludedApps(current)
                    loadExcludedApps()
                    Toast.makeText(this, "تم إزالة الاستثناء", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("إلغاء", null)
                .show()
        }

        layout.addView(titleView)
        layout.addView(inputLayout)
        layout.addView(listView)

        setContentView(layout)
        loadExcludedApps()
    }

    private fun loadExcludedApps() {
        excludedList.clear()
        excludedList.addAll(repository.getExcludedApps().sorted())
        adapter.notifyDataSetChanged()
    }
}

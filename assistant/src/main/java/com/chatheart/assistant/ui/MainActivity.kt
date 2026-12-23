package com.chatheart.assistant.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.chatheart.assistant.R
import com.chatheart.assistant.claude.ClaudeChat
import com.chatheart.assistant.claude.ClaudeError
import com.chatheart.assistant.data.Prefs
import com.chatheart.assistant.service.AssistantService
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var power: MaterialSwitch
    private lateinit var status: TextView
    private lateinit var overlayRow: TextView
    private lateinit var notifRow: TextView
    private lateinit var keyInput: EditText
    private lateinit var keyState: TextView
    private lateinit var testResult: TextView
    private var updatingSwitch = false

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == RESULT_OK && data != null) {
            AssistantService.start(this, r.resultCode, data)
            status.text = "กำลังเปิด…"
        } else {
            status.text = "ต้องอนุญาตการบันทึกหน้าจอ (เลือก \"ทั้งหน้าจอ\") แอปถึงจะเห็นจอได้"
            setSwitch(false)
        }
    }

    private val notifLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        power = findViewById(R.id.power)
        status = findViewById(R.id.status)
        overlayRow = findViewById(R.id.permOverlay)
        notifRow = findViewById(R.id.permNotif)
        keyInput = findViewById(R.id.apiKey)
        keyState = findViewById(R.id.keyState)
        testResult = findViewById(R.id.testResult)

        power.setOnCheckedChangeListener { _, checked ->
            if (updatingSwitch) return@setOnCheckedChangeListener
            if (checked) turnOn() else AssistantService.stop(this)
        }

        overlayRow.setOnClickListener {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        notifRow.setOnClickListener {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        findViewById<Button>(R.id.saveKey).setOnClickListener {
            val k = keyInput.text.toString().trim()
            if (k.isNotEmpty()) {
                prefs.apiKey = k
                keyInput.setText("")
            }
            refresh()
        }
        findViewById<Button>(R.id.clearKey).setOnClickListener {
            prefs.apiKey = ""
            refresh()
        }

        val modelSpinner = findViewById<Spinner>(R.id.model)
        modelSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, ClaudeChat.MODELS.map { it.second },
        )
        modelSpinner.setSelection(ClaudeChat.MODELS.indexOfFirst { it.first == prefs.model }.coerceAtLeast(0))
        modelSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                prefs.model = ClaudeChat.MODELS[pos].first
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        buildColorPicker()

        findViewById<Button>(R.id.test).setOnClickListener { testConnection() }
    }

    private fun buildColorPicker() {
        val row = findViewById<LinearLayout>(R.id.colors)
        val size = (40 * resources.displayMetrics.density).toInt()
        val gap = (10 * resources.displayMetrics.density).toInt()
        fun render() {
            for (i in 0 until row.childCount) {
                val (color, _) = Prefs.COLORS[i]
                (row.getChildAt(i).background as GradientDrawable).setStroke(
                    if (color == prefs.frameColor) gap / 3 else 0, Color.WHITE,
                )
            }
        }
        for ((color, name) in Prefs.COLORS) {
            row.addView(View(this).apply {
                contentDescription = name
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                }
                setOnClickListener {
                    prefs.frameColor = color
                    render()
                    if (AssistantService.isRunning) {
                        status.text = "เปลี่ยนสีแล้ว ปิดแล้วเปิดสวิตช์ใหม่เพื่อให้ปุ่มเปลี่ยนสี"
                    }
                }
            }, LinearLayout.LayoutParams(size, size).apply { marginEnd = gap })
        }
        render()
    }

    private fun turnOn() {
        when {
            prefs.apiKey.isBlank() -> {
                status.text = "ใส่ Claude API key ด้านล่างก่อน"
                setSwitch(false)
            }
            !Settings.canDrawOverlays(this) -> {
                status.text = "อนุญาต \"แสดงทับแอปอื่น\" ก่อน แล้วกลับมาเปิดสวิตช์"
                setSwitch(false)
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
            else -> {
                if (Build.VERSION.SDK_INT >= 33 && !hasNotifPermission()) {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                val mpm = getSystemService(MediaProjectionManager::class.java)
                captureLauncher.launch(mpm.createScreenCaptureIntent())
            }
        }
    }

    private fun testConnection() {
        val key = prefs.apiKey
        if (key.isBlank()) {
            testResult.text = "ยังไม่มี API key"
            return
        }
        testResult.text = "กำลังทดสอบ…"
        val model = prefs.model
        lifecycleScope.launch {
            testResult.text = try {
                val reply = withContext(Dispatchers.IO) {
                    val chat = ClaudeChat(key, model)
                    try { chat.ask("ทดสอบการเชื่อมต่อ ตอบสั้น ๆ คำเดียวว่า: พร้อม", null) } finally { chat.close() }
                }
                "✅ ใช้ได้ ($model): $reply"
            } catch (e: ClaudeError) {
                "❌ ${e.message}"
            } catch (e: Exception) {
                "❌ ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    private fun hasNotifPermission() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun setSwitch(on: Boolean) {
        updatingSwitch = true
        power.isChecked = on
        updatingSwitch = false
    }

    private fun refresh() {
        val running = AssistantService.isRunning
        setSwitch(running)
        status.text = if (running) "เปิดอยู่: แตะปุ่ม ✦ บนจอเพื่อถาม Claude (กดค้าง 1 วิ = ปิด)" else "ปิดอยู่"

        val overlayOk = Settings.canDrawOverlays(this)
        overlayRow.text = (if (overlayOk) "✅" else "⬜") + "  แสดงทับแอปอื่น" + (if (overlayOk) "" else "  — แตะเพื่ออนุญาต")
        val notifOk = hasNotifPermission()
        notifRow.text = (if (notifOk) "✅" else "⬜") + "  แจ้งเตือน (มีปุ่มปิดในแจ้งเตือน)" + (if (notifOk) "" else "  — แตะเพื่ออนุญาต")

        val key = prefs.apiKey
        keyState.text = if (key.isBlank()) "ยังไม่ได้ใส่ key" else "บันทึกแล้ว: ••••${key.takeLast(4)}"
    }

    override fun onResume() {
        super.onResume()
        AssistantService.onRunningChanged = { runOnUiThread { refresh() } }
        refresh()
    }

    override fun onPause() {
        AssistantService.onRunningChanged = null
        super.onPause()
    }
}

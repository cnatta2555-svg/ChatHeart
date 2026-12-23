package com.chatheart.assistant.service

import android.animation.ObjectAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.min

/**
 * The tab that slides in from the right edge: Claude's answers, a text box and a send button.
 * Touches outside the tab go through to the app underneath.
 */
class ChatPanel(
    private val context: Context,
    private val accent: Int,
    private val onSend: (String) -> Unit,
    private val onRecapture: () -> Unit,
    private val onNewChat: () -> Unit,
    private val onClose: () -> Unit,
) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val density = context.resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).toInt()

    private var root: LinearLayout? = null
    private lateinit var messages: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var status: TextView
    private lateinit var input: EditText
    private lateinit var send: TextView

    val isShown get() = root != null

    fun show() {
        if (root != null) return
        val dm = context.resources.displayMetrics
        val landscape = dm.widthPixels > dm.heightPixels
        val width = if (landscape) min(dp(380), (dm.widthPixels * 0.45f).toInt())
        else min(dp(360), (dm.widthPixels * 0.88f).toInt())
        val height = if (landscape) (dm.heightPixels * 0.82f).toInt() else (dm.heightPixels * 0.52f).toInt()

        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(0xF2181818.toInt())
                cornerRadii = floatArrayOf(
                    dp(18).toFloat(), dp(18).toFloat(), 0f, 0f, 0f, 0f, dp(18).toFloat(), dp(18).toFloat(),
                )
                setStroke(dp(2), accent)
            }
        }

        // Header: title + buttons
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(context).apply {
            text = "✦ Claude"
            setTextColor(accent)
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(headerButton("📷", "จับภาพจอใหม่") { onRecapture() })
        header.addView(headerButton("↺", "เริ่มคุยใหม่") { onNewChat() })
        header.addView(headerButton("✕", "ปิด") { onClose() })
        panel.addView(header)

        messages = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(6), 0, dp(6))
        }
        scroll = ScrollView(context).apply { addView(messages) }
        panel.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        status = TextView(context).apply {
            setTextColor(0xFFBBBBBB.toInt())
            textSize = 12f
            visibility = View.GONE
            setPadding(0, 0, 0, dp(4))
        }
        panel.addView(status)

        val inputRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        input = EditText(context).apply {
            hint = "พิมพ์คำถาม หรือกดส่งเลยให้ Claude ดูเอง"
            setHintTextColor(0xFF888888.toInt())
            setTextColor(Color.WHITE)
            textSize = 14f
            maxLines = 4
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            imeOptions = EditorInfo.IME_ACTION_SEND
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = GradientDrawable().apply {
                setColor(0xFF2A2A2A.toInt())
                cornerRadius = dp(18).toFloat()
            }
            setOnEditorActionListener { _, actionId, event ->
                if (actionId == EditorInfo.IME_ACTION_SEND ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
                ) { submit(); true } else false
            }
        }
        inputRow.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        send = TextView(context).apply {
            text = "➤"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(accent)
            }
            contentDescription = "ส่ง"
            setOnClickListener { submit() }
        }
        inputRow.addView(send, LinearLayout.LayoutParams(dp(40), dp(40)).apply { marginStart = dp(8) })
        panel.addView(inputRow)

        val params = WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Focusable so the keyboard works; NOT_TOUCH_MODAL lets touches outside reach the app below.
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 0
            y = if (landscape) (dm.heightPixels * 0.09f).toInt() else (dm.heightPixels * 0.12f).toInt()
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or
                WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
        }
        root = panel
        try {
            wm.addView(panel, params)
        } catch (e: Exception) {
            root = null
            return
        }
        // Slide in from the right edge.
        panel.translationX = width.toFloat()
        ObjectAnimator.ofFloat(panel, View.TRANSLATION_X, width.toFloat(), 0f).setDuration(220).start()
    }

    private fun headerButton(label: String, desc: String, action: () -> Unit) = TextView(context).apply {
        text = label
        textSize = 17f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        contentDescription = desc
        setPadding(dp(10), dp(4), dp(10), dp(4))
        setOnClickListener { action() }
    }

    private fun submit() {
        if (!send.isEnabled) return
        val text = input.text.toString()
        input.setText("")
        context.getSystemService(InputMethodManager::class.java)
            ?.hideSoftInputFromWindow(input.windowToken, 0)
        onSend(text)
    }

    fun addUser(text: String) = addBubble(text, fromUser = true)
    fun addClaude(text: String) = addBubble(text, fromUser = false)
    fun addNote(text: String) = addBubble(text, fromUser = null)

    private fun addBubble(text: String, fromUser: Boolean?) {
        if (root == null) return
        val tv = TextView(context).apply {
            this.text = text
            textSize = if (fromUser == null) 12f else 14f
            setTextIsSelectable(true)
            setLineSpacing(0f, 1.15f)
            when (fromUser) {
                true -> {
                    setTextColor(Color.BLACK)
                    background = GradientDrawable().apply { setColor(accent); cornerRadius = dp(14).toFloat() }
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                }
                false -> {
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { setColor(0xFF2E2E2E.toInt()); cornerRadius = dp(14).toFloat() }
                    setPadding(dp(10), dp(6), dp(10), dp(6))
                }
                null -> setTextColor(0xFF9E9E9E.toInt())
            }
        }
        val lp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = dp(6)
            gravity = when (fromUser) { true -> Gravity.END; false -> Gravity.START; null -> Gravity.CENTER_HORIZONTAL }
        }
        messages.addView(tv, lp)
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    fun clearMessages() {
        if (root != null) messages.removeAllViews()
    }

    fun setBusy(busy: Boolean, text: String = "") {
        if (root == null) return
        status.text = text
        status.visibility = if (busy && text.isNotEmpty()) View.VISIBLE else View.GONE
        send.isEnabled = !busy
        send.alpha = if (busy) 0.4f else 1f
    }

    /** Temporarily hide (for a clean screenshot) without losing the conversation. */
    fun setVisible(visible: Boolean) {
        root?.visibility = if (visible) View.VISIBLE else View.INVISIBLE
    }

    fun hide() {
        root?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        root = null
    }
}

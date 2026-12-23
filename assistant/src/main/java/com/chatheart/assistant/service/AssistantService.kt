package com.chatheart.assistant.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.IntentCompat
import com.chatheart.assistant.R
import com.chatheart.assistant.claude.ClaudeChat
import com.chatheart.assistant.claude.ClaudeError
import com.chatheart.assistant.data.Prefs
import com.chatheart.assistant.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Runs while the switch in the app is on: floating button, glowing frame, chat tab, screen capture.
 */
class AssistantService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager

    private var projection: MediaProjection? = null
    private var grabber: ScreenGrabber? = null
    private var button: FloatingButton? = null
    private var panel: ChatPanel? = null
    private var frame: EdgeFrameView? = null
    private var chat: ClaudeChat? = null
    private var request: Job? = null

    /** Screenshot waiting to be sent with the next question. */
    private var pendingShot: String? = null

    /** What the tab shows, so it can be rebuilt after the screen rotates. */
    private val transcript = mutableListOf<Pair<Int, String>>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        wm = getSystemService(WindowManager::class.java)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                if (projection != null) return START_NOT_STICKY
                // Must be in the foreground before anything else (and before getMediaProjection).
                startInForeground()
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA, Intent::class.java)
                if (data == null || !Settings.canDrawOverlays(this)) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                val mpm = getSystemService(MediaProjectionManager::class.java)
                val mp = try {
                    mpm.getMediaProjection(resultCode, data)
                } catch (e: Exception) {
                    null
                }
                if (mp == null) {
                    Toast.makeText(this, "เริ่มจับภาพหน้าจอไม่ได้", Toast.LENGTH_LONG).show()
                    stopSelf()
                    return START_NOT_STICKY
                }
                mp.registerCallback(object : MediaProjection.Callback() {
                    override fun onStop() {
                        scope.launch { stopSelf() }
                    }
                }, null)
                projection = mp
                grabber = ScreenGrabber(this, mp).also { it.start() }
                button = FloatingButton(this, onTap = ::onButtonTap, onLongPress = { stopSelf() })
                    .also { it.show(prefs.frameColor) }
                setRunning(true)
            }
        }
        return START_NOT_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "ผู้ช่วยกำลังทำงาน", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, AssistantService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val n: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("ผู้ช่วยกรอบจอเปิดอยู่")
            .setContentText("แตะปุ่ม ✦ บนจอเพื่อถาม Claude")
            .setContentIntent(open)
            .addAction(0, "ปิด", stop)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIF_ID, n)
        }
    }

    // ---- Overlay flow ----

    private fun onButtonTap() {
        if (panel?.isShown == true) {
            closePanel()
        } else {
            openPanel()
        }
    }

    private fun openPanel() {
        val key = prefs.apiKey
        if (key.isBlank()) {
            Toast.makeText(this, "ใส่ Claude API key ในแอปก่อน", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        }
        chat?.let { old -> scope.launch(Dispatchers.IO) { old.close() } }
        chat = ClaudeChat(key, prefs.model)
        transcript.clear()
        scope.launch {
            val shot = captureClean()
            showFrame()
            showPanel()
            pendingShot = shot
            note(
                if (shot != null) "📷 จับภาพจอแล้ว — พิมพ์คำถาม หรือกด ➤ ให้ Claude ดูเอง"
                else "⚠️ ยังจับภาพจอไม่ได้ ลองกด 📷 อีกครั้ง (ถ้าตอนอนุญาตเลือก \"แอปเดียว\" ให้ปิดแล้วเปิดใหม่ เลือก \"ทั้งหน้าจอ\")",
            )
        }
    }

    private fun closePanel() {
        request?.cancel()
        request = null
        panel?.hide()
        panel = null
        hideFrame()
        chat?.let { old -> scope.launch(Dispatchers.IO) { old.close() } }
        chat = null
        pendingShot = null
        transcript.clear()
        button?.setVisible(true)
    }

    /** Hides our own overlays, waits for a fresh frame, grabs the screen, then shows them again. */
    private suspend fun captureClean(): String? {
        button?.setVisible(false)
        panel?.setVisible(false)
        frame?.visibility = android.view.View.INVISIBLE
        delay(350)
        val shot = withContext(Dispatchers.Default) { grabber?.captureJpegBase64() }
        button?.setVisible(true)
        panel?.setVisible(true)
        frame?.visibility = android.view.View.VISIBLE
        return shot
    }

    private fun showPanel() {
        panel = ChatPanel(
            this,
            accent = prefs.frameColor,
            onSend = ::send,
            onRecapture = ::recapture,
            onNewChat = {
                request?.cancel()
                chat?.reset()
                transcript.clear()
                panel?.clearMessages()
                panel?.setBusy(false)
                frame?.setBusy(false)
                recapture()
            },
            onClose = ::closePanel,
        ).also {
            it.show()
            for ((kind, text) in transcript) render(it, kind, text)
        }
    }

    private fun recapture() {
        scope.launch {
            val shot = captureClean()
            if (shot != null) {
                pendingShot = shot
                note("📷 จับภาพจอใหม่แล้ว จะส่งไปพร้อมคำถามถัดไป")
            } else {
                note("⚠️ จับภาพจอไม่ได้ ลองอีกครั้ง")
            }
        }
    }

    private fun send(text: String) {
        val c = chat ?: return
        if (request?.isActive == true) return
        val shot = pendingShot
        add(KIND_USER, text.ifBlank { if (shot != null) "(ให้ Claude ดูจอเอง)" else "(ต่อ)" })
        panel?.setBusy(true, "Claude กำลังคิด…")
        frame?.setBusy(true)
        request = scope.launch {
            try {
                val reply = withContext(Dispatchers.IO) { c.ask(text, shot) }
                if (pendingShot === shot) pendingShot = null
                add(KIND_CLAUDE, reply)
            } catch (e: ClaudeError) {
                note("⚠️ ${e.message}")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                note("⚠️ ผิดพลาด: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                panel?.setBusy(false)
                frame?.setBusy(false)
            }
        }
    }

    private fun note(text: String) = add(KIND_NOTE, text)

    private fun add(kind: Int, text: String) {
        transcript += kind to text
        panel?.let { render(it, kind, text) }
    }

    private fun render(p: ChatPanel, kind: Int, text: String) = when (kind) {
        KIND_USER -> p.addUser(text)
        KIND_CLAUDE -> p.addClaude(text)
        else -> p.addNote(text)
    }

    private fun showFrame() {
        if (frame != null) return
        val v = EdgeFrameView(this, prefs.frameColor)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // Android 12+ only lets touches pass through an overlay that is at most 80% opaque.
            alpha = 0.8f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        try {
            wm.addView(v, params)
            frame = v
        } catch (_: Exception) {
        }
    }

    private fun hideFrame() {
        frame?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        frame = null
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        grabber?.onScreenChanged()
        // Rebuild the tab so it fits the new orientation; the conversation is kept.
        if (panel != null) {
            panel?.hide()
            showPanel()
            if (request?.isActive == true) panel?.setBusy(true, "Claude กำลังคิด…")
        }
    }

    override fun onDestroy() {
        chat?.close()
        chat = null
        scope.cancel()
        panel?.hide()
        hideFrame()
        button?.hide()
        grabber?.stop()
        projection?.stop()
        projection = null
        setRunning(false)
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.chatheart.assistant.START"
        const val ACTION_STOP = "com.chatheart.assistant.STOP"
        const val EXTRA_RESULT_CODE = "resultCode"
        const val EXTRA_DATA = "data"
        private const val CHANNEL = "assistant"
        private const val NOTIF_ID = 7
        private const val KIND_USER = 0
        private const val KIND_CLAUDE = 1
        private const val KIND_NOTE = 2

        @Volatile
        var isRunning = false
            private set
        var onRunningChanged: ((Boolean) -> Unit)? = null

        private fun setRunning(running: Boolean) {
            isRunning = running
            onRunningChanged?.invoke(running)
        }

        fun start(context: Context, resultCode: Int, data: Intent) {
            val i = Intent(context, AssistantService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
            context.startForegroundService(i)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, AssistantService::class.java).setAction(ACTION_STOP))
        }
    }
}

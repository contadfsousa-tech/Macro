package com.example.macro

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Activity
import android.content.Intent
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

data class Tap(val x: Float, val y: Float, val delayMs: Long)

class MacroService : AccessibilityService() {

    companion object { var instance: MacroService? = null }

    private val handler = Handler(Looper.getMainLooper())
    private val taps = mutableListOf<Tap>()
    private var overlay: View? = null
    private var lastTime = 0L
    private var playing = false

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(e: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { instance = null; super.onDestroy() }

    // ---------- GRAVAR ----------
    fun startRecording() {
        stopPlaying()
        taps.clear()
        lastTime = System.currentTimeMillis()

        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val v = View(this)
        v.setOnTouchListener { _, ev ->
            // ACTION_OUTSIDE = toques que passam para o app de baixo
            if (ev.action == MotionEvent.ACTION_OUTSIDE) {
                val now = System.currentTimeMillis()
                taps += Tap(ev.rawX, ev.rawY, now - lastTime)
                lastTime = now
            }
            false
        }
        val lp = WindowManager.LayoutParams(
            1, 1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }
        wm.addView(v, lp)
        overlay = v
    }

    fun stopRecording() {
        overlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        overlay = null
    }

    // ---------- REPRODUZIR (em loop) ----------
    fun startPlaying() {
        stopRecording()
        if (taps.isEmpty()) return
        playing = true
        playStep(0)
    }

    fun stopPlaying() { playing = false; handler.removeCallbacksAndMessages(null) }

    private fun playStep(i: Int) {
        if (!playing) return
        val tap = taps[i]
        val next = (i + 1) % taps.size            // volta ao início = loop

        handler.postDelayed({
            val path = Path().apply { moveTo(tap.x, tap.y) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()
            dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(g: GestureDescription?) { playStep(next) }
                override fun onCancelled(g: GestureDescription?) { playStep(next) }
            }, null)
        }, tap.delayMs.coerceAtLeast(50))
    }
}

// Tela simples com 4 botões
class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 96, 48, 48) }

        fun btn(text: String, action: (MacroService) -> Unit) {
            layout.addView(Button(this).apply {
                this.text = text
                setOnClickListener {
                    val s = MacroService.instance
                    if (s == null) {
                        Toast.makeText(context, "Ative o serviço em Acessibilidade", Toast.LENGTH_LONG).show()
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    } else action(s)
                }
            })
        }
        btn("● Gravar") { it.startRecording() }
        btn("■ Parar gravação") { it.stopRecording() }
        btn("▶ Reproduzir (loop)") { it.startPlaying() }
        btn("⏹ Parar") { it.stopPlaying() }
        setContentView(layout)
    }
}

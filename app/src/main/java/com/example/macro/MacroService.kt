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
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
    override fun onDestroy() { instance = null; super.onDestroy() }

    fun startRecording() {
        stopPlaying()
        taps.clear()
        lastTime = System.currentTimeMillis()

        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = View(this)
        view.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                val now = System.currentTimeMillis()
                taps += Tap(event.rawX, event.rawY, now - lastTime)
                lastTime = now
            }
            false
        }

        val params = WindowManager.LayoutParams(
            1, 1,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START }

        windowManager.addView(view, params)
        overlay = view
    }

    fun stopRecording() {
        overlay?.let { (getSystemService(WINDOW_SERVICE) as WindowManager).removeView(it) }
        overlay = null
    }

    fun startPlaying() {
        stopRecording()
        if (taps.isEmpty()) return
        playing = true
        playStep(0)
    }

    fun stopPlaying() {
        playing = false
        handler.removeCallbacksAndMessages(null)
    }

    private fun playStep(index: Int) {
        if (!playing) return
        val tap = taps[index]
        val next = (index + 1) % taps.size

        handler.postDelayed({
            val path = Path().apply { moveTo(tap.x, tap.y) }
            val gesture = GestureDescription.Builder()
                .addStroke(GestureDescription.StrokeDescription(path, 0, 50))
                .build()

            dispatchGesture(gesture, object : GestureResultCallback() {
                override fun onCompleted(gesture: GestureDescription?) { playStep(next) }
                override fun onCancelled(gesture: GestureDescription?) { playStep(next) }
            }, null)
        }, tap.delayMs.coerceAtLeast(50))
    }
}

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        fun addButton(text: String, action: (MacroService) -> Unit) {
            layout.addView(Button(this).apply {
                this.text = text
                setOnClickListener {
                    val service = MacroService.instance
                    if (service == null) {
                        Toast.makeText(context, "Ative o serviço em Acessibilidade", Toast.LENGTH_LONG).show()
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    } else {
                        action(service)
                    }
                }
            })
        }

        addButton("● Gravar") { it.startRecording() }
        addButton("■ Parar gravação") { it.stopRecording() }
        addButton("▶ Reproduzir (loop)") { it.startPlaying() }
        addButton("⏹ Parar") { it.stopPlaying() }
        setContentView(layout)
    }
}

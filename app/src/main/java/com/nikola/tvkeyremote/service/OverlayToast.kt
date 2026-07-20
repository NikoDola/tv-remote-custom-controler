package com.nikola.tvkeyremote.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * Small popup drawn on top of everything (accessibility overlay — no extra permission),
 * used for feedback like "⏯ Play / Pause" or "Profile: Kids". Auto-hides.
 */
class OverlayToast(private val service: AccessibilityService) {

    private val handler = Handler(Looper.getMainLooper())
    private var current: View? = null
    private val hideRunnable = Runnable { hide() }

    fun show(text: String, longer: Boolean = false) {
        handler.post {
            hide()
            val wm = service.getSystemService(WindowManager::class.java) ?: return@post
            val density = service.resources.displayMetrics.density
            val view = TextView(service).apply {
                this.text = text
                setTextColor(Color.WHITE)
                textSize = 18f
                setPadding((24 * density).toInt(), (12 * density).toInt(), (24 * density).toInt(), (12 * density).toInt())
                background = GradientDrawable().apply {
                    cornerRadius = 24 * density
                    setColor(0xEB16202A.toInt())
                    setStroke((1.5f * density).toInt(), 0x664FD1C5)
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = (48 * density).toInt()
            }
            if (runCatching { wm.addView(view, params) }.isSuccess) {
                current = view
                handler.removeCallbacks(hideRunnable)
                handler.postDelayed(hideRunnable, if (longer) 3200L else 1600L)
            }
        }
    }

    fun hide() {
        val view = current ?: return
        current = null
        runCatching {
            service.getSystemService(WindowManager::class.java)?.removeView(view)
        }
    }
}

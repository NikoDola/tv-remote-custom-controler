package com.nikola.tvkeyremote.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.nikola.tvkeyremote.data.MappingRepository
import com.nikola.tvkeyremote.data.actionLabel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/**
 * Receives every physical key event on the TV (once enabled under Accessibility settings)
 * and runs the action the user mapped. Only mapped keys are consumed — everything else
 * keeps its normal behavior.
 */
class KeyRemapService : AccessibilityService() {

    companion object {
        /** Observed by the UI to show "service is ON/OFF". Same process, always accurate. */
        val runningFlow = MutableStateFlow(false)
        val running: Boolean get() = runningFlow.value

        private const val PANIC_HOLD_MS = 3000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private var panicRunnable: Runnable? = null

    private lateinit var executor: ActionExecutor
    private lateinit var overlay: OverlayToast

    override fun onServiceConnected() {
        super.onServiceConnected()
        MappingRepository.init(this)
        executor = ActionExecutor(this)
        overlay = OverlayToast(this)
        serviceInfo = (serviceInfo ?: AccessibilityServiceInfo()).apply {
            flags = flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        }
        runningFlow.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        runningFlow.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        runningFlow.value = false
        cancelPanicCountdown()
        if (this::overlay.isInitialized) overlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onKeyEvent(event: KeyEvent): Boolean {
        // 1. Key-capture mode (assign screen is open): swallow everything, report the press.
        if (KeyCaptureBus.onKey(event)) return true

        // 2. Our own app is on screen: never remap, so the app itself stays fully usable.
        if (AppVisibility.foreground.value) return false

        val state = MappingRepository.state.value

        // 3. Panic key: hold 3 s to toggle all mappings on/off. Short presses stay untouched.
        if (event.keyCode == state.panicKeyCode) {
            when (event.action) {
                KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) startPanicCountdown()
                KeyEvent.ACTION_UP -> cancelPanicCountdown()
            }
        }

        if (!state.mappingsEnabled) return false

        // 4. Global profile-switch key.
        if (state.switchProfileKeyCode > 0 && event.keyCode == state.switchProfileKeyCode) {
            if (event.action == KeyEvent.ACTION_UP) {
                scope.launch {
                    val name = MappingRepository.cycleProfile()
                    overlay.show("👤  Profile: $name")
                }
            }
            return true
        }

        // 5. Per-profile mappings. Unmapped keys fall through untouched.
        val mapping = state.activeProfile.mappings.firstOrNull { it.keyCode == event.keyCode }
            ?: return false
        if (!mapping.enabled) return false

        if (event.action == KeyEvent.ACTION_UP) {
            val ok = executor.execute(mapping)
            overlay.show(if (ok) "${mapping.action.glyph}  ${mapping.actionLabel}" else "⚠  ${mapping.actionLabel} did not work")
        }
        return true // consume both DOWN and UP so the key acts exactly once
    }

    private fun startPanicCountdown() {
        cancelPanicCountdown()
        panicRunnable = Runnable {
            panicRunnable = null
            scope.launch {
                val enabled = MappingRepository.toggleMappings()
                overlay.show(
                    if (enabled) "✅  Key mappings are ON again" else "⛔  Key mappings are OFF  (hold again to re-enable)",
                    longer = true,
                )
            }
        }.also { handler.postDelayed(it, PANIC_HOLD_MS) }
    }

    private fun cancelPanicCountdown() {
        panicRunnable?.let { handler.removeCallbacks(it) }
        panicRunnable = null
    }
}

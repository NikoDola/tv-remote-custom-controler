package com.nikola.tvkeyremote.service

import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Bridge between the key-capture screen and whichever component sees key events first
 * (the accessibility service when it is on, the activity as a fallback when it is off).
 *
 * A key only counts as captured when BOTH its down and up happened while capture was
 * armed — this stops the Enter press that opened the capture screen from being captured.
 */
object KeyCaptureBus {

    val active = MutableStateFlow(false)
    val keys = MutableSharedFlow<Int>(extraBufferCapacity = 8)

    private val downsSeen = mutableSetOf<Int>()

    fun arm() {
        downsSeen.clear()
        active.value = true
    }

    fun disarm() {
        active.value = false
        downsSeen.clear()
    }

    /** Feed a key event; returns true when the event was consumed by capture mode. */
    fun onKey(event: KeyEvent): Boolean {
        if (!active.value) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> downsSeen.add(event.keyCode)
            KeyEvent.ACTION_UP -> if (downsSeen.remove(event.keyCode)) keys.tryEmit(event.keyCode)
        }
        return true
    }
}

/**
 * Whether our own app is currently on screen. While it is, the service passes all keys
 * through untouched, so typing (e.g. a profile name) and navigating the app always work.
 */
object AppVisibility {
    val foreground = MutableStateFlow(false)
}

package com.nikola.tvkeyremote.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import android.view.KeyEvent
import com.nikola.tvkeyremote.data.KeyMapping
import com.nikola.tvkeyremote.data.RemoteAction

/** Turns a saved mapping into a real TV action. Returns true when the action was performed. */
class ActionExecutor(private val service: AccessibilityService) {

    private val audio: AudioManager? = service.getSystemService(AudioManager::class.java)

    fun execute(mapping: KeyMapping): Boolean = runCatching {
        when (mapping.action) {
            RemoteAction.BACK -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            RemoteAction.HOME -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            RemoteAction.RECENTS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            RemoteAction.NOTIFICATIONS -> service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            RemoteAction.PLAY_PAUSE -> media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            RemoteAction.NEXT -> media(KeyEvent.KEYCODE_MEDIA_NEXT)
            RemoteAction.PREVIOUS -> media(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            RemoteAction.REWIND -> media(KeyEvent.KEYCODE_MEDIA_REWIND)
            RemoteAction.FAST_FORWARD -> media(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)
            RemoteAction.VOLUME_UP -> volume(AudioManager.ADJUST_RAISE)
            RemoteAction.VOLUME_DOWN -> volume(AudioManager.ADJUST_LOWER)
            RemoteAction.MUTE -> volume(AudioManager.ADJUST_TOGGLE_MUTE)
            RemoteAction.OPEN_SETTINGS -> launch(Intent(Settings.ACTION_SETTINGS))
            RemoteAction.OPEN_APP -> openApp(mapping.appPackage)
            RemoteAction.SWITCH_PROFILE -> false // handled directly by the service
        }
    }.getOrDefault(false)

    private fun media(keyCode: Int): Boolean {
        val am = audio ?: return false
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return true
    }

    private fun volume(direction: Int): Boolean {
        val am = audio ?: return false
        am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        return true
    }

    private fun launch(intent: Intent): Boolean {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        service.startActivity(intent)
        return true
    }

    private fun openApp(packageName: String?): Boolean {
        if (packageName.isNullOrBlank()) return false
        val pm = service.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false
        return launch(intent)
    }
}

package com.nikola.tvkeyremote.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.nikola.tvkeyremote.service.AppVisibility
import com.nikola.tvkeyremote.service.KeyCaptureBus
import com.nikola.tvkeyremote.service.KeyRemapService
import com.nikola.tvkeyremote.ui.theme.TvTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TvTheme {
                AppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppVisibility.foreground.value = true
    }

    override fun onPause() {
        super.onPause()
        AppVisibility.foreground.value = false
    }

    /** Fallback key capture for the assign screen while the accessibility service is not enabled yet. */
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!KeyRemapService.running && KeyCaptureBus.onKey(event)) return true
        return super.dispatchKeyEvent(event)
    }
}

package com.nikola.tvkeyremote.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikola.tvkeyremote.data.KeyMapping
import com.nikola.tvkeyremote.data.MappingRepository
import com.nikola.tvkeyremote.data.RemoteAction
import com.nikola.tvkeyremote.data.conflictsFor
import com.nikola.tvkeyremote.data.globalConflictsFor
import com.nikola.tvkeyremote.data.keyDisplayName
import com.nikola.tvkeyremote.service.KeyCaptureBus
import com.nikola.tvkeyremote.ui.ButtonKind
import com.nikola.tvkeyremote.ui.CaptureTarget
import com.nikola.tvkeyremote.ui.InfoBanner
import com.nikola.tvkeyremote.ui.KeyBadge
import com.nikola.tvkeyremote.ui.Screen
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.theme.Surface1
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain
import com.nikola.tvkeyremote.ui.theme.Warn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val CAPTURE_TIMEOUT_MS = 30_000L

@Composable
fun KeyCaptureScreen(spec: Screen.Capture, onDone: () -> Unit, onCancel: () -> Unit) {
    val state by MappingRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var captured by remember { mutableStateOf<Int?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val primaryFocus = remember { FocusRequester() }

    // Arm capture: the next full key press (down + up) is reported, then capture stops.
    LaunchedEffect(attempt) {
        captured = null
        timedOut = false
        KeyCaptureBus.arm()
        try {
            val key = withTimeoutOrNull(CAPTURE_TIMEOUT_MS) { KeyCaptureBus.keys.first() }
            if (key == null) timedOut = true else captured = key
        } finally {
            KeyCaptureBus.disarm()
        }
    }
    DisposableEffect(Unit) {
        onDispose { KeyCaptureBus.disarm() }
    }

    val title = when (spec.target) {
        CaptureTarget.MAPPING -> {
            val label =
                if (spec.action == RemoteAction.OPEN_APP) "Open ${spec.appLabel ?: "app"}"
                else spec.action?.label.orEmpty()
            "Assign a key:  $label"
        }

        CaptureTarget.SWITCH_KEY -> "Pick the profile-switch key"
        CaptureTarget.PANIC_KEY -> "Pick the panic key"
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextMain, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))

        val key = captured
        when {
            key == null && !timedOut -> {
                Surface(shape = RoundedCornerShape(18.dp), color = Surface1, border = BorderStroke(2.dp, Teal)) {
                    Text(
                        "Press the key on your keyboard now…",
                        fontSize = 22.sp,
                        color = TextMain,
                        modifier = Modifier.padding(horizontal = 36.dp, vertical = 26.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "Every key press lands here — even Back on the remote.\nNothing is saved until you confirm.",
                    fontSize = 14.sp,
                    color = TextDim,
                    textAlign = TextAlign.Center,
                )
            }

            timedOut -> {
                Text("No key was pressed.", fontSize = 20.sp, color = TextMain)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton("Try again", onClick = { attempt++ }, kind = ButtonKind.Accent, focusRequester = primaryFocus)
                    TvButton("Cancel", onClick = onCancel)
                }
                LaunchedEffect(timedOut) { runCatching { primaryFocus.requestFocus() } }
            }

            key != null -> {
                val keyName = keyDisplayName(key)
                KeyBadge(keyName, big = true)
                Spacer(Modifier.height(8.dp))
                Text("key code $key", fontSize = 14.sp, color = TextDim)
                Spacer(Modifier.height(18.dp))

                val conflicts = when (spec.target) {
                    CaptureTarget.MAPPING -> state.conflictsFor(key, state.activeProfileId, spec.oldKeyCode)
                    else -> state.globalConflictsFor(key)
                }
                if (conflicts.isNotEmpty()) {
                    InfoBanner(
                        "This key is already used for ${conflicts.joinToString(" and ")}. " +
                            "Saving gives the key this new job instead.",
                        Warn,
                    )
                    Spacer(Modifier.height(14.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvButton(
                        "Save",
                        kind = ButtonKind.Accent,
                        focusRequester = primaryFocus,
                        onClick = {
                            scope.launch {
                                when (spec.target) {
                                    CaptureTarget.MAPPING -> MappingRepository.saveMapping(
                                        state.activeProfileId,
                                        KeyMapping(
                                            action = spec.action ?: return@launch,
                                            keyCode = key,
                                            keyName = keyName,
                                            appPackage = spec.appPackage,
                                            appLabel = spec.appLabel,
                                        ),
                                        oldKeyCode = spec.oldKeyCode,
                                    )

                                    CaptureTarget.SWITCH_KEY -> MappingRepository.setSwitchKey(key, keyName)
                                    CaptureTarget.PANIC_KEY -> MappingRepository.setPanicKey(key, keyName)
                                }
                                onDone()
                            }
                        },
                    )
                    TvButton("Try again", onClick = { attempt++ })
                    TvButton("Cancel", onClick = onCancel)
                }
                LaunchedEffect(key) { runCatching { primaryFocus.requestFocus() } }
            }
        }
    }
}

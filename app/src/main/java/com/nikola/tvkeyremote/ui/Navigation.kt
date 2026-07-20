package com.nikola.tvkeyremote.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nikola.tvkeyremote.data.RemoteAction
import com.nikola.tvkeyremote.ui.screens.ActionPickerScreen
import com.nikola.tvkeyremote.ui.screens.AppPickerScreen
import com.nikola.tvkeyremote.ui.screens.HomeScreen
import com.nikola.tvkeyremote.ui.screens.KeyCaptureScreen
import com.nikola.tvkeyremote.ui.screens.ProfilesScreen
import com.nikola.tvkeyremote.ui.screens.SettingsScreen

sealed interface Screen {
    data object Home : Screen
    data object Actions : Screen
    data object Apps : Screen
    data class Capture(
        val target: CaptureTarget,
        val action: RemoteAction? = null,
        val appPackage: String? = null,
        val appLabel: String? = null,
        val oldKeyCode: Int? = null,
    ) : Screen

    data object Profiles : Screen
    data object Settings : Screen
}

enum class CaptureTarget { MAPPING, SWITCH_KEY, PANIC_KEY }

@Composable
fun AppRoot() {
    var stack by remember { mutableStateOf<List<Screen>>(listOf(Screen.Home)) }
    val push: (Screen) -> Unit = { stack = stack + it }
    val pop: () -> Unit = { if (stack.size > 1) stack = stack.dropLast(1) }
    val home: () -> Unit = { stack = listOf(Screen.Home) }

    BackHandler(enabled = stack.size > 1) { pop() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val screen = stack.last()) {
            is Screen.Home -> HomeScreen(
                onAddKey = { push(Screen.Actions) },
                onProfiles = { push(Screen.Profiles) },
                onSettings = { push(Screen.Settings) },
                onEditKey = { mapping ->
                    push(
                        Screen.Capture(
                            CaptureTarget.MAPPING,
                            action = mapping.action,
                            appPackage = mapping.appPackage,
                            appLabel = mapping.appLabel,
                            oldKeyCode = mapping.keyCode,
                        ),
                    )
                },
            )

            is Screen.Actions -> ActionPickerScreen(
                onPick = { action ->
                    if (action == RemoteAction.OPEN_APP) push(Screen.Apps)
                    else push(Screen.Capture(CaptureTarget.MAPPING, action = action))
                },
                onBack = { pop() },
            )

            is Screen.Apps -> AppPickerScreen(
                onPick = { packageName, label ->
                    push(
                        Screen.Capture(
                            CaptureTarget.MAPPING,
                            action = RemoteAction.OPEN_APP,
                            appPackage = packageName,
                            appLabel = label,
                        ),
                    )
                },
                onBack = { pop() },
            )

            is Screen.Capture -> KeyCaptureScreen(
                spec = screen,
                onDone = { if (screen.target == CaptureTarget.MAPPING) home() else pop() },
                onCancel = { pop() },
            )

            is Screen.Profiles -> ProfilesScreen(onBack = { pop() })

            is Screen.Settings -> SettingsScreen(
                onBack = { pop() },
                onCaptureSwitchKey = { push(Screen.Capture(CaptureTarget.SWITCH_KEY)) },
                onCapturePanicKey = { push(Screen.Capture(CaptureTarget.PANIC_KEY)) },
            )
        }
    }
}

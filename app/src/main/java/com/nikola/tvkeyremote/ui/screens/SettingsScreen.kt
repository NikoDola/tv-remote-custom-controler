@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.nikola.tvkeyremote.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikola.tvkeyremote.data.BackupManager
import com.nikola.tvkeyremote.data.MappingRepository
import com.nikola.tvkeyremote.service.KeyRemapService
import com.nikola.tvkeyremote.ui.ButtonKind
import com.nikola.tvkeyremote.ui.ChoiceDialog
import com.nikola.tvkeyremote.ui.DialogOption
import com.nikola.tvkeyremote.ui.InfoBanner
import com.nikola.tvkeyremote.ui.ScreenScaffold
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.TvCard
import com.nikola.tvkeyremote.ui.theme.Danger
import com.nikola.tvkeyremote.ui.theme.Surface1
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCaptureSwitchKey: () -> Unit,
    onCapturePanicKey: () -> Unit,
) {
    val state by MappingRepository.state.collectAsStateWithLifecycle()
    val serviceOn by KeyRemapService.runningFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var switchKeyMenu by remember { mutableStateOf(false) }
    val firstFocus = remember { FocusRequester() }

    ScreenScaffold("Settings") {
        message?.let {
            InfoBanner(it, Teal)
            Spacer(Modifier.height(12.dp))
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SettingRow(
                "Remapping service",
                if (serviceOn) "ON — your mapped keys are working"
                else "OFF — click to open Accessibility settings and enable “TV Key Remote”",
                focusRequester = firstFocus,
            ) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            SettingRow(
                "All mappings",
                if (state.mappingsEnabled) "Active — click to pause every mapped key" else "Paused — click to resume",
            ) {
                scope.launch { MappingRepository.setMappingsEnabled(!state.mappingsEnabled) }
            }
            SettingRow(
                "Profile-switch key",
                if (state.switchProfileKeyCode > 0) "${state.switchProfileKeyName} — press it anywhere to jump to the next profile"
                else "Not set — pick a key that cycles through your profiles",
            ) { switchKeyMenu = true }
            SettingRow(
                "Panic key",
                "${state.panicKeyName} — hold it 3 seconds anywhere to pause or resume all mappings",
            ) { onCapturePanicKey() }
            SettingRow(
                "Save backup",
                "Writes every profile and key to a file on the TV",
            ) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) {
                        BackupManager.export(context, MappingRepository.exportJson())
                    }
                    message = result.fold(
                        onSuccess = { "✅  Backup saved to $it" },
                        onFailure = { "⚠  Backup failed: ${it.message}" },
                    )
                }
            }
            SettingRow(
                "Restore backup",
                "Replaces the current setup with the last saved backup",
            ) { confirmRestore = true }
            SettingRow(
                "Reset everything",
                "Removes all profiles and key mappings",
                danger = true,
            ) { confirmReset = true }

            Spacer(Modifier.height(6.dp))
            Text(
                "TV Key Remote 1.0 — works fully offline. Accessibility access is used only to watch for your mapped keys; nothing is read from the screen and nothing leaves this TV.",
                fontSize = 12.sp,
                color = TextDim,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }

        Spacer(Modifier.height(14.dp))
        TvButton("Done", onClick = onBack)
    }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    if (switchKeyMenu) {
        ChoiceDialog(
            title = "Profile-switch key",
            subtitle = if (state.switchProfileKeyCode > 0) "Currently: ${state.switchProfileKeyName}" else "Currently not set",
            options = buildList {
                add(DialogOption("Set / change the key", ButtonKind.Accent) { switchKeyMenu = false; onCaptureSwitchKey() })
                if (state.switchProfileKeyCode > 0) {
                    add(DialogOption("Clear — no switch key") {
                        scope.launch { MappingRepository.clearSwitchKey() }
                        switchKeyMenu = false
                    })
                }
                add(DialogOption("Close") { switchKeyMenu = false })
            },
            onClose = { switchKeyMenu = false },
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            containerColor = Surface1,
            title = { Text("Restore backup?", color = TextMain) },
            text = { Text("Your current profiles and keys will be replaced by the backup file.", color = TextDim) },
            confirmButton = {
                TvButton("Restore", kind = ButtonKind.Accent, onClick = {
                    confirmRestore = false
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { BackupManager.import(context) }
                        message = result.fold(
                            onSuccess = { text ->
                                if (MappingRepository.importJson(text)) "✅  Backup restored"
                                else "⚠  The backup file could not be read"
                            },
                            onFailure = { "⚠  Restore failed: ${it.message}" },
                        )
                    }
                })
            },
            dismissButton = { TvButton("Cancel", onClick = { confirmRestore = false }) },
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = Surface1,
            title = { Text("Reset everything?", color = TextMain) },
            text = { Text("All profiles and key mappings will be removed. This cannot be undone.", color = TextDim) },
            confirmButton = {
                TvButton("Reset", kind = ButtonKind.Danger, onClick = {
                    confirmReset = false
                    scope.launch {
                        MappingRepository.resetAll()
                        message = "Everything was reset"
                    }
                })
            },
            dismissButton = { TvButton("Cancel", onClick = { confirmReset = false }) },
        )
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    focusRequester: FocusRequester? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    TvCard(
        onClick = onClick,
        modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (danger) Danger else TextMain)
            Text(subtitle, fontSize = 13.sp, color = TextDim)
        }
        Text("›", fontSize = 22.sp, color = TextDim)
    }
}

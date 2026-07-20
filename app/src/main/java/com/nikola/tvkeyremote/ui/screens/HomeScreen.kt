@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.nikola.tvkeyremote.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikola.tvkeyremote.data.KeyMapping
import com.nikola.tvkeyremote.data.MappingRepository
import com.nikola.tvkeyremote.data.Profile
import com.nikola.tvkeyremote.data.actionLabel
import com.nikola.tvkeyremote.service.KeyRemapService
import com.nikola.tvkeyremote.ui.ButtonKind
import com.nikola.tvkeyremote.ui.ChoiceDialog
import com.nikola.tvkeyremote.ui.DialogOption
import com.nikola.tvkeyremote.ui.InfoBanner
import com.nikola.tvkeyremote.ui.KeyBadge
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.TvCard
import com.nikola.tvkeyremote.ui.theme.Danger
import com.nikola.tvkeyremote.ui.theme.Surface1
import com.nikola.tvkeyremote.ui.theme.Surface2
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain
import com.nikola.tvkeyremote.ui.theme.Warn
import com.nikola.tvkeyremote.ui.theme.profileColors
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onAddKey: () -> Unit,
    onProfiles: () -> Unit,
    onSettings: () -> Unit,
    onEditKey: (KeyMapping) -> Unit,
) {
    val state by MappingRepository.state.collectAsStateWithLifecycle()
    val serviceOn by KeyRemapService.runningFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menuFor by remember { mutableStateOf<KeyMapping?>(null) }
    val addFocus = remember { FocusRequester() }
    val profile = state.activeProfile

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("TV Key Remote", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = TextMain)
                Text("Your keyboard is the remote", fontSize = 15.sp, color = TextDim)
            }
            ProfileChip(profile, onClick = onProfiles)
        }
        Spacer(Modifier.height(18.dp))

        if (!serviceOn) {
            InfoBanner(
                "Remapping is OFF — turn on “TV Key Remote” in the TV's Accessibility settings.",
                Danger,
                "Enable",
            ) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        } else if (!state.mappingsEnabled) {
            InfoBanner("All mappings are paused (the panic key was held).", Warn, "Resume") {
                scope.launch { MappingRepository.setMappingsEnabled(true) }
            }
            Spacer(Modifier.height(12.dp))
        }

        Text(
            "Keys in “${profile.name}”  ·  ${profile.mappings.size}",
            fontSize = 16.sp,
            color = TextDim,
        )
        Spacer(Modifier.height(10.dp))

        if (profile.mappings.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Surface1,
                border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "No keys mapped yet.\n\nPress “Add key”, pick a TV action,\nthen press the keyboard key you want to use for it.",
                        fontSize = 16.sp,
                        color = TextDim,
                        lineHeight = 24.sp,
                    )
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(profile.mappings.sortedBy { it.keyName.lowercase() }, key = { it.keyCode }) { mapping ->
                    TvCard(onClick = { menuFor = mapping }) {
                        KeyBadge(mapping.keyName)
                        Spacer(Modifier.width(14.dp))
                        Text("→", color = TextDim, fontSize = 18.sp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "${mapping.action.glyph}  ${mapping.actionLabel}",
                            fontSize = 18.sp,
                            color = if (mapping.enabled) TextMain else TextDim,
                            modifier = Modifier.weight(1f),
                        )
                        if (!mapping.enabled) Text("paused", color = Warn, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton("+  Add key", onClick = onAddKey, kind = ButtonKind.Accent, focusRequester = addFocus)
            TvButton("Profiles", onClick = onProfiles)
            TvButton("Settings", onClick = onSettings)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Mapped keys are paused while this app is on screen, so you can always set things up safely.",
            fontSize = 12.sp,
            color = TextDim,
        )
    }

    LaunchedEffect(Unit) { runCatching { addFocus.requestFocus() } }

    menuFor?.let { mapping ->
        ChoiceDialog(
            title = "${mapping.keyName}  →  ${mapping.actionLabel}",
            options = listOf(
                DialogOption("Change key") {
                    menuFor = null
                    onEditKey(mapping)
                },
                DialogOption(if (mapping.enabled) "Pause this key" else "Resume this key") {
                    scope.launch { MappingRepository.setMappingEnabled(profile.id, mapping.keyCode, !mapping.enabled) }
                    menuFor = null
                },
                DialogOption("Remove", ButtonKind.Danger) {
                    scope.launch { MappingRepository.removeMapping(profile.id, mapping.keyCode) }
                    menuFor = null
                },
                DialogOption("Close") { menuFor = null },
            ),
            onClose = { menuFor = null },
        )
    }
}

@Composable
private fun ProfileChip(profile: Profile, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (focused) Surface2 else Surface1,
        border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) Teal else Color(0x33FFFFFF)),
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(12.dp)
                    .background(profileColors[profile.colorIndex % profileColors.size], CircleShape),
            )
            Spacer(Modifier.width(10.dp))
            Text(profile.name, fontSize = 16.sp, color = TextMain, fontWeight = FontWeight.SemiBold)
        }
    }
}

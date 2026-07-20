@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.nikola.tvkeyremote.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nikola.tvkeyremote.data.MappingRepository
import com.nikola.tvkeyremote.data.Profile
import com.nikola.tvkeyremote.ui.ButtonKind
import com.nikola.tvkeyremote.ui.ChoiceDialog
import com.nikola.tvkeyremote.ui.DialogOption
import com.nikola.tvkeyremote.ui.ScreenScaffold
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.TvCard
import com.nikola.tvkeyremote.ui.theme.Surface1
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain
import com.nikola.tvkeyremote.ui.theme.profileColors
import kotlinx.coroutines.launch

@Composable
fun ProfilesScreen(onBack: () -> Unit) {
    val state by MappingRepository.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var menuFor by remember { mutableStateOf<Profile?>(null) }
    var renameFor by remember { mutableStateOf<Profile?>(null) }
    var deleteFor by remember { mutableStateOf<Profile?>(null) }
    val firstFocus = remember { FocusRequester() }

    val subtitle =
        if (state.switchProfileKeyCode > 0)
            "Each profile has its own key layout. Press ${state.switchProfileKeyName} on the keyboard to switch from anywhere."
        else
            "Each profile has its own key layout. Tip: set a switch key in Settings to change profiles without opening this app."

    ScreenScaffold("Profiles", subtitle) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(state.profiles, key = { _, profile -> profile.id }) { index, profile ->
                TvCard(
                    onClick = { menuFor = profile },
                    modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .background(profileColors[profile.colorIndex % profileColors.size], CircleShape),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(profile.name, fontSize = 18.sp, color = TextMain, modifier = Modifier.weight(1f))
                    Text(
                        "${profile.mappings.size} ${if (profile.mappings.size == 1) "key" else "keys"}",
                        fontSize = 14.sp,
                        color = TextDim,
                    )
                    if (profile.id == state.activeProfileId) {
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "ACTIVE",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF06282B),
                            modifier = Modifier
                                .background(Teal, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvButton("+  Add profile", kind = ButtonKind.Accent, onClick = {
                scope.launch { MappingRepository.addProfile() }
            })
            TvButton("Done", onClick = onBack)
        }
    }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }

    menuFor?.let { profile ->
        ChoiceDialog(
            title = profile.name,
            options = buildList {
                if (profile.id != state.activeProfileId) {
                    add(
                        DialogOption("Use this profile", ButtonKind.Accent) {
                            scope.launch { MappingRepository.setActiveProfile(profile.id) }
                            menuFor = null
                        },
                    )
                }
                add(DialogOption("Rename") { renameFor = profile; menuFor = null })
                if (state.profiles.size > 1) {
                    add(DialogOption("Delete", ButtonKind.Danger) { deleteFor = profile; menuFor = null })
                }
                add(DialogOption("Close") { menuFor = null })
            },
            onClose = { menuFor = null },
        )
    }

    renameFor?.let { profile ->
        var name by remember(profile.id) { mutableStateOf(profile.name) }
        AlertDialog(
            onDismissRequest = { renameFor = null },
            containerColor = Surface1,
            title = { Text("Rename profile", color = TextMain) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Name") },
                )
            },
            confirmButton = {
                TvButton("Save", kind = ButtonKind.Accent, onClick = {
                    scope.launch { MappingRepository.renameProfile(profile.id, name) }
                    renameFor = null
                })
            },
            dismissButton = { TvButton("Cancel", onClick = { renameFor = null }) },
        )
    }

    deleteFor?.let { profile ->
        AlertDialog(
            onDismissRequest = { deleteFor = null },
            containerColor = Surface1,
            title = { Text("Delete “${profile.name}”?", color = TextMain) },
            text = {
                Text(
                    "Its ${profile.mappings.size} key mappings will be removed. This cannot be undone.",
                    color = TextDim,
                )
            },
            confirmButton = {
                TvButton("Delete", kind = ButtonKind.Danger, onClick = {
                    scope.launch { MappingRepository.deleteProfile(profile.id) }
                    deleteFor = null
                })
            },
            dismissButton = { TvButton("Cancel", onClick = { deleteFor = null }) },
        )
    }
}

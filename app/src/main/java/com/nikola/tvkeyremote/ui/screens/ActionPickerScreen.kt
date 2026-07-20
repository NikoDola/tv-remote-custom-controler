package com.nikola.tvkeyremote.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikola.tvkeyremote.data.RemoteAction
import com.nikola.tvkeyremote.ui.ScreenScaffold
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.TvCard
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextMain

@Composable
fun ActionPickerScreen(onPick: (RemoteAction) -> Unit, onBack: () -> Unit) {
    val firstFocus = remember { FocusRequester() }
    // The profile-switch key is global and lives in Settings, so it is not offered here.
    val actions = remember { RemoteAction.entries.filter { it != RemoteAction.SWITCH_PROFILE } }

    ScreenScaffold(
        "What should the key do?",
        "Pick the TV action — you will press the keyboard key right after.",
    ) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(actions) { index, action ->
                TvCard(
                    onClick = { onPick(action) },
                    modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                ) {
                    Text(action.glyph, fontSize = 22.sp, color = Teal, modifier = Modifier.width(48.dp))
                    Text(action.label, fontSize = 18.sp, color = TextMain)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        TvButton("Cancel", onClick = onBack)
    }
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
}

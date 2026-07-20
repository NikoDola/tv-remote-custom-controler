@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.nikola.tvkeyremote.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nikola.tvkeyremote.ui.theme.Surface1
import com.nikola.tvkeyremote.ui.theme.Surface2
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain

/** Focusable list card with an obvious D-pad focus state (teal border + lighter surface). */
@Composable
fun TvCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        shape = RoundedCornerShape(14.dp),
        color = if (focused) Surface2 else Surface1,
        border = if (focused) BorderStroke(2.dp, Teal) else BorderStroke(1.dp, Color(0x1AFFFFFF)),
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

enum class ButtonKind { Normal, Accent, Danger }

/** Button with a bright white focus ring so the current position is always visible on TV. */
@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Normal,
    focusRequester: FocusRequester? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val container = when (kind) {
        ButtonKind.Accent -> Teal
        ButtonKind.Danger -> Color(0xFF5A2323)
        ButtonKind.Normal -> Surface2
    }
    val contentColor = when (kind) {
        ButtonKind.Accent -> Color(0xFF06282B)
        ButtonKind.Danger -> Color(0xFFF2C7C7)
        ButtonKind.Normal -> TextMain
    }
    val base = if (focusRequester != null) modifier.focusRequester(focusRequester) else modifier
    Button(
        onClick = onClick,
        modifier = base.onFocusChanged { focused = it.isFocused },
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = contentColor),
        border = if (focused) BorderStroke(3.dp, Color.White) else null,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** A keyboard-key look, e.g. [ F1 ]. */
@Composable
fun KeyBadge(name: String, big: Boolean = false) {
    Text(
        name,
        fontSize = if (big) 34.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        color = Teal,
        modifier = Modifier
            .background(Color(0xFF0F2A2E), RoundedCornerShape(8.dp))
            .border(1.dp, Color(0x554FD1C5), RoundedCornerShape(8.dp))
            .padding(
                horizontal = if (big) 26.dp else 12.dp,
                vertical = if (big) 14.dp else 6.dp,
            ),
    )
}

@Composable
fun InfoBanner(
    text: String,
    color: Color,
    buttonText: String? = null,
    onButton: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, color = TextMain, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (buttonText != null && onButton != null) {
                Spacer(Modifier.width(12.dp))
                TvButton(buttonText, onClick = onButton, kind = ButtonKind.Accent)
            }
        }
    }
}

/** Shared page layout: big title, optional subtitle, content below. */
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 48.dp, vertical = 28.dp),
    ) {
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = TextMain)
        if (subtitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(subtitle, fontSize = 15.sp, color = TextDim)
        }
        Spacer(Modifier.height(18.dp))
        content()
    }
}

data class DialogOption(
    val label: String,
    val kind: ButtonKind = ButtonKind.Normal,
    val onClick: () -> Unit,
)

/** Simple vertical-choice dialog, fully D-pad navigable; first option gets focus. */
@Composable
fun ChoiceDialog(
    title: String,
    options: List<DialogOption>,
    onClose: () -> Unit,
    subtitle: String? = null,
) {
    val firstFocus = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = Surface1,
        title = { Text(title, fontSize = 20.sp, color = TextMain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (subtitle != null) Text(subtitle, color = TextDim, fontSize = 14.sp)
                options.forEachIndexed { index, option ->
                    TvButton(
                        option.label,
                        onClick = option.onClick,
                        kind = option.kind,
                        modifier = Modifier.fillMaxWidth(),
                        focusRequester = if (index == 0) firstFocus else null,
                    )
                }
            }
        },
        confirmButton = {},
    )
    LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
}

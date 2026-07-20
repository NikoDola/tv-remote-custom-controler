package com.nikola.tvkeyremote.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.nikola.tvkeyremote.ui.ScreenScaffold
import com.nikola.tvkeyremote.ui.TvButton
import com.nikola.tvkeyremote.ui.TvCard
import com.nikola.tvkeyremote.ui.theme.Teal
import com.nikola.tvkeyremote.ui.theme.TextDim
import com.nikola.tvkeyremote.ui.theme.TextMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(val packageName: String, val label: String, val icon: ImageBitmap?)

@Composable
fun AppPickerScreen(onPick: (packageName: String, label: String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val firstFocus = remember { FocusRequester() }
    val apps by produceState<List<AppEntry>?>(initialValue = null) {
        value = withContext(Dispatchers.IO) { loadApps(context) }
    }

    ScreenScaffold("Which app should the key open?") {
        val list = apps
        when {
            list == null -> Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Teal)
            }

            list.isEmpty() -> Text("No apps found on this TV.", color = TextDim, fontSize = 16.sp)

            else -> {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(list, key = { _, app -> app.packageName }) { index, app ->
                        TvCard(
                            onClick = { onPick(app.packageName, app.label) },
                            modifier = if (index == 0) Modifier.focusRequester(firstFocus) else Modifier,
                        ) {
                            if (app.icon != null) {
                                Image(bitmap = app.icon, contentDescription = null, modifier = Modifier.size(36.dp))
                            } else {
                                Box(Modifier.size(36.dp))
                            }
                            Spacer(Modifier.width(16.dp))
                            Text(app.label, fontSize = 18.sp, color = TextMain, modifier = Modifier.weight(1f))
                        }
                    }
                }
                LaunchedEffect(list) { runCatching { firstFocus.requestFocus() } }
            }
        }
        Spacer(Modifier.height(14.dp))
        TvButton("Cancel", onClick = onBack)
    }
}

private fun loadApps(context: Context): List<AppEntry> {
    val pm = context.packageManager
    val seen = LinkedHashMap<String, AppEntry>()
    listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER).forEach { category ->
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0).forEach { info ->
            val pkg = info.activityInfo.packageName
            if (pkg == context.packageName || seen.containsKey(pkg)) return@forEach
            val label = info.loadLabel(pm)?.toString()?.ifBlank { null } ?: pkg
            val icon = runCatching { info.loadIcon(pm)?.toBitmap(72, 72)?.asImageBitmap() }.getOrNull()
            seen[pkg] = AppEntry(pkg, label, icon)
        }
    }
    return seen.values.sortedBy { it.label.lowercase() }
}

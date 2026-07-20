package com.nikola.tvkeyremote.data

import android.view.KeyEvent
import kotlinx.serialization.Serializable

@Serializable
enum class RemoteAction(val label: String, val glyph: String) {
    BACK("Back", "◀"),
    HOME("Home", "⌂"),
    RECENTS("Recent apps", "▦"),
    PLAY_PAUSE("Play / Pause", "⏯"),
    NEXT("Next", "⏭"),
    PREVIOUS("Previous", "⏮"),
    REWIND("Rewind", "⏪"),
    FAST_FORWARD("Fast forward", "⏩"),
    VOLUME_UP("Volume up", "🔊"),
    VOLUME_DOWN("Volume down", "🔉"),
    MUTE("Mute", "🔇"),
    NOTIFICATIONS("Notifications", "🔔"),
    OPEN_SETTINGS("Open TV Settings", "⚙"),
    OPEN_APP("Open an app…", "▶"),
    SWITCH_PROFILE("Switch profile", "👤");
}

@Serializable
data class KeyMapping(
    val action: RemoteAction,
    val keyCode: Int,
    val keyName: String,
    val appPackage: String? = null,
    val appLabel: String? = null,
    val enabled: Boolean = true,
)

/** "Open YouTube" instead of the generic "Open an app…" when an app is attached. */
val KeyMapping.actionLabel: String
    get() = if (action == RemoteAction.OPEN_APP) "Open ${appLabel ?: "app"}" else action.label

@Serializable
data class Profile(
    val id: Long,
    val name: String,
    val colorIndex: Int = 0,
    val mappings: List<KeyMapping> = emptyList(),
)

@Serializable
data class AppState(
    val profiles: List<Profile> = listOf(Profile(id = 1L, name = "Profile 1")),
    val activeProfileId: Long = 1L,
    // Global keys: they work the same no matter which profile is active.
    val switchProfileKeyCode: Int = -1,
    val switchProfileKeyName: String = "",
    val panicKeyCode: Int = KeyEvent.KEYCODE_ESCAPE,
    val panicKeyName: String = "Escape",
    val mappingsEnabled: Boolean = true,
) {
    val activeProfile: Profile
        get() = profiles.firstOrNull { it.id == activeProfileId } ?: profiles.first()
}

/** Human-friendly key name, e.g. KEYCODE_F1 -> "F1", KEYCODE_PAGE_UP -> "Page up". */
fun keyDisplayName(keyCode: Int): String {
    val raw = KeyEvent.keyCodeToString(keyCode)
    if (!raw.startsWith("KEYCODE_")) return "Key $keyCode"
    return raw.removePrefix("KEYCODE_")
        .replace('_', ' ')
        .lowercase()
        .replaceFirstChar { it.uppercase() }
}

/** What (if anything) already uses this key, as human-readable labels shown before saving. */
fun AppState.conflictsFor(keyCode: Int, inProfileId: Long, ignoreOldKeyCode: Int? = null): List<String> {
    val out = mutableListOf<String>()
    profiles.firstOrNull { it.id == inProfileId }
        ?.mappings
        ?.firstOrNull { it.keyCode == keyCode && it.keyCode != ignoreOldKeyCode }
        ?.let { out += "“${it.actionLabel}” in this profile" }
    if (keyCode == switchProfileKeyCode) out += "the profile-switch key"
    if (keyCode == panicKeyCode) out += "the panic key"
    return out
}

/** Conflicts across every profile — used when picking the global switch/panic keys. */
fun AppState.globalConflictsFor(keyCode: Int): List<String> {
    val out = mutableListOf<String>()
    profiles.forEach { p ->
        p.mappings.firstOrNull { it.keyCode == keyCode }
            ?.let { out += "“${it.actionLabel}” in profile “${p.name}”" }
    }
    if (keyCode == switchProfileKeyCode) out += "the profile-switch key"
    if (keyCode == panicKeyCode) out += "the panic key"
    return out
}

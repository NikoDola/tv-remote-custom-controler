package com.nikola.tvkeyremote.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "tv_key_remote")

/**
 * Single source of truth for all profiles and mappings.
 * Backed by DataStore (survives app close and TV restart); exposed as a StateFlow
 * so both the UI and the accessibility service always see the current state.
 */
object MappingRepository {

    private val STATE_KEY = stringPreferencesKey("app_state")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    fun init(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        scope.launch {
            app.dataStore.data
                .map { prefs -> decode(prefs[STATE_KEY]) }
                .collect { _state.value = it }
        }
    }

    private fun decode(text: String?): AppState =
        text?.let { runCatching { json.decodeFromString<AppState>(it) }.getOrNull() } ?: AppState()

    suspend fun update(transform: (AppState) -> AppState) {
        val app = appContext ?: return
        app.dataStore.edit { prefs ->
            prefs[STATE_KEY] = json.encodeToString(AppState.serializer(), transform(decode(prefs[STATE_KEY])))
        }
    }

    // ---- mappings ----

    /** Adds a mapping; any mapping in the profile already using the same key (or the key being edited) is replaced. */
    suspend fun saveMapping(profileId: Long, mapping: KeyMapping, oldKeyCode: Int? = null) = update { s ->
        val clearedSwitch = s.switchProfileKeyCode == mapping.keyCode
        s.copy(
            profiles = s.profiles.map { p ->
                if (p.id != profileId) p
                else p.copy(mappings = p.mappings.filterNot {
                    it.keyCode == mapping.keyCode || (oldKeyCode != null && it.keyCode == oldKeyCode)
                } + mapping)
            },
            switchProfileKeyCode = if (clearedSwitch) -1 else s.switchProfileKeyCode,
            switchProfileKeyName = if (clearedSwitch) "" else s.switchProfileKeyName,
        )
    }

    suspend fun removeMapping(profileId: Long, keyCode: Int) = update { s ->
        s.copy(profiles = s.profiles.map { p ->
            if (p.id != profileId) p else p.copy(mappings = p.mappings.filterNot { it.keyCode == keyCode })
        })
    }

    suspend fun setMappingEnabled(profileId: Long, keyCode: Int, enabled: Boolean) = update { s ->
        s.copy(profiles = s.profiles.map { p ->
            if (p.id != profileId) p
            else p.copy(mappings = p.mappings.map { if (it.keyCode == keyCode) it.copy(enabled = enabled) else it })
        })
    }

    // ---- profiles ----

    suspend fun setActiveProfile(id: Long) = update { it.copy(activeProfileId = id) }

    /** Moves to the next profile in the list; returns its name (for the on-screen popup). */
    suspend fun cycleProfile(): String {
        var name = ""
        update { s ->
            val idx = s.profiles.indexOfFirst { it.id == s.activeProfileId }.coerceAtLeast(0)
            val next = s.profiles[(idx + 1) % s.profiles.size]
            name = next.name
            s.copy(activeProfileId = next.id)
        }
        return name
    }

    suspend fun addProfile() = update { s ->
        val id = (s.profiles.maxOfOrNull { it.id } ?: 0L) + 1
        s.copy(profiles = s.profiles + Profile(id, "Profile ${s.profiles.size + 1}", colorIndex = s.profiles.size % 6))
    }

    suspend fun renameProfile(id: Long, name: String) = update { s ->
        s.copy(profiles = s.profiles.map { p ->
            if (p.id == id) p.copy(name = name.trim().ifEmpty { p.name }) else p
        })
    }

    suspend fun deleteProfile(id: Long) = update { s ->
        if (s.profiles.size <= 1) s
        else {
            val rest = s.profiles.filterNot { it.id == id }
            s.copy(profiles = rest, activeProfileId = if (s.activeProfileId == id) rest.first().id else s.activeProfileId)
        }
    }

    // ---- global keys & master switch ----

    /** Sets the profile-switch key and removes that key from every profile so it can't double-fire. */
    suspend fun setSwitchKey(keyCode: Int, keyName: String) = update { s ->
        s.copy(
            switchProfileKeyCode = keyCode,
            switchProfileKeyName = keyName,
            profiles = s.profiles.map { p -> p.copy(mappings = p.mappings.filterNot { it.keyCode == keyCode }) },
        )
    }

    suspend fun clearSwitchKey() = update { it.copy(switchProfileKeyCode = -1, switchProfileKeyName = "") }

    /** Sets the panic key and removes that key from every profile so a short press stays harmless. */
    suspend fun setPanicKey(keyCode: Int, keyName: String) = update { s ->
        s.copy(
            panicKeyCode = keyCode,
            panicKeyName = keyName,
            profiles = s.profiles.map { p -> p.copy(mappings = p.mappings.filterNot { it.keyCode == keyCode }) },
        )
    }

    suspend fun setMappingsEnabled(enabled: Boolean) = update { it.copy(mappingsEnabled = enabled) }

    /** Flips the master switch; returns the new value (for the panic-key popup). */
    suspend fun toggleMappings(): Boolean {
        var enabled = true
        update { s ->
            enabled = !s.mappingsEnabled
            s.copy(mappingsEnabled = enabled)
        }
        return enabled
    }

    suspend fun resetAll() = update { AppState() }

    // ---- backup ----

    fun exportJson(): String = json.encodeToString(AppState.serializer(), _state.value)

    suspend fun importJson(text: String): Boolean {
        val parsed = runCatching { json.decodeFromString<AppState>(text) }.getOrNull() ?: return false
        if (parsed.profiles.isEmpty()) return false
        update { parsed }
        return true
    }
}

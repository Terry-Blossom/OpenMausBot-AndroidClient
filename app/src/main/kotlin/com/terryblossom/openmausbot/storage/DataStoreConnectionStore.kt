package com.terryblossom.openmausbot.storage

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openmausbot.client.core.SavedConnection
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "openmausbot_prefs")

class DataStoreConnectionStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    val connectionsFlow: Flow<List<SavedConnection>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_CONNECTIONS] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<SavedConnection>>(raw) }.getOrDefault(emptyList())
    }

    val activeConnectionIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ACTIVE_ID]
    }

    val alwaysOnEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALWAYS_ON] ?: true
    }

    suspend fun saveConnection(connection: SavedConnection) {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_CONNECTIONS]?.let {
                runCatching { json.decodeFromString<List<SavedConnection>>(it) }.getOrDefault(emptyList())
            }.orEmpty()
            val updated = current.filterNot { it.id == connection.id } + connection
            prefs[KEY_CONNECTIONS] = json.encodeToString(updated)
            prefs[KEY_ACTIVE_ID] = connection.id
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }

    suspend fun setAlwaysOn(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALWAYS_ON] = enabled
        }
    }

    companion object {
        private val KEY_CONNECTIONS = stringPreferencesKey("saved_connections")
        private val KEY_ACTIVE_ID = stringPreferencesKey("active_connection_id")
        private val KEY_ALWAYS_ON = booleanPreferencesKey("always_on_enabled")
    }
}

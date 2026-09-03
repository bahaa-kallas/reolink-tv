package com.reolinktv.adapter.persistence.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

private val KEY_DISCOVERY_PROTOCOL = stringPreferencesKey("discovery_protocol")

/**
 * DataStore-backed store for the selected discovery protocol. Exposes the value
 * as a [Flow] so the UI can react to changes without polling.
 */
class AndroidDiscoveryProtocolStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val protocol: Flow<DiscoveryProtocol> =
        dataStore.data.map { prefs ->
            prefs[KEY_DISCOVERY_PROTOCOL]
                ?.let { runCatching { DiscoveryProtocol.valueOf(it) }.getOrNull() }
                ?: DiscoveryProtocol.REOLINK
        }

    suspend fun get(): DiscoveryProtocol {
        val prefs = dataStore.data.first()
        return prefs[KEY_DISCOVERY_PROTOCOL]
            ?.let { runCatching { DiscoveryProtocol.valueOf(it) }.getOrNull() }
            ?: DiscoveryProtocol.REOLINK
    }

    suspend fun set(protocol: DiscoveryProtocol) {
        dataStore.edit { it[KEY_DISCOVERY_PROTOCOL] = protocol.name }
    }
}

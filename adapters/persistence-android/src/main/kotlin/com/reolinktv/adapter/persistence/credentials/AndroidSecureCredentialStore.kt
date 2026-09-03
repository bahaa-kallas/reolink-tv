package com.reolinktv.adapter.persistence.credentials

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.credentials.CredentialStore
import com.reolinktv.core.credentials.model.CredentialId
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.credentialsDataStore by preferencesDataStore(name = "credentials")

private val KEY_CREDENTIALS = stringPreferencesKey("credentials_json")

@Serializable
private data class StoredCredential(
    val id: String,
    val username: String,
    val iv: String,
    val ciphertext: String,
)

/**
 * Secure [CredentialStore] backed by Android Keystore AES/GCM encryption and
 * DataStore. Passwords are never written to disk in plaintext.
 */
class AndroidSecureCredentialStore(context: Context) : CredentialStore {

    private val dataStore = context.applicationContext.credentialsDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun list(): List<CredentialPair> =
        loadStored().map {
            CredentialPair(
                id = CredentialId(it.id),
                username = it.username,
                password = CredentialCrypto.decrypt(it.iv, it.ciphertext),
            )
        }

    override suspend fun upsert(pair: CredentialPair) {
        val (iv, ciphertext) = CredentialCrypto.encrypt(pair.password)
        val stored = loadStored().toMutableList()
        val existing = stored.indexOfFirst { it.id == pair.id.value }
        val record = StoredCredential(pair.id.value, pair.username, iv, ciphertext)
        if (existing >= 0) stored[existing] = record else stored.add(record)
        saveStored(stored)
    }

    override suspend fun delete(id: CredentialId) {
        saveStored(loadStored().filterNot { it.id == id.value })
    }

    private suspend fun loadStored(): List<StoredCredential> {
        val raw = dataStore.data.first()[KEY_CREDENTIALS] ?: return emptyList()
        return runCatching { json.decodeFromString<List<StoredCredential>>(raw) }
            .getOrDefault(emptyList())
    }

    private suspend fun saveStored(stored: List<StoredCredential>) {
        dataStore.edit { it[KEY_CREDENTIALS] = json.encodeToString(stored) }
    }
}

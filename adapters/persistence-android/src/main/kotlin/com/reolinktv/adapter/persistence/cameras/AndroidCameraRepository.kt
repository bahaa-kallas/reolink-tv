package com.reolinktv.adapter.persistence.cameras

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.reolinktv.core.camera.CameraRepository
import com.reolinktv.core.camera.model.CameraRecord
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json

private val Context.camerasDataStore by preferencesDataStore(name = "cameras")

private val KEY_CAMERAS = stringPreferencesKey("cameras_json")

/**
 * DataStore-backed [CameraRepository]. Persists cameras as JSON; credentials are
 * NOT stored here — they live in the secure credential store.
 */
class AndroidCameraRepository(context: Context) : CameraRepository {

    private val dataStore = context.applicationContext.camerasDataStore
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun load(): List<CameraRecord> {
        val prefs = dataStore.data.first()
        val raw = prefs[KEY_CAMERAS] ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<CameraDto>>(raw).map { it.toDomain() }
        }.getOrDefault(emptyList())
    }

    override suspend fun save(cameras: List<CameraRecord>) {
        val raw = json.encodeToString(cameras.map { it.toDto() })
        dataStore.edit { it[KEY_CAMERAS] = raw }
    }
}

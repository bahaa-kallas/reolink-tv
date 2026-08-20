package com.reolinktv.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.core.domain.model.CredentialId
import com.reolinktv.core.domain.model.CredentialPair
import com.reolinktv.core.ports.CredentialStore
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val credentialStore: CredentialStore,
) : ViewModel() {

    private val _credentials = MutableStateFlow<List<CredentialPair>>(emptyList())
    val credentials: StateFlow<List<CredentialPair>> = _credentials.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch { _credentials.value = credentialStore.list() }
    }

    fun add(username: String, password: String) {
        viewModelScope.launch {
            credentialStore.upsert(CredentialPair(CredentialId(UUID.randomUUID().toString()), username, password))
            load()
        }
    }

    fun update(id: CredentialId, username: String, password: String) {
        viewModelScope.launch {
            credentialStore.upsert(CredentialPair(id, username, password))
            load()
        }
    }

    fun delete(id: CredentialId) {
        viewModelScope.launch {
            credentialStore.delete(id)
            load()
        }
    }
}

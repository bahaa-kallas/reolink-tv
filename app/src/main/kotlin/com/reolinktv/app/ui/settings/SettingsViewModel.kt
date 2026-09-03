package com.reolinktv.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.adapter.persistence.settings.AndroidDiscoveryProtocolStore
import com.reolinktv.adapter.persistence.settings.DiscoveryProtocol
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.credentials.CredentialStore
import com.reolinktv.core.credentials.model.CredentialId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class SettingsViewModel(
    private val credentialStore: CredentialStore,
    private val protocolStore: AndroidDiscoveryProtocolStore,
) : ViewModel() {

    private val _credentials = MutableStateFlow<List<CredentialPair>>(emptyList())
    val credentials: StateFlow<List<CredentialPair>> = _credentials.asStateFlow()

    val protocol: StateFlow<DiscoveryProtocol> = protocolStore.protocol
        .stateIn(viewModelScope, SharingStarted.Eagerly, DiscoveryProtocol.REOLINK)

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

    fun setProtocol(protocol: DiscoveryProtocol) {
        viewModelScope.launch { protocolStore.set(protocol) }
    }
}

package com.kopru.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kopru.app.data.repository.DashboardSnapshot
import com.kopru.app.data.repository.ReleaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val repository: ReleaseRepository
) : ViewModel() {
    val dashboard = repository.observeDashboard().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardSnapshot()
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun createRelease(title: String, trackTitles: String) {
        viewModelScope.launch {
            runCatching { repository.createRelease(title, trackTitles) }
                .onSuccess { _message.value = "Yayın taslağı kaydedildi." }
                .onFailure { _message.value = it.message ?: "Yayın kaydedilemedi." }
        }
    }

    fun deleteRelease(id: String) {
        viewModelScope.launch {
            val release = dashboard.value.releases.firstOrNull { it.id == id } ?: return@launch
            runCatching { repository.deleteRelease(release) }
                .onSuccess { _message.value = "Yayın taslağı silindi." }
                .onFailure { _message.value = it.message ?: "Yayın silinemedi." }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}

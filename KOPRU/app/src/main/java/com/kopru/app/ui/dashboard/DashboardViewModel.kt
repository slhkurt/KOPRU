package com.kopru.app.ui.dashboard

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kopru.app.data.audio.AudioAssetInspector
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.repository.DashboardSnapshot
import com.kopru.app.data.repository.ReleaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DashboardViewModel(private val repository: ReleaseRepository) : ViewModel() {
    val dashboard = repository.observeDashboard().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardSnapshot()
    )
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun observeTracks(releaseId: String) = repository.observeTracks(releaseId)

    fun createRelease(title: String, trackTitles: String) {
        viewModelScope.launch {
            runCatching { repository.createRelease(title, trackTitles) }
                .onSuccess { _message.value = "Yayın taslağı kaydedildi." }
                .onFailure { _message.value = it.message ?: "Yayın kaydedilemedi." }
        }
    }

    fun saveTrackMetadata(track: TrackItemEntity, title: String, isrc: String) {
        viewModelScope.launch {
            runCatching { repository.updateTrackMetadata(track, title, isrc) }
                .onSuccess { _message.value = "Parça bilgileri kaydedildi." }
                .onFailure { _message.value = it.message ?: "Parça bilgileri kaydedilemedi." }
        }
    }

    fun selectAudio(context: Context, track: TrackItemEntity, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val info = AudioAssetInspector.inspect(context, uri)
                    repository.attachAudio(
                        track, info.uri.toString(), info.mimeType,
                        info.durationMs ?: error("Ses süresi okunamadı.")
                    )
                }
            }.onSuccess { _message.value = "Ses dosyası parça kaydına eklendi." }
                .onFailure { _message.value = it.message ?: "Ses dosyası eklenemedi." }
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

    fun clearMessage() { _message.value = null }
}

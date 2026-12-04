package com.kopru.app.ui.dashboard

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kopru.app.data.artwork.ArtworkAssetInspector
import com.kopru.app.data.audio.AudioAssetInspector
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.export.ReleasePackageExporter
import com.kopru.app.data.repository.DashboardSnapshot
import com.kopru.app.data.repository.ReleaseRepository
import com.kopru.app.data.settings.ArtistSettings
import com.kopru.app.data.settings.ArtistSettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal

class DashboardViewModel(
    private val repository: ReleaseRepository,
    private val settingsStore: ArtistSettingsStore
) : ViewModel() {
    val settings = settingsStore.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), ArtistSettings()
    )
    val dashboard = repository.observeDashboard().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardSnapshot()
    )
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun observeTracks(releaseId: String) = repository.observeTracks(releaseId)
    val streamMetrics = repository.observeStreamMetrics().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )
    val cashFlows = repository.observeCashFlows().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList()
    )

    fun recordStreams(platform: String, countText: String, note: String) {
        viewModelScope.launch {
            runCatching {
                val count = countText.trim().toLong()
                repository.recordStreams(platform, count, note)
            }.onSuccess { _message.value = "Dinlenme kaydı eklendi." }
                .onFailure { _message.value = it.message ?: "Dinlenme kaydı eklenemedi." }
        }
    }

    fun recordCashFlow(type: String, amountText: String, description: String, platform: String, pending: Boolean) {
        viewModelScope.launch {
            runCatching {
                val raw = amountText.trim().replace(" ", "")
                val normalized = if (raw.contains(",")) raw.replace(".", "").replace(",", ".") else raw
                val minor = BigDecimal(normalized).movePointRight(2).longValueExact()
                repository.recordCashFlow(
                    transactionType = type,
                    amountMinor = minor,
                    description = description,
                    platform = platform,
                    status = if (pending && type == "INCOME") "PENDING" else "APPROVED"
                )
            }.onSuccess { _message.value = "Finansal kayıt eklendi." }
                .onFailure { _message.value = it.message ?: "Finansal kayıt eklenemedi." }
        }
    }

    fun saveArtistProfile(
        artist: String, legalName: String, email: String,
        composer: String, lyricist: String, label: String, pLine: String, cLine: String
    ) {
        viewModelScope.launch {
            runCatching {
                settingsStore.update(settings.value.copy(
                    artistName = artist.trim(),
                    legalName = legalName.trim(),
                    contactEmail = email.trim(),
                    defaultComposer = composer.trim(),
                    defaultLyricist = lyricist.trim(),
                    labelName = label.trim(),
                    phonogramCopyright = pLine.trim(),
                    copyright = cLine.trim()
                ))
            }.onSuccess { _message.value = "Sanatçı profili ve RouteNote varsayılanları kaydedildi." }
                .onFailure { _message.value = it.message ?: "Sanatçı profili kaydedilemedi." }
        }
    }

    fun saveErnSettings(senderDpid: String, recipientDpid: String, language: String) {
        viewModelScope.launch {
            runCatching {
                require(com.kopru.app.domain.Ern432PreflightValidator.isValidDpid(senderDpid)) {
                    "Gönderen DPID geçersiz."
                }
                require(com.kopru.app.domain.Ern432PreflightValidator.isValidDpid(recipientDpid)) {
                    "Alıcı DPID geçersiz."
                }
                require(senderDpid.trim().equals(recipientDpid.trim(), ignoreCase = true).not()) {
                    "Gönderen ve alıcı DPID aynı olamaz."
                }
                require(com.kopru.app.domain.Ern432PreflightValidator.isValidLanguageAndScriptCode(language)) {
                    "Dil etiketi geçersiz."
                }
                settingsStore.update(settings.value.copy(
                    ddexSenderDpid = senderDpid.trim().uppercase(),
                    ddexRecipientDpid = recipientDpid.trim().uppercase(),
                    ddexLanguageAndScriptCode = language.trim()
                ))
            }.onSuccess { _message.value = "DDEX kimlik ayarları kaydedildi." }
                .onFailure { _message.value = it.message ?: "DDEX ayarları kaydedilemedi." }
        }
    }

    fun createRelease(title: String, trackTitles: String) {
        viewModelScope.launch {
            runCatching { repository.createRelease(title, trackTitles) }
                .onSuccess { _message.value = "Yayın taslağı kaydedildi." }
                .onFailure { _message.value = it.message ?: "Yayın kaydedilemedi." }
        }
    }

    fun saveReleaseMetadata(
        release: ReleaseBatchEntity,
        title: String,
        artist: String,
        upc: String,
        label: String,
        pLine: String,
        cLine: String,
        genre: String,
        language: String,
        explicit: Boolean,
        aiDisclosure: String,
        ddexReleaseType: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateReleaseMetadata(
                    release, title, artist.ifBlank { settings.value.artistName }, upc,
                    label.ifBlank { settings.value.labelName },
                    pLine.ifBlank { settings.value.phonogramCopyright },
                    cLine.ifBlank { settings.value.copyright },
                    genre, language, explicit, aiDisclosure, ddexReleaseType
                )
            }.onSuccess { _message.value = "Yayın künyesi kaydedildi." }
                .onFailure { _message.value = it.message ?: "Yayın künyesi kaydedilemedi." }
        }
    }

    fun selectArtwork(context: Context, release: ReleaseBatchEntity, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val info = ArtworkAssetInspector.inspect(context, uri)
                    repository.attachArtwork(
                        release, info.uri.toString(), info.mimeType,
                        info.width, info.height, info.sizeBytes
                    )
                }
            }.onSuccess { _message.value = "Kapak görseli eklendi." }
                .onFailure { _message.value = it.message ?: "Kapak görseli eklenemedi." }
        }
    }

    fun saveTrackMetadata(
        track: TrackItemEntity, title: String, isrc: String,
        featuringArtists: String, composers: String, lyricists: String, producers: String
    ) {
        viewModelScope.launch {
            runCatching {
                repository.updateTrackMetadata(
                    track, title, isrc, featuringArtists, composers, lyricists, producers
                )
            }
                .onSuccess { _message.value = "Parça künyesi ve eser kredileri kaydedildi." }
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
                        info.durationMs ?: error("Ses süresi okunamadı."),
                        info.sampleRateHz,
                        info.channelCount,
                        info.bitrateBps
                    )
                }
            }.onSuccess { _message.value = "Ses dosyası parça kaydına eklendi." }
                .onFailure { _message.value = it.message ?: "Ses dosyası eklenemedi." }
        }
    }

    fun exportPackage(context: Context, releaseId: String, destination: Uri) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val release = repository.getReleaseForExport(releaseId)
                    val tracks = repository.getTracksForExport(releaseId)
                    val ernXml = release.ddexReleaseType?.let {
                        com.kopru.app.domain.Ern432NewReleaseMessageBuilder.build(
                            release, tracks, settings.value, it
                        ).xml
                    }
                    ReleasePackageExporter.export(context.contentResolver, destination, context.cacheDir, release, tracks, ernXml, settings.value)
                }
            }.onSuccess { _message.value = "RouteNote aktarım paketi oluşturuldu. RouteNote içinde ses ve kapak dosyalarını yükleyip gönderimi tamamlayın; henüz yayın gönderilmedi." }
                .onFailure { _message.value = it.message ?: "Arşiv dışa aktarılamadı." }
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

    fun reportMessage(message: String) { _message.value = message }

    fun clearMessage() { _message.value = null }
}

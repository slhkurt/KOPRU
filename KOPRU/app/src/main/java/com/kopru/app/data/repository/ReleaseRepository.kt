package com.kopru.app.data.repository

import com.kopru.app.data.db.dao.CashFlowDao
import com.kopru.app.data.db.dao.ReleaseBatchDao
import com.kopru.app.data.db.dao.StreamMetricDao
import com.kopru.app.data.db.dao.TrackItemDao
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.domain.Gs1CodeValidator
import com.kopru.app.domain.ReleaseInputValidator
import com.kopru.app.domain.TrackMetadataValidator\nimport com.kopru.app.domain.Ern432NewReleaseMessageBuilder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class DashboardSnapshot(
    val releases: List<ReleaseBatchEntity> = emptyList(),
    val totalStreams: Long = 0,
    val netBalanceMinor: Long = 0,
    val pendingIncomeMinor: Long = 0
)

class ReleaseRepository(
    private val releaseDao: ReleaseBatchDao,
    private val trackDao: TrackItemDao,
    private val streamMetricDao: StreamMetricDao,
    private val cashFlowDao: CashFlowDao
) {
    fun observeDashboard(): Flow<DashboardSnapshot> = combine(
        releaseDao.observeAll(),
        streamMetricDao.observeTotalStreams(),
        cashFlowDao.observeNetBalanceMinor(),
        cashFlowDao.observePendingIncomeMinor()
    ) { releases, streams, balance, pending ->
        DashboardSnapshot(releases, streams, balance, pending)
    }

    fun observeTracks(releaseId: String): Flow<List<TrackItemEntity>> =
        trackDao.observeByRelease(releaseId)

    suspend fun createRelease(title: String, rawTrackTitles: String) {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Yayın adı boş bırakılamaz." }
        val trackTitles = ReleaseInputValidator.parseTrackTitles(rawTrackTitles)
        val now = System.currentTimeMillis()
        val release = ReleaseBatchEntity(
            title = cleanTitle,
            primaryArtist = "NOKTASIZ",
            releaseDateEpoch = now + 30L * 24 * 60 * 60 * 1000,
            createdAtEpoch = now,
            updatedAtEpoch = now
        )
        val tracks = trackTitles.mapIndexed { index, trackTitle ->
            TrackItemEntity(
                releaseId = release.id,
                trackNumber = index + 1,
                title = trackTitle,
                primaryArtist = "NOKTASIZ",
                createdAtEpoch = now,
                updatedAtEpoch = now
            )
        }
        releaseDao.saveWithTracks(release, tracks)
    }

    suspend fun updateReleaseMetadata(
        release: ReleaseBatchEntity,
        title: String,
        primaryArtist: String,
        upc: String,
        labelName: String,
        phonogramCopyright: String,
        copyright: String,
        genre: String,
        language: String,
        isExplicit: Boolean,
        aiDisclosure: String,\n        ddexReleaseType: String\n    ) {
        val cleanTitle = title.trim()
        val cleanArtist = primaryArtist.trim()
        require(cleanTitle.isNotEmpty()) { "Yayın adı boş bırakılamaz." }
        require(cleanArtist.isNotEmpty()) { "Sanatçı adı boş bırakılamaz." }
        val normalizedUpc = upc.trim().takeIf { it.isNotEmpty() }?.let(Gs1CodeValidator::requireValid)
        require(aiDisclosure in setOf("NOT_USED", "USED", "NOT_DECLARED")) { "AI beyanı NOT_USED, USED veya NOT_DECLARED olmalıdır." }
        require(ddexReleaseType.isBlank() || ddexReleaseType in Ern432NewReleaseMessageBuilder.RELEASE_TYPES) { "DDEX yayın türü geçersiz." }\n        require(ddexReleaseType.isBlank() || ddexReleaseType in Ern432NewReleaseMessageBuilder.RELEASE_TYPES) { "DDEX yayın türü geçersiz." }
        val current = releaseDao.getById(release.id) ?: error("Yayın bulunamadı.")
        releaseDao.upsert(current.copy(
            title = cleanTitle,
            primaryArtist = cleanArtist,
            upc = normalizedUpc,
            labelName = labelName.trim(),
            phonogramCopyright = phonogramCopyright.trim(),
            copyright = copyright.trim(),
            genre = genre.trim(),
            language = language.trim(),
            isExplicit = isExplicit,
            aiDisclosure = aiDisclosure,
            ddexReleaseType = ddexReleaseType.trim().takeIf { it.isNotEmpty() },
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun attachArtwork(
        release: ReleaseBatchEntity,
        uri: String,
        mimeType: String,
        width: Int,
        height: Int,
        sizeBytes: Long
    ) {
        require(width == height && width >= 1400) { "Kapak kare ve en az 1400×1400 piksel olmalıdır." }
        require(mimeType in setOf("image/jpeg", "image/png")) { "Kapak JPEG veya PNG olmalıdır." }
        require(sizeBytes in 1..(20L * 1024 * 1024)) { "Kapak 20 MB sınırını aşamaz." }
        val current = releaseDao.getById(release.id) ?: error("Yayın bulunamadı.")
        releaseDao.upsert(current.copy(
            artworkUri = uri,
            artworkMimeType = mimeType,
            artworkWidth = width,
            artworkHeight = height,
            artworkSizeBytes = sizeBytes,
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun getReleaseForExport(releaseId: String): ReleaseBatchEntity =
        releaseDao.getById(releaseId) ?: error("Yayın bulunamadı.")

    suspend fun getTracksForExport(releaseId: String): List<TrackItemEntity> =
        trackDao.getByRelease(releaseId)

    suspend fun updateTrackMetadata(track: TrackItemEntity, title: String, isrc: String) {
        val current = trackDao.getById(track.id) ?: error("Parça bulunamadı.")
        trackDao.upsert(current.copy(
            title = TrackMetadataValidator.requireTrackTitle(title),
            isrc = TrackMetadataValidator.normalizeIsrc(isrc),
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun attachAudio(track: TrackItemEntity, uri: String, mimeType: String, durationMs: Long) {
        require(durationMs > 0) { "Ses süresi geçersiz." }
        val current = trackDao.getById(track.id) ?: error("Parça bulunamadı.")
        trackDao.upsert(current.copy(
            audioUri = uri,
            audioMimeType = mimeType,
            audioDurationMs = durationMs,
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun deleteRelease(release: ReleaseBatchEntity) {
        releaseDao.deleteWithTracks(release)
    }
}

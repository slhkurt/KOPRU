package com.kopru.app.data.repository

import com.kopru.app.data.db.dao.CashFlowDao
import com.kopru.app.data.db.dao.ReleaseBatchDao
import com.kopru.app.data.db.dao.StreamMetricDao
import com.kopru.app.data.db.dao.TrackItemDao
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.domain.ReleaseInputValidator
import com.kopru.app.domain.TrackMetadataValidator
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

    suspend fun updateTrackMetadata(track: TrackItemEntity, title: String, isrc: String) {
        trackDao.upsert(
            track.copy(
                title = TrackMetadataValidator.requireTrackTitle(title),
                isrc = TrackMetadataValidator.normalizeIsrc(isrc),
                updatedAtEpoch = System.currentTimeMillis()
            )
        )
    }

    suspend fun attachAudio(track: TrackItemEntity, uri: String, mimeType: String, durationMs: Long) {
        require(durationMs > 0) { "Ses süresi geçersiz." }
        trackDao.upsert(track.copy(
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

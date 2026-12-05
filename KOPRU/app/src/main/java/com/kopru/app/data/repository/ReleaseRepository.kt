package com.kopru.app.data.repository

import com.kopru.app.data.db.dao.CashFlowDao
import com.kopru.app.data.db.dao.ReleaseBatchDao
import com.kopru.app.data.db.dao.StreamMetricDao
import com.kopru.app.data.db.dao.TrackItemDao
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import com.kopru.app.data.db.entity.StreamMetricEntity
import com.kopru.app.data.db.entity.CashFlowEntity
import com.kopru.app.domain.Gs1CodeValidator
import com.kopru.app.domain.ReleaseInputValidator
import com.kopru.app.domain.TrackMetadataValidator
import com.kopru.app.domain.Ern432NewReleaseMessageBuilder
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

    fun observeStreamMetrics(): Flow<List<StreamMetricEntity>> = streamMetricDao.observeAll()

    fun observeCashFlows(): Flow<List<CashFlowEntity>> = cashFlowDao.observeAll()

    suspend fun recordStreams(platform: String, streamCount: Long, note: String) {
        val cleanPlatform = platform.trim()
        require(cleanPlatform.isNotEmpty()) { "Platform adı boş bırakılamaz." }
        require(streamCount > 0) { "Dinlenme sayısı sıfırdan büyük olmalıdır." }
        val now = System.currentTimeMillis()
        streamMetricDao.upsert(
            StreamMetricEntity(
                platform = cleanPlatform,
                streamCount = streamCount,
                recordDateEpoch = now,
                sourceNote = note.trim(),
                createdAtEpoch = now
            )
        )
    }

    suspend fun recordCashFlow(
        transactionType: String,
        amountMinor: Long,
        description: String,
        platform: String,
        status: String
    ) {
        require(transactionType in setOf("INCOME", "FEE", "EXPENSE", "WITHDRAWAL")) {
            "İşlem türü geçersiz."
        }
        require(amountMinor > 0) { "Tutar sıfırdan büyük olmalıdır." }
        require(status in setOf("PENDING", "APPROVED", "WITHDRAWN")) {
            "İşlem durumu geçersiz."
        }
        val now = System.currentTimeMillis()
        cashFlowDao.upsert(
            CashFlowEntity(
                transactionType = transactionType,
                platform = platform.trim().takeIf { it.isNotEmpty() },
                amountMinor = amountMinor,
                currencyCode = "TRY",
                description = description.trim(),
                transactionDateEpoch = now,
                status = status,
                createdAtEpoch = now,
                updatedAtEpoch = now
            )
        )
    }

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
        aiDisclosure: String,
        ddexReleaseType: String
    ) {
        val cleanTitle = title.trim()
        val cleanArtist = primaryArtist.trim()
        require(cleanTitle.isNotEmpty()) { "Yayın adı boş bırakılamaz." }
        require(cleanArtist.isNotEmpty()) { "Sanatçı adı boş bırakılamaz." }
        val normalizedUpc = upc.trim().takeIf { it.isNotEmpty() }?.let(Gs1CodeValidator::requireValid)
        require(aiDisclosure in setOf("NOT_USED", "USED", "NOT_DECLARED")) { "AI beyanı NOT_USED, USED veya NOT_DECLARED olmalıdır." }
        require(ddexReleaseType.isBlank() || ddexReleaseType in Ern432NewReleaseMessageBuilder.RELEASE_TYPES) { "DDEX yayın türü geçersiz." }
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
        require(width == 3000 && height == 3000) { "RouteNote kapağı tam 3000×3000 piksel olmalıdır." }
        require(mimeType.substringBefore(';').trim().equals("image/jpeg", ignoreCase = true)) { "RouteNote kapağı JPG/JPEG olmalıdır." }
        require(sizeBytes in 1 until (25L * 1024 * 1024)) { "RouteNote kapağı 25 MB'tan küçük olmalıdır." }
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

    suspend fun updateTrackMetadata(
        track: TrackItemEntity,
        title: String,
        isrc: String,
        featuringArtists: String,
        composers: String,
        lyricists: String,
        producers: String
    ) {
        val current = trackDao.getById(track.id) ?: error("Parça bulunamadı.")
        trackDao.upsert(current.copy(
            title = TrackMetadataValidator.requireTrackTitle(title),
            isrc = TrackMetadataValidator.normalizeIsrc(isrc),
            featuringArtists = featuringArtists.trim(),
            composers = composers.trim(),
            lyricists = lyricists.trim(),
            producers = producers.trim(),
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun attachAudio(
        track: TrackItemEntity, uri: String, mimeType: String, durationMs: Long,
        sampleRateHz: Int?, channelCount: Int?, bitrateBps: Int?
    ) {
        require(durationMs > 0) { "Ses süresi geçersiz." }
        val current = trackDao.getById(track.id) ?: error("Parça bulunamadı.")
        trackDao.upsert(current.copy(
            audioUri = uri,
            audioMimeType = mimeType,
            audioDurationMs = durationMs,
            sampleRateHz = sampleRateHz,
            channelCount = channelCount,
            bitrateBps = bitrateBps,
            updatedAtEpoch = System.currentTimeMillis()
        ))
    }

    suspend fun deleteRelease(release: ReleaseBatchEntity) {
        releaseDao.deleteWithTracks(release)
    }
}

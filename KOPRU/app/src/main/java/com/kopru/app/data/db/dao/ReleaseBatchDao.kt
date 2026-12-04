package com.kopru.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReleaseBatchDao {
    @Upsert
    suspend fun upsert(batch: ReleaseBatchEntity)

    @Delete
    suspend fun delete(batch: ReleaseBatchEntity)

    @Query("SELECT * FROM release_batches ORDER BY createdAtEpoch DESC")
    fun observeAll(): Flow<List<ReleaseBatchEntity>>

    @Query("SELECT * FROM release_batches WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ReleaseBatchEntity?>

    @Query("SELECT * FROM release_batches WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ReleaseBatchEntity?

    @Query("SELECT COUNT(*) FROM release_batches")
    fun observeCount(): Flow<Int>

    @Query("UPDATE release_batches SET batchState = :state, updatedAtEpoch = :updatedAt WHERE id = :id")
    suspend fun updateState(id: String, state: String, updatedAt: Long = System.currentTimeMillis())

    @Transaction
    suspend fun saveWithTracks(batch: ReleaseBatchEntity, tracks: List<TrackItemEntity>) {
        require(tracks.isNotEmpty() && tracks.size <= 6) {
            "Yayın 1 ile 6 arasında parça içermelidir."
        }
        require(tracks.all { it.releaseId == batch.id }) {
            "Parçaların yayın kimliği eşleşmiyor."
        }
        upsert(batch)
        deleteTracksForRelease(batch.id)
        upsertTracks(tracks)
    }

    @Transaction
    suspend fun deleteWithTracks(batch: ReleaseBatchEntity) {
        deleteTracksForRelease(batch.id)
        delete(batch)
    }

    @Query("DELETE FROM track_items WHERE releaseId = :releaseId")
    suspend fun deleteTracksForRelease(releaseId: String)

    @Upsert
    suspend fun upsertTracks(tracks: List<TrackItemEntity>)
}

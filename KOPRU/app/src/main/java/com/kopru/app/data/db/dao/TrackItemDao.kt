package com.kopru.app.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.TrackItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackItemDao {
    @Upsert suspend fun upsert(track: TrackItemEntity)
    @Upsert suspend fun upsertAll(tracks: List<TrackItemEntity>)
    @Delete suspend fun delete(track: TrackItemEntity)

    @Query("SELECT * FROM track_items WHERE releaseId = :releaseId ORDER BY trackNumber")
    fun observeByRelease(releaseId: String): Flow<List<TrackItemEntity>>

    @Query("SELECT * FROM track_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TrackItemEntity?

    @Query("SELECT * FROM track_items WHERE releaseId = :releaseId ORDER BY trackNumber")
    suspend fun getByRelease(releaseId: String): List<TrackItemEntity>

    @Query("SELECT COUNT(*) FROM track_items WHERE releaseId = :releaseId")
    suspend fun countByRelease(releaseId: String): Int

    @Query("DELETE FROM track_items WHERE releaseId = :releaseId")
    suspend fun deleteByRelease(releaseId: String)
}

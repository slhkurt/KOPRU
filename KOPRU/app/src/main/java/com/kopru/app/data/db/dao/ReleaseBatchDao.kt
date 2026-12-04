package com.kopru.app.data.db.dao
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.ReleaseBatchEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface ReleaseBatchDao {
    @Upsert suspend fun upsert(batch: ReleaseBatchEntity)
    @Delete suspend fun delete(batch: ReleaseBatchEntity)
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
}

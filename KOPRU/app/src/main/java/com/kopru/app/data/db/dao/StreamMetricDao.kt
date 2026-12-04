package com.kopru.app.data.db.dao
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.StreamMetricEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface StreamMetricDao {
    @Upsert suspend fun upsert(metric: StreamMetricEntity)
    @Query("SELECT * FROM stream_metrics ORDER BY recordDateEpoch DESC")
    fun observeAll(): Flow<List<StreamMetricEntity>>
    @Query("SELECT COALESCE(SUM(streamCount), 0) FROM stream_metrics")
    fun observeTotalStreams(): Flow<Long>
    @Query("SELECT * FROM stream_metrics WHERE trackId = :trackId ORDER BY recordDateEpoch DESC")
    fun observeByTrack(trackId: String): Flow<List<StreamMetricEntity>>
    @Query("SELECT * FROM stream_metrics WHERE platform = :platform ORDER BY recordDateEpoch DESC")
    fun observeByPlatform(platform: String): Flow<List<StreamMetricEntity>>
}

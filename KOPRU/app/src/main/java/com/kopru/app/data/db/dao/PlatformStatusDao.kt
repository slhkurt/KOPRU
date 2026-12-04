package com.kopru.app.data.db.dao
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.PlatformStatusEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface PlatformStatusDao {
    @Upsert suspend fun upsert(status: PlatformStatusEntity)
    @Query("SELECT * FROM platform_status WHERE releaseId = :releaseId ORDER BY platform")
    fun observeByRelease(releaseId: String): Flow<List<PlatformStatusEntity>>
    @Query("SELECT * FROM platform_status WHERE releaseId = :releaseId AND platform = :platform LIMIT 1")
    suspend fun get(releaseId: String, platform: String): PlatformStatusEntity?
    @Query("UPDATE platform_status SET transferStatus = :status, lastHttpCode = :code, lastResponseMessage = :message, attemptCount = attemptCount + 1, lastAttemptEpoch = :at, updatedAtEpoch = :at WHERE id = :id")
    suspend fun updateResult(id: String, status: String, code: Int?, message: String?, at: Long = System.currentTimeMillis())
}

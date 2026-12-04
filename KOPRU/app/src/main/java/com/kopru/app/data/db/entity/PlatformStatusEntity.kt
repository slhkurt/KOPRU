package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "platform_status", indices = [
    Index("releaseId"), Index(value = ["releaseId", "platform"], unique = true), Index("platform")
])
data class PlatformStatusEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val releaseId: String,
    val platform: String,
    val transferStatus: String = "NOT_STARTED",
    val lastHttpCode: Int? = null,
    val lastResponseMessage: String? = null,
    val remoteReleaseId: String? = null,
    val remoteReleaseUrl: String? = null,
    val attemptCount: Int = 0,
    val lastAttemptEpoch: Long? = null,
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

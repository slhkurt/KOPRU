package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "stream_metrics", indices = [
    Index("releaseId"), Index("trackId"), Index("platform"),
    Index("recordDateEpoch"), Index(value = ["platform", "recordDateEpoch"])
])
data class StreamMetricEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val releaseId: String? = null,
    val trackId: String? = null,
    val platform: String,
    val streamCount: Long = 0,
    val videoCreationCount: Long = 0,
    val recordDateEpoch: Long,
    val sourceNote: String = "",
    val createdAtEpoch: Long = System.currentTimeMillis()
)

package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "track_items", indices = [
    Index("releaseId"),
    Index(value = ["releaseId", "trackNumber"], unique = true),
    Index(value = ["isrc"], unique = true)
])
data class TrackItemEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val releaseId: String,
    val trackNumber: Int,
    val title: String,
    val version: String = "",
    val primaryArtist: String = "NOKTASIZ",
    val featuringArtists: String = "",
    val lyricists: String = "",
    val composers: String = "",
    val producers: String = "",
    val isrc: String? = null,
    val audioUri: String? = null,
    val audioMimeType: String? = null,
    val audioDurationMs: Long? = null,
    val sampleRateHz: Int? = null,
    val channelCount: Int? = null,
    val bitrateBps: Int? = null,
    val coverUri: String? = null,
    val previewStartSeconds: Int = 0,
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

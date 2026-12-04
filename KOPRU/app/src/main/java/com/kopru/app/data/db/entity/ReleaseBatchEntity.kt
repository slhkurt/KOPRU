package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "release_batches",
    indices = [Index("releaseDateEpoch"), Index(value = ["upc"], unique = true)])
data class ReleaseBatchEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String,
    val primaryArtist: String = "NOKTASIZ",
    val releaseDateEpoch: Long,
    val upc: String? = null,
    val labelName: String = "",
    val phonogramCopyright: String = "",
    val copyright: String = "",
    val genre: String = "",
    val language: String = "tr",
    val isExplicit: Boolean = false,
    val aiDisclosure: String = "NOT_DECLARED",
    val selectedPlatformsCsv: String = "",
    val packageZipPath: String? = null,
    val ernXml: String? = null,
    val batchState: String = "DRAFT",
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val updatedAtEpoch: Long = System.currentTimeMillis(),
    val artworkUri: String? = null,
    val artworkMimeType: String? = null,
    val artworkWidth: Int? = null,
    val artworkHeight: Int? = null,
    val artworkSizeBytes: Long? = null,
    val ddexReleaseType: String? = null
)

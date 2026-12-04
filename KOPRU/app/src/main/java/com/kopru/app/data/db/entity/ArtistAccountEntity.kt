package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "artist_accounts", indices = [Index(value = ["platform"], unique = true)])
data class ArtistAccountEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val platform: String,
    val artistName: String = "NOKTASIZ",
    val accountStatus: String = "NO_ACCOUNT",
    val artistId: String? = null,
    val artistUri: String? = null,
    val profileUrl: String? = null,
    val distributorNote: String = "",
    val checklistJson: String = "[]",
    val verifiedAtEpoch: Long? = null,
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

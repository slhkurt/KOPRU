package com.kopru.app.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "cash_flows", indices = [
    Index("releaseId"), Index("trackId"), Index("platform"),
    Index("transactionDateEpoch"), Index(value = ["transactionType", "transactionDateEpoch"])
])
data class CashFlowEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val transactionType: String,
    val platform: String? = null,
    val releaseId: String? = null,
    val trackId: String? = null,
    /** TRY minor unit: 125,50 TL = 12550 kuruş. */
    val amountMinor: Long,
    val currencyCode: String = "TRY",
    val description: String = "",
    val transactionDateEpoch: Long,
    val status: String = "PENDING",
    val createdAtEpoch: Long = System.currentTimeMillis(),
    val updatedAtEpoch: Long = System.currentTimeMillis()
)

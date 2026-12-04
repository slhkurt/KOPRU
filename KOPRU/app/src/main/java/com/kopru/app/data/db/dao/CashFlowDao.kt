package com.kopru.app.data.db.dao
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.CashFlowEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface CashFlowDao {
    @Upsert suspend fun upsert(entry: CashFlowEntity)
    @Query("SELECT * FROM cash_flows ORDER BY transactionDateEpoch DESC")
    fun observeAll(): Flow<List<CashFlowEntity>>
    @Query("SELECT * FROM cash_flows WHERE transactionDateEpoch BETWEEN :from AND :to ORDER BY transactionDateEpoch DESC")
    fun observeBetween(from: Long, to: Long): Flow<List<CashFlowEntity>>
    @Query("SELECT COALESCE(SUM(CASE WHEN transactionType = 'INCOME' AND status = 'APPROVED' THEN amountMinor WHEN transactionType IN ('FEE','EXPENSE','WITHDRAWAL') AND status IN ('APPROVED','WITHDRAWN') THEN -amountMinor ELSE 0 END), 0) FROM cash_flows")
    fun observeNetBalanceMinor(): Flow<Long>
    @Query("SELECT COALESCE(SUM(CASE WHEN status = 'PENDING' AND transactionType = 'INCOME' THEN amountMinor ELSE 0 END), 0) FROM cash_flows")
    fun observePendingIncomeMinor(): Flow<Long>
}

package com.kopru.app.data.db.dao
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.kopru.app.data.db.entity.ArtistAccountEntity
import kotlinx.coroutines.flow.Flow
@Dao
interface ArtistAccountDao {
    @Upsert suspend fun upsert(account: ArtistAccountEntity)
    @Query("SELECT * FROM artist_accounts ORDER BY platform")
    fun observeAll(): Flow<List<ArtistAccountEntity>>
    @Query("SELECT * FROM artist_accounts WHERE platform = :platform LIMIT 1")
    suspend fun getByPlatform(platform: String): ArtistAccountEntity?
}

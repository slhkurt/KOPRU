package com.kopru.app.data.db
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.kopru.app.data.db.dao.*
import com.kopru.app.data.db.entity.*
@Database(entities = [
    ReleaseBatchEntity::class, TrackItemEntity::class, PlatformStatusEntity::class,
    ArtistAccountEntity::class, StreamMetricEntity::class, CashFlowEntity::class
], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun releaseBatchDao(): ReleaseBatchDao
    abstract fun trackItemDao(): TrackItemDao
    abstract fun platformStatusDao(): PlatformStatusDao
    abstract fun artistAccountDao(): ArtistAccountDao
    abstract fun streamMetricDao(): StreamMetricDao
    abstract fun cashFlowDao(): CashFlowDao
    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "kopru_database"
            ).build().also { instance = it }
        }
    }
}

package com.kopru.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.kopru.app.data.db.dao.*
import com.kopru.app.data.db.entity.*

@Database(entities = [
    ReleaseBatchEntity::class, TrackItemEntity::class, PlatformStatusEntity::class,
    ArtistAccountEntity::class, StreamMetricEntity::class, CashFlowEntity::class
], version = 3, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun releaseBatchDao(): ReleaseBatchDao
    abstract fun trackItemDao(): TrackItemDao
    abstract fun platformStatusDao(): PlatformStatusDao
    abstract fun artistAccountDao(): ArtistAccountDao
    abstract fun streamMetricDao(): StreamMetricDao
    abstract fun cashFlowDao(): CashFlowDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE release_batches ADD COLUMN artworkUri TEXT")
                db.execSQL("ALTER TABLE release_batches ADD COLUMN artworkMimeType TEXT")
                db.execSQL("ALTER TABLE release_batches ADD COLUMN artworkWidth INTEGER")
                db.execSQL("ALTER TABLE release_batches ADD COLUMN artworkHeight INTEGER")
                db.execSQL("ALTER TABLE release_batches ADD COLUMN artworkSizeBytes INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE release_batches ADD COLUMN ddexReleaseType TEXT")
            }
        }

        /** Explicit migration chain shared by production and instrumentation verification. */
        internal val ALL_MIGRATIONS: Array<Migration> =
            arrayOf(MIGRATION_1_2, MIGRATION_2_3)

        @Volatile private var instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "kopru_database"
            ).addMigrations(*ALL_MIGRATIONS).build().also { instance = it }
        }
    }
}

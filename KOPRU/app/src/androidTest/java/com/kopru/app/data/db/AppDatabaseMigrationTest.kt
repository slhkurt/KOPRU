package com.kopru.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kopru.app.data.db.entity.ArtistAccountEntity
import com.kopru.app.data.db.entity.CashFlowEntity
import com.kopru.app.data.db.entity.PlatformStatusEntity
import com.kopru.app.data.db.entity.StreamMetricEntity
import com.kopru.app.data.db.entity.TrackItemEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@Entity(
    tableName = "release_batches",
    indices = [Index("releaseDateEpoch"), Index(value = ["upc"], unique = true)]
)
data class ReleaseBatchV1Entity(
    @PrimaryKey val id: String,
    val title: String,
    val primaryArtist: String,
    val releaseDateEpoch: Long,
    val upc: String?,
    val labelName: String,
    val phonogramCopyright: String,
    val copyright: String,
    val genre: String,
    val language: String,
    val isExplicit: Boolean,
    val aiDisclosure: String,
    val selectedPlatformsCsv: String,
    val packageZipPath: String?,
    val ernXml: String?,
    val batchState: String,
    val createdAtEpoch: Long,
    val updatedAtEpoch: Long
)

@Entity(
    tableName = "release_batches",
    indices = [Index("releaseDateEpoch"), Index(value = ["upc"], unique = true)]
)
data class ReleaseBatchV2Entity(
    @PrimaryKey val id: String,
    val title: String,
    val primaryArtist: String,
    val releaseDateEpoch: Long,
    val upc: String?,
    val labelName: String,
    val phonogramCopyright: String,
    val copyright: String,
    val genre: String,
    val language: String,
    val isExplicit: Boolean,
    val aiDisclosure: String,
    val selectedPlatformsCsv: String,
    val packageZipPath: String?,
    val ernXml: String?,
    val batchState: String,
    val createdAtEpoch: Long,
    val updatedAtEpoch: Long,
    val artworkUri: String?,
    val artworkMimeType: String?,
    val artworkWidth: Int?,
    val artworkHeight: Int?,
    val artworkSizeBytes: Long?
)

@Database(
    entities = [
        ReleaseBatchV1Entity::class, TrackItemEntity::class, PlatformStatusEntity::class,
        ArtistAccountEntity::class, StreamMetricEntity::class, CashFlowEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LegacyV1Database : RoomDatabase()

@Database(
    entities = [
        ReleaseBatchV2Entity::class, TrackItemEntity::class, PlatformStatusEntity::class,
        ArtistAccountEntity::class, StreamMetricEntity::class, CashFlowEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LegacyV2Database : RoomDatabase()

@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After
    fun cleanUp() {
        context.deleteDatabase(DATABASE_NAME)
    }

    @Test
    fun migratesVersion1ThroughVersion3AndPreservesReleaseAndTrackRows() {
        Room.databaseBuilder(context, LegacyV1Database::class.java, DATABASE_NAME)
            .allowMainThreadQueries()
            .build().use { legacy ->
                val db = legacy.openHelper.writableDatabase
                insertReleaseV1(db)
                insertTrack(db)
            }

        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build().use { migrated ->
                val db = migrated.openHelper.writableDatabase
                db.query(
                    "SELECT title, artworkUri, artworkMimeType, artworkWidth, artworkHeight, artworkSizeBytes, ddexReleaseType FROM release_batches WHERE id = 'release-1'"
                ).use { cursor ->
                    assertEquals(1, cursor.count)
                    cursor.moveToFirst()
                    assertEquals("NOKTASIZ Single", cursor.getString(0))
                    for (column in 1..6) assertNull(cursor.getString(column).takeIf { !cursor.isNull(column) })
                }
                db.query("SELECT title FROM track_items WHERE id = 'track-1'").use { cursor ->
                    assertEquals(1, cursor.count)
                    cursor.moveToFirst()
                    assertEquals("İlk Parça", cursor.getString(0))
                }
            }
    }

    @Test
    fun migratesVersion2To3AndPreservesArtworkMetadata() {
        Room.databaseBuilder(context, LegacyV2Database::class.java, DATABASE_NAME)
            .allowMainThreadQueries()
            .build().use { legacy ->
                insertReleaseV2(legacy.openHelper.writableDatabase)
            }

        Room.databaseBuilder(context, AppDatabase::class.java, DATABASE_NAME)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build().use { migrated ->
                migrated.openHelper.writableDatabase.query(
                    "SELECT artworkUri, artworkMimeType, artworkWidth, artworkHeight, artworkSizeBytes, ddexReleaseType FROM release_batches WHERE id = 'release-2'"
                ).use { cursor ->
                    assertEquals(1, cursor.count)
                    cursor.moveToFirst()
                    assertEquals("content://test/cover.jpg", cursor.getString(0))
                    assertEquals("image/jpeg", cursor.getString(1))
                    assertEquals(3000, cursor.getInt(2))
                    assertEquals(3000, cursor.getInt(3))
                    assertEquals(123456L, cursor.getLong(4))
                    assertNull(cursor.getString(5))
                }
            }
    }

    private fun insertReleaseV1(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO release_batches (
                id, title, primaryArtist, releaseDateEpoch, upc, labelName,
                phonogramCopyright, copyright, genre, language, isExplicit,
                aiDisclosure, selectedPlatformsCsv, packageZipPath, ernXml,
                batchState, createdAtEpoch, updatedAtEpoch
            ) VALUES (
                'release-1', 'NOKTASIZ Single', 'NOKTASIZ', 1770000000, NULL, 'Independent',
                '2026 NOKTASIZ', '2026 NOKTASIZ', 'Electronic', 'tr', 0,
                'NOT_DECLARED', 'spotify', NULL, NULL, 'DRAFT', 1760000000, 1760000001
            )
            """.trimIndent()
        )
    }

    private fun insertReleaseV2(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO release_batches (
                id, title, primaryArtist, releaseDateEpoch, upc, labelName,
                phonogramCopyright, copyright, genre, language, isExplicit,
                aiDisclosure, selectedPlatformsCsv, packageZipPath, ernXml,
                batchState, createdAtEpoch, updatedAtEpoch, artworkUri,
                artworkMimeType, artworkWidth, artworkHeight, artworkSizeBytes
            ) VALUES (
                'release-2', 'Second Single', 'NOKTASIZ', 1770000000, NULL, 'Independent',
                '2026 NOKTASIZ', '2026 NOKTASIZ', 'Electronic', 'tr', 0,
                'NOT_DECLARED', 'spotify', NULL, NULL, 'DRAFT', 1760000000, 1760000001,
                'content://test/cover.jpg', 'image/jpeg', 3000, 3000, 123456
            )
            """.trimIndent()
        )
    }

    private fun insertTrack(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT INTO track_items (
                id, releaseId, trackNumber, title, version, primaryArtist,
                featuringArtists, lyricists, composers, producers, isrc, audioUri,
                audioMimeType, audioDurationMs, sampleRateHz, channelCount,
                bitrateBps, coverUri, previewStartSeconds, createdAtEpoch, updatedAtEpoch
            ) VALUES (
                'track-1', 'release-1', 1, 'İlk Parça', '', 'NOKTASIZ',
                '', '', '', '', NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL,
                0, 1760000000, 1760000001
            )
            """.trimIndent()
        )
    }

    private companion object {
        const val DATABASE_NAME = "kopru_migration_instrumentation_test.db"
    }
}

package com.example.data.db

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.JalaliCalendar
import com.example.core.QuranMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.util.UUID

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: String, // "translation" | "tafsir"
    val version: Int,
    @ColumnInfo(name = "is_downloaded") val isDownloaded: Boolean = false
)

@Entity(
    tableName = "translation_texts",
    primaryKeys = ["translation_id", "ayah_id"]
)
data class TranslationTextEntity(
    @ColumnInfo(name = "translation_id") val translationId: String,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val text: String
)

@Entity(tableName = "khatmas")
data class KhatmaEntity(
    @PrimaryKey val uuid: String,
    val number: Int,
    @ColumnInfo(name = "start_ayah_id") val startAyahId: Int,
    @ColumnInfo(name = "current_ayah_id") val currentAyahId: Int,
    val dedication: String? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false
)

@Entity(
    tableName = "reading_history",
    indices = [
        Index(name = "idx_history_date", value = ["jalali_date", "read_at_epoch_ms"]),
        Index(name = "idx_history_khatma", value = ["khatma_uuid", "ayah_id"])
    ]
)
data class ReadingHistoryEntity(
    @PrimaryKey val uuid: String,
    @ColumnInfo(name = "ayah_id") val ayahId: Int,
    @ColumnInfo(name = "khatma_uuid") val khatmaUuid: String,
    @ColumnInfo(name = "read_at_epoch_ms") val readAtEpochMs: Long,
    @ColumnInfo(name = "jalali_date") val jalaliDate: String, // yyyy-MM-dd
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "ayah_id") val ayahId: Int,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null,
    @ColumnInfo(name = "is_synced") val isSynced: Boolean = false
)

@Dao
interface UserDao {
    // --- Translations ---
    @Query("SELECT * FROM translations ORDER BY id ASC")
    fun observeTranslations(): Flow<List<TranslationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslations(items: List<TranslationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslationTexts(items: List<TranslationTextEntity>)

    @Query("SELECT text FROM translation_texts WHERE translation_id = :trId AND ayah_id = :ayahId LIMIT 1")
    fun observeTranslationText(trId: String, ayahId: Int): Flow<String?>

    @Query("SELECT text FROM translation_texts WHERE translation_id = :trId AND ayah_id = :ayahId LIMIT 1")
    suspend fun getTranslationText(trId: String, ayahId: Int): String?

    @Query("SELECT * FROM translation_texts WHERE translation_id = :trId AND ayah_id IN (:ayahIds)")
    suspend fun getTranslationTextsForAyahs(trId: String, ayahIds: List<Int>): List<TranslationTextEntity>

    @Query("SELECT COUNT(*) FROM translation_texts WHERE translation_id = :trId")
    suspend fun getTranslationCount(trId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun seedTranslations(items: List<TranslationEntity>)

    /** Drops untouched placeholder khatmas so they cannot shadow a restored one. */
    @Query("DELETE FROM khatmas WHERE completed_at IS NULL AND dedication IS NULL AND uuid NOT IN (:keep) AND uuid NOT IN (SELECT khatma_uuid FROM reading_history)")
    suspend fun deleteUntouchedKhatmas(keep: List<String>)

    // --- Khatmas ---
    @Query("SELECT * FROM khatmas WHERE completed_at IS NULL ORDER BY number DESC LIMIT 1")
    fun observeActiveKhatma(): Flow<KhatmaEntity?>

    @Query("SELECT * FROM khatmas WHERE completed_at IS NULL ORDER BY number DESC LIMIT 1")
    suspend fun getActiveKhatma(): KhatmaEntity?

    @Query("SELECT * FROM khatmas ORDER BY number DESC")
    fun observeAllKhatmas(): Flow<List<KhatmaEntity>>

    @Query("SELECT * FROM khatmas ORDER BY number DESC")
    suspend fun getAllKhatmas(): List<KhatmaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatma(khatma: KhatmaEntity)

    @Update
    suspend fun updateKhatma(khatma: KhatmaEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatmas(khatmas: List<KhatmaEntity>)

    // --- Reading History ---
    @Query("SELECT COUNT(DISTINCT ayah_id) FROM reading_history WHERE khatma_uuid = :khatmaUuid")
    fun observeUniqueReadCountForKhatma(khatmaUuid: String): Flow<Int>

    @Query("SELECT COUNT(DISTINCT ayah_id) FROM reading_history WHERE khatma_uuid = :khatmaUuid")
    suspend fun getUniqueReadCountForKhatma(khatmaUuid: String): Int

    @Query("SELECT COUNT(*) FROM reading_history WHERE jalali_date = :jalaliDate")
    fun observeCountForDate(jalaliDate: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM reading_history WHERE jalali_date = :jalaliDate")
    suspend fun getCountForDate(jalaliDate: String): Int

    @Query("SELECT COUNT(*) FROM reading_history WHERE jalali_date LIKE :yearMonthPrefix || '%'")
    fun observeCountForJalaliMonth(yearMonthPrefix: String): Flow<Int>

    @Query("SELECT DISTINCT jalali_date FROM reading_history ORDER BY jalali_date DESC")
    fun observeAllActiveDates(): Flow<List<String>>

    @Query("SELECT DISTINCT jalali_date FROM reading_history ORDER BY jalali_date DESC")
    suspend fun getAllActiveDates(): List<String>

    @Query("SELECT * FROM reading_history ORDER BY read_at_epoch_ms DESC LIMIT :limit OFFSET :offset")
    fun observeHistoryPaged(limit: Int, offset: Int): Flow<List<ReadingHistoryEntity>>

    @Query("SELECT * FROM reading_history ORDER BY read_at_epoch_ms DESC")
    suspend fun getAllHistory(): List<ReadingHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHistory(entry: ReadingHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertHistoryBatch(entries: List<ReadingHistoryEntity>)

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    fun observeActiveBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE ayah_id = :ayahId LIMIT 1")
    fun observeBookmark(ayahId: Int): Flow<BookmarkEntity?>

    @Query("SELECT * FROM bookmarks WHERE ayah_id = :ayahId LIMIT 1")
    suspend fun getBookmark(ayahId: Int): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BookmarkEntity>)

    /**
     * Atomically records the read ayah and advances `current_ayah_id` (wrapping 6236 -> 1).
     * Completes the khatma only when all 6,236 distinct ayahs have been logged in this khatma.
     */
    @Transaction
    suspend fun markAyahReadAndAdvance(
        ayahId: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): KhatmaEntity {
        val active = getActiveKhatma() ?: createDefaultKhatma(nowEpochMs).also { upsertKhatma(it) }
        val safeAyahId = ayahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS)
        val jalaliKey = JalaliCalendar.toIsoKey(nowEpochMs)
        insertHistory(
            ReadingHistoryEntity(
                uuid = UUID.randomUUID().toString(),
                ayahId = safeAyahId,
                khatmaUuid = active.uuid,
                readAtEpochMs = nowEpochMs,
                jalaliDate = jalaliKey,
                isSynced = false
            )
        )
        val uniqueRead = getUniqueReadCountForKhatma(active.uuid)
        val nextAyahId = QuranMetadata.nextGlobalAyahId(safeAyahId)
        val completedAt = if (uniqueRead >= QuranMetadata.TOTAL_AYAHS) nowEpochMs else null
        val updated = active.copy(
            currentAyahId = nextAyahId,
            completedAt = completedAt,
            updatedAt = nowEpochMs,
            isSynced = false
        )
        upsertKhatma(updated)
        if (completedAt != null) {
            // Start the next numbered Khatma automatically at ayah 1
            val nextKhatma = KhatmaEntity(
                uuid = UUID.randomUUID().toString(),
                number = active.number + 1,
                startAyahId = 1,
                currentAyahId = 1,
                dedication = null,
                startedAt = nowEpochMs,
                completedAt = null,
                updatedAt = nowEpochMs,
                isSynced = false
            )
            upsertKhatma(nextKhatma)
            return nextKhatma
        }
        return updated
    }

    /** Logs a re-read from History or Full Quran WITHOUT advancing the Khatma cursor. */
    @Transaction
    suspend fun logRereadOnly(
        ayahId: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val active = getActiveKhatma() ?: createDefaultKhatma(nowEpochMs).also { upsertKhatma(it) }
        val safeAyahId = ayahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS)
        val jalaliKey = JalaliCalendar.toIsoKey(nowEpochMs)
        insertHistory(
            ReadingHistoryEntity(
                uuid = UUID.randomUUID().toString(),
                ayahId = safeAyahId,
                khatmaUuid = active.uuid,
                readAtEpochMs = nowEpochMs,
                jalaliDate = jalaliKey,
                isSynced = false
            )
        )
    }

    /** Changes the active khatma pointer manually without marking previous ayahs as read. */
    @Transaction
    suspend fun moveActiveKhatmaCursor(
        targetAyahId: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ): KhatmaEntity {
        val active = getActiveKhatma() ?: createDefaultKhatma(nowEpochMs).also { upsertKhatma(it) }
        val updated = active.copy(
            currentAyahId = targetAyahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS),
            updatedAt = nowEpochMs,
            isSynced = false
        )
        upsertKhatma(updated)
        return updated
    }

    companion object {
        fun createDefaultKhatma(nowEpochMs: Long = System.currentTimeMillis()): KhatmaEntity {
            return KhatmaEntity(
                uuid = UUID.randomUUID().toString(),
                number = 1,
                startAyahId = 1,
                currentAyahId = 1,
                dedication = null,
                startedAt = nowEpochMs,
                completedAt = null,
                updatedAt = nowEpochMs,
                isSynced = false
            )
        }
    }
}

@Database(
    entities = [
        TranslationEntity::class,
        TranslationTextEntity::class,
        KhatmaEntity::class,
        ReadingHistoryEntity::class,
        BookmarkEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class UserDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var instance: UserDatabase? = null

        fun getInstance(context: Context): UserDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): UserDatabase {
            return Room.databaseBuilder(context, UserDatabase::class.java, "user.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(getInstance(context).userDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaults(dao: UserDao) {
            if (dao.getActiveKhatma() == null && dao.getAllKhatmas().isEmpty()) {
                dao.upsertKhatma(UserDao.createDefaultKhatma())
            }
            dao.seedTranslations(
                listOf(
                    TranslationEntity("fa_fooladvand", "ترجمه استاد فولادوند", "translation", 1, false),
                    TranslationEntity("fa_makarem", "ترجمه آیت‌الله مکارم شیرازی", "translation", 1, false),
                    TranslationEntity("fa_ansarian", "ترجمه استاد انصاریان", "translation", 1, false),
                    TranslationEntity("fa_noor_tafsir", "نکات تفسیر نور", "tafsir", 1, false)
                )
            )
        }
    }
}

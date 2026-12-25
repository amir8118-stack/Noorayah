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
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.core.QuranMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    @ColumnInfo(name = "name_fa") val nameFa: String,
    @ColumnInfo(name = "ayah_count") val ayahCount: Int
)

@Entity(
    tableName = "ayahs",
    indices = [Index(value = ["surah_number", "ayah_number"], unique = true)]
)
data class AyahEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "surah_number") val surahNumber: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "juz_number") val juzNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "text_search") val textSearch: String
)

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT * FROM surahs ORDER BY number ASC")
    suspend fun getAllSurahs(): List<SurahEntity>

    @Query("SELECT * FROM surahs WHERE number = :surahNumber LIMIT 1")
    suspend fun getSurah(surahNumber: Int): SurahEntity?

    @Query("SELECT COUNT(*) FROM ayahs")
    fun observeAyahCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    @Query("SELECT * FROM ayahs WHERE id = :globalAyahId LIMIT 1")
    suspend fun getAyahById(globalAyahId: Int): AyahEntity?

    @Query("SELECT * FROM ayahs WHERE id = :globalAyahId LIMIT 1")
    fun observeAyahById(globalAyahId: Int): Flow<AyahEntity?>

    @Query("SELECT * FROM ayahs WHERE surah_number = :surahNumber ORDER BY ayah_number ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE text_search LIKE '%' || :normalizedQuery || '%' ORDER BY id ASC LIMIT :limit")
    suspend fun searchAyahs(normalizedQuery: String, limit: Int = 80): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE id IN (:ids)")
    suspend fun getAyahsByIds(ids: List<Int>): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)
}

/**
 * Separate static Quran text database (`quran.db`) so content updates
 * never touch or wipe user reading history, khatmas, or bookmarks.
 * Seeded with canonical 114 surah index only; Quran text is never fabricated
 * and is imported exclusively from a verified developer/user source file.
 */
@Database(
    entities = [SurahEntity::class, AyahEntity::class],
    version = 1,
    exportSchema = true
)
abstract class QuranDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao

    companion object {
        @Volatile
        private var instance: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        private fun buildDatabase(context: Context): QuranDatabase {
            return Room.databaseBuilder(context, QuranDatabase::class.java, "quran.db")
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedSurahs(getInstance(context).quranDao())
                        }
                    }
                })
                .build()
        }

        suspend fun seedSurahs(dao: QuranDao) {
            if (dao.getAllSurahs().size == QuranMetadata.TOTAL_SURAHS) return
            val entities = QuranMetadata.surahs.map {
                SurahEntity(
                    number = it.number,
                    nameFa = it.nameFa,
                    ayahCount = it.ayahCount
                )
            }
            dao.insertSurahs(entities)
        }
    }
}

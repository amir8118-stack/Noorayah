package com.example.data.repository

import com.example.core.JalaliCalendar
import com.example.core.QuranMetadata
import com.example.core.QuranTextNormalizer
import com.example.data.catalog.CatalogRepository
import com.example.data.catalog.NoorAyahCatalog
import com.example.data.db.AyahEntity
import com.example.data.db.BookmarkEntity
import com.example.data.db.KhatmaEntity
import com.example.data.db.QuranDao
import com.example.data.db.ReadingHistoryEntity
import com.example.data.db.SurahEntity
import com.example.data.db.UserDao
import com.example.data.prefs.UserPreferencesRepository
import com.example.data.prefs.UserPrefs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class ResolvedAyahCard(
    val globalId: Int,
    val surahNumber: Int,
    val surahNameFa: String,
    val ayahNumber: Int,
    val juzNumber: Int,
    val pageNumber: Int,
    val textUthmani: String?, // null when verified Quran source file not yet imported
    val translationText: String?, // null when translation file not yet imported
    val isBookmarked: Boolean,
    val bookmarkNote: String?,
    val needsSeparateBasmalah: Boolean
)

class NoorAyahRepository(
    val quranDao: QuranDao,
    val userDao: UserDao,
    val prefsRepo: UserPreferencesRepository,
    val catalogRepo: CatalogRepository
) {
    val prefsFlow: Flow<UserPrefs> = prefsRepo.prefsFlow
    val activeKhatmaFlow: Flow<KhatmaEntity?> = userDao.observeActiveKhatma()
    val surahsFlow: Flow<List<SurahEntity>> = quranDao.observeSurahs()
    val importedAyahCountFlow: Flow<Int> = quranDao.observeAyahCount()
    val activeBookmarksFlow: Flow<List<BookmarkEntity>> = userDao.observeActiveBookmarks()
    val activeDatesFlow: Flow<List<String>> = userDao.observeAllActiveDates()

    fun observeTodayCount(): Flow<Int> {
        val today = JalaliCalendar.toIsoKey(System.currentTimeMillis())
        return userDao.observeCountForDate(today)
    }

    fun observeThisMonthCount(): Flow<Int> {
        val today = JalaliCalendar.fromEpochMs(System.currentTimeMillis())
        val prefix = String.format(java.util.Locale.ROOT, "%04d-%02d-", today.year, today.month)
        return userDao.observeCountForJalaliMonth(prefix)
    }

    fun observeKhatmaUniqueRead(khatmaUuid: String): Flow<Int> =
        userDao.observeUniqueReadCountForKhatma(khatmaUuid)

    fun observeHistoryPaged(limit: Int): Flow<List<ReadingHistoryEntity>> =
        userDao.observeHistoryPaged(limit, 0)

    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>> =
        quranDao.observeAyahsBySurah(surahNumber)

    suspend fun getResolvedAyahCard(globalAyahId: Int, translationId: String? = null): ResolvedAyahCard {
        val safeId = globalAyahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS)
        val (surahNum, ayahNum) = QuranMetadata.fromGlobalAyahId(safeId)
        val surahMeta = QuranMetadata.surahByNumber(surahNum)
        val ayahEntity = quranDao.getAyahById(safeId)
        val trId = translationId ?: prefsRepo.getCurrent().selectedTextTrId
        val trText = userDao.getTranslationText(trId, safeId)
        val bookmark = userDao.getBookmark(safeId)

        return ResolvedAyahCard(
            globalId = safeId,
            surahNumber = surahNum,
            surahNameFa = surahMeta.nameFa,
            ayahNumber = ayahNum,
            juzNumber = ayahEntity?.juzNumber ?: QuranMetadata.juzForGlobalId(safeId),
            pageNumber = ayahEntity?.pageNumber ?: QuranMetadata.approxPageForGlobalId(safeId),
            textUthmani = ayahEntity?.textUthmani,
            translationText = trText,
            isBookmarked = bookmark != null && bookmark.deletedAt == null,
            bookmarkNote = if (bookmark?.deletedAt == null) bookmark?.note else null,
            needsSeparateBasmalah = QuranMetadata.needsSeparateBasmalah(surahNum, ayahNum)
        )
    }

    suspend fun markCurrentReadAndAdvance(ayahId: Int): KhatmaEntity {
        val updated = userDao.markAyahReadAndAdvance(ayahId)
        return updated
    }

    suspend fun logRereadWithoutAdvancing(ayahId: Int) {
        userDao.logRereadOnly(ayahId)
    }

    suspend fun setKhatmaCursor(targetAyahId: Int): KhatmaEntity {
        return userDao.moveActiveKhatmaCursor(targetAyahId)
    }

    suspend fun updateKhatmaDedication(dedication: String?) {
        val active = userDao.getActiveKhatma() ?: UserDao.createDefaultKhatma()
        userDao.upsertKhatma(
            active.copy(
                dedication = dedication?.trim()?.ifEmpty { null },
                updatedAt = System.currentTimeMillis(),
                isSynced = false
            )
        )
    }

    suspend fun startNewKhatma(startAyahId: Int = 1, dedication: String? = null): KhatmaEntity {
        val now = System.currentTimeMillis()
        val prev = userDao.getActiveKhatma()
        val nextNum = (prev?.number ?: 0) + 1
        if (prev != null) {
            userDao.upsertKhatma(prev.copy(completedAt = now, updatedAt = now, isSynced = false))
        }
        val fresh = KhatmaEntity(
            uuid = java.util.UUID.randomUUID().toString(),
            number = nextNum,
            startAyahId = startAyahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS),
            currentAyahId = startAyahId.coerceIn(1, QuranMetadata.TOTAL_AYAHS),
            dedication = dedication?.trim()?.ifEmpty { null },
            startedAt = now,
            completedAt = null,
            updatedAt = now,
            isSynced = false
        )
        userDao.upsertKhatma(fresh)
        return fresh
    }

    suspend fun toggleBookmark(ayahId: Int): Boolean {
        val now = System.currentTimeMillis()
        val existing = userDao.getBookmark(ayahId)
        return if (existing != null && existing.deletedAt == null) {
            userDao.upsertBookmark(existing.copy(deletedAt = now, updatedAt = now, isSynced = false))
            false
        } else {
            userDao.upsertBookmark(
                BookmarkEntity(
                    ayahId = ayahId,
                    note = existing?.note,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now,
                    deletedAt = null,
                    isSynced = false
                )
            )
            true
        }
    }

    suspend fun updateBookmarkNote(ayahId: Int, note: String?) {
        val now = System.currentTimeMillis()
        val existing = userDao.getBookmark(ayahId)
        userDao.upsertBookmark(
            BookmarkEntity(
                ayahId = ayahId,
                note = note?.trim()?.ifEmpty { null },
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
                deletedAt = null,
                isSynced = false
            )
        )
    }

    suspend fun searchAyahs(query: String): List<AyahEntity> {
        val normalized = QuranTextNormalizer.normalizeForSearch(query)
        if (normalized.length < 2) return emptyList()
        return quranDao.searchAyahs(normalized)
    }

    suspend fun pauseUntilTomorrow() {
        val until = JalaliCalendar.startOfTomorrowEpochMs()
        prefsRepo.setPausedUntil(until)
    }

    suspend fun resumeFromPause() {
        prefsRepo.setPausedUntil(0L)
    }

    suspend fun getCatalog(): NoorAyahCatalog = catalogRepo.loadBundledCatalog()

    suspend fun ensureSeeded() {
        com.example.data.db.QuranDatabase.seedSurahs(quranDao)
        com.example.data.db.UserDatabase.seedDefaults(userDao)
    }

    suspend fun getCurrentAyahGlobalId(): Int {
        return userDao.getActiveKhatma()?.currentAyahId ?: 1
    }

    suspend fun getTodayCountOnce(): Int {
        val today = JalaliCalendar.toIsoKey(System.currentTimeMillis())
        return userDao.getCountForDate(today)
    }
}

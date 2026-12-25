package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.NoorAyahApplication
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.QuranMetadata
import com.example.data.backup.BackupResult
import com.example.data.catalog.NoorAyahCatalog
import com.example.data.db.AyahEntity
import com.example.data.db.BookmarkEntity
import com.example.data.db.KhatmaEntity
import com.example.data.db.ReadingHistoryEntity
import com.example.data.db.SurahEntity
import com.example.data.importer.ImportResult
import com.example.data.prefs.FontScalePreset
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPrefs
import com.example.data.repository.ResolvedAyahCard
import com.example.service.NoorAyahWidgetProvider
import com.example.service.UnlockOverlayService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryDayGroup(
    val jalaliDateKey: String,
    val headerLabel: String,
    val entries: List<ReadingHistoryEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NoorAyahApplication
    private val repo = app.container.repository
    private val prefsRepo = app.container.prefsRepository
    private val catalogRepo = app.container.catalogRepository
    private val importer = app.container.packImporter
    private val backupManager = app.container.backupManager

    val prefs: StateFlow<UserPrefs> = repo.prefsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPrefs()
    )

    val activeKhatma: StateFlow<KhatmaEntity?> = repo.activeKhatmaFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null
    )

    val khatmaUniqueReadCount: StateFlow<Int> = activeKhatma
        .flatMapLatest { k ->
            if (k == null) flowOf(0) else repo.observeKhatmaUniqueRead(k.uuid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Re-emitted on resume so "today" and "this month" do not freeze after midnight.
    private val _now = MutableStateFlow(JalaliCalendar.toIsoKey(System.currentTimeMillis()))

    val todayCount: StateFlow<Int> = _now.flatMapLatest { repo.observeTodayCount() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val thisMonthCount: StateFlow<Int> = _now.flatMapLatest { repo.observeThisMonthCount() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val surahs: StateFlow<List<SurahEntity>> = repo.surahsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importedAyahCount: StateFlow<Int> = repo.importedAyahCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeBookmarks: StateFlow<List<BookmarkEntity>> = repo.activeBookmarksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDates: StateFlow<Set<String>> = repo.activeDatesFlow
        .flatMapLatest { flowOf(it.toSet()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val streakDays: StateFlow<Int> = combine(activeDates, _now) { dates, _ ->
        JalaliCalendar.calculateStreak(dates)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _historyLimit = MutableStateFlow(40)
    val historyGroups: StateFlow<List<HistoryDayGroup>> = _historyLimit
        .flatMapLatest { limit -> repo.observeHistoryPaged(limit) }
        .flatMapLatest { items ->
            val grouped = items.groupBy { it.jalaliDate }
                .entries
                .sortedByDescending { it.key }
                .map { (dateKey, entries) ->
                    HistoryDayGroup(
                        jalaliDateKey = dateKey,
                        headerLabel = JalaliCalendar.relativeLabel(dateKey),
                        entries = entries
                    )
                }
            flowOf(grouped)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceIsActuallyRunning: StateFlow<Boolean> = UnlockOverlayService.isRunning

    private val _overlayPermissionGranted = MutableStateFlow(Settings.canDrawOverlays(app))
    val overlayPermissionGranted: StateFlow<Boolean> = _overlayPermissionGranted.asStateFlow()

    private val _currentCard = MutableStateFlow<ResolvedAyahCard?>(null)
    val currentCard: StateFlow<ResolvedAyahCard?> = _currentCard.asStateFlow()

    private val _modalCard = MutableStateFlow<ResolvedAyahCard?>(null)
    val modalCard: StateFlow<ResolvedAyahCard?> = _modalCard.asStateFlow()

    private val _catalog = MutableStateFlow<NoorAyahCatalog?>(null)
    val catalog: StateFlow<NoorAyahCatalog?> = _catalog.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<AyahEntity>>(emptyList())
    val searchResults: StateFlow<List<AyahEntity>> = _searchResults.asStateFlow()

    private val _calendarMonth = MutableStateFlow(JalaliCalendar.fromEpochMs(System.currentTimeMillis()))
    val calendarMonth: StateFlow<JalaliDate> = _calendarMonth.asStateFlow()

    private val _downloadsBytes = MutableStateFlow(0L)
    val downloadsBytes: StateFlow<Long> = _downloadsBytes.asStateFlow()

    private val _streamCacheBytes = MutableStateFlow(0L)
    val streamCacheBytes: StateFlow<Long> = _streamCacheBytes.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    init {
        refreshPermissionsAndStorage()
        viewModelScope.launch {
            _catalog.value = repo.getCatalog()
        }
        // Keep currentCard synced with active Khatma cursor & imported text/translation
        viewModelScope.launch {
            combine(
                activeKhatma,
                prefs,
                importedAyahCount,
                activeBookmarks
            ) { khatma, p, _, _ ->
                Pair(khatma?.currentAyahId ?: 1, p.selectedTextTrId)
            }.collect { (ayahId, trId) ->
                _currentCard.value = repo.getResolvedAyahCard(ayahId, trId)
            }
        }
    }

    fun refreshPermissionsAndStorage() {
        _overlayPermissionGranted.value = Settings.canDrawOverlays(app)
        _downloadsBytes.value = catalogRepo.downloadsDirSizeBytes()
        _streamCacheBytes.value = catalogRepo.streamCacheSizeBytes()
    }

    /** Reconciles persisted preference with actual service state when app resumes (Section 3.1). */
    fun syncRealServiceState() {
        refreshPermissionsAndStorage()
        _now.value = JalaliCalendar.toIsoKey(System.currentTimeMillis())
        viewModelScope.launch {
            if (prefsRepo.getCurrent().serviceEnabled && !UnlockOverlayService.isRunning.value) {
                UnlockOverlayService.startSafely(app)
            }
        }
    }

    fun toggleUnlockService(context: Context, enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                prefsRepo.setServiceEnabled(true)
                prefsRepo.setPausedUntil(0L)
                val started = UnlockOverlayService.startSafely(context.applicationContext)
                if (started) {
                    _snackbarMessage.tryEmit("سرویس نمایش آیه فعال شد.")
                } else {
                    prefsRepo.setServiceEnabled(false)
                    _snackbarMessage.tryEmit("شروع سرویس در پس‌زمینه محدود شده است؛ لطفاً از تنظیمات باتری برنامه را آزاد کنید.")
                }
            } else {
                prefsRepo.setServiceEnabled(false)
                UnlockOverlayService.stop(context.applicationContext)
                _snackbarMessage.tryEmit("سرویس نمایش آیه خاموش شد.")
            }
        }
    }

    fun pauseUntilTomorrow() {
        viewModelScope.launch {
            repo.pauseUntilTomorrow()
            _snackbarMessage.tryEmit("نمایش آیه تا فردا متوقف شد.")
        }
    }

    fun resumeFromPause() {
        viewModelScope.launch {
            repo.resumeFromPause()
            _snackbarMessage.tryEmit("نمایش آیه دوباره فعال شد.")
        }
    }

    fun markCurrentAyahReadAndAdvance() {
        viewModelScope.launch {
            val currentId = activeKhatma.value?.currentAyahId ?: 1
            val updated = repo.markCurrentReadAndAdvance(currentId)
            _currentCard.value = repo.getResolvedAyahCard(updated.currentAyahId)
            NoorAyahWidgetProvider.requestRefresh(app)
            if (updated.currentAyahId == 1 && currentId == QuranMetadata.TOTAL_AYAHS) {
                _snackbarMessage.tryEmit("ماشاءالله! ختم کامل شد و ختم جدید آغاز گردید.")
            }
        }
    }

    fun openAyahModal(globalAyahId: Int, logReread: Boolean = false) {
        viewModelScope.launch {
            if (logReread) {
                repo.logRereadWithoutAdvancing(globalAyahId)
            }
            _modalCard.value = repo.getResolvedAyahCard(globalAyahId)
        }
    }

    fun refreshModalCard(globalAyahId: Int) {
        viewModelScope.launch {
            _modalCard.value = repo.getResolvedAyahCard(globalAyahId)
        }
    }

    fun closeAyahModal() {
        _modalCard.value = null
    }

    fun advanceFromModalCard() {
        viewModelScope.launch {
            val card = _modalCard.value ?: return@launch
            val updated = repo.markCurrentReadAndAdvance(card.globalId)
            _modalCard.value = repo.getResolvedAyahCard(updated.currentAyahId)
            NoorAyahWidgetProvider.requestRefresh(app)
        }
    }

    fun toggleBookmark(globalAyahId: Int) {
        viewModelScope.launch {
            val nowBookmarked = repo.toggleBookmark(globalAyahId)
            _currentCard.value?.takeIf { it.globalId == globalAyahId }?.let {
                _currentCard.value = it.copy(isBookmarked = nowBookmarked)
            }
            _modalCard.value?.takeIf { it.globalId == globalAyahId }?.let {
                _modalCard.value = it.copy(isBookmarked = nowBookmarked)
            }
            _snackbarMessage.tryEmit(if (nowBookmarked) "آیه نشان شد." else "نشان آیه برداشته شد.")
        }
    }

    fun saveBookmarkNote(globalAyahId: Int, note: String) {
        viewModelScope.launch {
            repo.updateBookmarkNote(globalAyahId, note)
            _snackbarMessage.tryEmit("یادداشت ذخیره شد.")
        }
    }

    fun moveKhatmaCursor(targetGlobalAyahId: Int) {
        viewModelScope.launch {
            val updated = repo.setKhatmaCursor(targetGlobalAyahId)
            _currentCard.value = repo.getResolvedAyahCard(updated.currentAyahId)
            NoorAyahWidgetProvider.requestRefresh(app)
            val (s, a) = QuranMetadata.fromGlobalAyahId(updated.currentAyahId)
            _snackbarMessage.tryEmit("نقطه فعلی ختم به سوره ${QuranMetadata.surahByNumber(s).nameFa} آیه $a منتقل شد.")
        }
    }

    fun updateDedication(dedication: String) {
        viewModelScope.launch {
            repo.updateKhatmaDedication(dedication)
            _snackbarMessage.tryEmit("نیت و هدیه ثواب ختم ذخیره شد.")
        }
    }

    fun startNewKhatma(startAyahId: Int, dedication: String?) {
        viewModelScope.launch {
            val fresh = repo.startNewKhatma(startAyahId, dedication)
            _currentCard.value = repo.getResolvedAyahCard(fresh.currentAyahId)
            NoorAyahWidgetProvider.requestRefresh(app)
            _snackbarMessage.tryEmit("ختم شماره ${fresh.number} آغاز شد.")
        }
    }

    fun loadMoreHistory() {
        _historyLimit.value = _historyLimit.value + 40
    }

    fun prevCalendarMonth() {
        _calendarMonth.value = JalaliCalendar.previousMonth(_calendarMonth.value)
    }

    fun nextCalendarMonth() {
        _calendarMonth.value = JalaliCalendar.nextMonth(_calendarMonth.value)
    }

    private var searchJob: kotlinx.coroutines.Job? = null

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _searchResults.value = repo.searchAyahs(query)
        }
    }

    fun observeSurahAyahs(surahNumber: Int) = repo.observeAyahsBySurah(surahNumber)

    // --- Preferences ---
    fun setCooldown(minutes: Int) = viewModelScope.launch { prefsRepo.setCooldownMinutes(minutes) }
    fun setQuietHours(enabled: Boolean, startMin: Int, endMin: Int) =
        viewModelScope.launch { prefsRepo.setQuietHours(enabled, startMin, endMin) }
    fun setFontScale(preset: FontScalePreset) = viewModelScope.launch { prefsRepo.setFontScale(preset) }
    fun setTranslationFontScale(preset: FontScalePreset) =
        viewModelScope.launch { prefsRepo.setTranslationFontScale(preset) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setShowTranslationInCard(show: Boolean) = viewModelScope.launch { prefsRepo.setShowTranslationInCard(show) }
    fun setSelectedReciter(id: String) = viewModelScope.launch { prefsRepo.setSelectedReciterId(id) }
    fun setSelectedTextTranslation(id: String) = viewModelScope.launch { prefsRepo.setSelectedTextTrId(id) }
    fun setSelectedAudioTranslation(id: String) = viewModelScope.launch { prefsRepo.setSelectedAudioTrId(id) }
    fun setAutoPlayAudio(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAutoPlayAudio(enabled) }
    fun setContinuousRecitation(enabled: Boolean) = viewModelScope.launch { prefsRepo.setContinuousRecitation(enabled) }
    fun setWifiOnlyDownload(enabled: Boolean) = viewModelScope.launch { prefsRepo.setWifiOnlyDownload(enabled) }
    fun setDailyGoal(goal: Int) = viewModelScope.launch { prefsRepo.setDailyGoal(goal) }
    fun completeOnboarding(startSurahNumber: Int = 1) {
        viewModelScope.launch {
            if (startSurahNumber > 1) {
                val targetId = QuranMetadata.firstGlobalIdOfSurah(startSurahNumber)
                repo.setKhatmaCursor(targetId)
            }
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    // --- Import & Backup ---
    fun importQuranFile(uri: Uri) {
        viewModelScope.launch {
            when (val res = importer.importQuranFromUri(uri)) {
                is ImportResult.Success -> {
                    prefsRepo.setQuranSourceChecksum(res.sha256)
                    _snackbarMessage.tryEmit(res.messageFa)
                }
                is ImportResult.Error -> _snackbarMessage.tryEmit(res.messageFa)
            }
        }
    }

    fun importTranslationFile(uri: Uri, translationId: String, translationName: String) {
        viewModelScope.launch {
            when (val res = importer.importTranslationFromUri(uri, translationId, translationName)) {
                is ImportResult.Success -> {
                    prefsRepo.setSelectedTextTrId(translationId)
                    _snackbarMessage.tryEmit(res.messageFa)
                }
                is ImportResult.Error -> _snackbarMessage.tryEmit(res.messageFa)
            }
        }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            when (val res = backupManager.exportToUri(uri)) {
                is BackupResult.Success -> _snackbarMessage.tryEmit(res.messageFa)
                is BackupResult.Error -> _snackbarMessage.tryEmit(res.messageFa)
            }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            when (val res = backupManager.importFromUri(uri)) {
                is BackupResult.Success -> _snackbarMessage.tryEmit(res.messageFa)
                is BackupResult.Error -> _snackbarMessage.tryEmit(res.messageFa)
            }
        }
    }

    fun clearDownloads() {
        viewModelScope.launch {
            catalogRepo.clearDownloads()
            refreshPermissionsAndStorage()
            _snackbarMessage.tryEmit("فایل‌های دانلودشده پاک شد.")
        }
    }

    fun clearStreamCache() {
        viewModelScope.launch {
            catalogRepo.clearStreamCache()
            refreshPermissionsAndStorage()
            _snackbarMessage.tryEmit("حافظه موقت پخش پاک شد.")
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.tryEmit(msg)
    }

    suspend fun resolveCardOnce(globalAyahId: Int): ResolvedAyahCard =
        repo.getResolvedAyahCard(globalAyahId)
}

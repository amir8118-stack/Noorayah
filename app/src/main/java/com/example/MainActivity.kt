package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.repository.ResolvedAyahCard
import com.example.service.UnlockOverlayService
import com.example.ui.components.AyahCardView
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PrivacyScreen
import com.example.ui.screens.QuranBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareCardStudioScreen
import com.example.ui.screens.SourcesScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TroubleshootingScreen
import com.example.ui.theme.NoorAyahTheme
import com.example.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class MainTab(val labelFa: String) {
    HOME("خانه"),
    HISTORY("تاریخچه"),
    SETTINGS("تنظیمات")
}

private sealed interface AppRoute {
    data object MainTabs : AppRoute
    data class QuranBrowser(val initialSurah: Int? = null) : AppRoute
    data object Downloads : AppRoute
    data object Troubleshooting : AppRoute
    data object Support : AppRoute
    data object Sources : AppRoute
    data object Privacy : AppRoute
    data class ShareStudio(val card: ResolvedAyahCard) : AppRoute
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialSurahFromIntent = intent?.getIntExtra(UnlockOverlayService.EXTRA_OPEN_SURAH, 0)?.takeIf { it > 0 }

        if (savedInstanceState == null) {
            val ayahId = intent?.getIntExtra(UnlockOverlayService.EXTRA_OPEN_AYAH_ID, 0) ?: 0
            if (ayahId > 0 && initialSurahFromIntent == null) viewModel.openAyahModal(ayahId)
        }

        setContent {
            val prefs by viewModel.prefs.collectAsStateWithLifecycle()
            NoorAyahTheme(themeMode = prefs.themeMode) {
                NoorAyahRoot(
                    viewModel = viewModel,
                    initialSurahFromIntent = initialSurahFromIntent
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Always reconcile real service & overlay state on return (Section 3.1)
        viewModel.syncRealServiceState()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val ayahId = intent.getIntExtra(UnlockOverlayService.EXTRA_OPEN_AYAH_ID, 0)
        if (ayahId > 0) {
            viewModel.openAyahModal(ayahId, logReread = false)
        }
    }
}

@Composable
private fun NoorAyahRoot(
    viewModel: MainViewModel,
    initialSurahFromIntent: Int?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    val activeKhatma by viewModel.activeKhatma.collectAsStateWithLifecycle()
    val uniqueReadCount by viewModel.khatmaUniqueReadCount.collectAsStateWithLifecycle()
    val todayCount by viewModel.todayCount.collectAsStateWithLifecycle()
    val thisMonthCount by viewModel.thisMonthCount.collectAsStateWithLifecycle()
    val importedAyahCount by viewModel.importedAyahCount.collectAsStateWithLifecycle()
    val activeBookmarks by viewModel.activeBookmarks.collectAsStateWithLifecycle()
    val activeDates by viewModel.activeDates.collectAsStateWithLifecycle()
    val streakDays by viewModel.streakDays.collectAsStateWithLifecycle()
    val calendarMonth by viewModel.calendarMonth.collectAsStateWithLifecycle()
    val historyGroups by viewModel.historyGroups.collectAsStateWithLifecycle()
    val serviceRunning by viewModel.serviceIsActuallyRunning.collectAsStateWithLifecycle()
    val overlayGranted by viewModel.overlayPermissionGranted.collectAsStateWithLifecycle()
    val currentCard by viewModel.currentCard.collectAsStateWithLifecycle()
    val modalCard by viewModel.modalCard.collectAsStateWithLifecycle()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val downloadsBytes by viewModel.downloadsBytes.collectAsStateWithLifecycle()
    val streamCacheBytes by viewModel.streamCacheBytes.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var route by remember {
        mutableStateOf<AppRoute>(
            if (initialSurahFromIntent != null) AppRoute.QuranBrowser(initialSurahFromIntent)
            else AppRoute.MainTabs
        )
    }

    // Zero-permission SAF launchers for Quran text import, Translation import, and Backups
    val importQuranLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importQuranFile(it) }
    }
    val importTranslationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            val trId = prefs.selectedTextTrId
            val trName = catalog?.textTranslations?.firstOrNull { t -> t.id == trId }?.name ?: "ترجمه فارسی"
            viewModel.importTranslationFile(it, trId, trName)
        }
    }
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportBackup(it) }
    }
    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importBackup(it) }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val reciterName = catalog?.reciters?.firstOrNull { it.id == prefs.selectedReciterId }?.name
        ?: "استاد شهریار پرهیزگار"

    // Show 3-step onboarding before first entry (each step skippable)
    if (!prefs.onboardingCompleted && route == AppRoute.MainTabs) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing
        ) { innerPadding ->
            OnboardingScreen(
                selectedFontScale = prefs.fontScale,
                overlayGranted = overlayGranted,
                onFontScaleChange = viewModel::setFontScale,
                onRefreshPermissions = viewModel::refreshPermissionsAndStorage,
                onOpenBatteryGuide = { route = AppRoute.Troubleshooting },
                onFinish = { startSurah -> viewModel.completeOnboarding(startSurah) },
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (route == AppRoute.MainTabs) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val icon = when (tab) {
                                MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                MainTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
                                MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { Icon(icon, contentDescription = tab.labelFa) },
                                label = { Text(tab.labelFa, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when (val activeRoute = route) {
                AppRoute.MainTabs -> when (currentTab) {
                    MainTab.HOME -> HomeScreen(
                        prefs = prefs,
                        serviceRunning = serviceRunning,
                        overlayGranted = overlayGranted,
                        khatma = activeKhatma,
                        uniqueReadCount = uniqueReadCount,
                        todayCount = todayCount,
                        importedAyahCount = importedAyahCount,
                        currentCard = currentCard,
                        onToggleService = { enable -> viewModel.toggleUnlockService(context, enable) },
                        onResumeFromPause = viewModel::resumeFromPause,
                        onMarkReadAndNext = viewModel::markCurrentAyahReadAndAdvance,
                        onOpenFullCard = {
                            val id = activeKhatma?.currentAyahId ?: 1
                            viewModel.openAyahModal(id, logReread = false)
                        },
                        onPlayAudioNotice = {
                            viewModel.showMessage("برای پخش صوت آفلاین، فایل صوتی قاری را از بخش دانلودها دریافت کنید.")
                        },
                        onUpdateDedication = viewModel::updateDedication,
                        onChangeCursor = viewModel::moveKhatmaCursor,
                        onOpenQuranBrowser = { route = AppRoute.QuranBrowser() },
                        onOpenSupport = { route = AppRoute.Support },
                        onImportQuran = { importQuranLauncher.launch(arrayOf("*/*")) },
                        modifier = contentModifier
                    )

                    MainTab.HISTORY -> HistoryScreen(
                        streakDays = streakDays,
                        thisMonthCount = thisMonthCount,
                        activeDates = activeDates,
                        calendarMonth = calendarMonth,
                        historyGroups = historyGroups,
                        bookmarks = activeBookmarks,
                        onPrevMonth = viewModel::prevCalendarMonth,
                        onNextMonth = viewModel::nextCalendarMonth,
                        onLoadMoreHistory = viewModel::loadMoreHistory,
                        onOpenAyahCard = { ayahId -> viewModel.openAyahModal(ayahId, logReread = true) },
                        onContinueKhatmaFrom = viewModel::moveKhatmaCursor,
                        onSaveBookmarkNote = viewModel::saveBookmarkNote,
                        modifier = contentModifier
                    )

                    MainTab.SETTINGS -> SettingsScreen(
                        prefs = prefs,
                        serviceRunning = serviceRunning,
                        catalog = catalog,
                        importedAyahCount = importedAyahCount,
                        onToggleService = { enable -> viewModel.toggleUnlockService(context, enable) },
                        onCooldownChange = viewModel::setCooldown,
                        onQuietHoursChange = viewModel::setQuietHours,
                        onTestDisplay = {
                            if (overlayGranted && UnlockOverlayService.showTestOverlay(context)) {
                                viewModel.showMessage("کارت آزمایشی روی صفحه نمایش داده شد.")
                            } else {
                                // Compliant in-app fallback if overlay permission not granted!
                                viewModel.openAyahModal(activeKhatma?.currentAyahId ?: 1)
                            }
                        },
                        onFontScaleChange = viewModel::setFontScale,
                        onTranslationFontScaleChange = viewModel::setTranslationFontScale,
                        onThemeModeChange = viewModel::setThemeMode,
                        onShowTranslationToggle = viewModel::setShowTranslationInCard,
                        onSelectReciter = viewModel::setSelectedReciter,
                        onSelectAudioTr = viewModel::setSelectedAudioTranslation,
                        onSelectTextTr = viewModel::setSelectedTextTranslation,
                        onAutoPlayToggle = viewModel::setAutoPlayAudio,
                        onContinuousToggle = viewModel::setContinuousRecitation,
                        onOpenDownloads = { route = AppRoute.Downloads },
                        onExportBackup = {
                            exportBackupLauncher.launch("noorayah_backup.json")
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onImportQuran = {
                            importQuranLauncher.launch(arrayOf("*/*"))
                        },
                        onImportTranslation = {
                            importTranslationLauncher.launch(arrayOf("*/*"))
                        },
                        onOpenTroubleshooting = { route = AppRoute.Troubleshooting },
                        onOpenSupport = { route = AppRoute.Support },
                        onOpenSources = { route = AppRoute.Sources },
                        onOpenPrivacy = { route = AppRoute.Privacy },
                        modifier = contentModifier
                    )
                }

                is AppRoute.QuranBrowser -> QuranBrowserScreen(
                    searchQuery = searchQuery,
                    searchResults = searchResults,
                    importedAyahCount = importedAyahCount,
                    fontScale = prefs.fontScale,
                    initialSurahNumber = activeRoute.initialSurah,
                    observeSurahAyahs = viewModel::observeSurahAyahs,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onOpenAyahCard = { ayahId -> viewModel.openAyahModal(ayahId, logReread = true) },
                    onImportQuran = { importQuranLauncher.launch(arrayOf("*/*")) },
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                AppRoute.Downloads -> DownloadsScreen(
                    catalog = catalog,
                    wifiOnly = prefs.wifiOnlyDownload,
                    downloadsBytes = downloadsBytes,
                    streamCacheBytes = streamCacheBytes,
                    onWifiOnlyChange = viewModel::setWifiOnlyDownload,
                    onClearDownloads = viewModel::clearDownloads,
                    onClearStreamCache = viewModel::clearStreamCache,
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                AppRoute.Troubleshooting -> TroubleshootingScreen(
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                AppRoute.Support -> SupportScreen(
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                AppRoute.Sources -> SourcesScreen(
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                AppRoute.Privacy -> PrivacyScreen(
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )

                is AppRoute.ShareStudio -> ShareCardStudioScreen(
                    card = activeRoute.card,
                    onBack = { route = AppRoute.MainTabs },
                    modifier = contentModifier
                )
            }
        }

        // In-app Modal Ayah Card (used for reading, History taps, and overlay-free fallback!)
        modalCard?.let { card ->
            BackHandler { viewModel.closeAyahModal() }
            var audioNotice by remember(card.globalId) { mutableStateOf<String?>(null) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                AyahCardView(
                    card = card,
                    fontScale = prefs.fontScale,
                    translationFontScale = prefs.translationFontScale,
                    initialShowTranslation = prefs.showTranslationInCard,
                    reciterName = reciterName,
                    audioNotice = audioNotice,
                    onClose = viewModel::closeAyahModal,
                    onNextAyah = viewModel::advanceFromModalCard,
                    onToggleBookmark = { viewModel.toggleBookmark(card.globalId) },
                    onShare = {
                        viewModel.closeAyahModal()
                        route = AppRoute.ShareStudio(card)
                    },
                    onOpenInQuran = {
                        viewModel.closeAyahModal()
                        route = AppRoute.QuranBrowser(card.surahNumber)
                    },
                    onPauseUntilTomorrow = {
                        viewModel.pauseUntilTomorrow()
                        viewModel.closeAyahModal()
                    },
                    onPlayRecitation = {
                        audioNotice = "برای پخش تلاوت، فایل صوتی قاری را از تنظیمات ← دانلودها دریافت کنید."
                    },
                    onToggleAudioTranslation = {
                        audioNotice = "فایل ترجمه گویا هنوز دریافت نشده است."
                    },
                    onChangeReciter = {
                        viewModel.closeAyahModal()
                        currentTab = MainTab.SETTINGS
                        route = AppRoute.MainTabs
                    },
                    onImportQuranRequested = {
                        importQuranLauncher.launch(arrayOf("*/*"))
                    }
                )
            }
        }
    }
}

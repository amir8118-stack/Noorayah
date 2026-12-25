package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ActionDebouncer
import com.example.core.PersianUtils
import com.example.core.QuranMetadata
import com.example.data.db.KhatmaEntity
import com.example.data.prefs.UserPrefs
import com.example.data.repository.ResolvedAyahCard
import com.example.ui.components.KhatmaProgressRing
import com.example.ui.components.MinElderTouchHeight
import com.example.ui.components.NoorCard
import com.example.ui.components.OrnamentDivider
import com.example.ui.components.StatusBadge
import com.example.ui.theme.NoorEmerald
import com.example.ui.theme.NoorEmeraldDark
import com.example.ui.theme.NoorGold
import com.example.ui.theme.QuranFontFamily

/**
 * Home tab per NoorAyah Spec Section 5.2:
 * - On/Off status card with textual status & today's ayah count + gentle daily goal
 * - Khatma card: percentage ring, "x از ۶۲۳۶", Khatma #, dedication/هدیه ثواب, change point
 * - Current Ayah card: "خواندم، آیه بعد" & "پخش صوت"
 * - Two large cards: "قرآن کامل و جستجو" & "حمایت"
 */
@Composable
fun HomeScreen(
    prefs: UserPrefs,
    serviceRunning: Boolean,
    overlayGranted: Boolean,
    khatma: KhatmaEntity?,
    uniqueReadCount: Int,
    todayCount: Int,
    importedAyahCount: Int,
    currentCard: ResolvedAyahCard?,
    onToggleService: (Boolean) -> Unit,
    onResumeFromPause: () -> Unit,
    onMarkReadAndNext: () -> Unit,
    onOpenFullCard: () -> Unit,
    onPlayAudioNotice: () -> Unit,
    onUpdateDedication: (String) -> Unit,
    onChangeCursor: (Int) -> Unit,
    onOpenQuranBrowser: () -> Unit,
    onOpenSupport: () -> Unit,
    onImportQuran: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val debouncer = remember { ActionDebouncer(500L) }
    val isPaused = prefs.pausedUntil > System.currentTimeMillis()
    val actuallyActive = prefs.serviceEnabled && serviceRunning && overlayGranted && !isPaused

    var showDedicationDialog by remember { mutableStateOf(false) }
    var showMovePointDialog by remember { mutableStateOf(false) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_noorayah_banner)
    } else null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Editorial Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_noorayah_banner,
                    contentDescription = "نوار عنوان نورآیه",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    NoorEmeraldDark.copy(alpha = 0.55f),
                                    NoorEmerald.copy(alpha = 0.35f),
                                    NoorEmeraldDark.copy(alpha = 0.55f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "نورآیه",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Text(
                            text = "نمایش آیه بعد از باز کردن گوشی",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFF3EFE6)
                        )
                    }
                }
            }
        }

        // 1. On/Off Status Card with REAL state (never falsely green!)
        item {
            NoorCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "نمایش پس از باز کردن قفل",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            when {
                                !overlayGranted -> StatusBadge(
                                    text = "نیاز به مجوز نمایش",
                                    icon = Icons.Default.Warning,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                isPaused -> StatusBadge(
                                    text = "متوقف تا فردا",
                                    icon = Icons.Default.PauseCircle,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                actuallyActive -> StatusBadge(
                                    text = "فعال و آماده نمایش",
                                    icon = Icons.Default.CheckCircle,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                prefs.serviceEnabled && !serviceRunning -> StatusBadge(
                                    text = "متوقف شده توسط گوشی",
                                    icon = Icons.Default.Info,
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                )
                                else -> StatusBadge(
                                    text = "خاموش",
                                    icon = Icons.Default.PowerSettingsNew,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Switch(
                            checked = prefs.serviceEnabled && serviceRunning,
                            onCheckedChange = { checked ->
                                onToggleService(checked)
                            },
                            modifier = Modifier.testTag("home_service_switch")
                        )
                    }

                    if (!overlayGranted) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("فعال کردن مجوز نمایش روی برنامه‌ها")
                        }
                    } else if (isPaused) {
                        OutlinedButton(
                            onClick = onResumeFromPause,
                            modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ادامه نمایش از همین الان")
                        }
                    }

                    OrnamentDivider()

                    // Gentle daily goal row (no shaming messages!)
                    val goal = prefs.dailyGoal.coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "آیه‌های امروز: ${PersianUtils.toPersianDigits(todayCount)} آیه",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "هدف ملایم: ${PersianUtils.toPersianDigits(goal)} آیه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (todayCount.toFloat() / goal).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        }

        // Honest Quran file import reminder banner when text not yet loaded
        if (importedAyahCount == 0) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onImportQuran),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, NoorGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "وارد کردن فایل متن قرآن",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "متن قرآن با دقت و بدون تولید خودکار مدیریت می‌شود. برای وارد کردن نسخه معتبر (Tanzil یا JSON) اینجا بزنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // 2. Khatma Progress Card
        item {
            val khatmaNumber = khatma?.number ?: 1
            val dedication = khatma?.dedication
            val currentGlobal = khatma?.currentAyahId ?: 1
            val (sNum, aNum) = QuranMetadata.fromGlobalAyahId(currentGlobal)
            val sName = QuranMetadata.surahByNumber(sNum).nameFa

            NoorCard {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        KhatmaProgressRing(
                            current = uniqueReadCount,
                            total = QuranMetadata.TOTAL_AYAHS,
                            size = 86.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "ختم شماره ${PersianUtils.toPersianDigits(khatmaNumber)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${PersianUtils.toPersianDigits(uniqueReadCount)} از ۶۲۳۶ آیه یکتا",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "نقطه فعلی: سوره $sName، آیه ${PersianUtils.toPersianDigits(aNum)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!dedication.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "نیت / هدیه ثواب: $dedication",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDedicationDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = MinElderTouchHeight),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نیت و هدیه ثواب", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { showMovePointDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = MinElderTouchHeight),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تغییر نقطه فعلی", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 3. Current Ayah Card
        item {
            val card = currentCard
            NoorCard(
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenFullCard),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "آیه فعلی",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (card != null)
                                    "سوره ${card.surahNameFa} • آیه ${PersianUtils.toPersianDigits(card.ayahNumber)} (جزء ${PersianUtils.toPersianDigits(card.juzNumber)})"
                                else
                                    "در حال بارگذاری…",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        TextButton(
                            onClick = onOpenFullCard,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("باز کردن کارت")
                        }
                    }

                    OrnamentDivider()

                    if (card?.textUthmani != null) {
                        Text(
                            text = card.textUthmani,
                            fontFamily = QuranFontFamily,
                            fontSize = (23 * prefs.fontScale.scaleFactor).sp,
                            lineHeight = (39 * prefs.fontScale.scaleFactor).sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenFullCard)
                        )
                        if (prefs.showTranslationInCard && !card.translationText.isNullOrBlank()) {
                            Text(
                                text = card.translationText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Text(
                            text = "نوبت قرائت شما آماده است. متن عربی و ترجمه پس از وارد کردن فایل معتبر قرآن نمایش داده می‌شود.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (debouncer.tryAcquire()) {
                                    onMarkReadAndNext()
                                }
                            },
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 56.dp)
                                .testTag("home_mark_read_next_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("خواندم، آیه بعد", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onPlayAudioNotice,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("پخش صوت", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }

        // 4. Two Large Cards: "قرآن کامل و جستجو" and "حمایت"
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 104.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenQuranBrowser)
                        .testTag("home_full_quran_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "قرآن کامل و جستجو",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "۱۱۴ سوره",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 104.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onOpenSupport)
                        .testTag("home_support_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, NoorGold.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolunteerActivism,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "حمایت",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "همراهی با نورآیه",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }

    if (showDedicationDialog) {
        var text by remember { mutableStateOf(khatma?.dedication.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDedicationDialog = false },
            title = { Text("نیت و هدیه ثواب ختم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "این نوشته فقط روی گوشی شما نگهداری می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("مثلاً: هدیه به روح عزیزان") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDedication(text)
                        showDedicationDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDedicationDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }

    if (showMovePointDialog) {
        AlertDialog(
            onDismissRequest = { showMovePointDialog = false },
            title = { Text("تغییر نقطه فعلی ختم") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "با جابه‌جایی نقطه فعلی، آیه‌های قبلی خوانده‌شده حساب نمی‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(QuranMetadata.surahs, key = { it.number }) { meta ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onChangeCursor(QuranMetadata.firstGlobalIdOfSurah(meta.number))
                                        showMovePointDialog = false
                                    },
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${PersianUtils.toPersianDigits(meta.number)}. سوره ${meta.nameFa}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        "${PersianUtils.toPersianDigits(meta.ayahCount)} آیه",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMovePointDialog = false }) { Text("بستن") }
            }
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PersianUtils
import com.example.core.QuranMetadata
import com.example.data.db.AyahEntity
import com.example.data.prefs.FontScalePreset
import com.example.ui.components.MinElderTouchHeight
import com.example.ui.components.NoorCard
import com.example.ui.components.OrnamentDivider
import com.example.ui.theme.QuranFontFamily
import kotlinx.coroutines.flow.Flow

/**
 * Full Quran Browser (all 114 Surahs) + normalized search + Surah reader view.
 */
@Composable
fun QuranBrowserScreen(
    searchQuery: String,
    searchResults: List<AyahEntity>,
    importedAyahCount: Int,
    fontScale: FontScalePreset,
    initialSurahNumber: Int? = null,
    observeSurahAyahs: (Int) -> Flow<List<AyahEntity>>,
    onSearchQueryChange: (String) -> Unit,
    onOpenAyahCard: (globalAyahId: Int) -> Unit,
    onImportQuran: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSurah by remember(initialSurahNumber) { mutableStateOf(initialSurahNumber) }

    BackHandler {
        if (selectedSurah != null) {
            selectedSurah = null
        } else {
            onBack()
        }
    }

    val activeSurahNumber = selectedSurah
    if (activeSurahNumber != null) {
        val surahMeta = QuranMetadata.surahByNumber(activeSurahNumber)
        val ayahs by remember(activeSurahNumber) { observeSurahAyahs(activeSurahNumber) }
            .collectAsStateWithLifecycle(initialValue = emptyList())

        Column(modifier = modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedSurah = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت به فهرست سوره‌ها")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سوره مبارکه ${surahMeta.nameFa}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${PersianUtils.toPersianDigits(surahMeta.ayahCount)} آیه  •  ${if (surahMeta.isMeccan) "مکی" else "مدنی"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OrnamentDivider()

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (surahMeta.number != 1 && surahMeta.number != 9) {
                    item {
                        Text(
                            text = "شروع سوره ${surahMeta.nameFa} با بسمله مستقل",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                        )
                    }
                }

                if (ayahs.isNotEmpty()) {
                    items(ayahs, key = { it.id }) { ayah ->
                        NoorCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAyahCard(ayah.id) }
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "آیه ${PersianUtils.toPersianDigits(ayah.ayahNumber)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = "جزء ${PersianUtils.toPersianDigits(ayah.juzNumber)} • ص ${PersianUtils.toPersianDigits(ayah.pageNumber)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = ayah.textUthmani,
                                    fontFamily = QuranFontFamily,
                                    fontSize = (22 * fontScale.scaleFactor).sp,
                                    lineHeight = (38 * fontScale.scaleFactor).sp,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                } else {
                    item {
                        NoorCard {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "متن کامل سوره ${surahMeta.nameFa} هنوز وارد نشده است",
                                    style = MaterialTheme.typography.titleMedium,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "شماره‌گذاری ${PersianUtils.toPersianDigits(surahMeta.ayahCount)} آیه این سوره آماده است. پس از وارد کردن فایل معتبر قرآن، کل متن اینجا نمایش داده می‌شود.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onImportQuran,
                                    modifier = Modifier.heightIn(min = MinElderTouchHeight),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("وارد کردن فایل قرآن")
                                }
                            }
                        }
                    }
                    items(surahMeta.ayahCount) { idx ->
                        val ayahNum = idx + 1
                        val globalId = QuranMetadata.globalAyahId(surahMeta.number, ayahNum)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenAyahCard(globalId) },
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "سوره ${surahMeta.nameFa} — آیه ${PersianUtils.toPersianDigits(ayahNum)}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "جزء ${PersianUtils.toPersianDigits(QuranMetadata.juzForGlobalId(globalId))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Surah Index & Search
    val filteredSurahs = remember(searchQuery) {
        if (searchQuery.isBlank()) QuranMetadata.surahs
        else QuranMetadata.surahs.filter {
            it.nameFa.contains(searchQuery.trim(), ignoreCase = true) ||
                it.number.toString() == searchQuery.trim()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
            }
            Text(
                text = "قرآن کامل و جستجو",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "۱۱۴ سوره",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = 8.dp)
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("نام سوره یا عبارت آیه…") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "پاک کردن")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (searchQuery.length >= 2 && searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = "نتایج جستجو در متن آیات (${PersianUtils.toPersianDigits(searchResults.size)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(searchResults, key = { "sr_${it.id}" }) { ayah ->
                    val sName = QuranMetadata.surahByNumber(ayah.surahNumber).nameFa
                    NoorCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAyahCard(ayah.id) }
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "سوره $sName • آیه ${PersianUtils.toPersianDigits(ayah.ayahNumber)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = ayah.textUthmani,
                                fontFamily = QuranFontFamily,
                                fontSize = 19.sp,
                                lineHeight = 32.sp
                            )
                        }
                    }
                }
            }

            if (importedAyahCount == 0 && searchQuery.isBlank()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onImportQuran),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                text = "برای فعال شدن جستجو و متن کامل ۶۲۳۶ آیه، فایل معتبر قرآن را وارد کنید.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            items(filteredSurahs, key = { it.number }) { meta ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { selectedSurah = meta.number },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = PersianUtils.toPersianDigits(meta.number),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "سوره ${meta.nameFa}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (meta.isMeccan) "مکی" else "مدنی",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${PersianUtils.toPersianDigits(meta.ayahCount)} آیه",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

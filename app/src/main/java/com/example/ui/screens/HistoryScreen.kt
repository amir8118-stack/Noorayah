package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.PersianUtils
import com.example.core.QuranMetadata
import com.example.data.db.BookmarkEntity
import com.example.ui.components.MinElderTouchHeight
import com.example.ui.components.NoorCard
import com.example.ui.theme.NoorGold
import com.example.ui.viewmodel.HistoryDayGroup

/**
 * History & Bookmarks tab per NoorAyah Spec Section 5.3:
 * - Two modes: "تاریخچه قرائت" and "آیات نشان‌شده"
 * - Consecutive streak days, monthly total, collapsible Jalali calendar marking active days
 * - Grouped paginated list (امروز، دیروز، تاریخ) with clock time & 2-line preview
 * - Personal note editor on each bookmark & confirmation dialog for "ادامه ختم از این آیه"
 */
@Composable
fun HistoryScreen(
    streakDays: Int,
    thisMonthCount: Int,
    activeDates: Set<String>,
    calendarMonth: JalaliDate,
    historyGroups: List<HistoryDayGroup>,
    bookmarks: List<BookmarkEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onLoadMoreHistory: () -> Unit,
    onOpenAyahCard: (globalAyahId: Int) -> Unit,
    onContinueKhatmaFrom: (globalAyahId: Int) -> Unit,
    onSaveBookmarkNote: (globalAyahId: Int, note: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = history, 1 = bookmarks
    var calendarExpanded by remember { mutableStateOf(false) }
    var confirmContinueAyahId by remember { mutableStateOf<Int?>(null) }
    var editingBookmark by remember { mutableStateOf<BookmarkEntity?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Screen Title
        item {
            Text(
                text = "تاریخچه و نشان‌شده‌ها",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Mode switcher (large >= 52dp accessible toggle)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(
                        Pair("تاریخچه قرائت", Icons.Default.History),
                        Pair("آیات نشان‌شده", Icons.Default.Bookmark)
                    ).forEachIndexed { idx, (label, icon) ->
                        val selected = selectedTab == idx
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = MinElderTouchHeight)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTab = idx },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.surface else androidx.compose.ui.graphics.Color.Transparent,
                            shadowElevation = if (selected) 1.dp else 0.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (selectedTab == 0) {
            // Streak & Monthly total stats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoorCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = NoorGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "روزهای پیاپی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${PersianUtils.toPersianDigits(streakDays)} روز",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    NoorCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    "جمع این ماه",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "${PersianUtils.toPersianDigits(thisMonthCount)} آیه",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Collapsible Jalali Calendar
            item {
                NoorCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clickable { calendarExpanded = !calendarExpanded }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "تقویم شمسی (${JalaliCalendar.monthName(calendarMonth.month)} ${PersianUtils.toPersianDigits(calendarMonth.year)})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (calendarExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (calendarExpanded) "بستن تقویم" else "باز کردن تقویم"
                            )
                        }

                        AnimatedVisibility(visible = calendarExpanded) {
                            JalaliMonthGrid(
                                month = calendarMonth,
                                activeDates = activeDates,
                                onPrevMonth = onPrevMonth,
                                onNextMonth = onNextMonth
                            )
                        }
                    }
                }
            }

            if (historyGroups.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.History,
                        title = "هنوز آیه‌ای ثبت نشده است",
                        subtitle = "با زدن دکمه «خواندم، آیه بعد» در صفحه خانه یا کارت نمایش، سابقه قرائت شما اینجا ذخیره می‌شود."
                    )
                }
            } else {
                historyGroups.forEach { group ->
                    item(key = "hdr_${group.jalaliDateKey}") {
                        Text(
                            text = group.headerLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                        )
                    }
                    items(group.entries, key = { it.uuid }) { entry ->
                        val (sNum, aNum) = QuranMetadata.fromGlobalAyahId(entry.ayahId)
                        val surah = QuranMetadata.surahByNumber(sNum)
                        NoorCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAyahCard(entry.ayahId) }
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "سوره ${surah.nameFa} • آیه ${PersianUtils.toPersianDigits(aNum)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ساعت ${JalaliCalendar.formatTime(entry.readAtEpochMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "جزء ${PersianUtils.toPersianDigits(QuranMetadata.juzForGlobalId(entry.ayahId))}  •  آیه ${PersianUtils.toPersianDigits(entry.ayahId)} از ۶۲۳۶ — برای دیدن کارت کامل لمس کنید.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { confirmContinueAyahId = entry.ayahId },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ادامه ختم از این آیه")
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onLoadMoreHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinElderTouchHeight),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("نمایش موارد بیشتر")
                    }
                }
            }
        } else {
            // Bookmarks tab
            if (bookmarks.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Bookmark,
                        title = "آیه نشان‌شده‌ای ندارید",
                        subtitle = "در کارت آیه روی «نشان کردن» بزنید تا آیات مورد علاقه‌تان با یادداشت شخصی اینجا نگهداری شوند."
                    )
                }
            } else {
                items(bookmarks, key = { it.ayahId }) { bookmark ->
                    val (sNum, aNum) = QuranMetadata.fromGlobalAyahId(bookmark.ayahId)
                    val surah = QuranMetadata.surahByNumber(sNum)
                    NoorCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenAyahCard(bookmark.ayahId) }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Bookmark,
                                    contentDescription = null,
                                    tint = NoorGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "سوره ${surah.nameFa} • آیه ${PersianUtils.toPersianDigits(aNum)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "جزء ${PersianUtils.toPersianDigits(QuranMetadata.juzForGlobalId(bookmark.ayahId))}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (!bookmark.note.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = bookmark.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { editingBookmark = bookmark },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (bookmark.note.isNullOrBlank()) "افزودن یادداشت" else "ویرایش یادداشت")
                                }
                                TextButton(
                                    onClick = { confirmContinueAyahId = bookmark.ayahId },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("ادامه ختم")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirm dialog before moving Khatma pointer
    confirmContinueAyahId?.let { targetId ->
        val (sNum, aNum) = QuranMetadata.fromGlobalAyahId(targetId)
        val surahName = QuranMetadata.surahByNumber(sNum).nameFa
        AlertDialog(
            onDismissRequest = { confirmContinueAyahId = null },
            title = { Text("ادامه ختم از این آیه؟") },
            text = {
                Text(
                    "آیا مطمئن هستید که نقطه فعلی ختم به سوره $surahName، آیه ${PersianUtils.toPersianDigits(aNum)} منتقل شود؟ آیه‌های قبلی خوانده‌شده محسوب نمی‌شوند."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onContinueKhatmaFrom(targetId)
                        confirmContinueAyahId = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بله، منتقل شود")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmContinueAyahId = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }

    // Personal note editor dialog for bookmarks
    editingBookmark?.let { bm ->
        var noteText by remember(bm.ayahId) { mutableStateOf(bm.note.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingBookmark = null },
            title = { Text("یادداشت کوتاه شخصی") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("یادداشت شما برای این آیه") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 4
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveBookmarkNote(bm.ayahId, noteText)
                        editingBookmark = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("ذخیره")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingBookmark = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("انصراف")
                }
            }
        )
    }
}

@Composable
private fun JalaliMonthGrid(
    month: JalaliDate,
    activeDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val totalDays = JalaliCalendar.daysInMonth(month.year, month.month)
    val startOffset = JalaliCalendar.firstDayOfMonthOffsetSaturdayZero(month.year, month.month)
    val todayKey = JalaliCalendar.toIsoKey(System.currentTimeMillis())

    Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل")
            }
            Text(
                text = "${JalaliCalendar.monthName(month.month)} ${PersianUtils.toPersianDigits(month.year)}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد")
            }
        }

        // Weekday headers (ش .. ج)
        Row(modifier = Modifier.fillMaxWidth()) {
            JalaliCalendar.weekdayNamesShort().forEach { dayName ->
                Text(
                    text = dayName,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val totalCells = startOffset + totalDays
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val cellIndex = r * 7 + c
                    val dayNum = cellIndex - startOffset + 1
                    if (dayNum in 1..totalDays) {
                        val key = JalaliDate(month.year, month.month, dayNum).toIsoKey()
                        val hasReading = activeDates.contains(key)
                        val isToday = key == todayKey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        hasReading -> MaterialTheme.colorScheme.primaryContainer
                                        else -> androidx.compose.ui.graphics.Color.Transparent
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                border = if (isToday) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = PersianUtils.toPersianDigits(dayNum),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (hasReading || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (hasReading) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasReading) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    NoorCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

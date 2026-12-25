package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ActionDebouncer
import com.example.core.PersianUtils
import com.example.data.prefs.FontScalePreset
import com.example.data.repository.ResolvedAyahCard
import com.example.ui.theme.NoorGold
import com.example.ui.theme.QuranFontFamily

/**
 * The signature NoorAyah card used in BOTH the unlock Overlay window and the in-app card view.
 * - Max height 85% of available screen height; middle scrolls while top & bottom stay pinned.
 * - Arabic text is NEVER truncated with ellipsis.
 * - "بستن" does NOT mark read; "آیه بعدی" logs read with 500ms touch debounce.
 */
@Composable
fun AyahCardView(
    card: ResolvedAyahCard,
    fontScale: FontScalePreset,
    translationFontScale: FontScalePreset,
    initialShowTranslation: Boolean,
    reciterName: String,
    isPlayingAudio: Boolean = false,
    repeatEnabled: Boolean = false,
    audioNotice: String? = null,
    onClose: () -> Unit,
    onNextAyah: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShare: () -> Unit,
    onOpenInQuran: () -> Unit,
    onPauseUntilTomorrow: () -> Unit,
    onPlayRecitation: () -> Unit = {},
    onToggleAudioTranslation: () -> Unit = {},
    onToggleRepeat: () -> Unit = {},
    onChangeReciter: () -> Unit = {},
    onImportQuranRequested: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showTranslation by remember(card.globalId, initialShowTranslation) {
        mutableStateOf(initialShowTranslation)
    }
    val nextDebouncer = remember { ActionDebouncer(500L) }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val maxCardHeight = maxHeight * 0.85f

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxCardHeight),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // --- PINNED TOP BAR: Surah, Ayah, Juz, Page + large Close button ---
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سوره ${card.surahNameFa}  •  آیه ${PersianUtils.toPersianDigits(card.ayahNumber)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "جزء ${PersianUtils.toPersianDigits(card.juzNumber)}  •  صفحه ${PersianUtils.toPersianDigits(card.pageNumber)}  •  آیه ${PersianUtils.toPersianDigits(card.globalId)} از ۶۲۳۶",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onClose,
                        modifier = Modifier
                            .heightIn(min = MinElderTouchHeight)
                            .testTag("ayah_card_close_button"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "بستن کارت",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("بستن", style = MaterialTheme.typography.labelLarge)
                    }
                }

                OrnamentDivider()

                // --- SCROLLABLE MIDDLE: Never truncated Arabic text + toggleable translation ---
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (card.textUthmani != null) {
                        if (card.needsSeparateBasmalah) {
                            Text(
                                text = "بسمله مستقل در ابتدای سوره ${card.surahNameFa}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }
                        Text(
                            text = card.textUthmani,
                            fontFamily = QuranFontFamily,
                            fontSize = (26 * fontScale.scaleFactor).sp,
                            lineHeight = (46 * fontScale.scaleFactor).sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // Honest state per Spec Section 0 & 7: never fabricate Quran text!
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "فایل متن معتبر قرآن هنوز وارد نشده است",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "طبق اصول دقت متن قرآن در نورآیه، متن آیات به‌صورت خودکار ساخته نمی‌شود. می‌توانید فایل معتبر (مثلاً Tanzil) را از تنظیمات یا دکمه زیر وارد کنید.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (onImportQuranRequested != null) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = onImportQuranRequested,
                                        modifier = Modifier.heightIn(min = MinElderTouchHeight),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("وارد کردن فایل قرآن (Tanzil / JSON)")
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Translation visibility toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(
                            onClick = { showTranslation = !showTranslation },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = if (showTranslation) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showTranslation) "مخفی کردن ترجمه" else "نمایش ترجمه",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    AnimatedVisibility(visible = showTranslation) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OrnamentDivider(color = NoorGold.copy(alpha = 0.45f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = card.translationText
                                    ?: "ترجمه فارسی برای این آیه هنوز وارد یا دانلود نشده است.",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = (16 * translationFontScale.scaleFactor).sp,
                                    lineHeight = (28 * translationFontScale.scaleFactor).sp
                                ),
                                color = if (card.translationText != null)
                                    MaterialTheme.colorScheme.onSurface
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (!audioNotice.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = audioNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // --- AUDIO CONTROL STRIP ---
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LabeledActionTile(
                            label = if (isPlayingAudio) "توقف" else "پخش تلاوت",
                            icon = if (isPlayingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                            onClick = onPlayRecitation,
                            selected = isPlayingAudio,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = "ترجمه گویا",
                            icon = Icons.Default.RecordVoiceOver,
                            onClick = onToggleAudioTranslation,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = "تکرار",
                            icon = Icons.Default.Repeat,
                            onClick = onToggleRepeat,
                            selected = repeatEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = reciterName.substringAfterLast(" "),
                            icon = Icons.Default.GraphicEq,
                            onClick = onChangeReciter,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // --- PINNED BOTTOM ACTIONS ---
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (nextDebouncer.tryAcquire()) {
                                onNextAyah()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag("ayah_card_next_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "آیه بعدی",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LabeledActionTile(
                            label = if (card.isBookmarked) "نشان شده" else "نشان کردن",
                            icon = if (card.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            onClick = onToggleBookmark,
                            selected = card.isBookmarked,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = "ارسال",
                            icon = Icons.Default.Share,
                            onClick = onShare,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = "ادامه در قرآن",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            onClick = onOpenInQuran,
                            modifier = Modifier.weight(1f)
                        )
                        LabeledActionTile(
                            label = "توقف تا فردا",
                            icon = Icons.Default.PauseCircle,
                            onClick = onPauseUntilTomorrow,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.PersianUtils
import com.example.data.catalog.NoorAyahCatalog
import com.example.data.prefs.FontScalePreset
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPrefs
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorSettingsRow

/**
 * Settings Tab structured in exact 5 cards per NoorAyah Spec Section 5.4:
 * 1. نمایش (on/off, cooldown, quiet hours, آزمایش نمایش)
 * 2. خوانایی (font scale, translation scale, theme, show translation in card)
 * 3. صوت و ترجمه (reciter, audio translator, text translation, downloads, play mode, continuous)
 * 4. ذخیره اطلاعات (export/restore backup, import official Quran/translation, account info)
 * 5. راهنما و درباره (troubleshooting, support, sources & licenses, privacy, share app)
 */
@Composable
fun SettingsScreen(
    prefs: UserPrefs,
    serviceRunning: Boolean,
    catalog: NoorAyahCatalog?,
    importedAyahCount: Int,
    onToggleService: (Boolean) -> Unit,
    onCooldownChange: (Int) -> Unit,
    onQuietHoursChange: (Boolean, Int, Int) -> Unit,
    onTestDisplay: () -> Unit,
    onFontScaleChange: (FontScalePreset) -> Unit,
    onTranslationFontScaleChange: (FontScalePreset) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onShowTranslationToggle: (Boolean) -> Unit,
    onSelectReciter: (String) -> Unit,
    onSelectAudioTr: (String) -> Unit,
    onSelectTextTr: (String) -> Unit,
    onAutoPlayToggle: (Boolean) -> Unit,
    onContinuousToggle: (Boolean) -> Unit,
    onOpenDownloads: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onImportQuran: () -> Unit,
    onImportTranslation: () -> Unit,
    onOpenTroubleshooting: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenSources: () -> Unit,
    onOpenPrivacy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCooldownDialog by remember { mutableStateOf(false) }
    var showQuietHoursDialog by remember { mutableStateOf(false) }
    var showFontDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showReciterDialog by remember { mutableStateOf(false) }
    var showAudioTrDialog by remember { mutableStateOf(false) }
    var showTextTrDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    val selectedReciterName = catalog?.reciters?.firstOrNull { it.id == prefs.selectedReciterId }?.name
        ?: "استاد شهریار پرهیزگار"
    val selectedAudioTrName = if (prefs.selectedAudioTrId.isBlank()) "خاموش"
    else catalog?.audioTranslations?.firstOrNull { it.id == prefs.selectedAudioTrId }?.name ?: "انتخاب‌شده"
    val selectedTextTrName = catalog?.textTranslations?.firstOrNull { it.id == prefs.selectedTextTrId }?.name
        ?: "ترجمه استاد فولادوند"

    val cooldownLabel = if (prefs.cooldownMinutes == 0) "هر بار باز شدن گوشی"
    else "حداقل هر ${PersianUtils.toPersianDigits(prefs.cooldownMinutes)} دقیقه"

    val quietLabel = if (!prefs.quietHoursEnabled) "خاموش"
    else "از ${PersianUtils.formatMinutesOfDay(prefs.quietStartMin)} تا ${PersianUtils.formatMinutesOfDay(prefs.quietEndMin)}"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "تنظیمات",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        // Card 1: نمایش
        item {
            SectionTitle("۱. نمایش")
            NoorCard {
                Column {
                    NoorSettingsRow(
                        title = "نمایش آیه بعد از باز کردن گوشی",
                        subtitle = if (prefs.serviceEnabled && serviceRunning) "فعال" else "خاموش",
                        icon = Icons.Default.PowerSettingsNew,
                        trailing = {
                            Switch(
                                checked = prefs.serviceEnabled && serviceRunning,
                                onCheckedChange = onToggleService
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "تناوب نمایش",
                        subtitle = cooldownLabel,
                        icon = Icons.Default.Timer,
                        onClick = { showCooldownDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "ساعت سکوت",
                        subtitle = quietLabel,
                        icon = Icons.Default.Bedtime,
                        onClick = { showQuietHoursDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "آزمایش نمایش",
                        subtitle = "دیدن کارت آیه همین الان برای اطمینان از درست کار کردن",
                        icon = Icons.Default.Visibility,
                        onClick = onTestDisplay,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                }
            }
        }

        // Card 2: خوانایی
        item {
            SectionTitle("۲. خوانایی")
            NoorCard {
                Column {
                    NoorSettingsRow(
                        title = "اندازه خط آیه و ترجمه",
                        subtitle = "آیه: ${prefs.fontScale.labelFa} • ترجمه: ${prefs.translationFontScale.labelFa}",
                        icon = Icons.Default.FormatSize,
                        onClick = { showFontDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "تم صفحه",
                        subtitle = prefs.themeMode.labelFa,
                        icon = Icons.Default.DarkMode,
                        onClick = { showThemeDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "نمایش ترجمه در کارت",
                        subtitle = if (prefs.showTranslationInCard) "نمایش داده می‌شود" else "مخفی است",
                        icon = Icons.Default.Translate,
                        trailing = {
                            Switch(
                                checked = prefs.showTranslationInCard,
                                onCheckedChange = onShowTranslationToggle
                            )
                        }
                    )
                }
            }
        }

        // Card 3: صوت و ترجمه
        item {
            SectionTitle("۳. صوت و ترجمه")
            NoorCard {
                Column {
                    NoorSettingsRow(
                        title = "قاری",
                        subtitle = selectedReciterName,
                        icon = Icons.Default.GraphicEq,
                        onClick = { showReciterDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "مترجم گویا",
                        subtitle = selectedAudioTrName,
                        icon = Icons.Default.RecordVoiceOver,
                        onClick = { showAudioTrDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "ترجمه متنی",
                        subtitle = selectedTextTrName,
                        icon = Icons.Default.MenuBook,
                        onClick = { showTextTrDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "دانلودها و مدیریت حافظه",
                        subtitle = "کاتالوگ آفلاین قاریان و ترجمه‌ها",
                        icon = Icons.Default.Download,
                        onClick = onOpenDownloads,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "پخش خودکار صوت در کارت",
                        subtitle = if (prefs.autoPlayAudio) "خودکار هنگام باز شدن کارت" else "فقط با لمس کاربر (پیش‌فرض)",
                        icon = Icons.Default.PlayCircle,
                        trailing = {
                            Switch(checked = prefs.autoPlayAudio, onCheckedChange = onAutoPlayToggle)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "قرائت مستمر در صفحه قرآن",
                        subtitle = if (prefs.continuousRecitation) "آیه بعدی بعد از پایان تلاوت" else "خاموش",
                        icon = Icons.Default.PlayCircle,
                        trailing = {
                            Switch(checked = prefs.continuousRecitation, onCheckedChange = onContinuousToggle)
                        }
                    )
                }
            }
        }

        // Card 4: ذخیره اطلاعات
        item {
            SectionTitle("۴. ذخیره اطلاعات")
            NoorCard {
                Column {
                    NoorSettingsRow(
                        title = "وارد کردن فایل متن قرآن",
                        subtitle = if (importedAyahCount > 0)
                            "${PersianUtils.toPersianDigits(importedAyahCount)} آیه ذخیره شده است"
                        else
                            "پشتیبانی از فایل رسمی Tanzil یا JSON",
                        icon = Icons.Default.UploadFile,
                        onClick = onImportQuran,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "وارد کردن فایل ترجمه فارسی",
                        subtitle = "افزودن ترجمه به متن انتخاب‌شده فعلی",
                        icon = Icons.Default.Translate,
                        onClick = onImportTranslation,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "خروجی فایل پشتیبان",
                        subtitle = "ذخیره ختم‌ها، تاریخچه و نشان‌ها بدون نیاز به حساب",
                        icon = Icons.Default.Backup,
                        onClick = onExportBackup,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "بازیابی از فایل پشتیبان",
                        subtitle = "ادغام ایمن با اطلاعات فعلی گوشی",
                        icon = Icons.Default.Restore,
                        onClick = onImportBackup,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "حساب کاربری",
                        subtitle = "حالت مهمان (کاملاً آفلاین روی همین گوشی)",
                        icon = Icons.Default.AccountCircle,
                        onClick = { showAccountDialog = true },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                }
            }
        }

        // Card 5: راهنما و درباره
        item {
            SectionTitle("۵. راهنما و درباره")
            NoorCard {
                Column {
                    NoorSettingsRow(
                        title = "رفع مشکل و راهنمای باتری",
                        subtitle = "شیائومی، سامسونگ، هواوی، آنر و نصب مستقیم",
                        icon = Icons.Default.Build,
                        onClick = onOpenTroubleshooting,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "حمایت از نورآیه",
                        subtitle = "همراهی محترمانه بدون قفل امکانات",
                        icon = Icons.Default.VolunteerActivism,
                        onClick = onOpenSupport,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "منابع و مجوزها",
                        subtitle = "فونت، متن قرآن، ترجمه‌ها و حقوق ناشران",
                        icon = Icons.Default.MenuBook,
                        onClick = onOpenSources,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "حریم خصوصی",
                        subtitle = "بدون تبلیغ، بدون ردیابی، بدون فروش اطلاعات",
                        icon = Icons.Default.PrivacyTip,
                        onClick = onOpenPrivacy,
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    NoorSettingsRow(
                        title = "معرفی نورآیه به دیگران",
                        subtitle = "ارسال پیام معرفی برنامه",
                        icon = Icons.Default.Share,
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "نورآیه — نمایش آیه بعد از باز کردن گوشی همراه با پیگیری ختم قرآن، تاریخچه و تقویم شمسی."
                                )
                            }
                            context.startActivity(Intent.createChooser(share, "معرفی نورآیه"))
                        },
                        trailing = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    // --- Dialogs ---
    if (showCooldownDialog) {
        val options = listOf(0, 5, 15, 30, 60)
        ChoiceDialog(
            title = "فاصله بین نمایش‌ها",
            items = options.map { m ->
                Pair(
                    m.toString(),
                    if (m == 0) "هر بار باز شدن گوشی" else "${PersianUtils.toPersianDigits(m)} دقیقه"
                )
            },
            selectedKey = prefs.cooldownMinutes.toString(),
            onSelect = {
                onCooldownChange(it.toIntOrNull() ?: 15)
                showCooldownDialog = false
            },
            onDismiss = { showCooldownDialog = false }
        )
    }

    if (showQuietHoursDialog) {
        var enabled by remember { mutableStateOf(prefs.quietHoursEnabled) }
        var startHour by remember { mutableIntStateOf(prefs.quietStartMin / 60) }
        var endHour by remember { mutableIntStateOf(prefs.quietEndMin / 60) }
        AlertDialog(
            onDismissRequest = { showQuietHoursDialog = false },
            title = { Text("ساعت سکوت") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("فعال بودن ساعت سکوت", modifier = Modifier.weight(1f))
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }
                    Text("شروع سکوت: ${PersianUtils.toPersianDigits(String.format("%02d:00", startHour))}")
                    Slider(
                        value = startHour.toFloat(),
                        onValueChange = { startHour = it.toInt() },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                    Text("پایان سکوت: ${PersianUtils.toPersianDigits(String.format("%02d:00", endHour))}")
                    Slider(
                        value = endHour.toFloat(),
                        onValueChange = { endHour = it.toInt() },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                    Text(
                        "بازه‌هایی که از نیمه‌شب می‌گذرند (مثلاً ۲۳ تا ۶ صبح) به‌صورت دقیق محاسبه می‌شوند.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onQuietHoursChange(enabled, startHour * 60, endHour * 60)
                    showQuietHoursDialog = false
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showQuietHoursDialog = false }) { Text("انصراف") }
            }
        )
    }

    if (showFontDialog) {
        AlertDialog(
            onDismissRequest = { showFontDialog = false },
            title = { Text("اندازه خط آیه و ترجمه") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("اندازه متن عربی", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FontScalePreset.entries.forEach { preset ->
                            OutlinedButton(
                                onClick = { onFontScaleChange(preset) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                border = if (prefs.fontScale == preset)
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                else null,
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text(preset.labelFa, maxLines = 1)
                            }
                        }
                    }
                    Text("اندازه متن ترجمه", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FontScalePreset.entries.forEach { preset ->
                            OutlinedButton(
                                onClick = { onTranslationFontScaleChange(preset) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                border = if (prefs.translationFontScale == preset)
                                    BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                else null,
                                contentPadding = PaddingValues(4.dp)
                            ) {
                                Text(preset.labelFa, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showFontDialog = false }) { Text("تأیید") }
            }
        )
    }

    if (showThemeDialog) {
        ChoiceDialog(
            title = "انتخاب تم برنامه",
            items = ThemeMode.entries.map { it.name to it.labelFa },
            selectedKey = prefs.themeMode.name,
            onSelect = {
                onThemeModeChange(ThemeMode.fromKey(it))
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showReciterDialog) {
        val list = catalog?.reciters.orEmpty()
        ChoiceDialog(
            title = "انتخاب قاری",
            items = list.map { it.id to "${it.name} (${it.style})" },
            selectedKey = prefs.selectedReciterId,
            onSelect = {
                onSelectReciter(it)
                showReciterDialog = false
            },
            onDismiss = { showReciterDialog = false }
        )
    }

    if (showAudioTrDialog) {
        val list = listOf("" to "خاموش") + catalog?.audioTranslations.orEmpty().map { it.id to it.name }
        ChoiceDialog(
            title = "انتخاب مترجم گویا",
            items = list,
            selectedKey = prefs.selectedAudioTrId,
            onSelect = {
                onSelectAudioTr(it)
                showAudioTrDialog = false
            },
            onDismiss = { showAudioTrDialog = false }
        )
    }

    if (showTextTrDialog) {
        val list = catalog?.textTranslations.orEmpty().map { it.id to it.name }
        ChoiceDialog(
            title = "انتخاب ترجمه متنی",
            items = list,
            selectedKey = prefs.selectedTextTrId,
            onSelect = {
                onSelectTextTr(it)
                showTextTrDialog = false
            },
            onDismiss = { showTextTrDialog = false }
        )
    }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("حساب کاربری و همگام‌سازی") },
            text = {
                Text(
                    "نورآیه به‌صورت پیش‌فرض کاملاً مهمان و آفلاین کار می‌کند و هیچ اطلاعاتی از گوشی شما خارج نمی‌شود. اتصال به سرور همگام‌سازی (ورود با پیامک و ادغام تاریخچه) اختیاری است و تا زمان اتصال سرور اختصاصی شما غیرفعال باقی می‌ماند. برای جابه‌جایی اطلاعات بین دو گوشی می‌توانید از «خروجی فایل پشتیبان» استفاده کنید."
                )
            },
            confirmButton = {
                Button(onClick = { showAccountDialog = false }) { Text("متوجه شدم") }
            }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun ChoiceDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedKey: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEach { (key, label) ->
                    val isSel = key == selectedKey
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(key) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isSel) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isSel) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن") }
        }
    )
}

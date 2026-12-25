package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.PersianUtils
import com.example.data.catalog.NoorAyahCatalog
import com.example.data.repository.ResolvedAyahCard
import com.example.share.ShareCardRenderer
import com.example.share.ShareCardTemplate
import com.example.ui.components.MinElderTouchHeight
import com.example.ui.components.NoorCard

@Composable
private fun SecondaryHeader(title: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
        }
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
    }
}

/** Downloads & Storage Manager screen (Section 8) */
@Composable
fun DownloadsScreen(
    catalog: NoorAyahCatalog?,
    wifiOnly: Boolean,
    downloadsBytes: Long,
    streamCacheBytes: Long,
    onWifiOnlyChange: (Boolean) -> Unit,
    onClearDownloads: () -> Unit,
    onClearStreamCache: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("دانلودها و مدیریت حافظه", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("فقط با Wi‑Fi دانلود شود", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Switch(checked = wifiOnly, onCheckedChange = onWifiOnlyChange)
                        }
                        Text(
                            "فایل‌های صوتی و متنی روی سرور اختصاصی با بررسی صحت (SHA‑256) و امکان ادامه پس از قطع اینترنت دریافت می‌شوند.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("فضای مصرف‌شده", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "دانلودهای کاربر: ${PersianUtils.formatBytesPersian(downloadsBytes)}  •  کش پخش (سقف ۲۰۰ مگابایت): ${PersianUtils.formatBytesPersian(streamCacheBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onClearDownloads,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("پاک کردن دانلودها", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onClearStreamCache,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("پاک کردن کش", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item {
                Text("قاریان (کاتالوگ داخلی آفلاین)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            catalog?.reciters?.forEach { rec ->
                item(key = "rec_${rec.id}") {
                    NoorCard {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rec.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${rec.style} • کیفیت ${PersianUtils.toPersianDigits(rec.bitrateKbps)} کیلوبیت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "آفلاین/آماده سرور",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Text("ترجمه‌ها و تفسیر", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            catalog?.textTranslations?.forEach { tr ->
                item(key = "tr_${tr.id}") {
                    NoorCard {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (tr.type == "tafsir") "تفسیر" else "ترجمه فارسی",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Brand-specific Battery & Overlay Troubleshooting (Section 4) */
@Composable
fun TroubleshootingScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val brands = listOf(
        "شیائومی (Xiaomi / Redmi / Poco)" to "۱. در تنظیمات برنامه، گزینه «شروع خودکار» (Autostart) را روشن کنید.\n۲. در «سایر مجوزها»، «نمایش پنجره هنگام اجرا در پس‌زمینه» را مجاز کنید.\n۳. مصرف باتری را روی «بدون محدودیت» بگذارید.",
        "سامسونگ (Samsung)" to "۱. در تنظیمات برنامه → باتری، گزینه «نامحدود» را انتخاب کنید.\n۲. نورآیه را به فهرست برنامه‌های بدون خواب (Never sleeping apps) اضافه کنید.",
        "هواوی و آنر (Huawei / Honor)" to "۱. در بخش راه‌اندازی برنامه‌ها (App Launch)، مدیریت خودکار را خاموش کرده و هر سه گزینه را روشن بگذارید.\n۲. دسترسی نمایش روی برنامه‌ها را بررسی کنید.",
        "رفع محدودیت نصب مستقیم APK" to "اگر فایل APK را خارج از فروشگاه نصب کرده‌اید و گزینه مجوز «نمایش روی برنامه‌ها» خاموش یا قفل است، به تنظیمات → برنامه‌ها → نورآیه بروید، روی منوی سه‌نقطه بالا بزنید و «اجازه دادن به تنظیمات محدودشده» را انتخاب کنید."
    )

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("رفع مشکل و راهنمای باتری", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Button(
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                        runCatching { context.startActivity(intent) }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.BatterySaver, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("باز کردن اطلاعات برنامه نورآیه")
                }
            }
            brands.forEach { (title, guide) ->
                item {
                    NoorCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(guide, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}

/** Support Screen ("حمایت از نورآیه" — Section 11, respectful, zero locked features!) */
@Composable
fun SupportScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val amounts = listOf(20_000, 50_000, 100_000)
    var selectedAmount by remember { mutableStateOf(amounts[1]) }
    var thanksShown by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("حمایت از نورآیه", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                NoorCard {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "نورآیه همیشه رایگان و بدون تبلیغ است",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "هیچ قابلیتی قفل نیست و هیچ یادآوری آزاردهنده‌ای ندارید. حمایت شما کمک می‌کند توسعه و نگهداری سرور صوتی و ترجمه‌ها با آرامش ادامه یابد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item {
                Text("گزینه‌های همراهی (نسخه فروشگاهی)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    amounts.forEach { amt ->
                        val isSel = amt == selectedAmount
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 58.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedAmount = amt },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "${PersianUtils.toPersianDigits(amt / 1000)} هزار تومان",
                                    style = MaterialTheme.typography.labelLarge,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { thanksShown = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("همراهی به مبلغ ${PersianUtils.toPersianDigits(selectedAmount / 1000)} هزار تومان")
                }
                if (thanksShown) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "اجر شما با خدا باد. درگاه پرداخت درون‌برنامه‌ای مارکت یا پرداخت مستقیم پس از اتصال شناسه پذیرنده شما فعال می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/** Sources & Licenses Screen (Section 7) */
@Composable
fun SourcesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("منابع و مجوزها", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("متن قرآن کریم", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "نورآیه هیچ آیه‌ای را تولید یا تغییر نمی‌دهد. متن قرآن فقط از فایل رسمی تهیه‌شده توسط توسعه‌دهنده یا کاربر (مانند tanzil.net با حفظ نام و پیوند منبع) وارد و با شمارش ۱۱۴ سوره، ۶۲۳۶ آیه و SHA‑256 بررسی می‌شود.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("قلم‌ها (Fonts)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "• رابط فارسی: فونت آزاد Vazirmatn\n• متن قرآنی پیش‌فرض: فونت آزاد Amiri (قابل جایگزینی با فونت رسمی حفص مجمع ملک فهد KFGQPC پس از تأیید مجوز توزیع).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ترجمه‌ها، تفسیر و تلاوت‌ها", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "پیش از انتشار عمومی، مجوز کتبی توزیع ترجمه‌های استاد فولادوند، آیت‌الله مکارم شیرازی، استاد انصاریان، نکات تفسیر نور و فایل‌های صوتی قاریان در این بخش درج می‌شود.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

/** Privacy Policy Screen (Section 10) */
@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("سیاست حریم خصوصی", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                NoorCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("حفاظت کامل از حریم شما", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "• تمام سوابق قرائت، ختم‌ها، نشان‌ها و یادداشت‌های شخصی فقط روی گوشی شما ذخیره می‌شوند.\n" +
                                "• هیچ تبلیغ، ابزار ردیابی یا تحلیل رفتار کاربری در برنامه وجود ندارد.\n" +
                                "• برای تشخیص تماس در جریان، فقط از حالت صوتی سیستم (AudioManager.mode) استفاده می‌شود و مجوز خواندن تماس‌ها (READ_PHONE_STATE) گرفته نمی‌شود.\n" +
                                "• در صورت عدم استفاده از حساب کاربری، هیچ داده‌ای از دستگاه ارسال نمی‌گردد.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }
}

/** Share Card Studio with live preview of all 3 templates (Section 12) */
@Composable
fun ShareCardStudioScreen(
    card: ResolvedAyahCard,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTemplate by remember { mutableStateOf(ShareCardTemplate.TURQUOISE) }
    var includeTranslation by remember { mutableStateOf(true) }

    val bitmaps = remember(card.globalId, selectedTemplate, includeTranslation) {
        ShareCardRenderer.renderBitmaps(context, card, selectedTemplate, includeTranslation)
    }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryHeader("ساخت تصویر اشتراک‌گذاری", onBack)
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Live preview of first rendered slide
                bitmaps.firstOrNull()?.let { bmp ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1080f / 1350f)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "پیش‌نمایش تصویر اشتراک آیه",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                if (bitmaps.size > 1) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "آیه بلند است و به‌صورت خودکار در ${PersianUtils.toPersianDigits(bitmaps.size)} تصویر تقسیم می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text("انتخاب قالب", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ShareCardTemplate.entries.forEach { tpl ->
                        val isSel = tpl == selectedTemplate
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedTemplate = tpl },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                Text(tpl.labelFa, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("شامل ترجمه فارسی", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = includeTranslation, onCheckedChange = { includeTranslation = it })
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            ShareCardRenderer.shareBitmaps(
                                context,
                                bitmaps,
                                "اشتراک تصویر آیه"
                            )
                        },
                        modifier = Modifier.weight(1.3f).heightIn(min = MinElderTouchHeight),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ارسال تصویر")
                    }
                    OutlinedButton(
                        onClick = { ShareCardRenderer.sharePlainText(context, card) },
                        modifier = Modifier.weight(1f).heightIn(min = MinElderTouchHeight),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ارسال متن")
                    }
                }
            }
        }
    }
}

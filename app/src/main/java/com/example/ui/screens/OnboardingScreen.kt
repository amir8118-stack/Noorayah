package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.PersianUtils
import com.example.core.QuranMetadata
import com.example.data.prefs.FontScalePreset
import com.example.ui.components.MinElderTouchHeight
import com.example.ui.components.NoorCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.QuranFontFamily

/**
 * 3-step skippable onboarding per NoorAyah Spec Section 5.1:
 * 1. Font size with live preview (متوسط، درشت، خیلی درشت)
 * 2. Overlay permission, notification permission, battery guidance
 * 3. Starting point (ابتدای قرآن default or chosen Surah)
 */
@Composable
fun OnboardingScreen(
    selectedFontScale: FontScalePreset,
    overlayGranted: Boolean,
    onFontScaleChange: (FontScalePreset) -> Unit,
    onRefreshPermissions: () -> Unit,
    onOpenBatteryGuide: () -> Unit,
    onFinish: (startSurahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var chosenSurah by remember { mutableIntStateOf(1) }
    var showSurahPicker by remember { mutableStateOf(false) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_noorayah_banner)
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top header with step indicator & skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "گام ${PersianUtils.toPersianDigits(step + 1)} از ۳",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = { onFinish(chosenSurah) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("رد شدن", style = MaterialTheme.typography.labelLarge)
            }
        }

        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
        )

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (step) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 7.5f)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_noorayah_banner,
                                contentDescription = "تصویر تزیینی نورآیه",
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "به نورآیه خوش آمدید",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "نمایش آیه بعد از باز کردن گوشی",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = androidx.compose.ui.graphics.Color(0xFFEAE5D9)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "اندازه خط راحت خود را انتخاب کنید",
                            style = MaterialTheme.typography.titleLarge
                        )

                        NoorCard {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "پیش‌نمایش زنده اندازه خط",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "سوره فاتحه • آیه ۱",
                                    fontFamily = QuranFontFamily,
                                    fontSize = (24 * selectedFontScale.scaleFactor).sp,
                                    lineHeight = (40 * selectedFontScale.scaleFactor).sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "با تغییر گزینه‌های زیر، اندازه متن آیه و ترجمه در کارت پس از باز کردن گوشی به‌همین نسبت نمایش داده می‌شود.",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = (15 * selectedFontScale.scaleFactor).sp,
                                        lineHeight = (25 * selectedFontScale.scaleFactor).sp
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontScalePreset.entries.forEach { preset ->
                                val selected = preset == selectedFontScale
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onFontScaleChange(preset) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = preset.labelFa,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "آماده‌سازی نمایش خودکار",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "هیچ‌کدام اجباری نیست. بدون این مجوزها هم می‌توانید از ویجت ۴×۲ و داخل برنامه استفاده کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        NoorCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Layers, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("نمایش روی برنامه‌ها", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    if (overlayGranted) {
                                        StatusBadge(
                                            text = "فعال",
                                            icon = Icons.Default.CheckCircle,
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Text(
                                    text = "برای اینکه کارت آیه درست بعد از باز کردن قفل گوشی روی صفحه بیاید، این مجوز لازم است.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        runCatching { context.startActivity(intent) }
                                        onRefreshPermissions()
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(if (overlayGranted) "بررسی مجدد مجوز" else "باز کردن تنظیمات نمایش")
                                }
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            NoorCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("اعلان فعال بودن نورآیه", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "اعلان کم‌صدا برای فعال ماندن سرویس و دسترسی سریع به «توقف تا فردا».",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("اجازه اعلان")
                                    }
                                }
                            }
                        }

                        NoorCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.BatterySaver, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("راهنمای باتری (شیائومی، سامسونگ، هواوی)", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    text = "بعضی گوشی‌ها برنامه را در پس‌زمینه می‌بندند. راهنمای ساده برند گوشی خود را ببینید.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = onOpenBatteryGuide,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("مشاهده راهنمای باتری")
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "از کجا شروع کنید؟",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "پیش‌فرض ابتدای قرآن است، اما می‌توانید از سوره دلخواه خود شروع کنید.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    chosenSurah = 1
                                    showSurahPicker = false
                                },
                            shape = RoundedCornerShape(18.dp),
                            color = if (!showSurahPicker && chosenSurah == 1)
                                MaterialTheme.colorScheme.primaryContainer
                            else
                                MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (!showSurahPicker && chosenSurah == 1) 2.dp else 1.dp,
                                if (!showSurahPicker && chosenSurah == 1)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ابتدای قرآن (سوره فاتحه، آیه ۱) — پیش‌فرض",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { showSurahPicker = !showSurahPicker },
                            modifier = Modifier.fillMaxWidth().heightIn(min = MinElderTouchHeight),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Default.TextFields, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (chosenSurah > 1)
                                    "سوره انتخاب‌شده: ${QuranMetadata.surahByNumber(chosenSurah).nameFa} (تغییر)"
                                else
                                    "انتخاب سوره دلخواه"
                            )
                        }

                        if (showSurahPicker) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(QuranMetadata.surahs, key = { it.number }) { meta ->
                                    val isSel = chosenSurah == meta.number
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                chosenSurah = meta.number
                                                showSurahPicker = false
                                            },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${PersianUtils.toPersianDigits(meta.number)}. سوره ${meta.nameFa}",
                                                style = MaterialTheme.typography.titleMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${PersianUtils.toPersianDigits(meta.ayahCount)} آیه",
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
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f).heightIn(min = 56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("قبلی", style = MaterialTheme.typography.titleMedium)
                }
            }
            Button(
                onClick = {
                    if (step < 2) step++ else onFinish(chosenSurah)
                },
                modifier = Modifier.weight(2f).heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (step < 2) "ادامه" else "شروع نورآیه",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

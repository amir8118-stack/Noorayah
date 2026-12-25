package com.example.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.core.PersianUtils
import com.example.data.repository.ResolvedAyahCard
import java.io.File
import java.io.FileOutputStream

enum class ShareCardTemplate(
    val labelFa: String,
    val bgTop: Int,
    val bgBottom: Int,
    val frameColor: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accentColor: Int
) {
    TURQUOISE(
        labelFa = "فیروزه‌ای",
        bgTop = Color.parseColor("#0F6B5D"),
        bgBottom = Color.parseColor("#0A4940"),
        frameColor = Color.parseColor("#D8AE5C"),
        primaryText = Color.parseColor("#FFFFFF"),
        secondaryText = Color.parseColor("#E3F0EC"),
        accentColor = Color.parseColor("#E8C478")
    ),
    CREAM_ILLUMINATED(
        labelFa = "تذهیب کرم",
        bgTop = Color.parseColor("#FAF7F2"),
        bgBottom = Color.parseColor("#F1E8D8"),
        frameColor = Color.parseColor("#B5842E"),
        primaryText = Color.parseColor("#1B2420"),
        secondaryText = Color.parseColor("#47544E"),
        accentColor = Color.parseColor("#0F6B5D")
    ),
    NAVY(
        labelFa = "سرمه‌ای",
        bgTop = Color.parseColor("#142238"),
        bgBottom = Color.parseColor("#0B1422"),
        frameColor = Color.parseColor("#C6923A"),
        primaryText = Color.parseColor("#F5F1E8"),
        secondaryText = Color.parseColor("#CBD5E1"),
        accentColor = Color.parseColor("#E0B462")
    )
}

/**
 * Pure Android Canvas renderer for shareable Ayah images (1080x1350) in 3 themes.
 * Automatically paginates long ayahs across multiple images and shares via FileProvider.
 */
object ShareCardRenderer {
    private const val WIDTH = 1080
    private const val HEIGHT = 1350
    private const val MAX_CHARS_PER_SLIDE = 340

    fun renderBitmaps(
        context: Context,
        card: ResolvedAyahCard,
        template: ShareCardTemplate,
        includeTranslation: Boolean = true
    ): List<Bitmap> {
        val arabicSource = card.textUthmani
            ?: "سوره مبارکه ${card.surahNameFa} — آیه ${PersianUtils.toPersianDigits(card.ayahNumber)}"
        val translation = if (includeTranslation) card.translationText.orEmpty() else ""

        val pages = splitIntoChunks(arabicSource, MAX_CHARS_PER_SLIDE)
        val uiTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT
        val quranTypeface = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF

        return pages.mapIndexed { index, chunk ->
            val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            // Gradient background
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(
                    0f, 0f, 0f, HEIGHT.toFloat(),
                    template.bgTop, template.bgBottom,
                    android.graphics.Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

            // Outer & inner decorative Islamic frame
            val outerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.frameColor
                style = Paint.Style.STROKE
                strokeWidth = 5f
                alpha = 210
            }
            canvas.drawRoundRect(RectF(56f, 56f, WIDTH - 56f, HEIGHT - 56f), 40f, 40f, outerStroke)

            val innerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.frameColor
                style = Paint.Style.STROKE
                strokeWidth = 2f
                alpha = 120
            }
            canvas.drawRoundRect(RectF(76f, 76f, WIDTH - 76f, HEIGHT - 76f), 30f, 30f, innerStroke)

            // Top badge: Surah / Ayah / Juz
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.accentColor
                textSize = 40f
                typeface = Typeface.create(uiTypeface, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val metaText = "سوره ${card.surahNameFa}  •  آیه ${PersianUtils.toPersianDigits(card.ayahNumber)}  •  جزء ${PersianUtils.toPersianDigits(card.juzNumber)}"
            canvas.drawText(metaText, WIDTH / 2f, 175f, headerPaint)

            // Subtle top ornament line
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.frameColor
                strokeWidth = 2.5f
                alpha = 140
            }
            canvas.drawLine(240f, 220f, WIDTH - 240f, 220f, linePaint)

            // Main Arabic Text
            val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.primaryText
                textSize = if (chunk.length > 160) 56f else 68f
                typeface = quranTypeface
            }
            val contentWidth = WIDTH - 220
            val arabicLayout = StaticLayout.Builder.obtain(
                chunk, 0, chunk.length, arabicPaint, contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(22f, 1.25f)
                .build()

            val showTranslationOnThisSlide = translation.isNotBlank() && index == pages.lastIndex
            val trPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.secondaryText
                textSize = 36f
                typeface = uiTypeface
            }
            var trLayout = if (showTranslationOnThisSlide) {
                StaticLayout.Builder.obtain(translation, 0, translation.length, trPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(14f, 1.2f)
                    .build()
            } else null

            while (trLayout != null && trPaint.textSize > 20f &&
                arabicLayout.height + trLayout.height > HEIGHT - 520
            ) {
                trPaint.textSize -= 2f
                trLayout = StaticLayout.Builder.obtain(translation, 0, translation.length, trPaint, contentWidth)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setLineSpacing(8f, 1.15f)
                    .build()
            }

            val finalTr = trLayout
            val totalTextHeight = arabicLayout.height + (finalTr?.let { it.height + 90 } ?: 0)
            var currentY = (HEIGHT - totalTextHeight) / 2f + 20f
            currentY = currentY.coerceAtLeast(270f)

            canvas.save()
            canvas.translate(110f, currentY)
            arabicLayout.draw(canvas)
            canvas.restore()

            if (finalTr != null) {
                val sepY = currentY + arabicLayout.height + 40f
                canvas.drawLine(340f, sepY, WIDTH - 340f, sepY, linePaint)
                canvas.save()
                canvas.translate(110f, sepY + 46f)
                finalTr.draw(canvas)
                canvas.restore()
            }

            // Footer branding + pagination
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = template.secondaryText
                textSize = 30f
                typeface = uiTypeface
                textAlign = Paint.Align.CENTER
                alpha = 200
            }
            val footer = if (pages.size > 1) {
                "نورآیه  •  صفحه ${PersianUtils.toPersianDigits(index + 1)} از ${PersianUtils.toPersianDigits(pages.size)}"
            } else {
                "نورآیه — نمایش آیه بعد از باز کردن گوشی"
            }
            canvas.drawText(footer, WIDTH / 2f, HEIGHT - 120f, footerPaint)

            bitmap
        }
    }

    fun shareBitmaps(context: Context, bitmaps: List<Bitmap>, title: String) {
        if (bitmaps.isEmpty()) return
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        // Clean previous shared cards
        dir.listFiles()?.forEach { it.delete() }

        val uris = ArrayList<android.net.Uri>(bitmaps.size)
        val authority = "${context.packageName}.fileprovider"
        bitmaps.forEachIndexed { idx, bmp ->
            val file = File(dir, "noorayah_ayah_${System.currentTimeMillis()}_${idx + 1}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            uris.add(FileProvider.getUriForFile(context, authority, file))
        }

        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/png"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun sharePlainText(context: Context, card: ResolvedAyahCard) {
        val sb = StringBuilder()
        if (!card.textUthmani.isNullOrBlank()) {
            sb.appendLine(card.textUthmani)
            sb.appendLine()
        }
        if (!card.translationText.isNullOrBlank()) {
            sb.appendLine(card.translationText)
            sb.appendLine()
        }
        sb.append("سوره ${card.surahNameFa}، آیه ${PersianUtils.toPersianDigits(card.ayahNumber)} — جزء ${PersianUtils.toPersianDigits(card.juzNumber)} (نورآیه)")
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString())
        }
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.share_chooser_title))
                .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        )
    }

    private fun splitIntoChunks(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val words = text.split(Regex("\\s+"))
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        for (w in words) {
            if (current.isNotEmpty() && current.length + 1 + w.length > maxChars) {
                chunks.add(current.toString())
                current.clear()
            }
            if (current.isNotEmpty()) current.append(' ')
            current.append(w)
        }
        if (current.isNotEmpty()) chunks.add(current.toString())
        return chunks.ifEmpty { listOf(text) }
    }
}

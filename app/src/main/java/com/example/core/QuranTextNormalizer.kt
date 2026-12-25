package com.example.core

/**
 * Builds the hidden `text_search` column by removing Arabic diacritics/tashkeel
 * and unifying Persian/Arabic character variants (ي/ى->ی, ك->ک, hamza forms).
 * Never display normalized output to the user.
 */
object QuranTextNormalizer {
    private val diacriticsRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")

    fun normalizeForSearch(raw: String): String {
        val stripped = diacriticsRegex.replace(raw, "")
        val sb = StringBuilder(stripped.length)
        for (ch in stripped) {
            when (ch) {
                '\u064A', '\u0649', '\u0626', '\u06CC', '\u06CD' -> sb.append('ی') // ي ى ئ ی ۍ -> ی
                '\u0643', '\u06A9' -> sb.append('ک') // ك ک -> ک
                '\u0622', '\u0623', '\u0625', '\u0671' -> sb.append('ا') // آ أ إ ٱ -> ا
                '\u0624' -> sb.append('و') // ؤ -> و
                '\u0629', '\u06C0' -> sb.append('ه') // ة ۀ -> ه
                else -> sb.append(ch)
            }
        }
        return sb.toString().trim().replace(Regex("\\s+"), " ")
    }
}

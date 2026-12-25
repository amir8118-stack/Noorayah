package com.example.core

data class SurahMeta(
    val number: Int,
    val nameFa: String,
    val ayahCount: Int,
    val isMeccan: Boolean
)

/**
 * Canonical 114 Surah metadata (Hafs 'an 'Asim Kufi numbering — exact total 6,236 ayahs).
 * Also computes global ayah IDs (1..6236), juz, and Basmalah rules (all except Surah 1 & 9).
 */
object QuranMetadata {
    const val TOTAL_SURAHS = 114
    const val TOTAL_AYAHS = 6236

    val surahs: List<SurahMeta> = listOf(
        SurahMeta(1, "فاتحه", 7, true),
        SurahMeta(2, "بقره", 286, false),
        SurahMeta(3, "آل عمران", 200, false),
        SurahMeta(4, "نساء", 176, false),
        SurahMeta(5, "مائده", 120, false),
        SurahMeta(6, "انعام", 165, true),
        SurahMeta(7, "اعراف", 206, true),
        SurahMeta(8, "انفال", 75, false),
        SurahMeta(9, "توبه", 129, false),
        SurahMeta(10, "یونس", 109, true),
        SurahMeta(11, "هود", 123, true),
        SurahMeta(12, "یوسف", 111, true),
        SurahMeta(13, "رعد", 43, false),
        SurahMeta(14, "ابراهیم", 52, true),
        SurahMeta(15, "حجر", 99, true),
        SurahMeta(16, "نحل", 128, true),
        SurahMeta(17, "اسراء", 111, true),
        SurahMeta(18, "کهف", 110, true),
        SurahMeta(19, "مریم", 98, true),
        SurahMeta(20, "طه", 135, true),
        SurahMeta(21, "انبیاء", 112, true),
        SurahMeta(22, "حج", 78, false),
        SurahMeta(23, "مؤمنون", 118, true),
        SurahMeta(24, "نور", 64, false),
        SurahMeta(25, "فرقان", 77, true),
        SurahMeta(26, "شعراء", 227, true),
        SurahMeta(27, "نمل", 93, true),
        SurahMeta(28, "قصص", 88, true),
        SurahMeta(29, "عنکبوت", 69, true),
        SurahMeta(30, "روم", 60, true),
        SurahMeta(31, "لقمان", 34, true),
        SurahMeta(32, "سجده", 30, true),
        SurahMeta(33, "احزاب", 73, false),
        SurahMeta(34, "سبأ", 54, true),
        SurahMeta(35, "فاطر", 45, true),
        SurahMeta(36, "یس", 83, true),
        SurahMeta(37, "صافات", 182, true),
        SurahMeta(38, "ص", 88, true),
        SurahMeta(39, "زمر", 75, true),
        SurahMeta(40, "غافر", 85, true),
        SurahMeta(41, "فصلت", 54, true),
        SurahMeta(42, "شوری", 53, true),
        SurahMeta(43, "زخرف", 89, true),
        SurahMeta(44, "دخان", 59, true),
        SurahMeta(45, "جاثیه", 37, true),
        SurahMeta(46, "احقاف", 35, true),
        SurahMeta(47, "محمد", 38, false),
        SurahMeta(48, "فتح", 29, false),
        SurahMeta(49, "حجرات", 18, false),
        SurahMeta(50, "ق", 45, true),
        SurahMeta(51, "ذاریات", 60, true),
        SurahMeta(52, "طور", 49, true),
        SurahMeta(53, "نجم", 62, true),
        SurahMeta(54, "قمر", 55, true),
        SurahMeta(55, "الرحمن", 78, false),
        SurahMeta(56, "واقعه", 96, true),
        SurahMeta(57, "حدید", 29, false),
        SurahMeta(58, "مجادله", 22, false),
        SurahMeta(59, "حشر", 24, false),
        SurahMeta(60, "ممتحنه", 13, false),
        SurahMeta(61, "صف", 14, false),
        SurahMeta(62, "جمعه", 11, false),
        SurahMeta(63, "منافقون", 11, false),
        SurahMeta(64, "تغابن", 18, false),
        SurahMeta(65, "طلاق", 12, false),
        SurahMeta(66, "تحریم", 12, false),
        SurahMeta(67, "ملک", 30, true),
        SurahMeta(68, "قلم", 52, true),
        SurahMeta(69, "حاقه", 52, true),
        SurahMeta(70, "معارج", 44, true),
        SurahMeta(71, "نوح", 28, true),
        SurahMeta(72, "جن", 28, true),
        SurahMeta(73, "مزمل", 20, true),
        SurahMeta(74, "مدثر", 56, true),
        SurahMeta(75, "قیامت", 40, true),
        SurahMeta(76, "انسان", 31, false),
        SurahMeta(77, "مرسلات", 50, true),
        SurahMeta(78, "نبأ", 40, true),
        SurahMeta(79, "نازعات", 46, true),
        SurahMeta(80, "عبس", 42, true),
        SurahMeta(81, "تکویر", 29, true),
        SurahMeta(82, "انفطار", 19, true),
        SurahMeta(83, "مطففین", 36, true),
        SurahMeta(84, "انشقاق", 25, true),
        SurahMeta(85, "بروج", 22, true),
        SurahMeta(86, "طارق", 17, true),
        SurahMeta(87, "اعلی", 19, true),
        SurahMeta(88, "غاشیه", 26, true),
        SurahMeta(89, "فجر", 30, true),
        SurahMeta(90, "بلد", 20, true),
        SurahMeta(91, "شمس", 15, true),
        SurahMeta(92, "لیل", 21, true),
        SurahMeta(93, "ضحی", 11, true),
        SurahMeta(94, "شرح", 8, true),
        SurahMeta(95, "تین", 8, true),
        SurahMeta(96, "علق", 19, true),
        SurahMeta(97, "قدر", 5, true),
        SurahMeta(98, "بینه", 8, false),
        SurahMeta(99, "زلزله", 8, false),
        SurahMeta(100, "عادیات", 11, true),
        SurahMeta(101, "قارعه", 11, true),
        SurahMeta(102, "تکاثر", 8, true),
        SurahMeta(103, "عصر", 3, true),
        SurahMeta(104, "همزه", 9, true),
        SurahMeta(105, "فیل", 5, true),
        SurahMeta(106, "قریش", 4, true),
        SurahMeta(107, "ماعون", 7, true),
        SurahMeta(108, "کوثر", 3, true),
        SurahMeta(109, "کافرون", 6, true),
        SurahMeta(110, "نصر", 3, false),
        SurahMeta(111, "مسد", 5, true),
        SurahMeta(112, "اخلاص", 4, true),
        SurahMeta(113, "فلق", 5, true),
        SurahMeta(114, "ناس", 6, true)
    )

    // Precomputed global ayah start IDs (1-indexed) for each surah
    private val surahStartGlobalIds: IntArray = IntArray(TOTAL_SURAHS + 1).also { starts ->
        var acc = 1
        for (meta in surahs) {
            starts[meta.number] = acc
            acc += meta.ayahCount
        }
    }

    // Standard 30 Juz starting global ayah IDs
    private val juzStartGlobalIds = intArrayOf(
        1, 149, 260, 386, 517, 641, 751, 900, 1042, 1201,
        1328, 1479, 1649, 1803, 2030, 2215, 2484, 2674, 2876, 3215,
        3386, 3564, 3733, 4090, 4265, 4511, 4706, 5105, 5242, 5673
    )

    fun surahByNumber(number: Int): SurahMeta =
        surahs.getOrNull(number - 1) ?: surahs.first()

    fun globalAyahId(surahNumber: Int, ayahNumber: Int): Int {
        val safeSurah = surahNumber.coerceIn(1, TOTAL_SURAHS)
        val meta = surahByNumber(safeSurah)
        val safeAyah = ayahNumber.coerceIn(1, meta.ayahCount)
        return surahStartGlobalIds[safeSurah] + safeAyah - 1
    }

    fun firstGlobalIdOfSurah(surahNumber: Int): Int =
        surahStartGlobalIds[surahNumber.coerceIn(1, TOTAL_SURAHS)]

    /** Returns Pair(surahNumber, ayahNumber) for a global ayah ID in 1..6236. */
    fun fromGlobalAyahId(globalId: Int): Pair<Int, Int> {
        val id = globalId.coerceIn(1, TOTAL_AYAHS)
        var acc = 0
        for (meta in surahs) {
            if (id <= acc + meta.ayahCount) {
                return meta.number to (id - acc)
            }
            acc += meta.ayahCount
        }
        return TOTAL_SURAHS to 6
    }

    fun juzForGlobalId(globalId: Int): Int {
        val id = globalId.coerceIn(1, TOTAL_AYAHS)
        for (i in juzStartGlobalIds.indices.reversed()) {
            if (id >= juzStartGlobalIds[i]) return i + 1
        }
        return 1
    }

    /** Approximate Madinah Mushaf page (1..604) when real page metadata isn't yet imported. */
    fun approxPageForGlobalId(globalId: Int): Int {
        val id = globalId.coerceIn(1, TOTAL_AYAHS)
        return (((id - 1) * 604L) / TOTAL_AYAHS).toInt() + 1
    }

    /** Section 7: Basmalah managed separately except Surah 1 (part of ayah 1) & Surah 9 (none). */
    fun needsSeparateBasmalah(surahNumber: Int, ayahNumber: Int): Boolean {
        return ayahNumber == 1 && surahNumber != 1 && surahNumber != 9
    }

    /** Wraps 6236 -> 1 for Khatma progression. */
    fun nextGlobalAyahId(currentGlobalId: Int): Int {
        return if (currentGlobalId >= TOTAL_AYAHS) 1 else currentGlobalId + 1
    }
}

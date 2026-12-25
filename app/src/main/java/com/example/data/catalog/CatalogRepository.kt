package com.example.data.catalog

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class ReciterCatalogItem(
    val id: String,
    val name: String,
    val style: String,
    val bitrateKbps: Int,
    val totalSizeBytes: Long,
    val pathPattern: String,
    val bismillahPath: String,
    val manifestPath: String
)

data class TextTranslationCatalogItem(
    val id: String,
    val name: String,
    val type: String,
    val version: Int,
    val sizeBytes: Long,
    val sha256: String,
    val downloadPath: String
)

data class NoorAyahCatalog(
    val schemaVersion: Int,
    val contentVersion: Int,
    val minAppVersion: Int,
    val baseUrl: String,
    val reciters: List<ReciterCatalogItem>,
    val audioTranslations: List<ReciterCatalogItem>,
    val textTranslations: List<TextTranslationCatalogItem>
)

class CatalogRepository(private val context: Context) {

    suspend fun loadBundledCatalog(): NoorAyahCatalog = withContext(Dispatchers.IO) {
        val raw = context.assets.open("catalog.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        parseCatalogJson(raw)
    }

    fun parseCatalogJson(rawJson: String): NoorAyahCatalog {
        val root = JSONObject(rawJson)
        val reciters = mutableListOf<ReciterCatalogItem>()
        val reciterArr = root.optJSONArray("reciters")
        if (reciterArr != null) {
            for (i in 0 until reciterArr.length()) {
                val obj = reciterArr.getJSONObject(i)
                reciters.add(
                    ReciterCatalogItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        style = obj.optString("style", "ترتیل"),
                        bitrateKbps = obj.optInt("bitrate_kbps", 64),
                        totalSizeBytes = obj.optLong("total_size_bytes", 0L),
                        pathPattern = obj.optString("path_pattern", ""),
                        bismillahPath = obj.optString("bismillah_path", ""),
                        manifestPath = obj.optString("manifest_path", "")
                    )
                )
            }
        }

        val audioTr = mutableListOf<ReciterCatalogItem>()
        val audioArr = root.optJSONArray("audio_translations")
        if (audioArr != null) {
            for (i in 0 until audioArr.length()) {
                val obj = audioArr.getJSONObject(i)
                audioTr.add(
                    ReciterCatalogItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        style = obj.optString("style", "گویا"),
                        bitrateKbps = obj.optInt("bitrate_kbps", 48),
                        totalSizeBytes = obj.optLong("total_size_bytes", 0L),
                        pathPattern = obj.optString("path_pattern", ""),
                        bismillahPath = obj.optString("bismillah_path", ""),
                        manifestPath = obj.optString("manifest_path", "")
                    )
                )
            }
        }

        val textTr = mutableListOf<TextTranslationCatalogItem>()
        val textArr = root.optJSONArray("text_translations")
        if (textArr != null) {
            for (i in 0 until textArr.length()) {
                val obj = textArr.getJSONObject(i)
                textTr.add(
                    TextTranslationCatalogItem(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        type = obj.optString("type", "translation"),
                        version = obj.optInt("version", 1),
                        sizeBytes = obj.optLong("size_bytes", 0L),
                        sha256 = obj.optString("sha256", ""),
                        downloadPath = obj.optString("download_path", "")
                    )
                )
            }
        }

        return NoorAyahCatalog(
            schemaVersion = root.optInt("schema_version", 1),
            contentVersion = root.optInt("content_version", 1),
            minAppVersion = root.optInt("min_app_version", 1),
            baseUrl = root.optString("base_url", ""),
            reciters = reciters,
            audioTranslations = audioTr,
            textTranslations = textTr
        )
    }

    /** Storage accounting matching Section 8: user downloads in filesDir vs stream LRU cache (200MB cap). */
    fun downloadsDirSizeBytes(): Long = dirSize(java.io.File(context.filesDir, "downloads"))
    fun streamCacheSizeBytes(): Long = dirSize(java.io.File(context.cacheDir, "audio_stream"))

    fun clearDownloads(): Boolean = java.io.File(context.filesDir, "downloads").deleteRecursively()
    fun clearStreamCache(): Boolean = java.io.File(context.cacheDir, "audio_stream").deleteRecursively()

    private fun dirSize(dir: java.io.File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

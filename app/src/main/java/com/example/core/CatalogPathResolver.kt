package com.example.core

import java.net.URI
import java.security.MessageDigest

/**
 * Safely expands `{surah:03d}` and `{ayah:03d}` placeholders in catalog paths
 * and validates HTTPS-only URLs without path traversal (`..`) or host escapes.
 */
object CatalogPathResolver {
    private val placeholderRegex = Regex("\\{(surah|ayah)(?::0(\\d+)d)?\\}")

    fun expandPattern(pattern: String, surah: Int, ayah: Int): String {
        return placeholderRegex.replace(pattern) { match ->
            val key = match.groupValues[1]
            val width = match.groupValues[2].toIntOrNull() ?: 0
            val value = if (key == "surah") surah else ayah
            if (width > 0) value.toString().padStart(width, '0') else value.toString()
        }
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank()) return false
        if (path.contains("..") || path.contains("\\") || path.startsWith("/")) return false
        if (path.contains("://")) return false
        return true
    }

    fun resolveSafeHttpsUrl(baseUrl: String, relativePath: String): String? {
        if (!isSafeRelativePath(relativePath)) return null
        return runCatching {
            val baseUri = URI(baseUrl.trim())
            if (baseUri.scheme?.lowercase() != "https") return null
            val baseHost = baseUri.host ?: return null
            val normalizedBase = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
            val resolved = URI(normalizedBase).resolve(relativePath).normalize()
            if (resolved.scheme?.lowercase() != "https") return null
            if (resolved.host != baseHost) return null
            val rawPath = resolved.path ?: return null
            if (rawPath.contains("..")) return null
            resolved.toString()
        }.getOrNull()
    }
}

object Sha256Util {
    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verify(bytes: ByteArray, expectedHex: String): Boolean {
        if (expectedHex.isBlank()) return false
        return sha256Hex(bytes).equals(expectedHex.trim(), ignoreCase = true)
    }
}

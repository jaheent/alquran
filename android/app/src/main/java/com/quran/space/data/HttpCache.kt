package com.quran.space.data

import java.io.File
import java.io.FilterInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.DigestInputStream
import java.security.MessageDigest
import java.util.zip.GZIPInputStream

internal object HttpCache {
    fun get(urlStr: String, readTimeoutMs: Int = 30_000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = readTimeoutMs
            setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
        }
        return try {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Downloads a gzip-compressed payload and atomically writes the decompressed bytes to [dest].
     * When [expectedSha256] is provided, hashes the compressed stream in one pass via
     * [DigestInputStream] and discards [dest].tmp on mismatch.
     */
    fun downloadGzipToFile(
        urlStr: String,
        dest: File,
        minBytes: Long = 100L,
        readTimeoutMs: Int = 45_000,
        expectedSha256: String? = null,
        onProgress: ((downloaded: Long, total: Long) -> Unit)? = null,
    ): Boolean {
        dest.parentFile?.mkdirs()
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = readTimeoutMs
                setRequestProperty("User-Agent", "AlQuranAndroid/1.0")
            }
            val totalBytes = conn.contentLengthLong
            val digest = expectedSha256?.let { MessageDigest.getInstance("SHA-256") }
            var downloaded = 0L
            var lastReportAt = 0L
            val countingStream = object : FilterInputStream(conn.inputStream) {
                override fun read(b: ByteArray, off: Int, len: Int): Int {
                    val n = super.read(b, off, len)
                    if (n > 0) {
                        downloaded += n
                        if (onProgress != null && (downloaded - lastReportAt >= 65_536L || (totalBytes > 0L && downloaded >= totalBytes))) {
                            lastReportAt = downloaded
                            onProgress(downloaded, totalBytes)
                        }
                    }
                    return n
                }
            }
            val hashedStream: InputStream = if (digest != null) DigestInputStream(countingStream, digest) else countingStream
            hashedStream.use { raw ->
                GZIPInputStream(raw).use { gz ->
                    tmp.outputStream().use { out -> gz.copyTo(out) }
                }
            }
            onProgress?.invoke(downloaded, totalBytes)
            if (digest != null) {
                val actualHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (!actualHex.equals(expectedSha256, ignoreCase = true)) {
                    tmp.delete()
                    return false
                }
            }
            if (tmp.length() >= minBytes && tmp.renameTo(dest)) {
                true
            } else {
                tmp.delete()
                false
            }
        } catch (_: Throwable) {
            tmp.delete()
            false
        } finally {
            conn?.disconnect()
        }
    }

    fun readOrFetch(
        cacheFile: File,
        urlStr: String,
        forceRefresh: Boolean,
        minBytes: Long = 100L,
        readTimeoutMs: Int = 30_000,
    ): String? = runCatching {
        if (!forceRefresh && cacheFile.exists() && cacheFile.length() > minBytes) {
            cacheFile.readText(Charsets.UTF_8)
        } else {
            val fetched = get(urlStr, readTimeoutMs = readTimeoutMs)
            cacheFile.parentFile?.mkdirs()
            val tmp = File(cacheFile.parentFile, "${cacheFile.name}.tmp")
            tmp.writeText(fetched, Charsets.UTF_8)
            if (!tmp.renameTo(cacheFile)) tmp.delete()
            fetched
        }
    }.getOrNull()
}

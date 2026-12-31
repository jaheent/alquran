package com.quran.space.data

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

internal object HttpCache {
    fun get(urlStr: String, readTimeoutMs: Int = 30_000): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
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

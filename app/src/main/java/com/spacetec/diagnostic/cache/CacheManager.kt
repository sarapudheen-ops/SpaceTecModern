package com.spacetec.diagnostic.cache

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

@Singleton
class CacheManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    enum class TrimLevel {
        MODERATE,
        CRITICAL
    }

    private val cacheDir = context.cacheDir
    private val memoryCache = mutableMapOf<String, Any>()

    fun initialize() {
        Timber.d("CacheManager initialized with cache dir: ${cacheDir.absolutePath}")
    }

    fun clearMemoryCache() {
        memoryCache.clear()
        Timber.d("Memory cache cleared")
    }

    fun trimMemoryCache(level: TrimLevel) {
        when (level) {
            TrimLevel.MODERATE -> {
                // Remove half of the cache entries
                val entriesToRemove = memoryCache.size / 2
                memoryCache.entries.take(entriesToRemove).forEach {
                    memoryCache.remove(it.key)
                }
            }
            TrimLevel.CRITICAL -> {
                // Remove 75% of cache entries
                val entriesToRemove = (memoryCache.size * 0.75).toInt()
                memoryCache.entries.take(entriesToRemove).forEach {
                    memoryCache.remove(it.key)
                }
            }
        }
        Timber.d("Memory cache trimmed at level: $level")
    }

    suspend fun clearDiskCache() = withContext(Dispatchers.IO) {
        try {
            deleteRecursive(cacheDir)
            Timber.d("Disk cache cleared")
        } catch (e: Exception) {
            Timber.e(e, "Failed to clear disk cache")
        }
    }

    private fun deleteRecursive(fileOrDirectory: File) {
        if (fileOrDirectory.isDirectory) {
            fileOrDirectory.listFiles()?.forEach { child ->
                deleteRecursive(child)
            }
        }
        fileOrDirectory.delete()
    }

    fun put(key: String, value: Any) {
        memoryCache[key] = value
    }

    @Suppress("UNCHECKED_CAST")
    fun <T> get(key: String): T? {
        return memoryCache[key] as? T
    }

    fun remove(key: String) {
        memoryCache.remove(key)
    }

    fun contains(key: String): Boolean {
        return memoryCache.containsKey(key)
    }
}

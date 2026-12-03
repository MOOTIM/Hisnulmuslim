package com.hisnulmuslim.app.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Three-level, stale-while-revalidate repository:
 *
 *  1. memory  - parsed objects, so reopening a chapter is instant (no disk, no JSON)
 *  2. disk    - the raw JSON, so everything opened (or prefetched) once works offline
 *  3. network - only when nothing is cached, on a forced refresh, or silently in the
 *               background when a cached file is older than [STALE_AFTER_MS]
 *
 * The book's text hardly ever changes, so the user never waits on the network for content
 * they've seen before.
 */
class HisnRepository(context: Context) {
    private val dir = File(context.filesDir, "hisn_cache").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val indexMem = ConcurrentHashMap<ContentLanguage, List<Chapter>>()
    private val chapterMem = ConcurrentHashMap<String, ChapterContent>()
    private val locks = ConcurrentHashMap<String, Mutex>()
    private val refreshing = ConcurrentHashMap.newKeySet<String>()

    private fun indexKey(lang: ContentLanguage) = "index_${lang.code}"
    private fun chapterKey(lang: ContentLanguage, id: Int) = "${lang.code}_$id"
    private fun fileFor(key: String) = File(dir, "$key.json")

    // ---- synchronous peeks, used to skip the loading state entirely --------------------------

    fun peekChapters(lang: ContentLanguage): List<Chapter>? = indexMem[lang]
    fun peekChapter(lang: ContentLanguage, id: Int): ChapterContent? = chapterMem[chapterKey(lang, id)]

    private fun isCached(lang: ContentLanguage, id: Int): Boolean {
        val key = chapterKey(lang, id)
        return chapterMem.containsKey(key) || fileFor(key).exists()
    }

    // ---- loading ------------------------------------------------------------------------------

    suspend fun chapters(lang: ContentLanguage, forceRefresh: Boolean = false): List<Chapter> =
        load(
            key = indexKey(lang),
            path = HisnApi.indexPath(lang),
            force = forceRefresh,
            memGet = { indexMem[lang] },
            memPut = { indexMem[lang] = it },
            parse = { HisnApi.parseIndex(it) },
        )

    suspend fun chapter(lang: ContentLanguage, id: Int, forceRefresh: Boolean = false): ChapterContent {
        val key = chapterKey(lang, id)
        return load(
            key = key,
            path = HisnApi.chapterPath(lang, id),
            force = forceRefresh,
            memGet = { chapterMem[key] },
            memPut = { chapterMem[key] = it },
            parse = { HisnApi.parseChapter(id, it) },
        )
    }

    /**
     * Quietly downloads every chapter so the whole book works offline and opens instantly.
     * Two requests at a time, and it gives up after three failures in a row (e.g. no network)
     * rather than burning battery on timeouts.
     */
    suspend fun prefetch(lang: ContentLanguage, ids: List<Int>, onProgress: (done: Int, total: Int) -> Unit) {
        val total = ids.size
        val missing = ids.filterNot { isCached(lang, it) }
        val done = AtomicInteger(total - missing.size)
        onProgress(done.get(), total)
        if (missing.isEmpty()) return

        val failures = AtomicInteger(0)
        val gate = Semaphore(2)
        coroutineScope {
            missing.map { id ->
                async(Dispatchers.IO) {
                    gate.withPermit {
                        if (failures.get() >= 3) return@withPermit
                        try {
                            chapter(lang, id)
                            failures.set(0)
                            onProgress(done.incrementAndGet(), total)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failures.incrementAndGet()
                        }
                        Unit
                    }
                }
            }.awaitAll()
        }
    }

    private suspend fun <T : Any> load(
        key: String,
        path: String,
        force: Boolean,
        memGet: () -> T?,
        memPut: (T) -> Unit,
        parse: (String) -> T,
    ): T {
        if (!force) memGet()?.let { return it }

        val mutex = locks.getOrPut(key) { Mutex() }
        return mutex.withLock {
            // Another caller (e.g. the prefetcher) may have finished while we waited for the lock.
            if (!force) memGet()?.let { return@withLock it }

            withContext(Dispatchers.IO) {
                val file = fileFor(key)

                if (!force && file.exists()) {
                    val cached = runCatching { parse(file.readText()) }.getOrNull()
                    if (cached != null) {
                        memPut(cached)
                        if (isStale(file)) refreshInBackground(key, path, file, memPut, parse)
                        return@withContext cached
                    }
                }

                try {
                    val fresh = fetchAndStore(path, file, parse)
                    memPut(fresh)
                    fresh
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Forced refresh failed (offline?) - fall back to whatever we have on disk.
                    val fallback = if (file.exists()) runCatching { parse(file.readText()) }.getOrNull() else null
                    if (fallback != null) {
                        memPut(fallback)
                        fallback
                    } else {
                        throw e
                    }
                }
            }
        }
    }

    private suspend fun <T> fetchAndStore(path: String, file: File, parse: (String) -> T): T {
        val body = HisnApi.get(path)
        val parsed = parse(body) // validate before it ever touches the cache
        val tmp = File(file.parentFile, "${file.name}.${System.nanoTime()}.tmp")
        tmp.writeText(body)
        if (!tmp.renameTo(file)) tmp.delete()
        return parsed
    }

    private fun <T : Any> refreshInBackground(
        key: String,
        path: String,
        file: File,
        memPut: (T) -> Unit,
        parse: (String) -> T,
    ) {
        if (!refreshing.add(key)) return
        scope.launch {
            try {
                memPut(fetchAndStore(path, file, parse))
            } catch (e: Exception) {
                // Silent: the cached copy keeps working.
            } finally {
                refreshing.remove(key)
            }
        }
    }

    private fun isStale(file: File) = System.currentTimeMillis() - file.lastModified() > STALE_AFTER_MS

    private companion object {
        const val STALE_AFTER_MS = 7L * 24 * 60 * 60 * 1000
    }
}

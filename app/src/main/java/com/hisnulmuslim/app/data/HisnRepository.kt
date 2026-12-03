package com.hisnulmuslim.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Cache-first repository. The book's text never changes, so every response is saved to disk
 * and served from there afterwards, which makes chapters you've opened once work offline.
 * A forced refresh tries the network first and falls back to the cache if it fails.
 */
class HisnRepository(context: Context) {
    private val dir = File(context.filesDir, "hisn_cache").apply { mkdirs() }

    suspend fun chapters(lang: ContentLanguage, forceRefresh: Boolean = false): List<Chapter> =
        load("index_${lang.code}.json", HisnApi.indexPath(lang), forceRefresh) { HisnApi.parseIndex(it) }

    suspend fun chapter(lang: ContentLanguage, id: Int, forceRefresh: Boolean = false): ChapterContent =
        load("${lang.code}_$id.json", HisnApi.chapterPath(lang, id), forceRefresh) { HisnApi.parseChapter(id, it) }

    private suspend fun <T> load(
        fileName: String,
        path: String,
        forceRefresh: Boolean,
        parse: (String) -> T,
    ): T = withContext(Dispatchers.IO) {
        val file = File(dir, fileName)

        if (!forceRefresh && file.exists()) {
            val cached = runCatching { parse(file.readText()) }.getOrNull()
            if (cached != null) return@withContext cached
        }

        try {
            val body = HisnApi.get(path)
            val parsed = parse(body) // validate before caching
            val tmp = File(dir, "$fileName.tmp")
            tmp.writeText(body)
            tmp.renameTo(file)
            parsed
        } catch (e: Exception) {
            if (file.exists()) parse(file.readText()) else throw e
        }
    }
}

package com.hisnulmuslim.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpStatusException(val code: Int) : IOException("HTTP $code")

/**
 * Thin client for the public hisnmuslim.com JSON API (no key required).
 *
 *   Index:   https://www.hisnmuslim.com/api/{lang}/husn_{lang}.json   -> { "<Language>": [ {ID, TITLE, AUDIO_URL, TEXT} ] }
 *   Chapter: https://www.hisnmuslim.com/api/{lang}/{id}.json          -> { "<Chapter title>": [ {ID, ARABIC_TEXT, LANGUAGE_ARABIC_TRANSLATED_TEXT, TRANSLATED_TEXT, REPEAT, AUDIO} ] }
 */
object HisnApi {
    private const val HOST = "www.hisnmuslim.com"

    // Compiled once; building a Regex per string made parsing a whole chapter needlessly slow.
    private val SPACES = Regex("[ \\t\\u00A0]+")
    private val BLANK_LINES = Regex("\\n\\s*\\n+")

    private fun path(lang: ContentLanguage, file: String) = "/api/${lang.code}/$file"

    fun indexPath(lang: ContentLanguage) = path(lang, "husn_${lang.code}.json")
    fun chapterPath(lang: ContentLanguage, id: Int) = path(lang, "$id.json")

    /** Fetches over https. Only a connection-level failure falls back to http, never an HTTP error. */
    suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        try {
            request("https://$HOST$path")
        } catch (e: HttpStatusException) {
            throw e
        } catch (e: IOException) {
            request("http://$HOST$path")
        }
    }

    private fun request(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 15_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Hisnulmuslim-Android/2.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw HttpStatusException(code)
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun parseIndex(json: String): List<Chapter> {
        val (_, arr) = firstArray(json)
        val out = ArrayList<Chapter>(arr.length())
        val seen = HashSet<Int>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optInt("ID")
            if (id <= 0 || !seen.add(id)) continue
            out += Chapter(
                id = id,
                title = o.optString("TITLE").clean().capitalizeFirst(),
                audioUrl = o.optString("AUDIO_URL").trim(),
            )
        }
        return out
    }

    fun parseChapter(chapterId: Int, json: String): ChapterContent {
        val (title, arr) = firstArray(json)
        val out = ArrayList<Dhikr>(arr.length())
        val seen = HashSet<Int>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val id = o.optInt("ID", i + 1)
            if (!seen.add(id)) continue
            out += Dhikr(
                id = id,
                arabic = o.optString("ARABIC_TEXT").clean(),
                instruction = o.optString("LANGUAGE_ARABIC_TRANSLATED_TEXT").clean(),
                translation = o.optString("TRANSLATED_TEXT").clean(),
                repeat = o.optInt("REPEAT", 1).coerceAtLeast(1),
                audioUrl = o.optString("AUDIO").trim(),
            )
        }
        return ChapterContent(chapterId, title.clean().capitalizeFirst(), out)
    }

    /** Every API file is an object with a single key (language or chapter title) holding an array. */
    private fun firstArray(json: String): Pair<String, JSONArray> {
        val root = JSONObject(json.trimStart('﻿'))
        val keys = root.keys()
        if (!keys.hasNext()) throw IOException("Empty response")
        val key = keys.next()
        return key to root.getJSONArray(key)
    }

    private fun String.clean(): String =
        replace("\r", "")
            .replace(SPACES, " ")
            .replace(BLANK_LINES, "\n")
            .trim()
            .let { if (it == "null") "" else it }

    private fun String.capitalizeFirst(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

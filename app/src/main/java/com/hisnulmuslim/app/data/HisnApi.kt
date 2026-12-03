package com.hisnulmuslim.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Thin client for the public hisnmuslim.com JSON API (no key required).
 *
 *   Index:   https://www.hisnmuslim.com/api/{lang}/husn_{lang}.json   -> { "<Language>": [ {ID, TITLE, AUDIO_URL, TEXT} ] }
 *   Chapter: https://www.hisnmuslim.com/api/{lang}/{id}.json          -> { "<Chapter title>": [ {ID, ARABIC_TEXT, LANGUAGE_ARABIC_TRANSLATED_TEXT, TRANSLATED_TEXT, REPEAT, AUDIO} ] }
 */
object HisnApi {
    private const val HOST = "www.hisnmuslim.com"

    private fun path(lang: ContentLanguage, file: String) = "/api/${lang.code}/$file"

    fun indexPath(lang: ContentLanguage) = path(lang, "husn_${lang.code}.json")
    fun chapterPath(lang: ContentLanguage, id: Int) = path(lang, "$id.json")

    /** Fetches over https, falling back to http if the secure request fails. */
    suspend fun get(path: String): String = withContext(Dispatchers.IO) {
        try {
            request("https://$HOST$path")
        } catch (e: IOException) {
            request("http://$HOST$path")
        }
    }

    private fun request(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 20_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Hisnulmuslim-Android/1.0")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    fun parseIndex(json: String): List<Chapter> {
        val (_, arr) = firstArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Chapter(
                id = o.optInt("ID"),
                title = o.optString("TITLE").clean().capitalizeFirst(),
                audioUrl = o.optString("AUDIO_URL").trim(),
            )
        }.filter { it.id > 0 }.distinctBy { it.id }
    }

    fun parseChapter(chapterId: Int, json: String): ChapterContent {
        val (title, arr) = firstArray(json)
        val items = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Dhikr(
                id = o.optInt("ID", i + 1),
                arabic = o.optString("ARABIC_TEXT").clean(),
                instruction = o.optString("LANGUAGE_ARABIC_TRANSLATED_TEXT").clean(),
                translation = o.optString("TRANSLATED_TEXT").clean(),
                repeat = o.optInt("REPEAT", 1).coerceAtLeast(1),
                audioUrl = o.optString("AUDIO").trim(),
            )
        }.distinctBy { it.id }
        return ChapterContent(chapterId, title.clean().capitalizeFirst(), items)
    }

    /** Every API file is an object with a single key (language or chapter title) holding an array. */
    private fun firstArray(json: String): Pair<String, org.json.JSONArray> {
        val root = JSONObject(json.trimStart('﻿'))
        val keys = root.keys()
        if (!keys.hasNext()) throw IOException("Empty response")
        val key = keys.next()
        return key to root.getJSONArray(key)
    }

    private fun String.clean(): String =
        replace("\r", "")
            .replace(Regex("[ \\t\\u00A0]+"), " ")
            .replace(Regex("\\n\\s*\\n+"), "\n")
            .trim()
            .let { if (it == "null") "" else it }

    private fun String.capitalizeFirst(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
}

package com.hisnulmuslim.app.data

/** Languages the hisnmuslim.com API serves an index file for. */
enum class ContentLanguage(val code: String, val label: String) {
    EN("en", "English"),
    AR("ar", "العربية");

    companion object {
        fun fromCode(code: String?): ContentLanguage = entries.firstOrNull { it.code == code } ?: EN
    }
}

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** One chapter (bab) of the book, from the index file. */
data class Chapter(
    val id: Int,
    val title: String,
    val audioUrl: String,
) {
    /** Lower-cased once at parse time so searching 130+ rows never allocates. */
    val searchKey: String = title.lowercase()
}

/** A single remembrance / supplication inside a chapter. */
data class Dhikr(
    val id: Int,
    val arabic: String,
    /** Usually an instruction or transliteration ("Recite Ayat al-Kursi..."). */
    val instruction: String,
    val translation: String,
    val repeat: Int,
    val audioUrl: String,
)

data class ChapterContent(
    val chapterId: Int,
    val title: String,
    val items: List<Dhikr>,
)

/** How many chapters are saved on the device for offline reading. */
data class OfflineProgress(val done: Int = 0, val total: Int = 0)

/** Simple loading state shared by the screens. */
sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Ready<T>(val data: T) : Load<T>
    data class Failed(val message: String) : Load<Nothing>
}

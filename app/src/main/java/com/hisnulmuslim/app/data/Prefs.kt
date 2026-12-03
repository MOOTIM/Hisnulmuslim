package com.hisnulmuslim.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSettings(
    val language: ContentLanguage = ContentLanguage.EN,
    val favorites: Set<Int> = emptySet(),
    val arabicScale: Float = 1f,
    val showTranslation: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
)

/** Small SharedPreferences-backed settings store exposed as a StateFlow. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("hisn_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun update(transform: (UserSettings) -> UserSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        sp.edit()
            .putString(KEY_LANG, next.language.code)
            .putStringSet(KEY_FAVS, next.favorites.map { it.toString() }.toSet())
            .putFloat(KEY_SCALE, next.arabicScale)
            .putBoolean(KEY_TRANSLATION, next.showTranslation)
            .putString(KEY_THEME, next.themeMode.name)
            .apply()
    }

    private fun read() = UserSettings(
        language = ContentLanguage.fromCode(sp.getString(KEY_LANG, null)),
        favorites = sp.getStringSet(KEY_FAVS, emptySet()).orEmpty().mapNotNull { it.toIntOrNull() }.toSet(),
        arabicScale = sp.getFloat(KEY_SCALE, 1f),
        showTranslation = sp.getBoolean(KEY_TRANSLATION, true),
        themeMode = ThemeMode.entries.firstOrNull { it.name == sp.getString(KEY_THEME, null) } ?: ThemeMode.LIGHT,
    )

    private companion object {
        const val KEY_LANG = "language"
        const val KEY_FAVS = "favorites"
        const val KEY_SCALE = "arabic_scale"
        const val KEY_TRANSLATION = "show_translation"
        const val KEY_THEME = "theme_mode"
    }
}

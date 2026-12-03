package com.hisnulmuslim.app.ui

import com.hisnulmuslim.app.data.ContentLanguage

/** Interface text in the reading language, so the whole app switches with one setting. */
class Labels(lang: ContentLanguage) {
    private val ar = lang == ContentLanguage.AR
    private fun t(en: String, arabic: String) = if (ar) arabic else en

    val appName = t("Hisnul Muslim", "حصن المسلم")
    val subtitle = t("Remembrances and du'as from the Qur'an and Sunnah", "أذكار وأدعية من الكتاب والسنة")
    val search = t("Search chapters", "ابحث في الأبواب")
    val clear = t("Clear", "مسح")
    val all = t("All", "الكل")
    val favorites = t("Favorites", "المفضلة")
    val morningEvening = t("Morning & Evening", "أذكار الصباح والمساء")
    val beforeSleep = t("Before Sleep", "أذكار النوم")
    val noFavorites = t("No favorites yet. Tap the heart on any chapter to keep it here.", "لا توجد أبواب في المفضلة بعد. اضغط على القلب لإضافة باب.")
    val noResults = t("No matching chapters", "لا توجد نتائج")
    val errorTitle = t("Couldn't load", "تعذّر التحميل")
    val errorBody = t(
        "Check your internet connection and try again. Chapters you've opened before stay available offline.",
        "تحقق من اتصالك بالإنترنت وحاول مرة أخرى. الأبواب التي فتحتها سابقًا متاحة دون اتصال."
    )
    val retry = t("Retry", "إعادة المحاولة")
    val settings = t("Settings", "الإعدادات")
    val language = t("Language", "اللغة")
    val arabicSize = t("Arabic text size", "حجم الخط العربي")
    val showTranslation = t("Show translation", "إظهار الترجمة")
    val copied = t("Copied", "تم النسخ")
    val reset = t("Reset", "إعادة")
    val tapHint = t("Tap a card to count each recitation", "اضغط على البطاقة لعدّ كل ذكر")
    val allDone = t("All done. May Allah accept it from you.", "أتممت أذكار هذا الباب، تقبّل الله منك")
    val back = t("Back", "رجوع")
    val play = t("Play", "تشغيل")
    val pause = t("Pause", "إيقاف مؤقت")
    val copy = t("Copy", "نسخ")
    val share = t("Share", "مشاركة")
    val favorite = t("Favorite", "المفضلة")
    val audioError = t("Audio unavailable", "الصوت غير متاح")

    fun progress(done: Int, total: Int) = t("$done of $total completed", "$done من $total")
    fun times(n: Int) = t("×$n", "$n مرات")
}

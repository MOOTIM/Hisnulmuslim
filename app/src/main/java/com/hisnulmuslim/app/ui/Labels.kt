package com.hisnulmuslim.app.ui

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.hisnulmuslim.app.data.ContentLanguage

/** Interface text in the reading language, so the whole app switches with one setting. */
class Labels(lang: ContentLanguage) {
    private val ar = lang == ContentLanguage.AR
    private fun t(en: String, arabic: String) = if (ar) arabic else en

    /** Letter-spacing for small-caps kicker labels. Must be zero in Arabic or the letters detach. */
    val tracking: TextUnit = if (ar) 0.sp else 0.6.sp

    val appName = t("Hisnul Muslim", "حصن المسلم")
    val greeting = t("As-salamu alaykum", "السلام عليكم")
    val search = t("Search chapters", "ابحث في الأبواب")
    val clear = t("Clear", "مسح")
    val today = t("Today", "اليوم")
    val chapters = t("Chapters", "الأبواب")
    val all = t("All chapters", "كل الأبواب")
    val favorites = t("Favorites", "المفضلة")
    val collections = t("Collections", "مجموعات")
    val morningEvening = t("Morning &\nevening", "أذكار الصباح\nوالمساء")
    val beforeSleep = t("Before\nsleep", "أذكار\nالنوم")
    val wakingUp = t("Waking\nup", "عند\nالاستيقاظ")
    val upNext = t("UP NEXT", "التالي")
    val begin = t("Begin", "ابدأ")
    val continueLabel = t("Continue", "متابعة")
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
    val theme = t("Appearance", "المظهر")
    val themeAuto = t("Auto", "تلقائي")
    val themeDark = t("Dark", "داكن")
    val themeLight = t("Light", "فاتح")
    val arabicSize = t("Arabic text size", "حجم الخط العربي")
    val showTranslation = t("Show translation", "إظهار الترجمة")
    val copied = t("Copied", "تم النسخ")
    val reset = t("Reset", "إعادة")
    val nextDhikr = t("Next dhikr", "الذكر التالي")
    val finish = t("Finish", "إنهاء")
    val complete = t("Complete", "تم")
    val dialHint = t("Tap the orb, or turn it clockwise · swipe for the next", "اضغط على الدائرة أو أدِرها · اسحب للتالي")
    val allDone = t("All done. May Allah accept it from you.", "أتممت أذكار هذا الباب، تقبّل الله منك")
    val back = t("Back", "رجوع")
    val play = t("Play", "تشغيل")
    val pause = t("Pause", "إيقاف مؤقت")
    val copy = t("Copy", "نسخ")
    val share = t("Share", "مشاركة")
    val favorite = t("Favorite", "المفضلة")
    val audioError = t("Audio unavailable", "الصوت غير متاح")

    fun of(n: Int) = t("of $n", "من $n")
    fun times(n: Int) = t("×$n", "$n مرات")
    fun progress(done: Int, total: Int) = t("$done of $total completed", "$done من $total")
    fun position(i: Int, n: Int) = t("$i OF $n", "$i من $n")
    fun continueFrom(i: Int) = t("Continue from $i", "تابع من $i")
    fun offlineReady(done: Int, total: Int) = t("Saved offline · $done/$total", "محفوظ دون اتصال · $done/$total")
    fun saving(done: Int, total: Int) = t("Saving offline · $done/$total", "جارٍ الحفظ · $done/$total")
    fun timeOfDay(hour: Int) = when (hour) {
        in 4..11 -> t("MORNING", "الصباح")
        in 12..14 -> t("MIDDAY", "الظهيرة")
        in 15..18 -> t("EVENING", "المساء")
        else -> t("NIGHT", "الليل")
    }
}

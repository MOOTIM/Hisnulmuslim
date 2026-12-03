package com.hisnulmuslim.app.ui

import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.hisnulmuslim.app.data.ContentLanguage

/** Interface text in the reading language, so the whole app switches with one setting. */
class Labels(lang: ContentLanguage) {
    private val ar = lang == ContentLanguage.AR
    private fun t(en: String, arabic: String) = if (ar) arabic else en

    /** Letter-spacing for small-caps HUD labels. Must be zero in Arabic or the letters detach. */
    val tracking: TextUnit = if (ar) 0.sp else 2.sp

    val appName = t("Hisnul Muslim", "حصن المسلم")
    val kicker = t("FORTRESS OF THE MUSLIM", "الأذكار والأدعية")
    val subtitle = t("Remembrances and du'as from the Qur'an and Sunnah", "أذكار وأدعية من الكتاب والسنة")
    val search = t("Search chapters", "ابحث في الأبواب")
    val clear = t("Clear", "مسح")
    val all = t("All", "الكل")
    val favorites = t("Favorites", "المفضلة")
    val morningEvening = t("Morning & Evening", "أذكار الصباح والمساء")
    val beforeSleep = t("Before Sleep", "أذكار النوم")
    val now = t("NOW", "الآن")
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
    val session = t("SESSION", "الجلسة")
    val tapHint = t("Tap a dhikr to open it on its own page. Tap its small dial to count here.", "اضغط على الذكر لفتحه في صفحة خاصة، وعلى القرص الصغير للعدّ هنا.")
    val focusHint = t("Tap or rotate the dial", "اضغط أو أدِر القرص")
    val focus = t("Focus mode", "وضع التركيز")
    val close = t("Close", "إغلاق")
    val next = t("Next", "التالي")
    val previous = t("Previous", "السابق")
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
    fun offlineReady(done: Int, total: Int) = t("OFFLINE READY · $done/$total", "جاهز دون اتصال · $done/$total")
    fun saving(done: Int, total: Int) = t("SAVING OFFLINE · $done/$total", "جارٍ الحفظ · $done/$total")
}

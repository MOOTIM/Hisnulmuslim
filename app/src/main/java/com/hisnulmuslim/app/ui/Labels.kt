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

    val isArabic = ar

    // ---- tabs ----
    val tabHome = t("Home", "الرئيسية")
    val tabPrayer = t("Prayer", "الصلاة")
    val tabTasbih = t("Tasbih", "المسبحة")
    val tabQibla = t("Qibla", "القبلة")

    // ---- prayer times ----
    val prayerTimes = t("PRAYER TIMES", "مواقيت الصلاة")
    val nextPrayer = t("NEXT PRAYER", "الصلاة القادمة")
    fun prayerName(p: com.hisnulmuslim.app.prayer.PrayerName) = when (p) {
        com.hisnulmuslim.app.prayer.PrayerName.FAJR -> t("Fajr", "الفجر")
        com.hisnulmuslim.app.prayer.PrayerName.SUNRISE -> t("Sunrise", "الشروق")
        com.hisnulmuslim.app.prayer.PrayerName.DHUHR -> t("Dhuhr", "الظهر")
        com.hisnulmuslim.app.prayer.PrayerName.ASR -> t("Asr", "العصر")
        com.hisnulmuslim.app.prayer.PrayerName.MAGHRIB -> t("Maghrib", "المغرب")
        com.hisnulmuslim.app.prayer.PrayerName.ISHA -> t("Isha", "العشاء")
    }
    fun prayerNow(name: String) = t("It's time for $name", "حان الآن وقت صلاة $name")
    fun inDuration(h: Long, m: Long) = when {
        h > 0 -> t("in ${h}h ${m}m", "بعد $h س $m د")
        m > 0 -> t("in ${m}m", "بعد $m د")
        else -> t("now", "الآن")
    }
    val setLocationTitle = t("Set your location", "حدّد موقعك")
    val setLocationBody = t(
        "Prayer times and the Qibla are calculated on your phone from your location. It never leaves your device.",
        "تُحسب مواقيت الصلاة واتجاه القبلة على هاتفك من موقعك، ولا يُرسل موقعك إلى أي جهة.",
    )
    val useMyLocation = t("Use my location", "استخدم موقعي")
    val chooseCity = t("Choose a city", "اختر مدينة")
    val changeLocation = t("Change location", "تغيير الموقع")
    val locating = t("Finding your location…", "جارٍ تحديد موقعك…")
    val locationFailed = t("Couldn't get your location. Turn on location, or choose a city.", "تعذّر تحديد موقعك. فعّل الموقع أو اختر مدينة.")
    val searchCity = t("Search for a city", "ابحث عن مدينة")
    val todayCardSetup = t("Set your location to see prayer times", "حدّد موقعك لعرض مواقيت الصلاة")

    // ---- reminders ----
    val reminders = t("Reminders", "التنبيهات")
    val prayerAlerts = t("Prayer time notifications", "تنبيه عند دخول وقت الصلاة")
    val adhkarAlerts = t("Morning & evening adhkar reminders", "تذكير بأذكار الصباح والمساء")
    val adhkarAlertsHint = t("After Fajr and after Asr", "بعد الفجر وبعد العصر")
    val exactHint = t("For alerts right on time, allow exact alarms.", "لتصلك التنبيهات في وقتها تمامًا، اسمح بالمنبّهات الدقيقة.")
    val allow = t("Allow", "السماح")
    val notifDenied = t("Notifications are turned off for this app in Android settings.", "الإشعارات متوقفة لهذا التطبيق في إعدادات أندرويد.")
    val openSettings = t("Open settings", "فتح الإعدادات")
    val channelPrayer = t("Prayer times", "مواقيت الصلاة")
    val channelPrayerDesc = t("A notification when each prayer time begins", "إشعار عند دخول وقت كل صلاة")
    val channelAdhkar = t("Adhkar reminders", "تذكير الأذكار")
    val channelAdhkarDesc = t("Morning and evening remembrance reminders", "تذكير بأذكار الصباح والمساء")
    val morningAdhkarTitle = t("Morning adhkar", "أذكار الصباح")
    val eveningAdhkarTitle = t("Evening adhkar", "أذكار المساء")
    val adhkarReminderBody = t("Tap to read the morning and evening remembrances", "اضغط لقراءة أذكار الصباح والمساء")

    // ---- calculation ----
    val calculation = t("Calculation", "طريقة الحساب")
    val method = t("Method", "الطريقة")
    val automatic = t("Automatic", "تلقائي")
    val asrTime = t("Asr time", "وقت العصر")
    val asrStandard = t("Standard", "الجمهور")
    val asrHanafi = t("Hanafi", "الحنفي")
    val hijriAdjust = t("Hijri date adjustment", "تعديل التاريخ الهجري")
    fun days(n: Int) = if (n == 0) t("None", "بدون") else t("${if (n > 0) "+" else ""}$n day${if (kotlin.math.abs(n) == 1) "" else "s"}", "${if (n > 0) "+" else ""}$n يوم")
    fun methodName(name: String) = when (name) {
        "UMM_AL_QURA" -> t("Umm al-Qura, Makkah", "أم القرى، مكة")
        "MUSLIM_WORLD_LEAGUE" -> t("Muslim World League", "رابطة العالم الإسلامي")
        "EGYPTIAN" -> t("Egyptian General Authority", "الهيئة المصرية العامة للمساحة")
        "KARACHI" -> t("University of Islamic Sciences, Karachi", "جامعة العلوم الإسلامية، كراتشي")
        "DUBAI" -> t("Dubai", "دبي")
        "KUWAIT" -> t("Kuwait", "الكويت")
        "QATAR" -> t("Qatar", "قطر")
        "SINGAPORE" -> t("Singapore", "سنغافورة")
        "NORTH_AMERICA" -> t("ISNA, North America", "أمريكا الشمالية (ISNA)")
        "MOON_SIGHTING_COMMITTEE" -> t("Moonsighting Committee", "لجنة رؤية الهلال")
        else -> name
    }

    // ---- qibla ----
    val qiblaTitle = t("QIBLA", "اتجاه القبلة")
    val facingQibla = t("You're facing the Qibla", "أنت تتجه نحو القبلة")
    fun turn(right: Boolean, deg: Int) = if (right) t("Turn right $deg°", "استدر يمينًا $deg°") else t("Turn left $deg°", "استدر يسارًا $deg°")
    fun bearing(deg: Int) = t("$deg° from north", "$deg° من الشمال")
    fun toMakkah(km: Int) = t("$km km to Makkah", "$km كم إلى مكة")
    val calibrate = t("Move your phone in a figure-8 to calibrate the compass", "حرّك هاتفك على شكل الرقم 8 لمعايرة البوصلة")
    val holdFlat = t("Hold your phone flat, away from metal", "أمسك هاتفك بشكل أفقي بعيدًا عن المعادن")
    val noCompass = t("This phone has no compass sensor. Face the bearing below using another compass.", "لا يحتوي هذا الهاتف على بوصلة. اتجه بالدرجة الموضحة باستخدام بوصلة أخرى.")

    // ---- tasbih ----
    val tasbihTitle = t("TASBIH", "المسبحة")
    val target = t("Target", "العدد")
    val todayTotal = t("Today", "اليوم")
    val rounds = t("Rounds", "الجولات")
    val allTime = t("All time", "الإجمالي")
    val tasbihHint = t("Tap or turn the orb. A new round starts after the target.", "اضغط على الدائرة أو أدِرها. تبدأ جولة جديدة بعد بلوغ العدد.")
}

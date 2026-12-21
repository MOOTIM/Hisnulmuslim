package com.hisnulmuslim.app.prayer

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class City(val nameEn: String, val nameAr: String, val country: String, val lat: Double, val lng: Double)

/**
 * Built-in list of major cities. It lets people pick a city without any network or location
 * permission, and it names a GPS fix ("near Riyadh") without sending coordinates anywhere.
 */
object Cities {
    val all: List<City> = listOf(
        City("Makkah", "مكة المكرمة", "SA", 21.4225, 39.8262),
        City("Madinah", "المدينة المنورة", "SA", 24.4686, 39.6142),
        City("Riyadh", "الرياض", "SA", 24.7136, 46.6753),
        City("Jeddah", "جدة", "SA", 21.4858, 39.1925),
        City("Dammam", "الدمام", "SA", 26.4207, 50.0888),
        City("Al Khobar", "الخبر", "SA", 26.2172, 50.1971),
        City("Hofuf", "الهفوف", "SA", 25.3647, 49.5856),
        City("Taif", "الطائف", "SA", 21.2703, 40.4158),
        City("Tabuk", "تبوك", "SA", 28.3835, 36.5662),
        City("Abha", "أبها", "SA", 18.2164, 42.5053),
        City("Buraydah", "بريدة", "SA", 26.3592, 43.9818),
        City("Hail", "حائل", "SA", 27.5114, 41.7208),
        City("Jazan", "جازان", "SA", 16.8892, 42.5511),
        City("Dubai", "دبي", "AE", 25.2048, 55.2708),
        City("Abu Dhabi", "أبوظبي", "AE", 24.4539, 54.3773),
        City("Sharjah", "الشارقة", "AE", 25.3463, 55.4209),
        City("Doha", "الدوحة", "QA", 25.2854, 51.5310),
        City("Kuwait City", "مدينة الكويت", "KW", 29.3759, 47.9774),
        City("Manama", "المنامة", "BH", 26.2285, 50.5860),
        City("Muscat", "مسقط", "OM", 23.5880, 58.3829),
        City("Sanaa", "صنعاء", "YE", 15.3694, 44.1910),
        City("Aden", "عدن", "YE", 12.7855, 45.0187),
        City("Amman", "عمّان", "JO", 31.9454, 35.9284),
        City("Jerusalem", "القدس", "PS", 31.7683, 35.2137),
        City("Gaza", "غزة", "PS", 31.5017, 34.4668),
        City("Beirut", "بيروت", "LB", 33.8938, 35.5018),
        City("Damascus", "دمشق", "SY", 33.5138, 36.2765),
        City("Aleppo", "حلب", "SY", 36.2021, 37.1343),
        City("Baghdad", "بغداد", "IQ", 33.3152, 44.3661),
        City("Basra", "البصرة", "IQ", 30.5085, 47.7804),
        City("Erbil", "أربيل", "IQ", 36.1911, 44.0092),
        City("Cairo", "القاهرة", "EG", 30.0444, 31.2357),
        City("Alexandria", "الإسكندرية", "EG", 31.2001, 29.9187),
        City("Khartoum", "الخرطوم", "SD", 15.5007, 32.5599),
        City("Tripoli", "طرابلس", "LY", 32.8872, 13.1913),
        City("Tunis", "تونس", "TN", 36.8065, 10.1815),
        City("Algiers", "الجزائر", "DZ", 36.7538, 3.0588),
        City("Casablanca", "الدار البيضاء", "MA", 33.5731, -7.5898),
        City("Rabat", "الرباط", "MA", 34.0209, -6.8416),
        City("Nouakchott", "نواكشوط", "MR", 18.0735, -15.9582),
        City("Mogadishu", "مقديشو", "SO", 2.0469, 45.3182),
        City("Istanbul", "إسطنبول", "TR", 41.0082, 28.9784),
        City("Ankara", "أنقرة", "TR", 39.9334, 32.8597),
        City("Tehran", "طهران", "IR", 35.6892, 51.3890),
        City("Karachi", "كراتشي", "PK", 24.8607, 67.0011),
        City("Lahore", "لاهور", "PK", 31.5204, 74.3587),
        City("Islamabad", "إسلام آباد", "PK", 33.6844, 73.0479),
        City("Delhi", "دلهي", "IN", 28.6139, 77.2090),
        City("Mumbai", "مومباي", "IN", 19.0760, 72.8777),
        City("Hyderabad", "حيدر آباد", "IN", 17.3850, 78.4867),
        City("Dhaka", "دكا", "BD", 23.8103, 90.4125),
        City("Kabul", "كابل", "AF", 34.5553, 69.2075),
        City("Jakarta", "جاكرتا", "ID", -6.2088, 106.8456),
        City("Kuala Lumpur", "كوالالمبور", "MY", 3.1390, 101.6869),
        City("Singapore", "سنغافورة", "SG", 1.3521, 103.8198),
        City("Lagos", "لاغوس", "NG", 6.5244, 3.3792),
        City("Kano", "كانو", "NG", 12.0022, 8.5920),
        City("Dakar", "داكار", "SN", 14.7167, -17.4677),
        City("Nairobi", "نيروبي", "KE", -1.2921, 36.8219),
        City("London", "لندن", "GB", 51.5074, -0.1278),
        City("Birmingham", "برمنغهام", "GB", 52.4862, -1.8904),
        City("Paris", "باريس", "FR", 48.8566, 2.3522),
        City("Berlin", "برلين", "DE", 52.5200, 13.4050),
        City("Amsterdam", "أمستردام", "NL", 52.3676, 4.9041),
        City("Brussels", "بروكسل", "BE", 50.8503, 4.3517),
        City("Stockholm", "ستوكهولم", "SE", 59.3293, 18.0686),
        City("Madrid", "مدريد", "ES", 40.4168, -3.7038),
        City("Moscow", "موسكو", "RU", 55.7558, 37.6173),
        City("New York", "نيويورك", "US", 40.7128, -74.0060),
        City("Chicago", "شيكاغو", "US", 41.8781, -87.6298),
        City("Houston", "هيوستن", "US", 29.7604, -95.3698),
        City("Los Angeles", "لوس أنجلوس", "US", 34.0522, -118.2437),
        City("Toronto", "تورنتو", "CA", 43.6532, -79.3832),
        City("Sydney", "سيدني", "AU", -33.8688, 151.2093),
    )

    fun search(query: String): List<City> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { it.nameEn.lowercase().contains(q) || it.nameAr.contains(q) }
    }

    /** Closest built-in city and its distance in km. */
    fun nearest(lat: Double, lng: Double): Pair<City, Double> =
        all.map { it to distanceKm(lat, lng, it.lat, it.lng) }.minBy { it.second }

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}

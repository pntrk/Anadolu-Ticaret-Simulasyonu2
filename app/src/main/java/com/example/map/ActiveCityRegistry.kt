package com.example.map

import com.example.data.CityProfile
import com.example.data.cities
import com.example.data.city.PlateCityResolver

/**
 * Information model for passive (locked) provinces on the Turkey map.
 */
data class PassiveCityInfo(
    val plate: Int,
    val cityId: String,
    val name: String,
    val region: String,
    val reasonText: String = "Bu il henüz Organize Sanayi Bölgesi (OSB) ve serbest ticaret izinlerine açılmamıştır.",
    val nearestActiveCityName: String,
    val nearestActivePlate: Int
)

/**
 * Registry holding the 17 active strategic industrial/commercial provinces
 * in Turkey where facilities, factories, supply/demand, and P2P trading operate.
 */
object ActiveCityRegistry {

    // 17 Active Strategic Turkish Cities defined in CityData.kt
    val ACTIVE_CITY_IDS: Set<String> = setOf(
        "eskisehir",
        "sivas",
        "batman",
        "zonguldak",
        "artvin",
        "mugla",
        "elazig",
        "kirikkale",
        "kahramanmaras",
        "konya",
        "kocaeli",
        "bursa",
        "gaziantep",
        "izmir",
        "ankara",
        "istanbul",
        "mersin"
    )

    val ACTIVE_PLATES: Set<Int> = ACTIVE_CITY_IDS.map { PlateCityResolver.getPlate(it) }.toSet()

    fun isCityActive(plate: Int): Boolean = ACTIVE_PLATES.contains(plate)

    fun isCityActive(cityId: String): Boolean = ACTIVE_CITY_IDS.contains(cityId.trim().lowercase())

    fun getCityProfile(plate: Int): CityProfile? {
        val cId = PlateCityResolver.getCityId(plate)
        return cities.find { it.id.equals(cId, ignoreCase = true) }
    }

    fun getPassiveCityInfo(plate: Int, provinceName: String): PassiveCityInfo {
        val cityId = PlateCityResolver.getCityId(plate)
        val region = when (plate) {
            in listOf(1, 7, 15, 31, 32, 33, 46, 80) -> "Akdeniz Bölgesi"
            in listOf(3, 9, 20, 35, 43, 45, 48, 64) -> "Ege Bölgesi"
            in listOf(11, 16, 17, 22, 34, 39, 41, 54, 59, 77) -> "Marmara Bölgesi"
            in listOf(6, 18, 26, 38, 40, 42, 50, 51, 58, 66, 68, 70, 71) -> "İç Anadolu Bölgesi"
            in listOf(5, 8, 14, 19, 28, 29, 37, 52, 53, 55, 57, 60, 61, 67, 74, 78, 81) -> "Karadeniz Bölgesi"
            in listOf(4, 12, 13, 23, 24, 25, 30, 36, 44, 49, 62, 65, 75, 76) -> "Doğu Anadolu Bölgesi"
            in listOf(2, 21, 27, 47, 56, 63, 72, 73, 79) -> "Güneydoğu Anadolu Bölgesi"
            else -> "Türkiye"
        }

        val nearest = when (plate) {
            32 -> "Konya (42)" to 42 // Isparta -> Konya
            7 -> "Mersin (33)" to 33 // Antalya -> Mersin
            9 -> "İzmir (35)" to 35 // Aydın -> İzmir
            45 -> "İzmir (35)" to 35 // Manisa -> İzmir
            10 -> "Bursa (16)" to 16 // Balıkesir -> Bursa
            54 -> "Kocaeli (41)" to 41 // Sakarya -> Kocaeli
            63 -> "Gaziantep (27)" to 27 // Şanlıurfa -> Gaziantep
            21 -> "Batman (72)" to 72 // Diyarbakır -> Batman
            else -> "Ankara (06)" to 6
        }

        return PassiveCityInfo(
            plate = plate,
            cityId = cityId,
            name = provinceName,
            region = region,
            nearestActiveCityName = nearest.first,
            nearestActivePlate = nearest.second
        )
    }
}

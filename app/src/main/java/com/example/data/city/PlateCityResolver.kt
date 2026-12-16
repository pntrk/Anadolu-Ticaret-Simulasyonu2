package com.example.data.city

/**
 * Türkiye'deki 81 ilin plaka kodu ile oyun içi şehir kimliği (cityId) arasındaki
 * deterministik ve çift yönlü eşleme tablosu.
 */
object PlateCityResolver {

    private val plateToCityIdMap = mapOf(
        1 to "adana", 2 to "adiyaman", 3 to "afyonkarahisar", 4 to "agri", 5 to "amasya",
        6 to "ankara", 7 to "antalya", 8 to "artvin", 9 to "aydin", 10 to "balikesir",
        11 to "bilecik", 12 to "bingol", 13 to "bitlis", 14 to "bolu", 15 to "burdur",
        16 to "bursa", 17 to "canakkale", 18 to "cankiri", 19 to "corum", 20 to "denizli",
        21 to "diyarbakir", 22 to "edirne", 23 to "elazig", 24 to "erzincan", 25 to "erzurum",
        26 to "eskisehir", 27 to "gaziantep", 28 to "giresun", 29 to "gumushane", 30 to "hakkari",
        31 to "hatay", 32 to "isparta", 33 to "mersin", 34 to "istanbul", 35 to "izmir",
        36 to "kars", 37 to "kastamonu", 38 to "kayseri", 39 to "kirklareli", 40 to "kirsehir",
        41 to "kocaeli", 42 to "konya", 43 to "kutahya", 44 to "malatya", 45 to "manisa",
        46 to "kahramanmaras", 47 to "mardin", 48 to "mugla", 49 to "mus", 50 to "nevsehir",
        51 to "nigde", 52 to "ordu", 53 to "rize", 54 to "sakarya", 55 to "samsun",
        56 to "siirt", 57 to "sinop", 58 to "sivas", 59 to "tekirdag", 60 to "tokat",
        61 to "trabzon", 62 to "tunceli", 63 to "sanliurfa", 64 to "usak", 65 to "van",
        66 to "yozgat", 67 to "zonguldak", 68 to "aksaray", 69 to "bayburt", 70 to "karaman",
        71 to "kirikkale", 72 to "batman", 73 to "sirnak", 74 to "bartin", 75 to "ardahan",
        76 to "igdir", 77 to "yalova", 78 to "karabuk", 79 to "kilis", 80 to "osmaniye",
        81 to "duzce"
    )

    private val cityIdToPlateMap = plateToCityIdMap.entries.associate { (k, v) -> v to k }

    fun getCityId(plate: Int): String = plateToCityIdMap[plate] ?: "istanbul"

    fun getPlate(cityId: String): Int = cityIdToPlateMap[cityId.trim().lowercase()] ?: 34

    fun getAllPlates(): List<Int> = plateToCityIdMap.keys.sorted()
}

package com.example.data.city

/**
 * Ürünün şehir ölçeğindeki arz/talep denge durumunu ifade eden durum tipi.
 */
enum class DurumTipi {
    /** İhtiyaç var, stok çok yetersiz veya hiç yok (coverage < %25) -> Büyük Yatırım Fırsatı */
    KRITIK_ACIK,

    /** İhtiyaç var, karşılama %25 ile %50 arasında -> Yüksek Talep */
    YUKSEK_ACIK,

    /** İhtiyaç var, karşılama %50 ile %85 arasında -> Dengeli Piyasa */
    DENGELI,

    /** İhtiyaç var, karşılama > %85 veya stok ihtiyacı aşıyor (supplyRatio >= 1.0) -> Doygun / Arz Fazlası */
    DOYGUN,

    /** İhtiyaç yok (need == 0) ama şehirde stok mevcut (stock > 0) */
    SADECE_ARZ,

    /** İhtiyaç yok (need == 0) ve stok yok (stock == 0) -> Şehir için alakasız/etkisiz */
    ALAKASIZ
}

/**
 * Şehirdeki tek bir ürünün arz, talep, stok, karşılama oranı ve açık/fazlalık metrikleri.
 *
 * @property productId Ürünün tekil kimliği (örn: "iron", "steel", "chip")
 * @property stock Şehirdeki tüm oyuncuların tesis depolarındaki toplam ürün miktarı
 * @property need Şehirdeki tesislerin tariflerinin bu ürünü girdi olarak tüketim ihtiyacı (NEED_HORIZON saatlik)
 * @property coverage Talep karşılama oranı: ihtiyac > 0 ? min(stok, ihtiyac)/ihtiyac : null
 * @property supplyRatio Arz oranı: ihtiyac > 0 ? stok/ihtiyac : null (1.0 üstü fazlalık)
 * @property deficit Açık miktarı: maxOf(0, need - stock)
 * @property surplus Fazlalık miktarı: maxOf(0, stock - need)
 * @property status Ürünün pazar durum tipi (DurumTipi)
 */
data class CityProductBalance(
    val productId: String,
    val stock: Long,
    val need: Long,
    val coverage: Float?,
    val supplyRatio: Float?,
    val deficit: Long,
    val surplus: Long,
    val status: DurumTipi
)

/**
 * Bir ilin tüm ürünler için hesaplanmış arz/talep denge raporu.
 *
 * @property cityId Şehrin makine kimliği (örn: "istanbul", "ankara", "bursa")
 * @property plate Şehrin plaka kodu (1..81)
 * @property items Veritabanındaki TÜM ürünleri içeren arz-talep denge listesi
 * @property facilityCount Şehirde faal olan toplam sanayi tesisi sayısı
 * @property playerCount Şehirde tesisi bulunan tekil oyuncu / holding sayısı
 * @property computedAt Raporun hesaplandığı zaman damgası (epoch ms)
 * @property opportunitySummary Şehirdeki en yüksek hammadde açığına sahip ilk 3 ürün
 */
data class CityBalanceReport(
    val cityId: String,
    val plate: Int,
    val items: List<CityProductBalance>,
    val facilityCount: Int,
    val playerCount: Int,
    val computedAt: Long = System.currentTimeMillis(),
    val opportunitySummary: List<CityProductBalance> = emptyList()
)

/**
 * Denge listesi sıralama seçenekleri.
 */
enum class BalanceSortOption {
    DEFICIT_DESC,   // En büyük açık (Yatırım Fırsatları)
    SURPLUS_DESC,   // En yüksek fazlalık (Ucuz Hammadde Alım Fırsatları)
    NAME_ASC,       // Ürün adına göre (A-Z)
    COVERAGE_ASC,   // En düşük karşılama oranı
    STOCK_DESC      // En yüksek mevcut stok
}

/**
 * OSB tesislerinin operasyonel çalışma durumu.
 */
enum class OsbFacilityStatus {
    AKTIF,          // Normal üretim döngüsünde
    DURDU,          // Depo dolu, bakımda veya inşaatta
    GIRDI_EKSIK     // Üretim için gerekli hammadde girdileri eksik
}

/**
 * Organize Sanayi Bölgesinde (OSB) yer alan bir tesisin dışa açık genel bilgileri.
 *
 * DİKKAT: Oyuncu gizliliği gereği bireysel tesis depo stoğu bu modelde yer almaz (showFacilityStock = false).
 */
data class OsbFacilityInfo(
    val facilityId: String,
    val typeName: String,
    val level: Int,
    val outputProductIds: List<String>,
    val holdingId: String,
    val holdingName: String,
    val holdingColorOrLogo: String,
    val ownerDisplayName: String,
    val productionRate: Double,
    val producedLastPeriod: Long? = null,
    val capacityUsage: Float? = null,
    val status: OsbFacilityStatus = OsbFacilityStatus.AKTIF,
    val consortiumName: String? = null,
    val showFacilityStock: Boolean = false
)

// =============================================================================
// SAF KOTLIN HESAPLAYICI GİRDİ MODELLERİ (Android SDK bağımsız)
// =============================================================================

data class FacilityInputData(
    val facilityId: String,
    val facilityType: String,
    val level: Int,
    val cityId: String,
    val ownerPlayerId: String,
    val isPlayerOwned: Boolean = false,
    val outputProductId: String? = null,
    val productionRatePerHour: Double = (level * 75.0),
    val isOperating: Boolean = true
)

data class WarehouseStockInputData(
    val facilityOrWarehouseId: String,
    val ownerPlayerId: String,
    val cityId: String,
    val items: Map<String, Long> // productId -> quantity
)

data class RecipeInputData(
    val productId: String,
    val amountPerUnit: Int
)

data class ProductDefinitionData(
    val id: String,
    val name: String,
    val facilityId: String? = null,
    val recipe: List<RecipeInputData> = emptyList()
)

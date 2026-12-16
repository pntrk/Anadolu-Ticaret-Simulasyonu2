package com.example.data.city

import kotlin.math.round

/**
 * Şehir bazlı hammadde arz ve talep dengesini hesaplayan saf Kotlin motoru.
 *
 * Hiçbir Android UI veya platform bağımlılığı içermez; JVM ve Android çalışma
 * ortamlarında deterministik, saf ve birim test edilebilir olarak çalışır.
 *
 * Formüller:
 * - stok(c, p)    = c şehrindeki TÜM oyuncuların tesis depolarındaki p ürününün toplamı.
 * - ihtiyac(c, p) = c şehrindeki tesislerin tariflerinin p'yi girdi olarak tüketmesi × NEED_HORIZON.
 * - TALEP karşılama = ihtiyac > 0 ? min(stok, ihtiyac) / ihtiyac : null
 * - ARZ oranı       = ihtiyac > 0 ? stok / ihtiyac : null (1.0 üzeri fazlalık)
 * - ihtiyac == 0 && stok > 0  → DurumTipi.SADECE_ARZ
 * - ihtiyac == 0 && stok == 0 → DurumTipi.ALAKASIZ
 */
object CityBalanceCalculator {

    /** Varsayılan üretim ihtiyacı ufkumuz (24 saatlik üretim döngüsü eşdeğeri) */
    const val DEFAULT_NEED_HORIZON_HOURS: Double = 24.0

    /**
     * Şehir için arz/talep denge raporunu hesaplar.
     *
     * @param cityId Hesaplanacak şehrin kimliği (örn: "istanbul", "izmir")
     * @param plate Şehrin plaka kodu (1..81)
     * @param facilities Şehirde yer alan tüm tesisler (kullanıcı + online oyuncular + konsorsiyumlar)
     * @param warehouses Şehirdeki tesis ve ambar stok kayıtları
     * @param allProducts Veritabanındaki TÜM ürünlerin tanım ve tarif listesi
     * @param needHorizonHours İhtiyaç ufku (varsayılan 24.0 saat)
     * @param populationConsumptionPerHorizon Şehrin varsa nüfus/baz tüketimi (mevcut modelde yoksa boş)
     * @return [CityBalanceReport]
     */
    fun calculateReport(
        cityId: String,
        plate: Int,
        facilities: List<FacilityInputData>,
        warehouses: List<WarehouseStockInputData>,
        allProducts: List<ProductDefinitionData>,
        needHorizonHours: Double = DEFAULT_NEED_HORIZON_HOURS,
        populationConsumptionPerHorizon: Map<String, Long> = emptyMap()
    ): CityBalanceReport {
        val cleanCityId = cityId.trim().lowercase()

        // 1. ŞEHİRDEKİ TÜM TESİS DEPOLARINDAKİ STOKLARI TOPLA: stok(c, p)
        val stockMap = mutableMapOf<String, Long>()
        for (w in warehouses) {
            if (w.cityId.trim().equals(cleanCityId, ignoreCase = true)) {
                for ((prodId, qty) in w.items) {
                    if (qty > 0) {
                        stockMap[prodId] = (stockMap[prodId] ?: 0L) + qty
                    }
                }
            }
        }

        // 2. ŞEHİRDEKİ TESİSLERİN GİRDİ İHTİYAÇLARINI HESAPLA: ihtiyac(c, p)
        val needMap = mutableMapOf<String, Double>()
        val cityFacilities = facilities.filter {
            it.cityId.trim().equals(cleanCityId, ignoreCase = true) && it.isOperating
        }

        // Hızlı arama için ürün haritası oluştur
        val productById = allProducts.associateBy { it.id }
        val productByFacilityId = allProducts.filter { !it.facilityId.isNullOrBlank() }
            .associateBy { it.facilityId!! }

        for (fac in cityFacilities) {
            // Tesisin ne ürettiğini tespit et
            val producedProduct = fac.outputProductId?.let { productById[it] }
                ?: productByFacilityId[fac.facilityType]
                ?: productById[fac.facilityType]

            if (producedProduct != null && producedProduct.recipe.isNotEmpty()) {
                val ratePerHour = fac.productionRatePerHour.coerceAtLeast(0.0)
                for (req in producedProduct.recipe) {
                    if (req.amountPerUnit > 0) {
                        val hourlyNeed = req.amountPerUnit * ratePerHour
                        val horizonNeed = hourlyNeed * needHorizonHours
                        needMap[req.productId] = (needMap[req.productId] ?: 0.0) + horizonNeed
                    }
                }
            }
        }

        // Nüfus / Baz Tüketimi (Varsa ek terim olarak ekle)
        for ((pId, popNeed) in populationConsumptionPerHorizon) {
            if (popNeed > 0) {
                needMap[pId] = (needMap[pId] ?: 0.0) + popNeed.toDouble()
            }
        }

        // 3. VERİTABANINDAKİ TÜM ÜRÜNLER İÇİN ARZ-TALEP DENGESİNİ ÇIKAR
        val balanceItems = ArrayList<CityProductBalance>(allProducts.size)

        for (prod in allProducts) {
            val stock = stockMap[prod.id] ?: 0L
            val rawNeed = needMap[prod.id] ?: 0.0
            val need = round(rawNeed).toLong().coerceAtLeast(0L)

            val coverage: Float?
            val supplyRatio: Float?
            val deficit: Long
            val surplus: Long
            val status: DurumTipi

            if (need > 0L) {
                val covDouble = minOf(stock, need).toDouble() / need.toDouble()
                val supDouble = stock.toDouble() / need.toDouble()
                coverage = (round(covDouble * 10000.0) / 10000.0).toFloat()
                supplyRatio = (round(supDouble * 10000.0) / 10000.0).toFloat()

                deficit = maxOf(0L, need - stock)
                surplus = maxOf(0L, stock - need)

                status = when {
                    stock == 0L || coverage < 0.25f -> DurumTipi.KRITIK_ACIK
                    coverage < 0.50f -> DurumTipi.YUKSEK_ACIK
                    coverage <= 0.85f -> DurumTipi.DENGELI
                    else -> DurumTipi.DOYGUN
                }
            } else {
                // ihtiyac == 0 durumları
                coverage = null
                supplyRatio = null
                deficit = 0L
                surplus = stock

                status = if (stock > 0L) {
                    DurumTipi.SADECE_ARZ
                } else {
                    DurumTipi.ALAKASIZ
                }
            }

            balanceItems.add(
                CityProductBalance(
                    productId = prod.id,
                    stock = stock,
                    need = need,
                    coverage = coverage,
                    supplyRatio = supplyRatio,
                    deficit = deficit,
                    surplus = surplus,
                    status = status
                )
            )
        }

        // 4. FIRSAT ÖZETİ: En yüksek açığa sahip ilk 3 ürün
        val opportunitySummary = balanceItems
            .filter { it.deficit > 0L }
            .sortedWith(
                compareByDescending<CityProductBalance> { it.deficit }
                    .thenBy { it.coverage ?: 0f }
                    .thenBy { it.productId }
            )
            .take(3)

        // 5. TEKİL OYUNCU SAYISI
        val uniquePlayers = (cityFacilities.map { it.ownerPlayerId } +
                warehouses.filter { it.cityId.trim().equals(cleanCityId, ignoreCase = true) }
                    .map { it.ownerPlayerId })
            .filter { it.isNotBlank() }
            .toSet()
            .size

        return CityBalanceReport(
            cityId = cleanCityId,
            plate = plate,
            items = balanceItems,
            facilityCount = cityFacilities.size,
            playerCount = uniquePlayers,
            computedAt = System.currentTimeMillis(),
            opportunitySummary = opportunitySummary
        )
    }

    /**
     * Denge raporu öğelerini istenen kritere göre sıralar.
     */
    fun sortItems(
        items: List<CityProductBalance>,
        sortOption: BalanceSortOption,
        productNameMap: Map<String, String> = emptyMap()
    ): List<CityProductBalance> {
        return when (sortOption) {
            BalanceSortOption.DEFICIT_DESC -> items.sortedWith(
                compareByDescending<CityProductBalance> { it.deficit }
                    .thenBy { it.coverage ?: Float.MAX_VALUE }
                    .thenBy { it.productId }
            )
            BalanceSortOption.SURPLUS_DESC -> items.sortedWith(
                compareByDescending<CityProductBalance> { it.surplus }
                    .thenByDescending { it.stock }
                    .thenBy { it.productId }
            )
            BalanceSortOption.NAME_ASC -> items.sortedBy {
                productNameMap[it.productId] ?: it.productId
            }
            BalanceSortOption.COVERAGE_ASC -> items.sortedWith(
                compareBy<CityProductBalance> { it.coverage ?: Float.MAX_VALUE }
                    .thenByDescending { it.deficit }
                    .thenBy { it.productId }
            )
            BalanceSortOption.STOCK_DESC -> items.sortedWith(
                compareByDescending<CityProductBalance> { it.stock }
                    .thenByDescending { it.surplus }
                    .thenBy { it.productId }
            )
        }
    }
}

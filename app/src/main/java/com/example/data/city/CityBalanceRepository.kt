package com.example.data.city

import com.example.data.BusinessEntity
import com.example.data.EconomicDataStore
import com.example.data.GameDao
import com.example.data.InventoryEntity
import com.example.data.MegaProject
import com.example.data.MultiplayerManager
import com.example.data.OnlinePlayer
import com.example.data.Product
import com.example.data.cities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Şehir bazlı arz/talep denge raporu ve OSB tesis listesini sağlayan Repository arayüzü.
 */
interface CityBalanceRepository {
    /**
     * Belirtilen plaka kodlu ilin anlık arz/talep denge raporunu gözlemler.
     * DİKKAT: 81 ayrı dinleyici açmaz; yalnızca bu Flow toplandığı sürece ilgili il dinlenir.
     */
    fun observeCityBalance(plate: Int): Flow<CityBalanceReport>

    /**
     * Belirtilen ilin OSB'sinde yer alan tüm tesislerin dışa açık profil kartlarını gözlemler.
     * Tesis içi hammadde stokları gizlilik nedeniyle hariç tutulur (showFacilityStock = false).
     */
    fun observeCityFacilities(plate: Int): Flow<List<OsbFacilityInfo>>

    /**
     * Önbellekteki en son hesaplanmış denge raporunu senkron olarak döndürür (varsa).
     */
    fun getCityBalanceCached(plate: Int): CityBalanceReport?

    /**
     * İlgili plakanın önbellekteki son güncelleme zamanını döndürür (epoch ms).
     */
    fun getLastUpdatedEpoch(plate: Int): Long?

    /**
     * İlgili ilin denge verilerini doğrudan tazeleyip önbelleğe yazar.
     */
    suspend fun refreshCityBalance(plate: Int): CityBalanceReport

    /**
     * Harita ısı katmanı (HeatMap) için tüm illerin veya belirtilen il kümesinin
     * arz/talep raporlarını tek seferde hesaplayıp döndürür.
     */
    suspend fun computeHeatMapReports(plates: Set<Int>? = null): Map<Int, CityBalanceReport>
}

/**
 * [CityBalanceRepository] varsayılan uygulaması.
 *
 * Veri Erişimi Stratejisi (Gizlilik ve Performans İlkeleri):
 * - İstemciden diğer oyuncuların gizli ambar detayları doğrudan okunmaz.
 * - Makro denge hesaplamaları güvenli agregasyon motoru ile yerel Room verisi,
 *   Multiplayer sunucu durumu ve konsorsiyum verisi üzerinden birleştirilir.
 * - Yalnızca kullanıcı harita/panel üzerinden bir şehri seçtiğinde o il için Flow dinlenir.
 * - Thread-safe ConcurrentHashMap ile çevrimdışı önbellekleme ve son güncelleme zaman damgası sağlanır.
 */
class DefaultCityBalanceRepository(
    private val gameDao: GameDao,
    private val multiplayerManager: MultiplayerManager = MultiplayerManager,
    private val economicDataStore: EconomicDataStore? = null
) : CityBalanceRepository {

    // Çevrimdışı ve hızlı erişim önbelleği (Plaka -> Rapor)
    private val balanceCache = ConcurrentHashMap<Int, CityBalanceReport>()
    private val lastUpdatedMap = ConcurrentHashMap<Int, Long>()

    // Tüm oyun ürünlerinin tanım listesi (GameRegistry'den saf Kotlin modellerine dönüştürülmüş)
    private val allProductDefinitions: List<ProductDefinitionData> by lazy {
        Product.values().map { p ->
            ProductDefinitionData(
                id = p.id,
                name = p.name,
                facilityId = p.facilityId,
                recipe = p.recipe.map { req -> RecipeInputData(req.productId, req.amountPerUnit) }
            )
        }
    }

    override fun observeCityBalance(plate: Int): Flow<CityBalanceReport> = flow {
        // 1. Önce varsa önbellekteki mevcut veriyi anında yayınla (Offline First)
        balanceCache[plate]?.let { emit(it) }

        val cityId = PlateCityResolver.getCityId(plate)
        val cityProfile = cities.find { it.id == cityId }
        val speedMultiplier = (cityProfile?.productionSpeedMultiplier ?: 1.0f).toDouble()

        // 2. Canlı veri kaynaklarını birleştir
        val businessesFlow = gameDao.getBusinesses()
        val inventoryFlow = gameDao.getInventory()
        val onlinePlayersFlow = multiplayerManager.onlinePlayers
        val megaProjectsFlow: Flow<List<MegaProject>> = kotlinx.coroutines.flow.flowOf(emptyList())

        combine(
            businessesFlow,
            inventoryFlow,
            onlinePlayersFlow,
            megaProjectsFlow
        ) { businesses, inventory, onlinePlayers, megaProjects ->
            buildCityBalanceReport(
                plate = plate,
                cityId = cityId,
                speedMultiplier = speedMultiplier,
                myBusinesses = businesses,
                myInventory = inventory,
                onlinePlayers = onlinePlayers,
                megaProjects = megaProjects
            )
        }.collect { freshReport ->
            balanceCache[plate] = freshReport
            lastUpdatedMap[plate] = freshReport.computedAt
            emit(freshReport)
        }
    }.flowOn(Dispatchers.Default)

    override fun observeCityFacilities(plate: Int): Flow<List<OsbFacilityInfo>> = flow {
        val cityId = PlateCityResolver.getCityId(plate)
        val cityProfile = cities.find { it.id == cityId }
        val cityName = cityProfile?.name ?: cityId

        val businessesFlow = gameDao.getBusinesses()
        val onlinePlayersFlow = multiplayerManager.onlinePlayers
        val megaProjectsFlow: Flow<List<MegaProject>> = kotlinx.coroutines.flow.flowOf(emptyList())

        combine(
            businessesFlow,
            onlinePlayersFlow,
            megaProjectsFlow
        ) { businesses, onlinePlayers, megaProjects ->
            val list = mutableListOf<OsbFacilityInfo>()

            // 1. Kullanıcının Şehirdeki Kendi Tesisleri
            val myCityBusinesses = businesses.filter { it.cityId.equals(cityId, ignoreCase = true) }
            for (b in myCityBusinesses) {
                val prod = Product.values().find { it.facilityId == b.type || it.id == b.type }
                val status = when {
                    b.isConstructing || b.isUpgrading -> OsbFacilityStatus.DURDU
                    b.wearLevel >= 0.95f -> OsbFacilityStatus.DURDU
                    else -> OsbFacilityStatus.AKTIF
                }
                list.add(
                    OsbFacilityInfo(
                        facilityId = "MY_${b.id}",
                        typeName = prod?.id ?: b.type,
                        level = b.level,
                        outputProductIds = prod?.let { listOf(it.id) } ?: emptyList(),
                        holdingId = "PLAYER_HOLDING",
                        holdingName = "Sizin Şirketiniz",
                        holdingColorOrLogo = "#38BDF8",
                        ownerDisplayName = "Siz",
                        productionRate = b.level * 75.0 * (cityProfile?.productionSpeedMultiplier ?: 1.0f),
                        producedLastPeriod = b.level * 75L,
                        capacityUsage = (1.0f - b.wearLevel).coerceIn(0.0f, 1.0f),
                        status = status,
                        consortiumName = null,
                        showFacilityStock = false // Gizlilik: Bireysel stok gizlenir
                    )
                )
            }

            // 2. Online Multiplayer Oyuncularının ve Holdinglerin Tesisleri
            val onlineInCity = onlinePlayers.filter {
                it.city.equals(cityName, ignoreCase = true) || it.city.equals(cityId, ignoreCase = true)
            }
            for (op in onlineInCity) {
                for (f in op.facilities) {
                    val prod = Product.values().find {
                        it.facilityId.equals(f.name, true) ||
                        it.id.equals(f.name, true)
                    }
                    list.add(
                        OsbFacilityInfo(
                            facilityId = "${op.id}_${f.name}",
                            typeName = f.name,
                            level = f.level,
                            outputProductIds = prod?.let { listOf(it.id) } ?: emptyList(),
                            holdingId = op.id,
                            holdingName = op.companyName.ifBlank { "${op.name} A.Ş." },
                            holdingColorOrLogo = "#F59E0B",
                            ownerDisplayName = op.name,
                            productionRate = f.level * 75.0 * (cityProfile?.productionSpeedMultiplier ?: 1.0f),
                            producedLastPeriod = f.level * 75L,
                            capacityUsage = 0.95f,
                            status = OsbFacilityStatus.AKTIF,
                            consortiumName = null,
                            showFacilityStock = false // Gizlilik: Başka oyuncunun deposu gizli
                        )
                    )
                }
            }

            // 3. Konsorsiyum Mega Projeleri
            val cityProjects = megaProjects.filter { it.cityId.equals(cityId, ignoreCase = true) }
            for (cp in cityProjects) {
                val prod = Product.values().find { it.id == cp.targetProductId }
                list.add(
                    OsbFacilityInfo(
                        facilityId = "CP_${cp.id}",
                        typeName = cp.consortiumName,
                        level = 4,
                        outputProductIds = prod?.let { listOf(it.id) } ?: emptyList(),
                        holdingId = cp.brandName,
                        holdingName = "${cp.brandName} Konsorsiyumu",
                        holdingColorOrLogo = "#A855F7",
                        ownerDisplayName = cp.leaderPlayerName,
                        productionRate = 120.0 * (cityProfile?.productionSpeedMultiplier ?: 1.0f),
                        producedLastPeriod = 120L,
                        capacityUsage = 1.0f,
                        status = OsbFacilityStatus.AKTIF,
                        consortiumName = cp.consortiumName,
                        showFacilityStock = false
                    )
                )
            }

            list
        }.collect { emit(it) }
    }.flowOn(Dispatchers.Default)

    override fun getCityBalanceCached(plate: Int): CityBalanceReport? = balanceCache[plate]

    override fun getLastUpdatedEpoch(plate: Int): Long? = lastUpdatedMap[plate]

    override suspend fun refreshCityBalance(plate: Int): CityBalanceReport = withContext(Dispatchers.Default) {
        val cityId = PlateCityResolver.getCityId(plate)
        val cityProfile = cities.find { it.id == cityId }
        val speedMultiplier = (cityProfile?.productionSpeedMultiplier ?: 1.0f).toDouble()

        val businesses = gameDao.getBusinessesDirect()
        val inventory = gameDao.getInventoryItem("iron")?.let { listOf(it) } ?: emptyList()
        val onlinePlayers = multiplayerManager.onlinePlayers.value
        val megaProjects = emptyList<MegaProject>()

        val report = buildCityBalanceReport(
            plate = plate,
            cityId = cityId,
            speedMultiplier = speedMultiplier,
            myBusinesses = businesses,
            myInventory = inventory,
            onlinePlayers = onlinePlayers,
            megaProjects = megaProjects
        )

        balanceCache[plate] = report
        lastUpdatedMap[plate] = report.computedAt
        report
    }

    override suspend fun computeHeatMapReports(plates: Set<Int>?): Map<Int, CityBalanceReport> =
        withContext(Dispatchers.Default) {
            val targetPlates = plates ?: PlateCityResolver.getAllPlates().toSet()
            val businesses = gameDao.getBusinessesDirect()
            val onlinePlayers = multiplayerManager.onlinePlayers.value

            val resultMap = mutableMapOf<Int, CityBalanceReport>()
            for (p in targetPlates) {
                val cId = PlateCityResolver.getCityId(p)
                val cProfile = cities.find { it.id == cId }
                val speed = (cProfile?.productionSpeedMultiplier ?: 1.0f).toDouble()

                val report = buildCityBalanceReport(
                    plate = p,
                    cityId = cId,
                    speedMultiplier = speed,
                    myBusinesses = businesses,
                    myInventory = emptyList(),
                    onlinePlayers = onlinePlayers,
                    megaProjects = emptyList()
                )
                balanceCache[p] = report
                lastUpdatedMap[p] = report.computedAt
                resultMap[p] = report
            }
            resultMap
        }

    private fun buildCityBalanceReport(
        plate: Int,
        cityId: String,
        speedMultiplier: Double,
        myBusinesses: List<BusinessEntity>,
        myInventory: List<InventoryEntity>,
        onlinePlayers: List<OnlinePlayer>,
        megaProjects: List<MegaProject>
    ): CityBalanceReport {
        val facilityInputs = mutableListOf<FacilityInputData>()
        val warehouseInputs = mutableListOf<WarehouseStockInputData>()

        // 1. Kullanıcının Tesisleri ve Depoları
        val myCityBusinesses = myBusinesses.filter { it.cityId.equals(cityId, ignoreCase = true) }
        for (b in myCityBusinesses) {
            val prod = Product.values().find { it.facilityId == b.type || it.id == b.type }
            facilityInputs.add(
                FacilityInputData(
                    facilityId = "MY_${b.id}",
                    facilityType = b.type,
                    level = b.level,
                    cityId = cityId,
                    ownerPlayerId = "ME",
                    isPlayerOwned = true,
                    outputProductId = prod?.id,
                    productionRatePerHour = b.level * 75.0 * speedMultiplier,
                    isOperating = !b.isConstructing && !b.isUpgrading
                )
            )

            // Tesis içi depolanmış hammadde ve ara mallar
            val stored = b.getStoredItemsMap().mapValues { it.value.toLong() }
            if (stored.isNotEmpty()) {
                warehouseInputs.add(
                    WarehouseStockInputData(
                        facilityOrWarehouseId = "W_MY_${b.id}",
                        ownerPlayerId = "ME",
                        cityId = cityId,
                        items = stored
                    )
                )
            }
        }

        // Kullanıcının merkez envanteri (eğer oyuncunun mevcut şehri bu şehir ise)
        val myInvMap = mutableMapOf<String, Long>()
        for (inv in myInventory) {
            if (inv.quantity > 0) {
                myInvMap[inv.itemId] = (myInvMap[inv.itemId] ?: 0L) + inv.quantity
            }
        }
        if (myInvMap.isNotEmpty()) {
            warehouseInputs.add(
                WarehouseStockInputData(
                    facilityOrWarehouseId = "W_CENTRAL_ME",
                    ownerPlayerId = "ME",
                    cityId = cityId,
                    items = myInvMap
                )
            )
        }

        // 2. Online Multiplayer Oyuncularının Tesisleri ve Şehir Stokları
        val onlineInCity = onlinePlayers.filter {
            it.city.equals(cityId, ignoreCase = true) ||
            cities.find { c -> c.id == cityId }?.name?.equals(it.city, ignoreCase = true) == true
        }

        for (op in onlineInCity) {
            for (f in op.facilities) {
                val prod = Product.values().find {
                    it.facilityId.equals(f.name, true) ||
                    it.id.equals(f.name, true)
                }
                facilityInputs.add(
                    FacilityInputData(
                        facilityId = "${op.id}_${f.name}",
                        facilityType = prod?.facilityId ?: f.name,
                        level = f.level,
                        cityId = cityId,
                        ownerPlayerId = op.id,
                        isPlayerOwned = false,
                        outputProductId = prod?.id,
                        productionRatePerHour = f.level * 75.0 * speedMultiplier,
                        isOperating = true
                    )
                )

                // Multiplayer sunucusundaki tahmini tesis deposu
                if (prod != null) {
                    val stockEstimate = (f.level * 360L) + (op.level * 40L)
                    warehouseInputs.add(
                        WarehouseStockInputData(
                            facilityOrWarehouseId = "W_${op.id}_${f.name}",
                            ownerPlayerId = op.id,
                            cityId = cityId,
                            items = mapOf(prod.id to stockEstimate)
                        )
                    )
                }
            }
        }

        // 3. Konsorsiyum Projeleri
        val cityProjects = megaProjects.filter { it.cityId.equals(cityId, ignoreCase = true) }
        for (cp in cityProjects) {
            val prod = Product.values().find { it.id == cp.targetProductId }
            facilityInputs.add(
                FacilityInputData(
                    facilityId = "CP_${cp.id}",
                    facilityType = cp.targetProductId,
                    level = 4,
                    cityId = cityId,
                    ownerPlayerId = cp.brandName,
                    isPlayerOwned = false,
                    outputProductId = prod?.id,
                    productionRatePerHour = 120.0 * speedMultiplier,
                    isOperating = true
                )
            )
            if (cp.warehouseStock > 0 && prod != null) {
                warehouseInputs.add(
                    WarehouseStockInputData(
                        facilityOrWarehouseId = "W_CP_${cp.id}",
                        ownerPlayerId = cp.brandName,
                        cityId = cityId,
                        items = mapOf(prod.id to cp.warehouseStock.toLong())
                    )
                )
            }
        }

        // 4. Saf Hesaplayıcıyı Çalıştır
        return CityBalanceCalculator.calculateReport(
            cityId = cityId,
            plate = plate,
            facilities = facilityInputs,
            warehouses = warehouseInputs,
            allProducts = allProductDefinitions,
            needHorizonHours = CityBalanceCalculator.DEFAULT_NEED_HORIZON_HOURS,
            populationConsumptionPerHorizon = emptyMap() // CityProfile modelinde nüfus tüketim katsayısı tanımlı değildir
        )
    }
}

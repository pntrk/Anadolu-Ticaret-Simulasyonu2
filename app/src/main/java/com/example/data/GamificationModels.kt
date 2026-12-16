package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.data.city.PlateCityResolver
import com.example.data.quest.DailyQuestState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.roundToInt

/**
 * 7 Geographic Regions of Turkey used for Regional Trade Dominance & Prestige Bonuses.
 */
enum class TurkishRegion(
    val id: String,
    val nameTr: String,
    val nameEn: String,
    val shortNameTr: String,
    val shortNameEn: String,
    val badgeTitleTr: String,
    val badgeTitleEn: String,
    val bonusDescTr: String,
    val bonusDescEn: String,
    val primaryColorHex: Long,
    val activeCityIds: List<String>,
    val allPlates: Set<Int>
) {
    MARMARA(
        id = "marmara",
        nameTr = "Marmara Bölgesi",
        nameEn = "Marmara Region",
        shortNameTr = "Marmara",
        shortNameEn = "Marmara",
        badgeTitleTr = "Marmara Sanayi Baronu",
        badgeTitleEn = "Marmara Industrial Baron",
        bonusDescTr = "+%8 Ağır Sanayi & Otomotiv Verimi",
        bonusDescEn = "+8% Heavy Industry & Auto Efficiency",
        primaryColorHex = 0xFF38BDF8,
        activeCityIds = listOf("istanbul", "bursa", "kocaeli"),
        allPlates = setOf(10, 11, 16, 17, 22, 34, 39, 41, 54, 59, 77)
    ),
    EGE(
        id = "ege",
        nameTr = "Ege Bölgesi",
        nameEn = "Aegean Region",
        shortNameTr = "Ege",
        shortNameEn = "Aegean",
        badgeTitleTr = "Ege Deniz Ticaret Hakimi",
        badgeTitleEn = "Aegean Maritime Trade Lord",
        bonusDescTr = "+%10 Liman & İhracat Satış Primi",
        bonusDescEn = "+10% Port & Export Sales Bonus",
        primaryColorHex = 0xFF10B981,
        activeCityIds = listOf("izmir", "mugla"),
        allPlates = setOf(3, 9, 20, 35, 43, 45, 48, 64)
    ),
    IC_ANADOLU(
        id = "ic_anadolu",
        nameTr = "İç Anadolu Bölgesi",
        nameEn = "Central Anatolia Region",
        shortNameTr = "İç Anadolu",
        shortNameEn = "Central Anatolia",
        badgeTitleTr = "Bozkır Lojistik & Hububat Bey'i",
        badgeTitleEn = "Central Logistics & Grain Sovereign",
        bonusDescTr = "-%10 Kara Nakliye & Depo Maliyeti",
        bonusDescEn = "-10% Land Transit & Storage Cost",
        primaryColorHex = 0xFFF59E0B,
        activeCityIds = listOf("ankara", "eskisehir", "konya", "sivas", "kirikkale"),
        allPlates = setOf(6, 18, 26, 38, 40, 42, 50, 51, 58, 66, 68, 70, 71)
    ),
    AKDENIZ(
        id = "akdeniz",
        nameTr = "Akdeniz Bölgesi",
        nameEn = "Mediterranean Region",
        shortNameTr = "Akdeniz",
        shortNameEn = "Mediterranean",
        badgeTitleTr = "Akdeniz Liman & Tarım İmparatoru",
        badgeTitleEn = "Mediterranean Port & Agro Emperor",
        bonusDescTr = "+%9 Konteyner & Tarım Ticaret Karı",
        bonusDescEn = "+9% Container & Agro Trade Profit",
        primaryColorHex = 0xFFEC4899,
        activeCityIds = listOf("mersin", "kahramanmaras"),
        allPlates = setOf(1, 7, 15, 31, 32, 33, 46, 80)
    ),
    KARADENIZ(
        id = "karadeniz",
        nameTr = "Karadeniz Bölgesi",
        nameEn = "Black Sea Region",
        shortNameTr = "Karadeniz",
        shortNameEn = "Black Sea",
        badgeTitleTr = "Karadeniz Maden & Enerji Lordu",
        badgeTitleEn = "Black Sea Mining & Energy Lord",
        bonusDescTr = "+%10 Maden Çıkarma & Çelik Hızı",
        bonusDescEn = "+10% Mining Extraction & Steel Speed",
        primaryColorHex = 0xFF06B6D4,
        activeCityIds = listOf("zonguldak", "artvin"),
        allPlates = setOf(5, 8, 14, 19, 28, 29, 37, 52, 53, 55, 57, 60, 61, 67, 74, 78, 81)
    ),
    DOGU_ANADOLU(
        id = "dogu_anadolu",
        nameTr = "Doğu Anadolu Bölgesi",
        nameEn = "Eastern Anatolia Region",
        shortNameTr = "Doğu Anadolu",
        shortNameEn = "Eastern Anatolia",
        badgeTitleTr = "Doğu Cevher & Metalurji Hakimi",
        badgeTitleEn = "Eastern Ore & Metallurgy Master",
        bonusDescTr = "+%12 Ağır Cevher & Bakır Rezervi",
        bonusDescEn = "+12% Heavy Ore & Copper Yield",
        primaryColorHex = 0xFFA855F7,
        activeCityIds = listOf("elazig"),
        allPlates = setOf(4, 12, 13, 23, 24, 25, 30, 36, 44, 49, 62, 65, 75, 76)
    ),
    GUNEYDOGU_ANADOLU(
        id = "guneydogu_anadolu",
        nameTr = "Güneydoğu Anadolu Bölgesi",
        nameEn = "Southeastern Anatolia Region",
        shortNameTr = "Güneydoğu",
        shortNameEn = "Southeastern",
        badgeTitleTr = "İpek Yolu & Enerji Hükümdarı",
        badgeTitleEn = "Silk Road & Energy Sovereign",
        bonusDescTr = "+%10 Rafineri & Tekstil Üretim Karı",
        bonusDescEn = "+10% Refinery & Textile Profit",
        primaryColorHex = 0xFFEF4444,
        activeCityIds = listOf("gaziantep", "batman"),
        allPlates = setOf(2, 21, 27, 47, 56, 63, 72, 73, 79)
    );

    companion object {
        fun fromPlate(plate: Int): TurkishRegion {
            return values().find { it.allPlates.contains(plate) } ?: IC_ANADOLU
        }

        fun fromCityId(cityId: String): TurkishRegion {
            val normalized = cityId.trim().lowercase()
            values().find { reg -> reg.activeCityIds.any { it.equals(normalized, ignoreCase = true) } }?.let {
                return it
            }
            val plate = PlateCityResolver.getPlate(normalized)
            return fromPlate(plate)
        }
    }
}

/**
 * Computed dominance snapshot for a single geographic region.
 */
data class RegionalDominanceInfo(
    val region: TurkishRegion,
    val ownedHubCityIds: Set<String>,
    val totalHubCount: Int,
    val totalFacilitiesInRegion: Int,
    val totalFacilityLevelsInRegion: Int,
    val dominancePercent: Int,
    val isDominant: Boolean,
    val isMastered: Boolean
) {
    val ownedHubCount: Int get() = ownedHubCityIds.size
}

/**
 * Time-sensitive Urgent Tender / Golden Caravan Contract appearing on active map cities.
 */
data class MapUrgentTender(
    val id: String,
    val cityId: String,
    val cityName: String,
    val plate: Int,
    val region: TurkishRegion,
    val productId: String,
    val productNameTr: String,
    val productNameEn: String,
    val requiredQuantity: Int,
    val availableQuantityInStock: Int,
    val rewardMoney: Long,
    val rewardXp: Int,
    val rewardGems: Int,
    val bonusMultiplierText: String,
    val titleTr: String,
    val titleEn: String,
    val remainingMinutes: Int,
    val isCompleted: Boolean = false
) {
    val canFulfillImmediately: Boolean
        get() = !isCompleted && availableQuantityInStock >= requiredQuantity

    val progressFraction: Float
        get() = if (requiredQuantity <= 0) 1f else (availableQuantityInStock.toFloat() / requiredQuantity.toFloat()).coerceIn(0f, 1f)
}

/**
 * Achievement Badge Tiers.
 */
enum class AchievementTier(
    val rank: Int,
    val labelTr: String,
    val labelEn: String,
    val colorHex: Long
) {
    LOCKED(0, "Kilitli", "Locked", 0xFF64748B),
    BRONZE(1, "Bronz", "Bronze", 0xFFD97706),
    SILVER(2, "Gümüş", "Silver", 0xFF94A3B8),
    GOLD(3, "Altın", "Gold", 0xFFFACC15),
    DIAMOND(4, "Elmas", "Diamond", 0xFF38BDF8)
}

/**
 * Player Achievement & Prestige Badge Model.
 */
data class AchievementBadge(
    val id: String,
    val titleTr: String,
    val titleEn: String,
    val descriptionTr: String,
    val descriptionEn: String,
    val badgeEmoji: String,
    val prestigeTitleTr: String,
    val prestigeTitleEn: String,
    val currentTier: AchievementTier,
    val nextTier: AchievementTier?,
    val currentValue: Long,
    val nextTargetValue: Long,
    val claimedTierRank: Int,
    val rewardMoney: Long,
    val rewardGems: Int,
    val rewardXp: Int
) {
    val progressFraction: Float
        get() = if (nextTargetValue <= 0L) 1f else (currentValue.toFloat() / nextTargetValue.toFloat()).coerceIn(0f, 1f)

    val isClaimable: Boolean
        get() = currentTier.rank > claimedTierRank
}

/**
 * Floating Reward Pill Event for smooth visual feedback on claims & trades.
 */
data class FloatingRewardEvent(
    val id: Long = System.nanoTime(),
    val titleTr: String,
    val titleEn: String,
    val moneyDelta: Long = 0L,
    val xpDelta: Int = 0,
    val gemsDelta: Int = 0,
    val badgeEmoji: String = "✨"
)

/**
 * Central Gamification Engine computing Regional Dominance, Urgent Map Tenders,
 * Achievements, and Floating Reward feedback without UI thread overhead.
 */
object GamificationEngine {

    private val _claimedAchievementTiers = MutableStateFlow<Map<String, Int>>(emptyMap())
    val claimedAchievementTiers: StateFlow<Map<String, Int>> = _claimedAchievementTiers.asStateFlow()

    private val _completedTenderIds = MutableStateFlow<Set<String>>(emptySet())
    val completedTenderIds: StateFlow<Set<String>> = _completedTenderIds.asStateFlow()

    private val _floatingRewards = MutableStateFlow<List<FloatingRewardEvent>>(emptyList())
    val floatingRewards: StateFlow<List<FloatingRewardEvent>> = _floatingRewards.asStateFlow()

    fun emitFloatingReward(
        titleTr: String,
        titleEn: String,
        moneyDelta: Long = 0L,
        xpDelta: Int = 0,
        gemsDelta: Int = 0,
        badgeEmoji: String = "✨"
    ) {
        val event = FloatingRewardEvent(
            titleTr = titleTr,
            titleEn = titleEn,
            moneyDelta = moneyDelta,
            xpDelta = xpDelta,
            gemsDelta = gemsDelta,
            badgeEmoji = badgeEmoji
        )
        _floatingRewards.update { current -> (current + event).takeLast(3) }
    }

    fun dismissFloatingReward(id: Long) {
        _floatingRewards.update { current -> current.filterNot { it.id == id } }
    }

    fun markTenderCompleted(tenderId: String) {
        _completedTenderIds.update { it + tenderId }
    }

    fun markAchievementTierClaimed(achievementId: String, tierRank: Int) {
        _claimedAchievementTiers.update { current ->
            val prev = current[achievementId] ?: 0
            current + (achievementId to maxOf(prev, tierRank))
        }
    }

    /**
     * Computes Regional Trade Dominance across all 7 geographic regions of Turkey.
     */
    fun computeRegionalDominance(businesses: List<BusinessEntity>): List<RegionalDominanceInfo> {
        return TurkishRegion.values().map { region ->
            val regionBusinesses = businesses.filter { b ->
                val bCity = b.cityId.trim().lowercase()
                region.activeCityIds.any { it.equals(bCity, ignoreCase = true) } ||
                    TurkishRegion.fromCityId(bCity) == region
            }
            val ownedHubIds = regionBusinesses
                .map { it.cityId.trim().lowercase() }
                .filter { cityId -> region.activeCityIds.contains(cityId) }
                .toSet()

            val totalHubs = region.activeCityIds.size.coerceAtLeast(1)
            val totalFacilities = regionBusinesses.size
            val totalLevels = regionBusinesses.sumOf { it.level.coerceAtLeast(1) }

            // Hub coverage contributes up to 70%, facility development contributes up to 30%
            val hubScore = (ownedHubIds.size.toFloat() / totalHubs.toFloat()) * 70f
            val targetLevelsForRegion = (totalHubs * 3).coerceAtLeast(3)
            val levelScore = ((totalLevels.toFloat() / targetLevelsForRegion.toFloat()).coerceAtMost(1f)) * 30f
            val dominancePct = (hubScore + levelScore).roundToInt().coerceIn(0, 100)

            RegionalDominanceInfo(
                region = region,
                ownedHubCityIds = ownedHubIds,
                totalHubCount = totalHubs,
                totalFacilitiesInRegion = totalFacilities,
                totalFacilityLevelsInRegion = totalLevels,
                dominancePercent = dominancePct,
                isDominant = dominancePct >= 50,
                isMastered = dominancePct >= 100
            )
        }
    }

    /**
     * Generates 4 active Urgent Tenders across strategic Turkish industrial cities,
     * rotating every 30 minutes and matching real commodities & market prices.
     */
    fun computeActiveUrgentTenders(
        playerLevel: Int,
        inventory: List<InventoryEntity>,
        marketPrices: List<MarketPriceEntity>,
        completedIds: Set<String> = _completedTenderIds.value
    ): List<MapUrgentTender> {
        val nowMs = System.currentTimeMillis()
        val halfHourBucket = (nowMs / (30L * 60L * 1000L)).toInt()
        val remainingMinutes = (30 - ((nowMs / 60000L) % 30).toInt()).coerceIn(1, 30)

        val candidateHubs = listOf(
            Triple("istanbul", "İstanbul", "steel"),
            Triple("bursa", "Bursa", "fabric"),
            Triple("kocaeli", "Kocaeli", "refined_fuel"),
            Triple("izmir", "İzmir", "olive_oil"),
            Triple("ankara", "Ankara", "furniture"),
            Triple("konya", "Konya", "flour"),
            Triple("mersin", "Mersin", "packaged_food"),
            Triple("gaziantep", "Gaziantep", "cotton"),
            Triple("zonguldak", "Zonguldak", "coal"),
            Triple("sivas", "Sivas", "iron"),
            Triple("batman", "Batman", "crude_oil"),
            Triple("eskisehir", "Eskişehir", "glass")
        )

        val inventoryMap = inventory.associate { it.itemId.lowercase() to it.quantity }
        val priceMap = marketPrices.associate { it.itemId.lowercase() to it.price }
        val lvl = playerLevel.coerceAtLeast(1)

        return (0 until 4).map { slot ->
            val idx = ((halfHourBucket * 3) + slot * 2) % candidateHubs.size
            val (cityId, cityName, rawProductId) = candidateHubs[idx]
            val product = Product.values().find { it.id.equals(rawProductId, ignoreCase = true) }
                ?: Product.IRON
            val plate = PlateCityResolver.getPlate(cityId)
            val region = TurkishRegion.fromCityId(cityId)

            val tenderId = "tender_${halfHourBucket}_${slot}_${cityId}_${product.id}"
            val baseQty = (35 + (lvl * 15) + (slot * 20)).coerceIn(30, 450)
            val unitMarketPrice = priceMap[product.id.lowercase()] ?: product.basePrice
            val multiplier = 1.55f + (slot * 0.10f)
            val rewardCash = (baseQty * unitMarketPrice * multiplier).toLong().coerceAtLeast(180_000L)
            val rewardXp = 140 + (lvl * 15) + (slot * 25)
            val rewardGems = if (slot == 0 || slot == 3) 2 else 1

            val stockQty = inventoryMap[product.id.lowercase()] ?: 0
            val titlePair = when (slot % 3) {
                0 -> "⚡ OSB Acil Hammadde İhalesi" to "⚡ OIZ Urgent Supply Tender"
                1 -> "🚢 Liman İhracat Kervanı" to "🚢 Port Export Caravan"
                else -> "🏗️ Bölgesel Kalkınma Kontratı" to "🏗️ Regional Development Contract"
            }

            MapUrgentTender(
                id = tenderId,
                cityId = cityId,
                cityName = cityName,
                plate = plate,
                region = region,
                productId = product.id,
                productNameTr = product.getDisplayName(isEnglish = false),
                productNameEn = product.getDisplayName(isEnglish = true),
                requiredQuantity = baseQty,
                availableQuantityInStock = stockQty,
                rewardMoney = rewardCash,
                rewardXp = rewardXp,
                rewardGems = rewardGems,
                bonusMultiplierText = String.format(java.util.Locale.US, "+%%%d Prim", ((multiplier - 1f) * 100).roundToInt()),
                titleTr = titlePair.first,
                titleEn = titlePair.second,
                remainingMinutes = remainingMinutes,
                isCompleted = completedIds.contains(tenderId)
            )
        }
    }

    /**
     * Computes Player Achievement Badges & Prestige Titles based on live game state.
     */
    fun computeAchievements(
        player: PlayerEntity?,
        businesses: List<BusinessEntity>,
        inventory: List<InventoryEntity>,
        regionalDominance: List<RegionalDominanceInfo>,
        questState: DailyQuestState,
        researchLevels: Map<String, Int>,
        netWorth: Long,
        claimedTiers: Map<String, Int> = _claimedAchievementTiers.value
    ): List<AchievementBadge> {
        val totalFacilities = businesses.size.toLong()
        val activeRegionsCount = regionalDominance.count { it.ownedHubCount > 0 }.toLong()
        val totalStockTons = inventory.sumOf { it.quantity }.toLong()
        val totalRdLevels = researchLevels.values.sum().toLong()
        val questScore = (questState.completedQuestsCount + (questState.currentStreak * 2)).toLong()
        val wealthM = (netWorth / 1_000_000L).coerceAtLeast(0L)

        return listOf(
            buildBadge(
                id = "ach_industrial_empire",
                titleTr = "Anadolu Sanayi Devi",
                titleEn = "Anatolian Industrial Giant",
                descTr = "Türkiye genelinde üretim tesisi kur ve geliştir",
                descEn = "Build and expand production facilities across Turkey",
                emoji = "🏭",
                prestigeTr = "Sanayi Baronu",
                prestigeEn = "Industrial Baron",
                currentVal = totalFacilities,
                thresholds = listOf(1L, 3L, 7L, 14L),
                baseMoney = 500_000L,
                claimedRank = claimedTiers["ach_industrial_empire"] ?: 0
            ),
            buildBadge(
                id = "ach_regional_dominance",
                titleTr = "7 Bölge Ticaret Hakimi",
                titleEn = "7 Regions Trade Sovereign",
                descTr = "Farklı coğrafi bölgelerde sanayi üsleri kur",
                descEn = "Establish industrial hubs across distinct regions",
                emoji = "👑",
                prestigeTr = "Anadolu İmparatoru",
                prestigeEn = "Anatolian Emperor",
                currentVal = activeRegionsCount,
                thresholds = listOf(1L, 3L, 5L, 7L),
                baseMoney = 750_000L,
                claimedRank = claimedTiers["ach_regional_dominance"] ?: 0
            ),
            buildBadge(
                id = "ach_tycoon_wealth",
                titleTr = "Holding Hazine Lordu",
                titleEn = "Holding Treasury Lord",
                descTr = "Şirket net varlığını (Milyon ₺) büyüt",
                descEn = "Grow your company net worth (Million ₺)",
                emoji = "💎",
                prestigeTr = "Finans Milyarderi",
                prestigeEn = "Finance Billionaire",
                currentVal = wealthM,
                thresholds = listOf(5L, 25L, 100L, 500L),
                baseMoney = 900_000L,
                claimedRank = claimedTiers["ach_tycoon_wealth"] ?: 0
            ),
            buildBadge(
                id = "ach_logistics_fleet",
                titleTr = "Kervan & Stok Ustası",
                titleEn = "Caravan & Stock Master",
                descTr = "Depolarda yüksek tonajlı stratejik emtia bulundur",
                descEn = "Hold high-tonnage strategic commodities in storage",
                emoji = "🚛",
                prestigeTr = "Kervanbaşı",
                prestigeEn = "Caravan Master",
                currentVal = totalStockTons,
                thresholds = listOf(250L, 1000L, 3000L, 7500L),
                baseMoney = 450_000L,
                claimedRank = claimedTiers["ach_logistics_fleet"] ?: 0
            ),
            buildBadge(
                id = "ach_quest_streak",
                titleTr = "Kontrat & Seri Şampiyonu",
                titleEn = "Contract & Streak Champion",
                descTr = "Günlük kontratları tamamla ve serini koru",
                descEn = "Complete daily contracts and maintain your streak",
                emoji = "🎯",
                prestigeTr = "Baş Müteahhit",
                prestigeEn = "Prime Contractor",
                currentVal = questScore,
                thresholds = listOf(3L, 6L, 12L, 25L),
                baseMoney = 400_000L,
                claimedRank = claimedTiers["ach_quest_streak"] ?: 0
            ),
            buildBadge(
                id = "ach_rd_innovator",
                titleTr = "AR-GE & Teknoloji Öncüsü",
                titleEn = "R&D & Tech Pioneer",
                descTr = "AR-GE laboratuvarında teknoloji seviyelerini yükselt",
                descEn = "Upgrade technology levels in the R&D laboratory",
                emoji = "🔬",
                prestigeTr = "Teknoloji Vizyoneri",
                prestigeEn = "Tech Visionary",
                currentVal = totalRdLevels,
                thresholds = listOf(1L, 4L, 10L, 20L),
                baseMoney = 600_000L,
                claimedRank = claimedTiers["ach_rd_innovator"] ?: 0
            )
        )
    }

    private fun buildBadge(
        id: String,
        titleTr: String,
        titleEn: String,
        descTr: String,
        descEn: String,
        emoji: String,
        prestigeTr: String,
        prestigeEn: String,
        currentVal: Long,
        thresholds: List<Long>,
        baseMoney: Long,
        claimedRank: Int
    ): AchievementBadge {
        val currentTier = when {
            currentVal >= thresholds[3] -> AchievementTier.DIAMOND
            currentVal >= thresholds[2] -> AchievementTier.GOLD
            currentVal >= thresholds[1] -> AchievementTier.SILVER
            currentVal >= thresholds[0] -> AchievementTier.BRONZE
            else -> AchievementTier.LOCKED
        }
        val nextTier = when (currentTier) {
            AchievementTier.LOCKED -> AchievementTier.BRONZE
            AchievementTier.BRONZE -> AchievementTier.SILVER
            AchievementTier.SILVER -> AchievementTier.GOLD
            AchievementTier.GOLD -> AchievementTier.DIAMOND
            AchievementTier.DIAMOND -> null
        }
        val nextTarget = when (currentTier) {
            AchievementTier.LOCKED -> thresholds[0]
            AchievementTier.BRONZE -> thresholds[1]
            AchievementTier.SILVER -> thresholds[2]
            AchievementTier.GOLD -> thresholds[3]
            AchievementTier.DIAMOND -> thresholds[3]
        }

        val rewardTierMultiplier = (claimedRank + 1).coerceIn(1, 4)
        return AchievementBadge(
            id = id,
            titleTr = titleTr,
            titleEn = titleEn,
            descriptionTr = descTr,
            descriptionEn = descEn,
            badgeEmoji = emoji,
            prestigeTitleTr = prestigeTr,
            prestigeTitleEn = prestigeEn,
            currentTier = currentTier,
            nextTier = nextTier,
            currentValue = currentVal,
            nextTargetValue = nextTarget,
            claimedTierRank = claimedRank,
            rewardMoney = baseMoney * rewardTierMultiplier,
            rewardGems = rewardTierMultiplier * 2,
            rewardXp = 200 * rewardTierMultiplier
        )
    }
}

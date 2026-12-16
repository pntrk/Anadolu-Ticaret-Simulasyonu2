package com.example.citypanel

import com.example.data.BotTycoonManager
import com.example.data.BusinessEntity
import com.example.data.CityProfile
import com.example.data.InventoryEntity
import com.example.data.MarketPriceEntity
import com.example.data.MegaProject
import com.example.data.MultiplayerManager
import com.example.data.Product
import com.example.data.ProductTier
import com.example.data.cities
import kotlin.math.roundToInt

/**
 * Repository responsible for computing city-level supply, demand,
 * product fulfillment, and OSB facility ecosystem data.
 */
class CityPanelRepository {

    /**
     * Computes the complete consolidated economic state for a city.
     *
     * @param cityId Machine id of the province (e.g. "istanbul", "ankara", "bursa")
     * @param plate License plate number of the province (1..81)
     * @param cityName Turkish display name of the province
     * @param playerBusinesses All businesses owned by the player
     * @param playerInventory Current player inventory items
     * @param marketPrices Live market prices for products
     * @param megaProjects Active mega projects across the country
     */
    fun getCityEconomyData(
        cityId: String,
        plate: Int,
        cityName: String,
        playerBusinesses: List<BusinessEntity>,
        playerInventory: List<InventoryEntity>,
        marketPrices: List<MarketPriceEntity>,
        megaProjects: List<MegaProject>
    ): CityEconomyData {
        val cityProfile: CityProfile? = cities.find {
            it.id.equals(cityId, ignoreCase = true) ||
            it.name.equals(cityName, ignoreCase = true)
        }

        // 1. Facilities in this city
        val cityBusinesses = playerBusinesses.filter {
            it.cityId.equals(cityId, ignoreCase = true) ||
            it.cityId.equals(cityName, ignoreCase = true)
        }

        val allBots = BotTycoonManager.getAllBots()
        val botFacilitiesInCity = mutableListOf<Pair<String, Pair<com.example.data.BotTycoonProfile, com.example.data.PlayerFacilityInfo>>>()
        allBots.forEach { bot ->
            bot.facilities.forEach { fac ->
                if (fac.city.equals(cityName, ignoreCase = true) ||
                    fac.city.equals(cityId, ignoreCase = true) ||
                    bot.cityId.equals(cityId, ignoreCase = true)) {
                    botFacilitiesInCity.add(fac.name to (bot to fac))
                }
            }
        }

        val onlineInCity = MultiplayerManager.onlinePlayers.value.filter {
            it.city.equals(cityName, ignoreCase = true) ||
            it.city.equals(cityId, ignoreCase = true)
        }

        val cityMegaProjects = megaProjects.filter {
            it.cityId.equals(cityId, ignoreCase = true) ||
            it.cityId.equals(cityName, ignoreCase = true)
        }

        val allDbProducts = Product.values().toList()

        // 2. Map factory consumption demand per product
        val consumingFacilityTypesMap = mutableMapOf<String, MutableMap<String, Int>>() // productId -> (facilityTypeName -> count)

        // Player facilities consumption
        cityBusinesses.forEach { b ->
            val p = allDbProducts.find { it.facilityId == b.type }
            val facName = p?.id?.let { "${p.name} Tesisi" } ?: b.type
            p?.recipe?.forEach { req ->
                val map = consumingFacilityTypesMap.getOrPut(req.productId) { mutableMapOf() }
                map[facName] = (map[facName] ?: 0) + 1
            }
        }

        // Bot facilities consumption
        botFacilitiesInCity.forEach { (_, pair) ->
            val (_, fac) = pair
            val p = allDbProducts.find {
                it.facilityId.equals(fac.name, true) ||
                it.name.equals(fac.name, true) ||
                it.id.equals(fac.name, true)
            }
            val facName = p?.name ?: fac.name
            p?.recipe?.forEach { req ->
                val map = consumingFacilityTypesMap.getOrPut(req.productId) { mutableMapOf() }
                map[facName] = (map[facName] ?: 0) + 1
            }
        }

        // Online players facilities consumption
        onlineInCity.forEach { op ->
            op.facilities.forEach { fac ->
                val p = allDbProducts.find {
                    it.facilityId.equals(fac.name, true) ||
                    it.name.equals(fac.name, true) ||
                    it.id.equals(fac.name, true)
                }
                val facName = p?.name ?: fac.name
                p?.recipe?.forEach { req ->
                    val map = consumingFacilityTypesMap.getOrPut(req.productId) { mutableMapOf() }
                    map[facName] = (map[facName] ?: 0) + 1
                }
            }
        }

        // 3. Compute Supply & Demand for all 81 products
        val supplyDemandList = allDbProducts.map { prod ->
            var localStock = 0

            // A) Player stock in city
            val playerFac = cityBusinesses.find { it.type == prod.facilityId }
            if (playerFac != null) {
                val invQty = playerInventory.find { it.itemId == prod.id }?.quantity ?: 0
                localStock += invQty.coerceAtLeast(playerFac.level * 320)
            }

            // B) Bot holdings stock
            botFacilitiesInCity.forEach { (_, pair) ->
                val (bot, fac) = pair
                if (fac.name.contains(prod.name, true) || fac.name.contains(prod.id, true)) {
                    localStock += (fac.level * 420) + (bot.level * 50)
                }
            }

            // C) Online players stock
            onlineInCity.forEach { op ->
                val fac = op.facilities.find {
                    it.name.contains(prod.name, true) || it.name.contains(prod.id, true)
                }
                if (fac != null) {
                    localStock += (fac.level * 380) + (op.level * 40)
                }
            }

            // D) Consortium project warehouse stock
            cityMegaProjects.forEach { cp ->
                if (cp.targetProductId == prod.id) {
                    localStock += cp.warehouseStock + 150
                }
                val delivered = cp.slots.find { it.productId == prod.id }?.quantityDelivered ?: 0
                localStock += delivered
            }

            // E) Regional natural resource reserve
            if (cityProfile?.optimalProductIds?.contains(prod.id) == true) {
                localStock += ((cityProfile.economicMultiplier) * 350).toInt()
            }

            // Compute Local Demand
            var ingredientDemand = 0
            cityBusinesses.forEach { b ->
                val p = allDbProducts.find { it.facilityId == b.type }
                p?.recipe?.find { it.productId == prod.id }?.let { req ->
                    ingredientDemand += req.amountPerUnit * (b.level * 100)
                }
            }
            botFacilitiesInCity.forEach { (_, pair) ->
                val (_, fac) = pair
                val p = allDbProducts.find { it.facilityId.equals(fac.name, true) || it.name.equals(fac.name, true) }
                p?.recipe?.find { it.productId == prod.id }?.let { req ->
                    ingredientDemand += req.amountPerUnit * (fac.level * 90)
                }
            }
            cityMegaProjects.forEach { cp ->
                cp.slots.find { it.productId == prod.id }?.let { slot ->
                    ingredientDemand += (slot.quantityRequired - slot.quantityDelivered).coerceAtLeast(150)
                }
            }

            // Base urban consumer demand by product tier and economic scale
            val econMultiplier = cityProfile?.economicMultiplier ?: 1.0f
            val baseUrbanDemand = (when (prod.tier) {
                ProductTier.TIER_1 -> 1500
                ProductTier.TIER_2 -> 950
                ProductTier.TIER_3 -> 480
                ProductTier.TIER_4 -> 180
            } * econMultiplier).toInt()

            val hasLocalConsumers = consumingFacilityTypesMap.containsKey(prod.id)
            val totalTargetDemand = if (hasLocalConsumers || cityBusinesses.isNotEmpty() || botFacilitiesInCity.isNotEmpty()) {
                (ingredientDemand + baseUrbanDemand).coerceAtLeast(100)
            } else {
                // In empty cities without any industry, urban demand exists if tier 1/2 or zero if heavy strategic
                if (prod.tier == ProductTier.TIER_4) 0 else (baseUrbanDemand * 0.4f).toInt()
            }

            val isZeroDemand = totalTargetDemand == 0
            val percent = if (isZeroDemand) 0 else ((localStock.toFloat() / totalTargetDemand.toFloat()) * 100f).roundToInt()

            val demandingList = consumingFacilityTypesMap[prod.id]?.map { (facType, count) ->
                "${count}x $facType"
            } ?: emptyList()

            val marketPrice = marketPrices.find { it.itemId == prod.id }?.price ?: prod.basePrice

            ProductSupplyDemand(
                product = prod,
                localStock = localStock,
                localDemand = totalTargetDemand,
                fulfillmentPercent = percent,
                surplusAmount = maxOf(0, localStock - totalTargetDemand),
                deficitAmount = maxOf(0, totalTargetDemand - localStock),
                isZeroDemand = isZeroDemand,
                isExportReady = isZeroDemand && localStock > 0,
                demandingFacilityTypes = demandingList,
                demandingFacilityCount = demandingList.size,
                unitMarketPrice = marketPrice
            )
        }

        // 4. Build OSB Facility Groups by Holding
        val holdingGroups = mutableListOf<HoldingFacilityGroup>()

        // A) Player Holding (Pinned first if any facility exists)
        if (cityBusinesses.isNotEmpty()) {
            val playerFacilities = cityBusinesses.map { b ->
                val prod = allDbProducts.find { it.facilityId == b.type }
                val hourly = (b.level * 60 * (cityProfile?.productionSpeedMultiplier ?: 1.0f)).toInt()
                val ingredients = prod?.recipe?.map { req ->
                    val ingProd = allDbProducts.find { it.id == req.productId } ?: prod
                    val fulfillment = supplyDemandList.find { it.product.id == req.productId }?.fulfillmentPercent ?: 50
                    ConsumedIngredientInfo(
                        product = ingProd,
                        amountPerUnit = req.amountPerUnit,
                        cityFulfillmentPercent = fulfillment
                    )
                } ?: emptyList()

                val isMissingInput = ingredients.any { it.cityFulfillmentPercent < 25 }
                val status = if (isMissingInput) FacilityOperationalStatus.INPUT_MISSING else FacilityOperationalStatus.ACTIVE
                val statusDesc = if (isMissingInput)
                    "Hammadde tedarikinde yerel açık var (%${ingredients.minOfOrNull { it.cityFulfillmentPercent } ?: 0})."
                else
                    "Tüm hammadde girdileri tam kapasite karşılanıyor, kesintisiz üretimde."

                CityFacility(
                    id = "PLAYER_${b.id}",
                    name = prod?.name?.let { "$it Üretim Tesisi" } ?: b.type,
                    type = b.type,
                    level = b.level,
                    holdingName = "Senin Holdingin",
                    ownerName = "Siz",
                    isPlayerOwned = true,
                    consortiumName = null,
                    outputProducts = if (prod != null) listOf(prod) else emptyList(),
                    hourlyProduction = hourly,
                    periodProduction = hourly * 24,
                    capacityUtilization = if (status == FacilityOperationalStatus.INPUT_MISSING) 0.65f else 0.95f,
                    status = status,
                    statusDescription = statusDesc,
                    consumedIngredients = ingredients,
                    showFacilityStock = false
                )
            }

            holdingGroups.add(
                HoldingFacilityGroup(
                    holdingId = "HOLDING_PLAYER",
                    holdingName = "Senin Holdingin",
                    isPlayerHolding = true,
                    avatarColor = 0xFFFFD700,
                    badge = "👑 Senin Holdingin",
                    facilities = playerFacilities
                )
            )
        }

        // B) Bot Holdings in this city
        val groupedBotFacilities = botFacilitiesInCity.groupBy { it.second.first }
        groupedBotFacilities.forEach { (bot, facPairs) ->
            val botFacilities = facPairs.map { (facName, pair) ->
                val (_, fac) = pair
                val prod = allDbProducts.find {
                    it.facilityId.equals(facName, true) ||
                    it.name.equals(facName, true) ||
                    it.id.equals(facName, true)
                }
                val hourly = (fac.level * 55 * (cityProfile?.productionSpeedMultiplier ?: 1.0f)).toInt()
                val ingredients = prod?.recipe?.map { req ->
                    val ingProd = allDbProducts.find { it.id == req.productId } ?: prod
                    val fulfillment = supplyDemandList.find { it.product.id == req.productId }?.fulfillmentPercent ?: 60
                    ConsumedIngredientInfo(
                        product = ingProd,
                        amountPerUnit = req.amountPerUnit,
                        cityFulfillmentPercent = fulfillment
                    )
                } ?: emptyList()

                val isMissingInput = ingredients.any { it.cityFulfillmentPercent < 20 }
                val status = if (isMissingInput) FacilityOperationalStatus.INPUT_MISSING else FacilityOperationalStatus.ACTIVE
                val statusDesc = if (isMissingInput)
                    "Hammadde tedarikinde yerel darboğaz yaşanıyor."
                else
                    "Endüstriyel hatlar aktif çalışıyor, yüksek verim."

                CityFacility(
                    id = "BOT_${bot.id}_${fac.name}",
                    name = fac.name,
                    type = fac.category,
                    level = fac.level,
                    holdingName = bot.companyName,
                    ownerName = bot.name,
                    isPlayerOwned = false,
                    consortiumName = null,
                    outputProducts = if (prod != null) listOf(prod) else emptyList(),
                    hourlyProduction = hourly,
                    periodProduction = hourly * 24,
                    capacityUtilization = if (status == FacilityOperationalStatus.INPUT_MISSING) 0.58f else 0.92f,
                    status = status,
                    statusDescription = statusDesc,
                    consumedIngredients = ingredients,
                    showFacilityStock = false
                )
            }

            holdingGroups.add(
                HoldingFacilityGroup(
                    holdingId = bot.id,
                    holdingName = bot.companyName,
                    isPlayerHolding = false,
                    avatarColor = bot.avatarColor,
                    badge = bot.badge,
                    facilities = botFacilities
                )
            )
        }

        // 5. Aggregate summary figures
        val totalFacilitiesCount = holdingGroups.sumOf { it.facilityCount }
        val totalHoldingsCount = holdingGroups.size

        val surplusCount = supplyDemandList.count { it.surplusAmount > 0 }
        val deficitCount = supplyDemandList.count { it.deficitAmount > 0 && !it.isZeroDemand }

        // Top 3 investment opportunities: highest unmet demand
        val topOpportunities = supplyDemandList
            .filter { !it.isZeroDemand && it.deficitAmount > 0 }
            .sortedByDescending { it.deficitAmount }
            .take(3)
            .map {
                ProductOpportunity(
                    product = it.product,
                    deficitAmount = it.deficitAmount,
                    fulfillmentPercent = it.fulfillmentPercent
                )
            }

        val isEmptyCity = totalFacilitiesCount == 0

        return CityEconomyData(
            cityId = cityId,
            plate = plate,
            cityName = cityName,
            totalFacilities = totalFacilitiesCount,
            totalHoldings = totalHoldingsCount,
            topOpportunities = topOpportunities,
            surplusProductCount = surplusCount,
            deficitProductCount = deficitCount,
            facilityCount = totalFacilitiesCount,
            lastUpdatedMinutesAgo = 2,
            allSupplyDemand = supplyDemandList,
            holdingGroups = holdingGroups,
            isEmptyCity = isEmptyCity
        )
    }
}

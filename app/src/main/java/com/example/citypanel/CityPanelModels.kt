package com.example.citypanel

import com.example.data.Product
import com.example.data.ProductTier

/**
 * Operational status of an industrial facility in OSB.
 */
enum class FacilityOperationalStatus {
    ACTIVE,         // 🟢 Active running at full/near capacity
    INPUT_MISSING,  // 🟡 Raw material/recipe inputs partially missing
    STOPPED         // ⚪ Inactive / halted
}

/**
 * Information about a consumed raw material ingredient required by a facility.
 *
 * @property product The required input product.
 * @property amountPerUnit Quantity needed per production cycle.
 * @property cityFulfillmentPercent Current local supply coverage in this city (0..100%).
 */
data class ConsumedIngredientInfo(
    val product: Product,
    val amountPerUnit: Int,
    val cityFulfillmentPercent: Int
)

/**
 * An industrial facility operating within the city's Organized Industrial Zone (OSB).
 *
 * Note: [showFacilityStock] is explicitly false per requirements (facility warehouse stock is hidden).
 */
data class CityFacility(
    val id: String,
    val name: String,
    val type: String,
    val level: Int,
    val holdingName: String,
    val ownerName: String,
    val isPlayerOwned: Boolean,
    val consortiumName: String? = null,
    val outputProducts: List<Product>,
    val hourlyProduction: Int,
    val periodProduction: Int,
    val capacityUtilization: Float, // 0.0f..1.0f
    val status: FacilityOperationalStatus,
    val statusDescription: String,
    val consumedIngredients: List<ConsumedIngredientInfo>,
    val showFacilityStock: Boolean = false
)

/**
 * A holding company with its grouped facilities in the city.
 * Player's holding is flagged with [isPlayerHolding] to be pinned at the top.
 */
data class HoldingFacilityGroup(
    val holdingId: String,
    val holdingName: String,
    val isPlayerHolding: Boolean,
    val avatarColor: Long,
    val badge: String,
    val facilities: List<CityFacility>
) {
    val facilityCount: Int
        get() = facilities.size
}

/**
 * Supply and demand statistics for a single product within a city.
 */
data class ProductSupplyDemand(
    val product: Product,
    val localStock: Int,
    val localDemand: Int,
    val fulfillmentPercent: Int, // 0..100+
    val surplusAmount: Int,      // maxOf(0, localStock - localDemand)
    val deficitAmount: Int,      // maxOf(0, localDemand - localStock)
    val isZeroDemand: Boolean,   // localDemand == 0
    val isExportReady: Boolean,  // localDemand == 0 && localStock > 0
    val demandingFacilityTypes: List<String>, // e.g. ["Çelik Haddehanesi (x2)", "Otomotiv Fabrikası (x1)"]
    val demandingFacilityCount: Int,
    val unitMarketPrice: Long
)

/**
 * Top investment opportunity item (highest unmet demand).
 */
data class ProductOpportunity(
    val product: Product,
    val deficitAmount: Int,
    val fulfillmentPercent: Int
)

/**
 * Complete consolidated economic dataset for a city.
 */
data class CityEconomyData(
    val cityId: String,
    val plate: Int,
    val cityName: String,
    val totalFacilities: Int,
    val totalHoldings: Int,
    val topOpportunities: List<ProductOpportunity>,
    val surplusProductCount: Int, // X ürün bol
    val deficitProductCount: Int, // Y ürün açık
    val facilityCount: Int,       // Z tesis
    val lastUpdatedMinutesAgo: Int,
    val allSupplyDemand: List<ProductSupplyDemand>,
    val holdingGroups: List<HoldingFacilityGroup>,
    val isEmptyCity: Boolean
)

/**
 * Sub-screens navigable within the City Panel bottom sheet.
 */
enum class CityPanelTab {
    OVERVIEW,
    DEMAND,
    SUPPLY,
    OSB
}

/**
 * Sorting options for the Demand screen.
 */
enum class DemandSortOption {
    LARGEST_DEFICIT,      // En büyük açık
    LOWEST_FULFILLMENT,   // En düşük karşılama
    ALPHABETICAL          // A–Z
}

/**
 * Sorting options for the Supply screen.
 */
enum class SupplySortOption {
    MOST_ABUNDANT,        // En bol
    LEAST_ABUNDANT,       // En az
    ALPHABETICAL          // A–Z
}

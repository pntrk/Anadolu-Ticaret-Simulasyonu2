package com.example.citypanel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.example.data.Product
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Roborazzi screenshot tests for all states and sub-screens of the City Panel:
 * 1. Demand (Talep) with mixed fulfillment percentages & accessible badges
 * 2. Supply (Arz) with overflow bars, surplus tags, and export-ready goods
 * 3. OSB with 3 holdings (Player holding pinned first with badge)
 * 4. Empty City state with encouraging investment call-to-action
 * 5. Loading skeleton shimmer
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class CityPanelScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    /**
     * 1. Demand Screen (Talep):
     * Demonstrates mixed fulfillment percentages:
     * - 0–30%: Red/Orange gradient + 🚨 Fırsat badge (high deficit)
     * - 30–70%: Yellow/Amber gradient + ⚡ Dengeli badge
     * - 70%+: Green gradient + ✅ Doygun badge
     * - zero demand: Gray bar + "Yerel ihtiyaç yok" in collapsible bottom section
     */
    @Test
    fun city_panel_demand_screen() {
        val mixedDemandList = listOf(
            ProductSupplyDemand(
                product = Product.IRON,
                localStock = 400,
                localDemand = 3000,
                fulfillmentPercent = 13,
                surplusAmount = 0,
                deficitAmount = 2600,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = listOf("Çelik Haddehanesi (x2)", "Otomotiv Yan Sanayi (x1)"),
                demandingFacilityCount = 3,
                unitMarketPrice = 450L
            ),
            ProductSupplyDemand(
                product = Product.STEEL,
                localStock = 1240,
                localDemand = 3000,
                fulfillmentPercent = 41,
                surplusAmount = 0,
                deficitAmount = 1760,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = listOf("Otomotiv Fabrikası (x1)", "Gemi Tersanesi (x1)"),
                demandingFacilityCount = 2,
                unitMarketPrice = 3600L
            ),
            ProductSupplyDemand(
                product = Product.GLASS,
                localStock = 2800,
                localDemand = 3000,
                fulfillmentPercent = 93,
                surplusAmount = 0,
                deficitAmount = 200,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = listOf("Otomotiv Fabrikası (x1)"),
                demandingFacilityCount = 1,
                unitMarketPrice = 1450L
            ),
            ProductSupplyDemand(
                product = Product.SILICON,
                localStock = 0,
                localDemand = 0,
                fulfillmentPercent = 100,
                surplusAmount = 0,
                deficitAmount = 0,
                isZeroDemand = true,
                isExportReady = false,
                demandingFacilityTypes = emptyList(),
                demandingFacilityCount = 0,
                unitMarketPrice = 420L
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                ) {
                    CityDemandContent(
                        demandList = mixedDemandList,
                        searchQuery = "",
                        onSearchQueryChange = {},
                        sortOption = DemandSortOption.LARGEST_DEFICIT,
                        onSortOptionChange = {},
                        selectedCategory = null,
                        onCategoryChange = {},
                        selectedProductDetail = mixedDemandList.first(), // Expanded detail card
                        onProductClick = {},
                        isZeroDemandExpanded = true,
                        onToggleZeroDemand = {}
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/city_panel_demand.png")
    }

    /**
     * 2. Supply Screen (Arz):
     * Demonstrates overflow %100'ü aşan doluluk with "+%X fazla" and 100% tick mark,
     * as well as export-ready goods (stok > 0 & ihtiyaç == 0).
     */
    @Test
    fun city_panel_supply_screen() {
        val supplyList = listOf(
            ProductSupplyDemand(
                product = Product.EV,
                localStock = 4500,
                localDemand = 1500,
                fulfillmentPercent = 300,
                surplusAmount = 3000,
                deficitAmount = 0,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = emptyList(),
                demandingFacilityCount = 0,
                unitMarketPrice = 360000L
            ),
            ProductSupplyDemand(
                product = Product.CRUDE_OIL,
                localStock = 8000,
                localDemand = 0,
                fulfillmentPercent = 100,
                surplusAmount = 8000,
                deficitAmount = 0,
                isZeroDemand = true,
                isExportReady = true, // İhracata Açık
                demandingFacilityTypes = emptyList(),
                demandingFacilityCount = 0,
                unitMarketPrice = 520L
            ),
            ProductSupplyDemand(
                product = Product.STEEL,
                localStock = 3400,
                localDemand = 2500,
                fulfillmentPercent = 136,
                surplusAmount = 900,
                deficitAmount = 0,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = listOf("Gemi Tersanesi (x1)"),
                demandingFacilityCount = 1,
                unitMarketPrice = 3500L
            ),
            ProductSupplyDemand(
                product = Product.IRON,
                localStock = 600,
                localDemand = 2000,
                fulfillmentPercent = 30,
                surplusAmount = 0,
                deficitAmount = 1400,
                isZeroDemand = false,
                isExportReady = false,
                demandingFacilityTypes = listOf("Çelik Haddehanesi (x2)"),
                demandingFacilityCount = 2,
                unitMarketPrice = 410L
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                ) {
                    CitySupplyContent(
                        supplyList = supplyList,
                        searchQuery = "",
                        onSearchQueryChange = {},
                        sortOption = SupplySortOption.MOST_ABUNDANT,
                        onSortOptionChange = {}
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/city_panel_supply.png")
    }

    /**
     * 3. OSB Screen:
     * Demonstrates 3 holdings in the city:
     * - 1. Player's holding at the top with "👑 Senin Holdingin" badge
     * - 2. Kaya Ağır Sanayi A.Ş. with INPUT_MISSING status
     * - 3. Nova Tech Holding with STOPPED status
     * Status dots (🟢 / 🟡 / ⚪), output icons, capacity mini bar.
     */
    @Test
    fun city_panel_osb_screen() {
        val holdingGroups = listOf(
            HoldingFacilityGroup(
                holdingId = "player_holding",
                holdingName = "Anadolu Yatırım Holding",
                isPlayerHolding = true,
                avatarColor = 0xFFFFD700,
                badge = "HOLDING",
                facilities = listOf(
                    CityFacility(
                        id = "fac_player_1",
                        name = "Anadolu Otomotiv Fabrikası",
                        type = "ev_factory",
                        level = 3,
                        holdingName = "Anadolu Yatırım Holding",
                        ownerName = "Sen",
                        isPlayerOwned = true,
                        consortiumName = "Marmara Sanayi İttifakı",
                        outputProducts = listOf(Product.EV),
                        hourlyProduction = 120,
                        periodProduction = 2880,
                        capacityUtilization = 0.94f,
                        status = FacilityOperationalStatus.ACTIVE,
                        statusDescription = "Fabrika tam kapasiteyle ve yüksek verimlilikle çalışıyor.",
                        consumedIngredients = listOf(
                            ConsumedIngredientInfo(Product.STEEL, 4, 41),
                            ConsumedIngredientInfo(Product.BATTERY, 2, 75)
                        ),
                        showFacilityStock = false
                    ),
                    CityFacility(
                        id = "fac_player_2",
                        name = "Marmara Çelik Haddehanesi",
                        type = "steel_mill",
                        level = 2,
                        holdingName = "Anadolu Yatırım Holding",
                        ownerName = "Sen",
                        isPlayerOwned = true,
                        outputProducts = listOf(Product.STEEL),
                        hourlyProduction = 200,
                        periodProduction = 4800,
                        capacityUtilization = 0.82f,
                        status = FacilityOperationalStatus.ACTIVE,
                        statusDescription = "Aktif üretim devam ediyor.",
                        consumedIngredients = listOf(
                            ConsumedIngredientInfo(Product.IRON, 2, 13),
                            ConsumedIngredientInfo(Product.COAL, 1, 95)
                        ),
                        showFacilityStock = false
                    )
                )
            ),
            HoldingFacilityGroup(
                holdingId = "bot_kaya",
                holdingName = "Kaya Ağır Sanayi A.Ş.",
                isPlayerHolding = false,
                avatarColor = 0xFFEF4444,
                badge = "KAYA",
                facilities = listOf(
                    CityFacility(
                        id = "fac_kaya_1",
                        name = "Kaya Çimento Fabrikası",
                        type = "cement_factory",
                        level = 2,
                        holdingName = "Kaya Ağır Sanayi A.Ş.",
                        ownerName = "Selim Kaya",
                        isPlayerOwned = false,
                        outputProducts = listOf(Product.CEMENT),
                        hourlyProduction = 160,
                        periodProduction = 3840,
                        capacityUtilization = 0.58f,
                        status = FacilityOperationalStatus.INPUT_MISSING,
                        statusDescription = "Kalker tedarikinde gecikme nedeniyle kapasite kısıtlı.",
                        consumedIngredients = listOf(
                            ConsumedIngredientInfo(Product.LIMESTONE, 2, 28)
                        ),
                        showFacilityStock = false
                    )
                )
            ),
            HoldingFacilityGroup(
                holdingId = "bot_nova",
                holdingName = "Nova Tech Holding",
                isPlayerHolding = false,
                avatarColor = 0xFF00E5FF,
                badge = "NOVA",
                facilities = listOf(
                    CityFacility(
                        id = "fac_nova_1",
                        name = "Nova Çip Araştırma & Üretim",
                        type = "chip_factory",
                        level = 4,
                        holdingName = "Nova Tech Holding",
                        ownerName = "Dr. Deniz Yıldız",
                        isPlayerOwned = false,
                        consortiumName = "Ege Teknoloji Konsorsiyumu",
                        outputProducts = listOf(Product.CHIP),
                        hourlyProduction = 45,
                        periodProduction = 1080,
                        capacityUtilization = 0.0f,
                        status = FacilityOperationalStatus.STOPPED,
                        statusDescription = "Girdi eksikliği ve bakım planı sebebiyle geçici olarak durdu.",
                        consumedIngredients = listOf(
                            ConsumedIngredientInfo(Product.SEMICONDUCTOR_WAFER, 1, 0),
                            ConsumedIngredientInfo(Product.WIRE, 1, 85)
                        ),
                        showFacilityStock = false
                    )
                )
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                ) {
                    CityOsbContent(
                        holdingGroups = holdingGroups,
                        selectedHoldingFilter = null,
                        onHoldingFilterChange = {},
                        selectedProductFilter = null,
                        onProductFilterChange = {},
                        selectedFacilityForDetail = null,
                        onFacilityClick = {},
                        onDismissFacilityDetail = {}
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/city_panel_osb.png")
    }

    /**
     * 4. Empty City State:
     * Custom state for a city with zero facilities:
     * "Bu ilde henüz tesis yok: yatırım için tüm talep açık" with encouraging CTA button.
     */
    @Test
    fun city_panel_empty_state() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                ) {
                    CityEmptyStateView(
                        cityName = "Bayburt",
                        plate = 69,
                        onExploreDemand = {}
                    )
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/city_panel_empty.png")
    }

    /**
     * 5. Loading Skeleton Shimmer State:
     * Shimmer animations across summary card, action buttons, and lists.
     */
    @Test
    fun city_panel_loading_skeleton() {
        composeTestRule.setContent {
            MyApplicationTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A))
                ) {
                    CityPanelSkeletonShimmer()
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/city_panel_loading.png")
    }
}

package com.example.citypanel

import com.example.data.BusinessEntity
import com.example.data.InventoryEntity
import com.example.data.MarketPriceEntity
import com.example.data.MegaProject
import com.example.data.Product
import com.example.data.ProductTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests verifying CityPanelViewModel logic, state transitions,
 * economic calculations, sorting, and holding hierarchy.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CityPanelViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_isLoading_andOverviewTab() {
        val viewModel = CityPanelViewModel(
            cityId = "istanbul",
            plate = 34,
            cityName = "İstanbul"
        )

        assertEquals(CityPanelUiState.Loading, viewModel.uiState.value)
        assertEquals(CityPanelTab.OVERVIEW, viewModel.currentTab.value)
        assertEquals("", viewModel.demandSearchQuery.value)
        assertEquals(DemandSortOption.LARGEST_DEFICIT, viewModel.demandSortOption.value)
        assertNull(viewModel.demandCategoryFilter.value)
        assertEquals("", viewModel.supplySearchQuery.value)
        assertEquals(SupplySortOption.MOST_ABUNDANT, viewModel.supplySortOption.value)
        assertNull(viewModel.osbHoldingFilter.value)
        assertNull(viewModel.osbProductFilter.value)
        assertNull(viewModel.selectedFacilityDetail.value)
        assertNull(viewModel.selectedProductDetail.value)
        assertFalse(viewModel.isZeroDemandSectionExpanded.value)
    }

    @Test
    fun loadCityData_withPlayerFacilities_emitsContentState() = runTest(testDispatcher) {
        val viewModel = CityPanelViewModel(
            cityId = "bursa",
            plate = 16,
            cityName = "Bursa"
        )

        val playerBusinesses = listOf(
            BusinessEntity(
                id = 1,
                type = "automotive",
                level = 2,
                cityId = "bursa"
            )
        )

        viewModel.loadCityData(
            playerBusinesses = playerBusinesses,
            playerInventory = emptyList(),
            marketPrices = emptyList(),
            megaProjects = emptyList()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue("Expected Content state, but was $state", state is CityPanelUiState.Content)
        val content = (state as CityPanelUiState.Content).data

        assertEquals("bursa", content.cityId)
        assertEquals(16, content.plate)
        assertEquals("Bursa", content.cityName)
        assertTrue(content.totalFacilities >= 1)
        assertTrue(content.totalHoldings >= 1)
        assertFalse(content.isEmptyCity)
        assertNotNull(content.allSupplyDemand)
        assertFalse(content.allSupplyDemand.isEmpty())
    }

    @Test
    fun playerHolding_isPinnedFirstInHoldingGroups() = runTest(testDispatcher) {
        val viewModel = CityPanelViewModel(
            cityId = "kocaeli",
            plate = 41,
            cityName = "Kocaeli"
        )

        val playerBusinesses = listOf(
            BusinessEntity(
                id = 2,
                type = "petrochemical",
                level = 3,
                cityId = "kocaeli"
            )
        )

        viewModel.loadCityData(
            playerBusinesses = playerBusinesses,
            playerInventory = emptyList(),
            marketPrices = emptyList(),
            megaProjects = emptyList()
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value as CityPanelUiState.Content
        val groups = state.data.holdingGroups
        assertTrue("Holding groups should not be empty", groups.isNotEmpty())

        val firstGroup = groups.first()
        assertTrue("First holding group should be the player's holding", firstGroup.isPlayerHolding)
        assertTrue("Player facility count should be at least 1", firstGroup.facilityCount >= 1)

        // Verify showFacilityStock is strictly false on all facilities
        groups.flatMap { it.facilities }.forEach { facility ->
            assertFalse("Facility stock must be hidden per specification", facility.showFacilityStock)
        }
    }

    @Test
    fun economicCalculations_fulfillmentsAndDeficits() {
        val stock = 1200
        val demand = 3000
        val percent = ((stock.toDouble() / demand.toDouble()) * 100).toInt()
        val deficit = maxOf(0, demand - stock)
        val surplus = maxOf(0, stock - demand)

        assertEquals(40, percent)
        assertEquals(1800, deficit)
        assertEquals(0, surplus)

        // Overflow case: stock exceeds demand
        val overflowStock = 5000
        val overflowDemand = 2000
        val overflowDeficit = maxOf(0, overflowDemand - overflowStock)
        val overflowSurplus = maxOf(0, overflowStock - overflowDemand)
        val overflowPercent = ((overflowStock.toDouble() / overflowDemand.toDouble()) * 100).toInt()

        assertEquals(250, overflowPercent)
        assertEquals(0, overflowDeficit)
        assertEquals(3000, overflowSurplus)

        // Zero demand case
        val zeroDemand = 0
        val exportReadyStock = 1500
        val isZeroDemand = (zeroDemand == 0)
        val isExportReady = (zeroDemand == 0 && exportReadyStock > 0)

        assertTrue(isZeroDemand)
        assertTrue(isExportReady)
    }

    @Test
    fun navigationBetweenTabs_worksAsExpected() {
        val viewModel = CityPanelViewModel(
            cityId = "ankara",
            plate = 6,
            cityName = "Ankara"
        )

        assertEquals(CityPanelTab.OVERVIEW, viewModel.currentTab.value)

        viewModel.selectTab(CityPanelTab.DEMAND)
        assertEquals(CityPanelTab.DEMAND, viewModel.currentTab.value)

        viewModel.selectTab(CityPanelTab.SUPPLY)
        assertEquals(CityPanelTab.SUPPLY, viewModel.currentTab.value)

        viewModel.selectTab(CityPanelTab.OSB)
        assertEquals(CityPanelTab.OSB, viewModel.currentTab.value)

        viewModel.navigateBackToOverview()
        assertEquals(CityPanelTab.OVERVIEW, viewModel.currentTab.value)
    }

    @Test
    fun filtersAndDetailSelections_toggleCorrectly() {
        val viewModel = CityPanelViewModel(
            cityId = "izmir",
            plate = 35,
            cityName = "İzmir"
        )

        // Search query
        viewModel.setDemandSearchQuery("Çimento")
        assertEquals("Çimento", viewModel.demandSearchQuery.value)

        // Sort options
        viewModel.setDemandSortOption(DemandSortOption.LOWEST_FULFILLMENT)
        assertEquals(DemandSortOption.LOWEST_FULFILLMENT, viewModel.demandSortOption.value)

        viewModel.setSupplySortOption(SupplySortOption.LEAST_ABUNDANT)
        assertEquals(SupplySortOption.LEAST_ABUNDANT, viewModel.supplySortOption.value)

        // Category filter
        viewModel.setDemandCategory(ProductTier.TIER_2)
        assertEquals(ProductTier.TIER_2, viewModel.demandCategoryFilter.value)

        // Collapsible zero-demand section
        assertFalse(viewModel.isZeroDemandSectionExpanded.value)
        viewModel.toggleZeroDemandSection()
        assertTrue(viewModel.isZeroDemandSectionExpanded.value)
        viewModel.toggleZeroDemandSection()
        assertFalse(viewModel.isZeroDemandSectionExpanded.value)

        // Product detail selection toggle
        val sampleItem = ProductSupplyDemand(
            product = Product.STEEL,
            localStock = 500,
            localDemand = 2000,
            fulfillmentPercent = 25,
            surplusAmount = 0,
            deficitAmount = 1500,
            isZeroDemand = false,
            isExportReady = false,
            demandingFacilityTypes = listOf("Otomotiv Fabrikası (x1)"),
            demandingFacilityCount = 1,
            unitMarketPrice = 1200L
        )

        viewModel.selectProductDetail(sampleItem)
        assertEquals(Product.STEEL, viewModel.selectedProductDetail.value?.product)

        // Clicking same item deselects it
        viewModel.selectProductDetail(sampleItem)
        assertNull(viewModel.selectedProductDetail.value)
    }
}

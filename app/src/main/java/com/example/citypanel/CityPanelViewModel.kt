package com.example.citypanel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BusinessEntity
import com.example.data.InventoryEntity
import com.example.data.MarketPriceEntity
import com.example.data.MegaProject
import com.example.data.ProductTier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Sealed UI states for the City Panel.
 */
sealed interface CityPanelUiState {
    object Loading : CityPanelUiState

    data class Empty(
        val cityName: String,
        val plate: Int,
        val emptyMessage: String
    ) : CityPanelUiState

    data class Error(
        val message: String,
        val onRetry: () -> Unit
    ) : CityPanelUiState

    data class Content(
        val data: CityEconomyData
    ) : CityPanelUiState
}

/**
 * ViewModel managing the state, filters, sub-screens, and unidirectional flow of the City Panel.
 */
class CityPanelViewModel(
    val cityId: String,
    val plate: Int,
    val cityName: String,
    private val repository: CityPanelRepository = CityPanelRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<CityPanelUiState>(CityPanelUiState.Loading)
    val uiState: StateFlow<CityPanelUiState> = _uiState.asStateFlow()

    // Sub-screen navigation within the panel
    private val _currentTab = MutableStateFlow(CityPanelTab.OVERVIEW)
    val currentTab: StateFlow<CityPanelTab> = _currentTab.asStateFlow()

    // Demand Screen Filters
    private val _demandSearchQuery = MutableStateFlow("")
    val demandSearchQuery: StateFlow<String> = _demandSearchQuery.asStateFlow()

    private val _demandSortOption = MutableStateFlow(DemandSortOption.LARGEST_DEFICIT)
    val demandSortOption: StateFlow<DemandSortOption> = _demandSortOption.asStateFlow()

    private val _demandCategoryFilter = MutableStateFlow<ProductTier?>(null)
    val demandCategoryFilter: StateFlow<ProductTier?> = _demandCategoryFilter.asStateFlow()

    // Supply Screen Filters
    private val _supplySearchQuery = MutableStateFlow("")
    val supplySearchQuery: StateFlow<String> = _supplySearchQuery.asStateFlow()

    private val _supplySortOption = MutableStateFlow(SupplySortOption.MOST_ABUNDANT)
    val supplySortOption: StateFlow<SupplySortOption> = _supplySortOption.asStateFlow()

    // OSB Screen Filters
    private val _osbHoldingFilter = MutableStateFlow<String?>(null)
    val osbHoldingFilter: StateFlow<String?> = _osbHoldingFilter.asStateFlow()

    private val _osbProductFilter = MutableStateFlow<String?>(null)
    val osbProductFilter: StateFlow<String?> = _osbProductFilter.asStateFlow()

    // Selected Facility for Detail Sub-Sheet
    private val _selectedFacilityDetail = MutableStateFlow<CityFacility?>(null)
    val selectedFacilityDetail: StateFlow<CityFacility?> = _selectedFacilityDetail.asStateFlow()

    // Selected Product for Expanded Detail Card
    private val _selectedProductDetail = MutableStateFlow<ProductSupplyDemand?>(null)
    val selectedProductDetail: StateFlow<ProductSupplyDemand?> = _selectedProductDetail.asStateFlow()

    // Collapsible section state for zero-demand products in Demand screen
    private val _isZeroDemandSectionExpanded = MutableStateFlow(false)
    val isZeroDemandSectionExpanded: StateFlow<Boolean> = _isZeroDemandSectionExpanded.asStateFlow()

    /**
     * Loads and computes city economic data.
     */
    fun loadCityData(
        playerBusinesses: List<BusinessEntity>,
        playerInventory: List<InventoryEntity>,
        marketPrices: List<MarketPriceEntity>,
        megaProjects: List<MegaProject>,
        simulateLoadingDelay: Boolean = false
    ) {
        viewModelScope.launch {
            _uiState.value = CityPanelUiState.Loading
            if (simulateLoadingDelay) {
                delay(350)
            }
            try {
                val data = repository.getCityEconomyData(
                    cityId = cityId,
                    plate = plate,
                    cityName = cityName,
                    playerBusinesses = playerBusinesses,
                    playerInventory = playerInventory,
                    marketPrices = marketPrices,
                    megaProjects = megaProjects
                )

                if (data.isEmptyCity) {
                    _uiState.value = CityPanelUiState.Empty(
                        cityName = cityName,
                        plate = plate,
                        emptyMessage = "Bu ilde henüz tesis yok: yatırım için tüm talep açık!"
                    )
                } else {
                    _uiState.value = CityPanelUiState.Content(data)
                }
            } catch (e: Exception) {
                _uiState.value = CityPanelUiState.Error(
                    message = e.localizedMessage ?: "Veriler yüklenirken bir hata oluştu.",
                    onRetry = {
                        loadCityData(playerBusinesses, playerInventory, marketPrices, megaProjects)
                    }
                )
            }
        }
    }

    fun selectTab(tab: CityPanelTab) {
        _currentTab.value = tab
    }

    fun navigateBackToOverview() {
        _currentTab.value = CityPanelTab.OVERVIEW
        _selectedFacilityDetail.value = null
    }

    fun setDemandSearchQuery(query: String) {
        _demandSearchQuery.value = query
    }

    fun setDemandSortOption(option: DemandSortOption) {
        _demandSortOption.value = option
    }

    fun setDemandCategory(tier: ProductTier?) {
        _demandCategoryFilter.value = tier
    }

    fun setSupplySearchQuery(query: String) {
        _supplySearchQuery.value = query
    }

    fun setSupplySortOption(option: SupplySortOption) {
        _supplySortOption.value = option
    }

    fun setOsbHoldingFilter(holdingName: String?) {
        _osbHoldingFilter.value = holdingName
    }

    fun setOsbProductFilter(productId: String?) {
        _osbProductFilter.value = productId
    }

    fun selectFacility(facility: CityFacility?) {
        _selectedFacilityDetail.value = facility
    }

    fun selectProductDetail(product: ProductSupplyDemand?) {
        _selectedProductDetail.value = if (_selectedProductDetail.value?.product?.id == product?.product?.id) null else product
    }

    fun toggleZeroDemandSection() {
        _isZeroDemandSectionExpanded.value = !_isZeroDemandSectionExpanded.value
    }
}

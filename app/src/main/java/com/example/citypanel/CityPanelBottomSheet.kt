package com.example.citypanel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.with
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import com.example.R
import com.example.data.BusinessEntity
import com.example.data.InventoryEntity
import com.example.data.MarketPriceEntity
import com.example.data.MegaProject
import com.example.data.Product
import com.example.map.ProvinceGeometry
import com.example.ui.components.NotificationType
import com.example.ui.components.ParticleManager
import com.example.ui.components.SmartNotificationManager
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameViewModel

/**
 * Main City Panel Bottom Sheet.
 *
 * Starts partially expanded (half-open) and can be dragged to full-screen.
 * Hosts the City Overview, Demand, Supply, and OSB screens with slide transitions.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun CityPanelBottomSheet(
    province: ProvinceGeometry,
    playerBusinesses: List<BusinessEntity>,
    playerInventory: List<InventoryEntity>,
    marketPrices: List<MarketPriceEntity>,
    megaProjects: List<MegaProject>,
    viewModel: CityPanelViewModel,
    onDismissRequest: () -> Unit,
    playerMoney: Long = 0L,
    gameViewModel: GameViewModel? = null,
    onNavigateToProduction: (productId: String?, cityId: String?) -> Unit = { _, _ -> },
    onNavigateToMarket: () -> Unit = {}
) {
    val isEnglish = isEnglishLanguage()
    // Sheet starts partially expanded, can be dragged to full screen
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    var activeActionProduct by remember { mutableStateOf<ProductSupplyDemand?>(null) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()

    // Demand screen states
    val demandSearchQuery by viewModel.demandSearchQuery.collectAsStateWithLifecycle()
    val demandSortOption by viewModel.demandSortOption.collectAsStateWithLifecycle()
    val demandCategoryFilter by viewModel.demandCategoryFilter.collectAsStateWithLifecycle()
    val selectedProductDetail by viewModel.selectedProductDetail.collectAsStateWithLifecycle()
    val isZeroDemandExpanded by viewModel.isZeroDemandSectionExpanded.collectAsStateWithLifecycle()

    // Supply screen states
    val supplySearchQuery by viewModel.supplySearchQuery.collectAsStateWithLifecycle()
    val supplySortOption by viewModel.supplySortOption.collectAsStateWithLifecycle()

    // OSB screen states
    val osbHoldingFilter by viewModel.osbHoldingFilter.collectAsStateWithLifecycle()
    val osbProductFilter by viewModel.osbProductFilter.collectAsStateWithLifecycle()
    val selectedFacilityDetail by viewModel.selectedFacilityDetail.collectAsStateWithLifecycle()

    // Load data when province opens
    LaunchedEffect(province.id, playerBusinesses, playerInventory, marketPrices) {
        viewModel.loadCityData(
            playerBusinesses = playerBusinesses,
            playerInventory = playerInventory,
            marketPrices = marketPrices,
            megaProjects = megaProjects
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                shape = RoundedCornerShape(2.dp),
                color = Color(0xFF475569),
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
            ) {}
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            // Header Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
            ) {
                if (currentTab != CityPanelTab.OVERVIEW) {
                    IconButton(
                        onClick = { viewModel.navigateBackToOverview() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = tr("Geri", "Back", isEnglish),
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                // Title Area
                Column(modifier = Modifier.weight(1f)) {
                    if (currentTab == CityPanelTab.OVERVIEW) {
                        Text(
                            text = province.name,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(ThemeGold)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "%02d".format(province.plate),
                                    color = Color(0xFF0F172A),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("Seçili İl", "Selected Province", isEnglish),
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        val subTitle = when (currentTab) {
                            CityPanelTab.DEMAND -> tr("Talep ve Açık Durumu", "Demand & Deficit Status", isEnglish)
                            CityPanelTab.SUPPLY -> tr("Arz Durumu", "Supply Status", isEnglish)
                            CityPanelTab.OSB -> tr("OSB Tesisleri", "OIZ Facilities", isEnglish)
                            else -> ""
                        }
                        Text(
                            text = subTitle,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${province.name} (${province.plate})",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                    }
                }

                // Quick Facility & Production Header Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ThemeGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .clickable {
                            onDismissRequest()
                            onNavigateToProduction(null, province.id)
                        }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Factory,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = tr("Tesis & Üretim", "Plants & Prod.", isEnglish),
                            color = ThemeGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = tr("Kapat", "Close", isEnglish),
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Sub-screen Animated Slider
            AnimatedContent(
                targetState = currentTab,
                transitionSpec = {
                    if (targetState != CityPanelTab.OVERVIEW) {
                        slideInHorizontally { width -> width } + fadeIn() with
                                slideOutHorizontally { width -> -width } + fadeOut()
                    } else {
                        slideInHorizontally { width -> -width } + fadeIn() with
                                slideOutHorizontally { width -> width } + fadeOut()
                    }
                },
                label = "tabTransition",
                modifier = Modifier.fillMaxSize()
            ) { targetTab ->
                when (targetTab) {
                    CityPanelTab.OVERVIEW -> {
                        when (val state = uiState) {
                            is CityPanelUiState.Loading -> {
                                CityPanelSkeletonShimmer()
                            }
                            is CityPanelUiState.Empty -> {
                                CityEmptyStateView(
                                    cityName = state.cityName,
                                    plate = state.plate,
                                    onExploreDemand = { viewModel.selectTab(CityPanelTab.DEMAND) }
                                )
                            }
                            is CityPanelUiState.Error -> {
                                CityErrorStateView(
                                    message = state.message,
                                    onRetry = state.onRetry
                                )
                            }
                            is CityPanelUiState.Content -> {
                                CityOverviewContent(
                                    data = state.data,
                                    playerBusinesses = playerBusinesses,
                                    playerMoney = playerMoney,
                                    gameViewModel = gameViewModel,
                                    onNavigateToDemand = { viewModel.selectTab(CityPanelTab.DEMAND) },
                                    onNavigateToSupply = { viewModel.selectTab(CityPanelTab.SUPPLY) },
                                    onNavigateToOsb = { viewModel.selectTab(CityPanelTab.OSB) },
                                    onProductClick = { item ->
                                        activeActionProduct = item
                                    },
                                    onOpportunityProductClick = { prod ->
                                        val matched = state.data.allSupplyDemand.find { it.product.id == prod.id }
                                            ?: ProductSupplyDemand(
                                                product = prod,
                                                localStock = 0,
                                                localDemand = 1000,
                                                fulfillmentPercent = 0,
                                                surplusAmount = 0,
                                                deficitAmount = 1000,
                                                isZeroDemand = false,
                                                isExportReady = false,
                                                demandingFacilityTypes = emptyList(),
                                                demandingFacilityCount = 0,
                                                unitMarketPrice = prod.basePrice
                                            )
                                        activeActionProduct = matched
                                    },
                                    onGoToProduction = { prod, targetCityId ->
                                        onDismissRequest()
                                        onNavigateToProduction(prod.id, targetCityId)
                                    }
                                )
                            }
                        }
                    }

                    CityPanelTab.DEMAND -> {
                        val contentData = (uiState as? CityPanelUiState.Content)?.data
                        if (contentData != null) {
                            CityDemandContent(
                                demandList = contentData.allSupplyDemand,
                                searchQuery = demandSearchQuery,
                                onSearchQueryChange = viewModel::setDemandSearchQuery,
                                sortOption = demandSortOption,
                                onSortOptionChange = viewModel::setDemandSortOption,
                                selectedCategory = demandCategoryFilter,
                                onCategoryChange = viewModel::setDemandCategory,
                                selectedProductDetail = selectedProductDetail,
                                onProductClick = viewModel::selectProductDetail,
                                isZeroDemandExpanded = isZeroDemandExpanded,
                                onToggleZeroDemand = viewModel::toggleZeroDemandSection,
                                cityId = province.id,
                                playerBusinesses = playerBusinesses,
                                onOpenProductActionModal = { item ->
                                    activeActionProduct = item
                                },
                                onGoToProduction = { prod, targetCityId ->
                                    onDismissRequest()
                                    onNavigateToProduction(prod.id, targetCityId)
                                }
                            )
                        } else {
                            CityPanelSkeletonShimmer()
                        }
                    }

                    CityPanelTab.SUPPLY -> {
                        val contentData = (uiState as? CityPanelUiState.Content)?.data
                        if (contentData != null) {
                            CitySupplyContent(
                                supplyList = contentData.allSupplyDemand,
                                searchQuery = supplySearchQuery,
                                onSearchQueryChange = viewModel::setSupplySearchQuery,
                                sortOption = supplySortOption,
                                onSortOptionChange = viewModel::setSupplySortOption,
                                cityId = province.id,
                                playerBusinesses = playerBusinesses,
                                onProductClick = { item ->
                                    activeActionProduct = item
                                },
                                onGoToProduction = { prod, targetCityId ->
                                    onDismissRequest()
                                    onNavigateToProduction(prod.id, targetCityId)
                                }
                            )
                        } else {
                            CityPanelSkeletonShimmer()
                        }
                    }

                    CityPanelTab.OSB -> {
                        val contentData = (uiState as? CityPanelUiState.Content)?.data
                        if (contentData != null) {
                            CityOsbContent(
                                holdingGroups = contentData.holdingGroups,
                                selectedHoldingFilter = osbHoldingFilter,
                                onHoldingFilterChange = viewModel::setOsbHoldingFilter,
                                selectedProductFilter = osbProductFilter,
                                onProductFilterChange = viewModel::setOsbProductFilter,
                                selectedFacilityForDetail = selectedFacilityDetail,
                                onFacilityClick = viewModel::selectFacility,
                                onDismissFacilityDetail = { viewModel.selectFacility(null) },
                                cityName = province.name,
                                playerInventory = playerInventory,
                                marketPrices = marketPrices,
                                onProductClick = { prod ->
                                    val matched = contentData.allSupplyDemand.find { it.product.id == prod.id }
                                        ?: ProductSupplyDemand(
                                            product = prod,
                                            localStock = 0,
                                            localDemand = 1000,
                                            fulfillmentPercent = 0,
                                            surplusAmount = 0,
                                            deficitAmount = 1000,
                                            isZeroDemand = false,
                                            isExportReady = false,
                                            demandingFacilityTypes = emptyList(),
                                            demandingFacilityCount = 0,
                                            unitMarketPrice = prod.basePrice
                                        )
                                    activeActionProduct = matched
                                },
                                onGoToProduction = { prod ->
                                    onDismissRequest()
                                    onNavigateToProduction(prod.id, province.id)
                                }
                            )
                        } else {
                            CityPanelSkeletonShimmer()
                        }
                    }
                }
            }
        }
    }

    // Interactive Product Facility & Production Routing Dialog
    activeActionProduct?.let { selectedItem ->
        CityProductActionDialog(
            item = selectedItem,
            cityId = province.id,
            cityName = province.name,
            plate = province.plate,
            playerMoney = playerMoney,
            playerBusinesses = playerBusinesses,
            gameViewModel = gameViewModel,
            onDismiss = { activeActionProduct = null },
            onInstantBuildInCity = { prod, targetCityId, cost ->
                if (gameViewModel != null) {
                    gameViewModel.handleIntent(GameIntent.BuildBusiness(prod.facilityId, targetCityId, cost))
                    SmartNotificationManager.show(
                        "🏭 ${province.name} ilinde ${prod.getFacilityName(isEnglish)} tesisiniz inşa edildi!",
                        "🏭 Your ${prod.getFacilityName(isEnglish)} plant in ${province.name} has been constructed!",
                        NotificationType.SUCCESS
                    )
                    ParticleManager.spawnCelebration()
                } else {
                    activeActionProduct = null
                    onDismissRequest()
                    onNavigateToProduction(prod.id, "build:$targetCityId")
                }
            },
            onNavigateToProductionPanel = { prodId, targetCityId ->
                activeActionProduct = null
                onDismissRequest()
                onNavigateToProduction(prodId, targetCityId)
            },
            onNavigateToFacilitySetupPanel = { prodId, targetCityId ->
                activeActionProduct = null
                onDismissRequest()
                onNavigateToProduction(prodId, "build:$targetCityId")
            },
            onNavigateToMarket = {
                activeActionProduct = null
                onDismissRequest()
                onNavigateToMarket()
            }
        )
    }
}

/**
 * Content of the Main Overview screen within the City Panel, providing at-a-glance
 * visibility into local production, deficit materials, and operating holdings.
 */
@Composable
fun CityOverviewContent(
    data: CityEconomyData,
    playerBusinesses: List<BusinessEntity> = emptyList(),
    playerMoney: Long = 0L,
    gameViewModel: GameViewModel? = null,
    onNavigateToDemand: () -> Unit,
    onNavigateToSupply: () -> Unit,
    onNavigateToOsb: () -> Unit,
    onProductClick: (ProductSupplyDemand) -> Unit = {},
    onOpportunityProductClick: (Product) -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val scrollState = rememberScrollState()
    val allAuctions by com.example.data.ForeclosureManager.auctionsState.collectAsStateWithLifecycle()
    val cityAuctions = remember(allAuctions, data.cityId) {
        allAuctions.filter {
            !it.isSettled && it.cityId.equals(data.cityId, ignoreCase = true)
        }
    }
    val totalLocalSupply = remember(data.allSupplyDemand) {
        data.allSupplyDemand.sumOf { it.localStock }
    }
    val totalLocalDemand = remember(data.allSupplyDemand) {
        data.allSupplyDemand.sumOf { it.localDemand }.coerceAtLeast(1)
    }
    val regionalCapacityRatio = remember(totalLocalSupply, totalLocalDemand) {
        (totalLocalSupply.toFloat() / totalLocalDemand.toFloat()).coerceIn(0f, 1.5f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Summary Card
        CityOverviewSummaryCard(
            totalFacilities = data.totalFacilities,
            totalHoldings = data.totalHoldings,
            topOpportunities = data.topOpportunities,
            isEnglish = isEnglish,
            onOpportunityClick = onOpportunityProductClick
        )

        // Regional Production vs Consumption Capacity Lens Card
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF1E293B).copy(alpha = 0.85f),
            border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("📊 BÖLGESEL ÜRETİM & TÜKETİM MERCEĞİ", "📊 REGIONAL SUPPLY & DEMAND LENS", isEnglish),
                        color = ThemeNeonCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "%${(regionalCapacityRatio * 100).toInt()} " + tr("Karşılama", "Coverage", isEnglish),
                        color = if (regionalCapacityRatio >= 0.8f) ThemePositive else ThemeGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("Yerel Üretim Arzı: %,d Ton".format(totalLocalSupply), "Local Supply: %,d Tons".format(totalLocalSupply), isEnglish),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tr("Bölgesel Tüketim: %,d Ton".format(totalLocalDemand), "Regional Demand: %,d Tons".format(totalLocalDemand), isEnglish),
                        color = Color(0xFFFCA5A5),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Live 50% Discount Foreclosure Auctions in this Province
        if (cityAuctions.isNotEmpty() && gameViewModel != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("🔨 %50 KELEPİR İCRA İHALELERİ (${cityAuctions.size})", "🔨 50% DISCOUNT FORECLOSURE AUCTIONS (${cityAuctions.size})", isEnglish),
                    color = ThemeGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                cityAuctions.forEach { auction ->
                    com.example.ui.components.ForeclosureAuctionCard(
                        auction = auction,
                        playerMoney = playerMoney,
                        onBuyout = { gameViewModel.buyoutForeclosedFacility(auction.id) },
                        onPlaceBid = { bid -> gameViewModel.placeForeclosureBid(auction.id, bid) },
                        onFinalizeAuction = { gameViewModel.finalizeForeclosureAuction(auction.id) }
                    )
                }
            }
        }

        // 3 Big Action Buttons [Arz] [Talep] [OSB]
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CityActionButton(
                title = tr("Arz", "Supply", isEnglish),
                subText = if (isEnglish) "%d surplus items".format(data.surplusProductCount) else "%d ürün bol".format(data.surplusProductCount),
                icon = Icons.Default.Inventory2,
                iconTint = ThemeNeonCyan,
                onClick = onNavigateToSupply,
                modifier = Modifier.weight(1f)
            )

            CityActionButton(
                title = tr("Talep", "Demand", isEnglish),
                subText = if (isEnglish) "%d deficit items".format(data.deficitProductCount) else "%d ürün açık".format(data.deficitProductCount),
                icon = Icons.Default.LocalFireDepartment,
                iconTint = Color(0xFFFF5252),
                onClick = onNavigateToDemand,
                modifier = Modifier.weight(1f)
            )

            CityActionButton(
                title = tr("OSB", "OIZ", isEnglish),
                subText = if (isEnglish) "%d facilities".format(data.facilityCount) else "%d tesis".format(data.facilityCount),
                icon = Icons.Default.Factory,
                iconTint = ThemeGold,
                onClick = onNavigateToOsb,
                modifier = Modifier.weight(1f)
            )
        }

        // Section 1: Produced Products & Supply Surplus (% Bar Indicators)
        CityOverviewSupplySection(
            allProducts = data.allSupplyDemand,
            onNavigateToSupply = onNavigateToSupply,
            cityId = data.cityId,
            playerBusinesses = playerBusinesses,
            onProductClick = onProductClick,
            onGoToProduction = onGoToProduction
        )

        // Section 2: Required Raw Materials & Deficit (% Fulfillment Bar Indicators)
        CityOverviewDemandSection(
            allProducts = data.allSupplyDemand,
            onNavigateToDemand = onNavigateToDemand,
            cityId = data.cityId,
            playerBusinesses = playerBusinesses,
            onProductClick = onProductClick,
            onGoToProduction = onGoToProduction
        )

        // Section 3: Holdings & OIZ Plants Distribution at a Glance
        CityOverviewHoldingsSection(
            holdingGroups = data.holdingGroups,
            onNavigateToOsb = onNavigateToOsb,
            cityId = data.cityId,
            onGoToProduction = onGoToProduction
        )

        // Last updated timestamp & spacing
        Text(
            text = if (isEnglish) "Last updated: %d min ago".format(data.lastUpdatedMinutesAgo) else "Son güncelleme: %d dk önce".format(data.lastUpdatedMinutesAgo),
            color = Color(0xFF64748B),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 20.dp)
        )
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.map.ActiveCityRegistry
import com.example.map.LockedProvinceDialog
import com.example.map.ProvinceGeometry
import com.example.map.ProvinceRepository
import com.example.map.TurkeyMap
import com.example.map.rememberTurkeyMapState
import com.example.ui.theme.LocalAppThemeOption
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.MultiplayerManager
import com.example.data.cities
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemePositive
import com.example.utils.HapticManager
import com.example.citypanel.CityPanelBottomSheet
import com.example.citypanel.CityPanelViewModel
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel

/**
 * Filter modes for the interactive Turkey heatmap.
 */
enum class MapHeatmapMode {
    DEFAULT,            // 🇹🇷 Genel (Mülklerim)
    REGIONAL_DOMINANCE, // 👑 7 Bölge Hakimiyeti & Acil İhaleler
    SURPLUS_SUPPLY,     // 📦 Arz Fazlası (Yeşil / Cyan)
    DEFICIT_DEMAND,     // 🔥 Talep Açığı (Kırmızı / Amber)
    PLAYER_PRESENCE     // 👤 Online Oyuncular (Altın / Mor)
}

/**
 * Screen hosting the vector-based Turkey Map component, providing:
 * - Highlighting of player-owned facility provinces with gold accent.
 * - Interactive province selection with responsive bottom detail card.
 * - Zoom controls (+/-) and Reset View button.
 * - Interactive neighbor chips for rapid geographic navigation.
 * - Quick action buttons to manage facilities, build in selected province, or view market prices.
 * - Mode toggle to optionally switch between the 81-Province Vector Map and the OSM Global Logistics Map.
 */
@Composable
fun TurkeyMapScreen(
    uiState: GameUiState,
    onIntent: (GameIntent) -> Unit,
    viewModel: GameViewModel,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToBorsa: () -> Unit = {},
    onNavigateToProduction: (productId: String?, cityId: String?) -> Unit = { _, _ -> },
    onNavigateToHr: () -> Unit = {},
    onNavigateToBank: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val themeOption = LocalAppThemeOption.current

    // Dual-Mode Map Switcher: Turkey Interactive Map vs World Logistics Map
    var activeMapMode by rememberSaveable { mutableStateOf(MasterMapMode.TURKEY_INTERACTIVE) }

    if (activeMapMode == MasterMapMode.WORLD_LOGISTICS) {
        Box(modifier = Modifier.fillMaxSize()) {
            CityMapScreen(
                uiState = uiState,
                onIntent = onIntent,
                viewModel = viewModel,
                onNavigateToMarket = onNavigateToMarket,
                onNavigateToBorsa = onNavigateToBorsa,
                onNavigateToProduction = onNavigateToProduction,
                onNavigateToHr = onNavigateToHr,
                onNavigateToBank = onNavigateToBank,
                onSwitchToTurkeyMap = {
                    activeMapMode = MasterMapMode.TURKEY_INTERACTIVE
                },
                initialFocusGlobal = true
            )
        }
        return
    }

    // Provinces loaded from repository
    var provinces by remember { mutableStateOf<List<ProvinceGeometry>>(emptyList()) }
    LaunchedEffect(Unit) {
        provinces = ProvinceRepository.getProvinces(context)
    }

    val mapState = rememberTurkeyMapState()
    var heatmapMode by remember { mutableStateOf(MapHeatmapMode.DEFAULT) }
    var selectedPassiveProvince by remember { mutableStateOf<ProvinceGeometry?>(null) }
    var showWorldCitiesSheet by remember { mutableStateOf(false) }
    var showDominanceModalTab by remember { mutableStateOf<Int?>(null) }
    val onlinePlayersList by MultiplayerManager.onlinePlayers.collectAsStateWithLifecycle()
    val completedTenderIds by com.example.data.GamificationEngine.completedTenderIds.collectAsStateWithLifecycle()
    val foreclosureAuctions by com.example.data.ForeclosureManager.auctionsState.collectAsStateWithLifecycle()
    val activeForeclosures = remember(foreclosureAuctions) {
        foreclosureAuctions.filter { !it.isSettled }
    }

    // Extract player facilities for map coloring
    val businesses = uiState.businesses
    val ownedCityIds = remember(businesses) {
        businesses.map { it.cityId.lowercase().trim() }.toSet()
    }
    val regionalDominance = remember(businesses) {
        com.example.data.GamificationEngine.computeRegionalDominance(businesses)
    }
    val urgentTenders = remember(
        uiState.playerState.player?.level,
        uiState.inventoryState.items,
        uiState.marketState.prices,
        completedTenderIds
    ) {
        com.example.data.GamificationEngine.computeActiveUrgentTenders(
            playerLevel = uiState.playerState.player?.level ?: 1,
            inventory = uiState.inventoryState.items,
            marketPrices = uiState.marketState.prices,
            completedIds = completedTenderIds
        )
    }
    val foreclosurePlates = remember(activeForeclosures, provinces) {
        activeForeclosures.mapNotNull { auction ->
            provinces.find {
                it.id.equals(auction.cityId, ignoreCase = true) ||
                it.name.equals(auction.cityName, ignoreCase = true)
            }?.plate
        }.toSet()
    }
    val urgentTenderPlates = remember(urgentTenders, foreclosurePlates) {
        urgentTenders.filter { !it.isCompleted }.map { it.plate }.toSet() + foreclosurePlates
    }

    // Dynamic Color Mapper according to selected Heatmap Mode
    val provinceFill: (Int) -> Color = { plate ->
        val prov = provinces.find { it.plate == plate }
        computeHeatmapProvinceColor(
            plate = plate,
            prov = prov,
            heatmapMode = heatmapMode,
            ownedCityIds = ownedCityIds,
            businesses = businesses,
            onlinePlayers = onlinePlayersList
        )
    }

    // Find currently selected active province
    val selectedProvince = remember(mapState.selectedPlate, provinces) {
        mapState.selectedPlate?.let { plate ->
            if (ActiveCityRegistry.isCityActive(plate)) {
                provinces.find { it.plate == plate }
            } else null
        }
    }

    val selectedProvinceBusinesses = remember(selectedProvince, businesses) {
        if (selectedProvince == null) emptyList()
        else {
            businesses.filter { b ->
                b.cityId.equals(selectedProvince.id, ignoreCase = true) ||
                b.cityId.equals(selectedProvince.name, ignoreCase = true)
            }
        }
    }

    val cityPanelViewModel = remember(selectedProvince?.id) {
        selectedProvince?.let { prov ->
            CityPanelViewModel(
                cityId = prov.id,
                plate = prov.plate,
                cityName = prov.name
            )
        }
    }

    var isSearchExpanded by rememberSaveable { mutableStateOf(false) }
    var citySearchQuery by rememberSaveable { mutableStateOf("") }

    val filteredSearchProvinces = remember(citySearchQuery, provinces) {
        if (citySearchQuery.isBlank()) {
            provinces.filter { ActiveCityRegistry.isCityActive(it.plate) }.take(6)
        } else {
            val q = citySearchQuery.trim().lowercase()
            provinces.filter { prov ->
                prov.name.lowercase().contains(q) ||
                prov.plate.toString() == q ||
                prov.id.lowercase().contains(q)
            }.take(6)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
    ) {
        // Compose Vector Turkey Map (showSearchBar disabled here to eliminate top overlap)
        TurkeyMap(
            state = mapState,
            provinceFill = provinceFill,
            onProvinceClick = { plate ->
                if (ActiveCityRegistry.isCityActive(plate)) {
                    val prov = provinces.find { it.plate == plate }
                    selectedPassiveProvince = null
                    mapState.selectedPlate = plate
                    if (prov != null) {
                        mapState.centerOnProvince(prov, bottomPanelHeightPx = 360f)
                    }
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                } else {
                    val prov = provinces.find { it.plate == plate }
                    if (prov != null) {
                        selectedPassiveProvince = prov
                        mapState.selectedPlate = null
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    }
                }
            },
            provinces = provinces,
            modifier = Modifier.fillMaxSize(),
            showSearchBar = false,
            bottomPanelHeightPx = if (selectedProvince != null) 360f else 130f,
            urgentTenderPlates = urgentTenderPlates
        )

        // Sleek Right-Side Floating Map Navigation Cluster
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Quick Switch to World Logistics Map
            Surface(
                shape = CircleShape,
                color = Color(0xEB1E293B),
                border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.7f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                        activeMapMode = MasterMapMode.WORLD_LOGISTICS
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = stringResource(R.string.map_switch_to_osm),
                        tint = ThemeGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Quick City Search Pill Toggle
            Surface(
                shape = CircleShape,
                color = if (isSearchExpanded) ThemeNeonCyan.copy(alpha = 0.25f) else Color(0xEB1E293B),
                border = BorderStroke(1.dp, if (isSearchExpanded) ThemeNeonCyan else Color(0x4064748B)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                        isSearchExpanded = !isSearchExpanded
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Şehir Ara",
                        tint = if (isSearchExpanded) ThemeNeonCyan else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Zoom In (+)
            Surface(
                shape = CircleShape,
                color = Color(0xEB1E293B),
                border = BorderStroke(1.dp, Color(0x4064748B)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        val cw = mapState.containerSize.width.toFloat()
                        val ch = mapState.containerSize.height.toFloat()
                        mapState.onZoom(1.4f, Offset(cw / 2f, ch / 2f))
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.map_zoom_in),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Zoom Out (-)
            Surface(
                shape = CircleShape,
                color = Color(0xEB1E293B),
                border = BorderStroke(1.dp, Color(0x4064748B)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        val cw = mapState.containerSize.width.toFloat()
                        val ch = mapState.containerSize.height.toFloat()
                        mapState.onZoom(0.72f, Offset(cw / 2f, ch / 2f))
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = stringResource(R.string.map_zoom_out),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Reset View (Center)
            Surface(
                shape = CircleShape,
                color = Color(0xEB1E293B),
                border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.5f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                        mapState.resetView()
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.FilterCenterFocus,
                        contentDescription = stringResource(R.string.map_reset_view),
                        tint = ThemeGold,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Top Header: Compact Master Mode Switcher + Ultra-compact Heatmap Filter Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Master Map Switcher: 🇹🇷 Türkiye (81 İl) vs 🌐 Dünya Lojistik
            MapMasterModeSwitcherBar(
                currentMode = activeMapMode,
                onModeChanged = { newMode ->
                    activeMapMode = newMode
                },
                onOpenWorldCitySheet = {
                    showWorldCitiesSheet = true
                },
                isEnglish = false
            )

            // Top Center Compact Floating Heatmap Filter Bar (Genel, Hakimiyet, Arz Fazlası, Talep, Rehber)
            TurkeyMapHeatmapFilterBar(
                currentMode = heatmapMode,
                onModeSelected = { mode ->
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    heatmapMode = mode
                }
            )

            // Animated Expandable City Search Bar & Instant Jump Chips
            AnimatedVisibility(
                visible = isSearchExpanded,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xF2090F1E),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.6f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(horizontal = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = ThemeNeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            TextField(
                                value = citySearchQuery,
                                onValueChange = { citySearchQuery = it },
                                placeholder = {
                                    Text(
                                        text = "İl adı veya plaka girin (Örn: Konya, 34)...",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.5.sp
                                    )
                                },
                                singleLine = true,
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = ThemeNeonCyan
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (citySearchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { citySearchQuery = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Temizle",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        // Instant City Jump Chips
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            filteredSearchProvinces.forEach { prov ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, Color(0xFF334155)),
                                    modifier = Modifier.clickable {
                                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                                        mapState.selectedPlate = prov.plate
                                        mapState.centerOnProvince(prov, bottomPanelHeightPx = 360f)
                                        isSearchExpanded = false
                                        citySearchQuery = ""
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${prov.plate}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ThemeNeonCyan
                                        )
                                        Text(
                                            text = prov.name,
                                            fontSize = 10.5.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Live 50% Discount Foreclosure Auction Map Badges
            if (activeForeclosures.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    activeForeclosures.take(4).forEach { auction ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xEE1E1B4B),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                            modifier = Modifier.clickable {
                                val prov = provinces.find {
                                    it.id.equals(auction.cityId, ignoreCase = true) ||
                                    it.name.equals(auction.cityName, ignoreCase = true)
                                }
                                if (prov != null) {
                                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                                    mapState.selectedPlate = prov.plate
                                    mapState.centerOnProvince(prov, bottomPanelHeightPx = 360f)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "🔨 %50 Kelepir:",
                                    color = Color(0xFFFBBF24),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "${auction.cityName} • ${auction.facilityName} (Lv.${auction.facilityLevel})",
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Floating Regional Dominance & Urgent Tenders Command Strip
        if (selectedProvince == null) {
            MapDominanceAndTendersBottomBar(
                regionalDominance = regionalDominance,
                urgentTenders = urgentTenders,
                onFocusCityPlate = { plate ->
                    val prov = provinces.find { it.plate == plate }
                    if (prov != null) {
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                        mapState.selectedPlate = plate
                        mapState.centerOnProvince(prov, bottomPanelHeightPx = 360f)
                    }
                },
                onFulfillTender = { tenderId ->
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    onIntent(GameIntent.FulfillUrgentTender(tenderId))
                },
                onProduceForTender = { prodId, cityId ->
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    onNavigateToProduction(prodId, cityId)
                },
                onOpenDominanceModal = { tab ->
                    showDominanceModalTab = tab
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        showDominanceModalTab?.let { initialTab ->
            com.example.ui.components.AchievementsAndDominanceModal(
                initialTab = initialTab,
                uiState = uiState,
                onIntent = onIntent,
                onNavigateRoute = { route ->
                    showDominanceModalTab = null
                    if (route.startsWith("production")) {
                        val prodId = Regex("productId=([^&]+)").find(route)?.groupValues?.getOrNull(1)
                        val cId = Regex("cityId=([^&]+)").find(route)?.groupValues?.getOrNull(1)
                        onNavigateToProduction(prodId, cId)
                    }
                },
                onDismiss = { showDominanceModalTab = null }
            )
        }

        // City Economic Panel (ModalBottomSheet, starts partially open, draggable to full screen)
        if (selectedProvince != null && cityPanelViewModel != null) {
            CityPanelBottomSheet(
                province = selectedProvince,
                playerBusinesses = businesses,
                playerInventory = uiState.inventoryState.items,
                marketPrices = uiState.marketState.prices,
                megaProjects = uiState.consortiumState.megaProjects,
                viewModel = cityPanelViewModel,
                onDismissRequest = {
                    mapState.selectedPlate = null
                },
                playerMoney = uiState.playerState.player?.money ?: 0L,
                gameViewModel = viewModel,
                onNavigateToProduction = { productId, targetCityId ->
                    mapState.selectedPlate = null
                    onNavigateToProduction(productId, targetCityId)
                },
                onNavigateToMarket = {
                    mapState.selectedPlate = null
                    onNavigateToMarket()
                }
            )
        }

        // World Cities Interactive Modal Bottom Sheet
        if (showWorldCitiesSheet) {
            WorldCitiesBottomSheet(
                onDismissRequest = { showWorldCitiesSheet = false },
                onSelectCity = { selectedCity ->
                    showWorldCitiesSheet = false
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    onNavigateToBorsa()
                },
                onNavigateToBorsa = {
                    showWorldCitiesSheet = false
                    onNavigateToBorsa()
                }
            )
        }

        // Passive / Locked Province Dialog
        selectedPassiveProvince?.let { passiveProv ->
            val passiveInfo = remember(passiveProv.plate) {
                ActiveCityRegistry.getPassiveCityInfo(passiveProv.plate, passiveProv.name)
            }
            LockedProvinceDialog(
                info = passiveInfo,
                onDismiss = { selectedPassiveProvince = null },
                onFocusNearestActiveCity = { targetPlate ->
                    selectedPassiveProvince = null
                    val targetProv = provinces.find { it.plate == targetPlate }
                    if (targetProv != null) {
                        mapState.selectedPlate = targetPlate
                        mapState.centerOnProvince(targetProv, bottomPanelHeightPx = 360f)
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    }
                }
            )
        }
    }
}



package com.example.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.citypanel.CityPanelBottomSheet
import com.example.citypanel.CityPanelViewModel
import com.example.data.MultiplayerManager
import com.example.data.cities
import com.example.ui.screens.MapHeatmapMode
import com.example.ui.screens.TurkeyMapHeatmapFilterBar
import com.example.ui.screens.computeHeatmapProvinceColor
import com.example.ui.screens.WorldCitiesBottomSheet
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.utils.HapticManager
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel

/**
 * Dedicated Interactive Modal for the 81-Province Türkiye Vector Map (`turkey.svg`).
 *
 * Features:
 * - 100% complete vector boundary network parsed directly from `turkey.svg`.
 * - 17 strategic industrial active cities highlighted with live heatmaps and economic panels.
 * - Interactive locked province guidance dialogs for passive provinces.
 * - Tab switcher to open the World Trade Cities modal bottom sheet.
 * - Clean HUD top bar with dismiss trigger and zoom controls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TurkeyMapModal(
    uiState: GameUiState,
    onIntent: (GameIntent) -> Unit,
    viewModel: GameViewModel,
    onDismiss: () -> Unit,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToBorsa: () -> Unit = {},
    onNavigateToProduction: (productId: String?, cityId: String?) -> Unit = { _, _ -> },
    onNavigateToHr: () -> Unit = {},
    onNavigateToBank: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var provinces by remember { mutableStateOf<List<ProvinceGeometry>>(emptyList()) }
    LaunchedEffect(Unit) {
        provinces = ProvinceRepository.getProvinces(context)
    }

    val mapState = rememberTurkeyMapState()
    var heatmapMode by remember { mutableStateOf(MapHeatmapMode.DEFAULT) }
    var selectedPassiveProvince by remember { mutableStateOf<ProvinceGeometry?>(null) }
    var showWorldCitiesSheet by remember { mutableStateOf(false) }

    val businesses = uiState.businesses
    val ownedCityIds = remember(businesses) {
        businesses.map { it.cityId.lowercase().trim() }.toSet()
    }

    val selectedProvince = remember(mapState.selectedPlate, provinces) {
        mapState.selectedPlate?.let { plate -> provinces.find { it.plate == plate } }
    }

    val cityPanelViewModel = remember(selectedProvince) {
        selectedProvince?.let { prov ->
            CityPanelViewModel(
                cityId = prov.id,
                plate = prov.plate,
                cityName = prov.name
            )
        }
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
            onlinePlayers = MultiplayerManager.onlinePlayers.value
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070C18))
        ) {
            // Interactive 81-Province Vector Map Canvas
            TurkeyMap(
                provinces = provinces,
                state = mapState,
                provinceFill = provinceFill,
                onProvinceClick = { plate ->
                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                    if (ActiveCityRegistry.isCityActive(plate)) {
                        val prov = provinces.find { it.plate == plate }
                        mapState.selectedPlate = plate
                        if (prov != null) {
                            mapState.centerOnProvince(prov, bottomPanelHeightPx = 360f)
                        }
                        selectedPassiveProvince = null
                    } else {
                        val prov = provinces.find { it.plate == plate }
                        if (prov != null) {
                            selectedPassiveProvince = prov
                            mapState.selectedPlate = null
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                showSearchBar = false,
                bottomPanelHeightPx = if (selectedProvince != null) 360f else 60f
            )

            // Top HUD Navigation Header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                color = Color(0xEE0F172A),
                border = BorderStroke(1.dp, ThemeBorder),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🇹🇷", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "TÜRKİYE SANAYİ & TİCARET HARİTASI",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "81 İl Master Vektör Katmanı • 17 Stratejik OSB Bölgesi",
                                    color = ThemeNeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B))
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color.White)
                        }
                    }

                    // Category Switcher Tabs: 🇹🇷 Türkiye İlleri vs 🌐 Dünya Şehirleri (13)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ThemeNeonCyan.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ThemeNeonCyan),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text("🇹🇷", fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Türkiye İlleri (17 Aktif)",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                                    showWorldCitiesSheet = true
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text("🌐", fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Dünya Şehirleri (13)",
                                    color = ThemeGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Heatmap Filter Bar
                    TurkeyMapHeatmapFilterBar(
                        currentMode = heatmapMode,
                        onModeSelected = { mode ->
                            HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                            heatmapMode = mode
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // City Economic Panel (ModalBottomSheet for Active City)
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
                        onDismiss()
                        onNavigateToProduction(productId, targetCityId)
                    },
                    onNavigateToMarket = {
                        mapState.selectedPlate = null
                        onDismiss()
                        onNavigateToMarket()
                    }
                )
            }

            // World Cities Interactive Modal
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
}

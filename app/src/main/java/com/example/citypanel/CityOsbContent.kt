package com.example.citypanel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.InventoryEntity
import com.example.data.MarketPriceEntity
import com.example.data.MultiplayerManager
import com.example.data.OnlinePlayer
import com.example.data.PlayerFacilityInfo
import com.example.data.facilityDrawableRes
import com.example.ui.screens.OnlinePlayerDetailDialog
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr

/**
 * Screen displaying the city's Organized Industrial Zone (OSB) facilities,
 * grouped by Holding with player holding pinned first, operational status indicators,
 * filters, and facility detail drill-down.
 */
@Composable
fun CityOsbContent(
    holdingGroups: List<HoldingFacilityGroup>,
    selectedHoldingFilter: String?,
    onHoldingFilterChange: (String?) -> Unit,
    selectedProductFilter: String?,
    onProductFilterChange: (String?) -> Unit,
    selectedFacilityForDetail: CityFacility?,
    onFacilityClick: (CityFacility) -> Unit,
    onDismissFacilityDetail: () -> Unit,
    modifier: Modifier = Modifier,
    cityName: String = "",
    playerInventory: List<InventoryEntity> = emptyList(),
    marketPrices: List<MarketPriceEntity> = emptyList(),
    onProductClick: (com.example.data.Product) -> Unit = {},
    onGoToProduction: (com.example.data.Product) -> Unit = {}
) {
    val isEnglish = isEnglishLanguage()
    var showContractDialogForFacility by remember { mutableStateOf<CityFacility?>(null) }
    var showProfileDialogForPlayer by remember { mutableStateOf<OnlinePlayer?>(null) }
    // Extract unique products manufactured in this city for filter chips
    val allManufacturedProducts by remember(holdingGroups) {
        derivedStateOf {
            holdingGroups
                .flatMap { it.facilities }
                .flatMap { it.outputProducts }
                .distinctBy { it.id }
        }
    }

    // Filter holding groups and facilities
    val filteredGroups by remember(holdingGroups, selectedHoldingFilter, selectedProductFilter) {
        derivedStateOf {
            holdingGroups
                .filter { group ->
                    selectedHoldingFilter == null || group.holdingName.equals(selectedHoldingFilter, ignoreCase = true)
                }
                .mapNotNull { group ->
                    val filteredFacilities = group.facilities.filter { fac ->
                        selectedProductFilter == null || fac.outputProducts.any { it.id == selectedProductFilter }
                    }
                    if (filteredFacilities.isEmpty()) null
                    else group.copy(facilities = filteredFacilities)
                }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Filter Chips Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Holding Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedHoldingFilter == null,
                    onClick = { onHoldingFilterChange(null) },
                    label = { Text(tr("Tüm Holdingler", "All Holdings", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = ThemeGold,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (selectedHoldingFilter == null) ThemeGold else ThemeBorder)
                )

                holdingGroups.forEach { group ->
                    FilterChip(
                        selected = selectedHoldingFilter == group.holdingName,
                        onClick = {
                            onHoldingFilterChange(if (selectedHoldingFilter == group.holdingName) null else group.holdingName)
                        },
                        label = { Text(group.holdingName, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1E293B),
                            selectedLabelColor = Color(group.avatarColor),
                            containerColor = Color(0xFF0F172A),
                            labelColor = Color(0xFF94A3B8)
                        ),
                        border = BorderStroke(1.dp, if (selectedHoldingFilter == group.holdingName) Color(group.avatarColor) else ThemeBorder)
                    )
                }
            }

            // Product Filter Chips
            if (allManufacturedProducts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedProductFilter == null,
                        onClick = { onProductFilterChange(null) },
                        label = { Text(tr("Tümü", "All", isEnglish), fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF334155),
                            selectedLabelColor = Color.White,
                            labelColor = Color(0xFF94A3B8)
                        )
                    )

                    allManufacturedProducts.forEach { prod ->
                        FilterChip(
                            selected = selectedProductFilter == prod.id,
                            onClick = {
                                onProductFilterChange(if (selectedProductFilter == prod.id) null else prod.id)
                            },
                            label = { Text(prod.getDisplayName(isEnglish), fontSize = 10.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF334155),
                                selectedLabelColor = ThemeNeonCyan,
                                labelColor = Color(0xFF94A3B8)
                            )
                        )
                    }
                }
            }
        }

        // LazyColumn with grouped holdings
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            filteredGroups.forEach { group ->
                // Holding Header
                item(key = "HEADER_${group.holdingId}") {
                    HoldingGroupHeader(group = group)
                }

                // Facility Cards under this holding
                items(
                    items = group.facilities,
                    key = { it.id }
                ) { facility ->
                    OsbFacilityCard(
                        facility = facility,
                        onClick = { onFacilityClick(facility) }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }

        // Facility Detail Sub-Sheet
        selectedFacilityForDetail?.let { facility ->
            FacilityDetailSubSheet(
                facility = facility,
                onDismiss = onDismissFacilityDetail,
                onInitiateContract = { fac ->
                    showContractDialogForFacility = fac
                },
                onInspectProfile = { ownerName ->
                    val matched = MultiplayerManager.onlinePlayers.value.find { p ->
                        p.name.equals(ownerName, ignoreCase = true) ||
                        p.companyName.equals(facility.holdingName, ignoreCase = true) ||
                        p.companyName.contains(facility.holdingName, ignoreCase = true)
                    } ?: OnlinePlayer(
                        id = facility.holdingName.lowercase().replace(" ", "_"),
                        name = facility.ownerName,
                        companyName = facility.holdingName,
                        netWorth = 45000000L,
                        city = cityName.ifBlank { "İstanbul" },
                        level = facility.level,
                        badge = "SANAYİCİ",
                        facilities = listOf(PlayerFacilityInfo(facility.name, cityName.ifBlank { "Türkiye" }, facility.level))
                    )
                    showProfileDialogForPlayer = matched
                },
                onIngredientClick = { prod ->
                    onDismissFacilityDetail()
                    onProductClick(prod)
                },
                onGoToProduction = { prod ->
                    onDismissFacilityDetail()
                    onGoToProduction(prod)
                }
            )
        }

        // Active Futures Contract Dialog
        showContractDialogForFacility?.let { fac ->
            PlayerFacilityFuturesContractDialog(
                facility = fac,
                targetCityName = cityName,
                playerInventory = playerInventory,
                marketPrices = marketPrices,
                onDismiss = { showContractDialogForFacility = null }
            )
        }

        // Active Online Player Profile Dialog
        showProfileDialogForPlayer?.let { player ->
            OnlinePlayerDetailDialog(
                player = player,
                isMe = false,
                onDismiss = { showProfileDialogForPlayer = null }
            )
        }
    }
}

/**
 * Holding Group Header with company avatar, name, and badge.
 */
@Composable
fun HoldingGroupHeader(group: HoldingFacilityGroup) {
    val isEnglish = isEnglishLanguage()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (group.isPlayerHolding) Color(0x33FFD700) else Color(0xFF141C2F),
        border = BorderStroke(1.dp, if (group.isPlayerHolding) ThemeGold else ThemeBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(group.avatarColor))
            ) {
                Icon(
                    imageVector = Icons.Default.Business,
                    contentDescription = null,
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = group.holdingName,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (group.isPlayerHolding) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ThemeGold
                        ) {
                            Text(
                                text = tr("SİZİN HOLDİNGİNİZ", "YOUR HOLDING", isEnglish),
                                color = Color(0xFF0F172A),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (isEnglish) "${group.facilityCount} facilities" else "${group.facilityCount} tesis",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 * Single facility card inside the OSB screen.
 */
@Composable
fun OsbFacilityCard(
    facility: CityFacility,
    onClick: () -> Unit
) {
    val isEnglish = isEnglishLanguage()
    val statusDotColor = when (facility.status) {
        FacilityOperationalStatus.ACTIVE -> Color(0xFF00E676)        // Active Green
        FacilityOperationalStatus.INPUT_MISSING -> Color(0xFFFFB300) // Missing Input Yellow
        FacilityOperationalStatus.STOPPED -> Color(0xFF94A3B8)       // Stopped Gray
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141C2F),
        border = BorderStroke(1.dp, if (facility.isPlayerOwned) Color(0x60FFD700) else ThemeBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Row 1: Facility Image Thumbnail + Name + Level Badge + Status Dot
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                val facImgRes = facility.outputProducts.firstOrNull()?.facilityDrawableRes
                if (facImgRes != null && facImgRes != 0) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(facImgRes),
                        contentDescription = facility.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = facility.name,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = facility.holdingName,
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(0.5.dp, Color(0xFF475569))
                ) {
                    Text(
                        text = if (isEnglish) "Lv ${facility.level}" else "Sv ${facility.level}",
                        color = ThemeGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 2: Output product icons + Speed + Capacity utilization mini bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Output Product Icons with real images
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    facility.outputProducts.forEach { p ->
                        com.example.ui.components.UniversalProductIcon(
                            product = p,
                            size = 22.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = if (isEnglish) "${facility.hourlyProduction} units/hr" else "${facility.hourlyProduction} adet/saat",
                    color = Color(0xFFCBD5E1),
                    fontSize = 11.5.sp,
                    fontFamily = RobotoMonoFontFamily,
                    modifier = Modifier.weight(1f)
                )

                // Capacity Mini Bar
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier.width(80.dp)
                ) {
                    Text(
                        text = "%${(facility.capacityUtilization * 100).toInt()}",
                        color = statusDotColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RobotoMonoFontFamily
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0xFF1E293B))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(facility.capacityUtilization)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(statusDotColor)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Facility Detail Sub-Sheet showing holding, owner, production speed, capacity,
 * consumed recipe ingredients, and city fulfillment percentages.
 *
 * NOTE: Facility warehouse stock is strictly NOT displayed (showFacilityStock = false).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacilityDetailSubSheet(
    facility: CityFacility,
    onDismiss: () -> Unit,
    onInitiateContract: (CityFacility) -> Unit = {},
    onInspectProfile: (String) -> Unit = {},
    onIngredientClick: (com.example.data.Product) -> Unit = {},
    onGoToProduction: (com.example.data.Product) -> Unit = {}
) {
    val isEnglish = isEnglishLanguage()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0F172A),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Hero Facility 3D Banner Image
            val heroImgRes = facility.outputProducts.firstOrNull()?.facilityDrawableRes
            if (heroImgRes != null && heroImgRes != 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(heroImgRes),
                        contentDescription = facility.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xDD0F172A))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ThemeGold
                        ) {
                            Text(
                                text = if (isEnglish) "LEVEL ${facility.level}" else "KADEME ${facility.level}",
                                color = Color(0xFF0F172A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Header: Facility Name + Close Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E293B))
                ) {
                    Icon(
                        imageVector = Icons.Default.Factory,
                        contentDescription = null,
                        tint = ThemeGold,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = facility.name,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${facility.holdingName} • ${facility.ownerName}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = tr("Kapat", "Close", isEnglish),
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Operational Status Card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF141C2F),
                border = BorderStroke(1.dp, ThemeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("Üretim Hızı", "Production Speed", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (isEnglish) "${facility.hourlyProduction} units/hr" else "${facility.hourlyProduction} adet/saat",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("Dönem Üretimi", "Period Production", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "${formatNumberTr(facility.periodProduction)} " + tr("Adet", "Units", isEnglish),
                            color = ThemePositive,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr("Kapasite", "Capacity", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp
                        )
                        Text(
                            text = "%${(facility.capacityUtilization * 100).toInt()}",
                            color = ThemeGold,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Consumed Ingredients (Recipe) and City Coverage Percent
            if (facility.consumedIngredients.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = tr("Tüketilen Hammaddeler (Girdiler)", "Consumed Raw Materials (Inputs)", isEnglish),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                facility.consumedIngredients.forEach { ing ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF141C2F),
                        border = BorderStroke(0.5.dp, ThemeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onIngredientClick(ing.product) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp)
                        ) {
                            com.example.ui.components.UniversalProductIcon(
                                product = ing.product,
                                size = 28.dp
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ing.product.getDisplayName(isEnglish),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = tr("Tesis Kur / Üret için dokunun →", "Tap to Build / Produce →", isEnglish),
                                    color = ThemeNeonCyan,
                                    fontSize = 10.sp
                                )
                            }

                            Text(
                                text = if (isEnglish) "City fulfillment %%%d".format(ing.cityFulfillmentPercent) else "Şehir karşılanma %%%d".format(ing.cityFulfillmentPercent),
                                color = if (ing.cityFulfillmentPercent >= 70) ThemePositive else Color(0xFFFFB300),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }
                    }
                }
            }

            // Status Description
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF1E293B),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "ℹ️ ${facility.statusDescription}",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons: Direct Futures Contract & Company Profile Inspection
            if (!facility.isPlayerOwned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onInspectProfile(facility.ownerName) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, ThemeBorder)
                    ) {
                        Text(
                            text = tr("🏛️ Profili İncele", "🏛️ View Profile", isEnglish),
                            fontSize = 12.sp,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { onInitiateContract(facility) },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeGold)
                    ) {
                        Text(
                            text = tr("📜 Vadeli Kontrat Yap", "📜 Propose Contract", isEnglish),
                            fontSize = 12.sp,
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val primaryProduct = facility.outputProducts.firstOrNull()
                    if (primaryProduct != null) {
                        Button(
                            onClick = { onGoToProduction(primaryProduct) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemePositive,
                                contentColor = Color(0xFF0F172A)
                            )
                        ) {
                            Text(
                                text = tr("⚙️ Ürün Üretim Paneline Git", "⚙️ Go to Product Production Panel", isEnglish),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemeGold.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "⭐ Bu tesis kendi holdinginize aittir. Üretim başlatmak veya kapasiteyi yönetmek için yukarıdaki butonu kullanabilirsiniz.",
                                "⭐ This facility belongs to your holding. Use the button above to start production or manage capacity.",
                                isEnglish
                            ),
                            color = ThemeGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

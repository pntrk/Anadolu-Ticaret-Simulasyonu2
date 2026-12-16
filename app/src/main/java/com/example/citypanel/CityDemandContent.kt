package com.example.citypanel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BusinessEntity
import com.example.data.Product
import com.example.data.ProductTier
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr

/**
 * Screen listing all database products with their local demand, fulfillment percentage,
 * 600ms animated gradient progress bars, sorting, filtering, and facility consumer breakdown.
 */
@Composable
fun CityDemandContent(
    demandList: List<ProductSupplyDemand>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOption: DemandSortOption,
    onSortOptionChange: (DemandSortOption) -> Unit,
    selectedCategory: ProductTier?,
    onCategoryChange: (ProductTier?) -> Unit,
    selectedProductDetail: ProductSupplyDemand?,
    onProductClick: (ProductSupplyDemand) -> Unit,
    isZeroDemandExpanded: Boolean,
    onToggleZeroDemand: () -> Unit,
    modifier: Modifier = Modifier,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onOpenProductActionModal: (ProductSupplyDemand) -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    // Partition items into active demand and zero demand
    val activeDemandItems by remember(demandList, searchQuery, sortOption, selectedCategory) {
        derivedStateOf {
            demandList
                .filter { !it.isZeroDemand }
                .filter { item ->
                    searchQuery.isBlank() ||
                    item.product.name.contains(searchQuery, ignoreCase = true) ||
                    item.product.id.contains(searchQuery, ignoreCase = true)
                }
                .filter { item ->
                    selectedCategory == null || item.product.tier == selectedCategory
                }
                .let { filtered ->
                    when (sortOption) {
                        DemandSortOption.LARGEST_DEFICIT -> filtered.sortedByDescending { it.deficitAmount }
                        DemandSortOption.LOWEST_FULFILLMENT -> filtered.sortedBy { it.fulfillmentPercent }
                        DemandSortOption.ALPHABETICAL -> filtered.sortedBy { it.product.name }
                    }
                }
        }
    }

    val zeroDemandItems by remember(demandList, searchQuery, selectedCategory) {
        derivedStateOf {
            demandList
                .filter { it.isZeroDemand }
                .filter { item ->
                    searchQuery.isBlank() ||
                    item.product.name.contains(searchQuery, ignoreCase = true) ||
                    item.product.id.contains(searchQuery, ignoreCase = true)
                }
                .filter { item ->
                    selectedCategory == null || item.product.tier == selectedCategory
                }
                .sortedBy { it.product.name }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Search & Filter Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Search TextField
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF141C2F),
                border = BorderStroke(1.dp, ThemeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = tr("Talep edilen ürünlerde ara...", "Search demanded products...", isEnglish),
                                color = Color(0xFF64748B),
                                fontSize = 13.sp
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
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sort Option Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortOption == DemandSortOption.LARGEST_DEFICIT,
                    onClick = { onSortOptionChange(DemandSortOption.LARGEST_DEFICIT) },
                    label = { Text(tr("En Çok Açık", "Largest Deficit", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = ThemeGold,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == DemandSortOption.LARGEST_DEFICIT) ThemeGold else ThemeBorder)
                )

                FilterChip(
                    selected = sortOption == DemandSortOption.LOWEST_FULFILLMENT,
                    onClick = { onSortOptionChange(DemandSortOption.LOWEST_FULFILLMENT) },
                    label = { Text(tr("En Düşük Karşılanma", "Lowest Fulfillment", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = ThemeNeonCyan,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == DemandSortOption.LOWEST_FULFILLMENT) ThemeNeonCyan else ThemeBorder)
                )

                FilterChip(
                    selected = sortOption == DemandSortOption.ALPHABETICAL,
                    onClick = { onSortOptionChange(DemandSortOption.ALPHABETICAL) },
                    label = { Text(tr("A'dan Z'ye", "A to Z", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == DemandSortOption.ALPHABETICAL) Color.White else ThemeBorder)
                )
            }

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onCategoryChange(null) },
                    label = { Text(tr("Tümü", "All", isEnglish), fontSize = 10.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF334155),
                        selectedLabelColor = Color.White,
                        labelColor = Color(0xFF94A3B8)
                    )
                )
                ProductTier.values().forEach { tier ->
                    val tierLabel = when (tier) {
                        ProductTier.TIER_1 -> tr("Tier 1: Hammadde", "Tier 1: Raw Material", isEnglish)
                        ProductTier.TIER_2 -> tr("Tier 2: Ara Mal", "Tier 2: Intermediate", isEnglish)
                        ProductTier.TIER_3 -> tr("Tier 3: Nihai", "Tier 3: Finished Goods", isEnglish)
                        ProductTier.TIER_4 -> tr("Tier 4: Stratejik", "Tier 4: Strategic", isEnglish)
                    }
                    FilterChip(
                        selected = selectedCategory == tier,
                        onClick = { onCategoryChange(if (selectedCategory == tier) null else tier) },
                        label = { Text(tierLabel, fontSize = 10.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF334155),
                            selectedLabelColor = ThemeGold,
                            labelColor = Color(0xFF94A3B8)
                        )
                    )
                }
            }
        }

        // LazyColumn with stable keys
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Active Demand Items
            items(
                items = activeDemandItems,
                key = { it.product.id }
            ) { item ->
                DemandProductRow(
                    item = item,
                    isExpanded = selectedProductDetail?.product?.id == item.product.id,
                    onClick = {
                        onProductClick(item)
                        onOpenProductActionModal(item)
                    },
                    cityId = cityId,
                    playerBusinesses = playerBusinesses,
                    onOpenFacilitySetup = { onOpenProductActionModal(item) },
                    onGoToProduction = onGoToProduction
                )
            }

            // Collapsible Section: Zero Demand Products
            if (zeroDemandItems.isNotEmpty()) {
                item(key = "ZERO_DEMAND_HEADER") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF141C2F),
                        border = BorderStroke(1.dp, ThemeBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleZeroDemand() }
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Text(
                                text = if (isEnglish) "Products with No Local Demand (%d)".format(zeroDemandItems.size) else "Şehirde Talebi Olmayan Ürünler (%d)".format(zeroDemandItems.size),
                                color = Color(0xFF94A3B8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (isZeroDemandExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = Color(0xFF94A3B8)
                            )
                        }
                    }
                }

                if (isZeroDemandExpanded) {
                    items(
                        items = zeroDemandItems,
                        key = { "ZERO_${it.product.id}" }
                    ) { item ->
                        ZeroDemandProductRow(
                            item = item,
                            cityId = cityId,
                            playerBusinesses = playerBusinesses,
                            onClick = { onOpenProductActionModal(item) },
                            onGoToProduction = onGoToProduction
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Single product row on the Demand screen with 600ms animated gradient progress bar,
 * color-blind safe badges, and expandable consumer breakdown.
 */
@Composable
fun DemandProductRow(
    item: ProductSupplyDemand,
    isExpanded: Boolean,
    onClick: () -> Unit,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onOpenFacilitySetup: () -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val percent = item.fulfillmentPercent

    // 600ms animated progress bar
    val animatedProgress by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "demandProgress"
    )

    // Gradient and Badge determination
    val (gradientColors, badgeText, badgeIcon, badgeBg, badgeTextColor) = when {
        percent <= 30 -> {
            val colors = listOf(Color(0xFFFF5252), Color(0xFFFF7A00))
            Quintuple(
                colors,
                tr("Yüksek Fırsat", "High Opportunity", isEnglish),
                Icons.Default.LocalFireDepartment,
                Color(0x33FF5252),
                Color(0xFFFF5252)
            )
        }
        percent <= 70 -> {
            val colors = listOf(Color(0xFFFFB300), Color(0xFFFFD54F))
            Quintuple(
                colors,
                tr("Dengeli", "Balanced", isEnglish),
                Icons.Default.Speed,
                Color(0x33FFB300),
                Color(0xFFFFB300)
            )
        }
        else -> {
            val colors = listOf(Color(0xFF00E676), Color(0xFF69F0AE))
            Quintuple(
                colors,
                tr("Doygun", "Saturated", isEnglish),
                Icons.Default.CheckCircle,
                Color(0x3300E676),
                Color(0xFF00E676)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141C2F),
        border = BorderStroke(1.dp, if (isExpanded) ThemeGold else ThemeBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Row 1: Product Icon + Name + Percentage + Accessible Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                com.example.ui.components.UniversalProductIcon(
                    product = item.product,
                    size = 36.dp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.getDisplayName(isEnglish),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.product.tier.name} • ${formatNumberTr(item.unitMarketPrice)} ₳",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                }

                // Accessible Badge (Color + Icon + Text)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg,
                    border = BorderStroke(0.5.dp, badgeTextColor)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeTextColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = badgeText,
                            color = badgeTextColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = "%$percent",
                    color = badgeTextColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFamily = RobotoMonoFontFamily
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontal Animated Gradient Progress Bar (600ms)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.horizontalGradient(gradientColors))
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Subtext: "Şehirde 1.240 / İhtiyaç 3.000"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "Local Stock: %s / Demand: %s".format(formatNumberTr(item.localStock), formatNumberTr(item.localDemand))
                           else "Şehirde %s / İhtiyaç %s".format(formatNumberTr(item.localStock), formatNumberTr(item.localDemand)),
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontFamily = RobotoMonoFontFamily
                )

                if (item.deficitAmount > 0) {
                    Text(
                        text = if (isEnglish) "Deficit: -%s".format(formatNumberTr(item.deficitAmount))
                               else "Açık: -%s".format(formatNumberTr(item.deficitAmount)),
                        color = Color(0xFFFF5252),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RobotoMonoFontFamily
                    )
                }
            }

            if (cityId.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                ProductFacilityActionStrip(
                    product = item.product,
                    cityId = cityId,
                    playerBusinesses = playerBusinesses,
                    onGoToProduction = onGoToProduction,
                    onOpenFacilitySetup = { onOpenFacilitySetup() }
                )
            }

            // Expandable Detail Breakdown
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0F172A))
                        .padding(12.dp)
                ) {
                    Text(
                        text = tr("Tüketen Tesisler:", "Consuming Facilities:", isEnglish),
                        color = ThemeGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (item.demandingFacilityTypes.isEmpty()) {
                        Text(
                            text = tr("Bu ilde bu ürünü hammadde olarak kullanan tesis yok.", "No local facility consumes this product.", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    } else {
                        item.demandingFacilityTypes.forEach { facType ->
                            Text(
                                text = "• $facType",
                                color = Color.White,
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Row for products with zero local demand.
 */
@Composable
fun ZeroDemandProductRow(
    item: ProductSupplyDemand,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onClick: () -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                com.example.ui.components.UniversalProductIcon(
                    product = item.product,
                    size = 32.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.product.getDisplayName(isEnglish),
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = tr("Yerel Tüketim Yok • İhraç / Üretim İçin Tıklayın", "No Local Consumption • Tap to Export / Produce", isEnglish),
                        color = Color(0xFF64748B),
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Gray empty bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E293B))
            )

            if (cityId.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                ProductFacilityActionStrip(
                    product = item.product,
                    cityId = cityId,
                    playerBusinesses = playerBusinesses,
                    onGoToProduction = onGoToProduction,
                    onOpenFacilitySetup = { onClick() }
                )
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)

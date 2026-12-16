package com.example.citypanel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.foundation.clickable
import com.example.R
import com.example.data.BusinessEntity
import com.example.data.Product
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr

/**
 * Screen listing all database products with their local supply (Arz),
 * abundance sorting, overflow indicators (>100%), and export badges.
 */
@Composable
fun CitySupplyContent(
    supplyList: List<ProductSupplyDemand>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    sortOption: SupplySortOption,
    onSortOptionChange: (SupplySortOption) -> Unit,
    modifier: Modifier = Modifier,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onProductClick: (ProductSupplyDemand) -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val filteredList by remember(supplyList, searchQuery, sortOption) {
        derivedStateOf {
            supplyList
                .filter { item ->
                    searchQuery.isBlank() ||
                    item.product.name.contains(searchQuery, ignoreCase = true) ||
                    item.product.id.contains(searchQuery, ignoreCase = true)
                }
                .let { filtered ->
                    when (sortOption) {
                        SupplySortOption.MOST_ABUNDANT -> filtered.sortedByDescending { it.localStock }
                        SupplySortOption.LEAST_ABUNDANT -> filtered.sortedBy { it.localStock }
                        SupplySortOption.ALPHABETICAL -> filtered.sortedBy { it.product.name }
                    }
                }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Search & Filter Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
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
                                text = tr("Üretilen ürünlerde ara...", "Search supplied products...", isEnglish),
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

            // Sorting Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sortOption == SupplySortOption.MOST_ABUNDANT,
                    onClick = { onSortOptionChange(SupplySortOption.MOST_ABUNDANT) },
                    label = { Text(tr("En Bol Ürünler", "Most Abundant", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = ThemePositive,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == SupplySortOption.MOST_ABUNDANT) ThemePositive else ThemeBorder)
                )

                FilterChip(
                    selected = sortOption == SupplySortOption.LEAST_ABUNDANT,
                    onClick = { onSortOptionChange(SupplySortOption.LEAST_ABUNDANT) },
                    label = { Text(tr("En Kıt Ürünler", "Least Abundant", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = Color(0xFFFF7043),
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == SupplySortOption.LEAST_ABUNDANT) Color(0xFFFF7043) else ThemeBorder)
                )

                FilterChip(
                    selected = sortOption == SupplySortOption.ALPHABETICAL,
                    onClick = { onSortOptionChange(SupplySortOption.ALPHABETICAL) },
                    label = { Text(tr("A'dan Z'ye", "A to Z", isEnglish), fontSize = 11.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1E293B),
                        selectedLabelColor = Color.White,
                        containerColor = Color(0xFF0F172A),
                        labelColor = Color(0xFF94A3B8)
                    ),
                    border = BorderStroke(1.dp, if (sortOption == SupplySortOption.ALPHABETICAL) Color.White else ThemeBorder)
                )
            }
        }

        // LazyColumn with stable keys
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = filteredList,
                key = { it.product.id }
            ) { item ->
                SupplyProductRow(
                    item = item,
                    cityId = cityId,
                    playerBusinesses = playerBusinesses,
                    onClick = { onProductClick(item) },
                    onGoToProduction = onGoToProduction
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

/**
 * Single product row on the Supply (Arz) screen.
 */
@Composable
fun SupplyProductRow(
    item: ProductSupplyDemand,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onClick: () -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val percent = item.fulfillmentPercent
    val isOverCapacity = percent >= 100
    val isExportReady = item.isExportReady

    val animatedProgress by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "supplyProgress"
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141C2F),
        border = BorderStroke(1.dp, if (isOverCapacity) Color(0x6000E5FF) else ThemeBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Row 1: Icon + Name + Percentage + Badges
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
                        text = if (isEnglish) "Local Stock: %s Units".format(formatNumberTr(item.localStock))
                               else "Şehir Stoğu: %s Adet".format(formatNumberTr(item.localStock)),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontFamily = RobotoMonoFontFamily
                    )
                }

                // If Zero Demand and Stock > 0 -> "İhracata Açık" Blue Badge
                if (isExportReady) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0x3300B0FF),
                        border = BorderStroke(0.5.dp, Color(0xFF00B0FF))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Public,
                                contentDescription = null,
                                tint = Color(0xFF00B0FF),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("İhracata Açık", "Export Ready", isEnglish),
                                color = Color(0xFF00B0FF),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (isOverCapacity) {
                    // Overflow Badge: "+%X fazla"
                    val overflow = percent - 100
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0x3300E676),
                        border = BorderStroke(0.5.dp, ThemePositive)
                    ) {
                        Text(
                            text = "+%$overflow " + tr("fazla", "surplus", isEnglish),
                            color = ThemePositive,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = if (item.isZeroDemand) "-" else "%$percent",
                    color = if (isOverCapacity) ThemeNeonCyan else Color(0xFFECF1F8),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    fontFamily = RobotoMonoFontFamily
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar or Export Status
            if (isExportReady) {
                // For export ready goods without local consumption
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF0F172A),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = tr("Yerel talep yok, dış ticarete uygun", "No local demand, suitable for trade/export", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${formatNumberTr(item.localStock)} " + tr("Adet", "Units", isEnglish),
                            color = Color(0xFF00B0FF),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }
                }
            } else {
                // Progress Bar with 100% tick mark indicator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                ) {
                    // Track
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF1E293B))
                    )

                    // Fill Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                Brush.horizontalGradient(
                                    if (isOverCapacity)
                                        listOf(Color(0xFF00B0FF), Color(0xFF00E676))
                                    else
                                        listOf(Color(0xFF00B0FF), Color(0xFF80D8FF))
                                )
                            )
                    )

                    // Fine Tick Mark at 100% position
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(2.dp)
                            .height(12.dp)
                            .background(Color.White.copy(alpha = 0.7f))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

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

                    if (item.surplusAmount > 0) {
                        Text(
                            text = if (isEnglish) "Surplus: +%s".format(formatNumberTr(item.surplusAmount))
                                   else "Fazlalık: +%s".format(formatNumberTr(item.surplusAmount)),
                            color = ThemePositive,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }
                }
            }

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

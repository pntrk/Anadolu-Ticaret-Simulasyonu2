package com.example.citypanel

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessEntity
import com.example.data.Product
import com.example.data.ProductTier
import com.example.ui.components.UniversalProductIcon
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import kotlin.math.roundToInt

/**
 * Section displaying top produced and surplus products in the city with percentage bars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityOverviewSupplySection(
    allProducts: List<ProductSupplyDemand>,
    onNavigateToSupply: () -> Unit,
    modifier: Modifier = Modifier,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onProductClick: (ProductSupplyDemand) -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val producedProducts = allProducts
        .filter { it.localStock > 0 || it.surplusAmount > 0 }
        .sortedByDescending { it.surplusAmount.takeIf { s -> s > 0 } ?: it.localStock }
        .take(4)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF111827),
        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF064E3B))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = ThemeNeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = tr("Şehirde Üretilen Ürünler (Arz)", "Produced Products (Supply)", isEnglish),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr("Depo stokları ve fazlalık oranları", "Warehouse stocks & surplus ratios", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF10B981).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onNavigateToSupply() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tr("Tümü", "All", isEnglish),
                            color = ThemePositive,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ThemePositive,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (producedProducts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "Bu ilde henüz faal sanayi üretimi veya ürün stoku bulunmuyor.",
                            "No active manufacturing output or product stock in this province yet.",
                            isEnglish
                        ),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                producedProducts.forEach { item ->
                    val prod = item.product
                    val ratio = if (item.localDemand > 0) {
                        ((item.localStock.toFloat() / item.localDemand.toFloat()) * 100f).roundToInt()
                    } else if (item.localStock > 0) {
                        100 + ((item.localStock / 200f) * 100f).roundToInt().coerceAtMost(250)
                    } else 0

                    val barFraction = (ratio / 200f).coerceIn(0.12f, 1f)
                    val animatedFraction by animateFloatAsState(
                        targetValue = barFraction,
                        animationSpec = tween(durationMillis = 600),
                        label = "supplyBar"
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF161F33),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProductClick(item) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Row: Icon + Name + Stock
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    UniversalProductIcon(product = prod, size = 26.dp)
                                    Column {
                                        Text(
                                            text = prod.getDisplayName(isEnglish),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = when (prod.tier) {
                                                ProductTier.TIER_1 -> tr("T1 Ham Madde", "T1 Raw Material", isEnglish)
                                                ProductTier.TIER_2 -> tr("T2 Ara Mamul", "T2 Intermediate", isEnglish)
                                                ProductTier.TIER_3 -> tr("T3 Nihai Ürün", "T3 Finished Goods", isEnglish)
                                                ProductTier.TIER_4 -> tr("T4 Stratejik", "T4 Strategic", isEnglish)
                                            },
                                            color = Color(0xFF64748B),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${formatNumberTr(item.localStock)} ${tr("adet", "units", isEnglish)}",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${formatNumberTr(item.unitMarketPrice)} ₺/${tr("br", "unit", isEnglish)}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            // % Percentage Supply Bar
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (ratio >= 150) {
                                            tr("📦 Çok Yüksek Arz Fazlası", "📦 High Supply Surplus", isEnglish)
                                        } else if (ratio >= 100) {
                                            tr("✓ Dengeli / Yeterli Arz", "✓ Balanced / Sufficient", isEnglish)
                                        } else {
                                            tr("Düşük Yerel Arz", "Low Local Supply", isEnglish)
                                        },
                                        color = if (ratio >= 100) ThemePositive else Color(0xFF38BDF8),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "%d%% %s".format(
                                            ratio,
                                            if (ratio >= 100) tr("Arz", "Supply", isEnglish) else tr("Mevcut", "Avail.", isEnglish)
                                        ),
                                        color = if (ratio >= 100) ThemePositive else Color(0xFF38BDF8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Visual Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF1E293B))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    if (ratio >= 150) listOf(ThemePositive, ThemeNeonCyan)
                                                    else listOf(Color(0xFF0D9488), ThemePositive)
                                                )
                                            )
                                    )
                                }
                            }

                            // Sub-badges (Surplus count, Export Ready)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (item.surplusAmount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF064E3B).copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "+${formatNumberTr(item.surplusAmount)} ${tr("fazlalık", "surplus", isEnglish)}",
                                            color = ThemePositive,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (item.isExportReady) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ThemeNeonCyan.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = tr("İhracata Hazır", "Export Ready", isEnglish),
                                            color = ThemeNeonCyan,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Facility Setup or Production Routing Strip
                            if (cityId.isNotBlank()) {
                                ProductFacilityActionStrip(
                                    product = prod,
                                    cityId = cityId,
                                    playerBusinesses = playerBusinesses,
                                    onGoToProduction = onGoToProduction,
                                    onOpenFacilitySetup = { onProductClick(item) }
                                )
                            }
                        }
                    }
                }

                // Navigate to Full Supply List Button
                OutlinedButton(
                    onClick = onNavigateToSupply,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Tüm Arz Edilen Ürünleri Gör (%d) →", "View All Supply Items (%d) →", isEnglish)
                            .format(allProducts.count { it.localStock > 0 }),
                        color = ThemePositive,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Section displaying required raw materials and demand deficits with percentage fulfillment bars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityOverviewDemandSection(
    allProducts: List<ProductSupplyDemand>,
    onNavigateToDemand: () -> Unit,
    modifier: Modifier = Modifier,
    cityId: String = "",
    playerBusinesses: List<BusinessEntity> = emptyList(),
    onProductClick: (ProductSupplyDemand) -> Unit = {},
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val deficitProducts = allProducts
        .filter { !it.isZeroDemand && it.deficitAmount > 0 }
        .sortedByDescending { it.deficitAmount }
        .take(4)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF111827),
        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF7F1D1D))
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = tr("İhtiyaç Duyulan Hammaddeler (Talep Açığı)", "Required Raw Materials (Demand Deficit)", isEnglish),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr("Yerel fabrika ve kent tüketim açıkları", "Local plant & municipal consumption gaps", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onNavigateToDemand() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tr("Tümü", "All", isEnglish),
                            color = Color(0xFFFF5252),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (deficitProducts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "Tüm yerel sanayi hammadde ihtiyaçları şu an dengede.",
                            "All local industrial raw material demands are currently satisfied.",
                            isEnglish
                        ),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                deficitProducts.forEach { item ->
                    val prod = item.product
                    val fulfillment = item.fulfillmentPercent.coerceIn(0, 100)
                    val barFraction = (fulfillment / 100f).coerceIn(0.05f, 1f)

                    val animatedFraction by animateFloatAsState(
                        targetValue = barFraction,
                        animationSpec = tween(durationMillis = 600),
                        label = "demandBar"
                    )

                    val barColor = when {
                        fulfillment <= 30 -> Brush.horizontalGradient(listOf(Color(0xFFDC2626), Color(0xFFEF4444)))
                        fulfillment <= 60 -> Brush.horizontalGradient(listOf(Color(0xFFD97706), Color(0xFFF97316)))
                        fulfillment <= 85 -> Brush.horizontalGradient(listOf(Color(0xFFCA8A04), Color(0xFFEAB308)))
                        else -> Brush.horizontalGradient(listOf(Color(0xFF2563EB), Color(0xFF38BDF8)))
                    }

                    val badgeColor = when {
                        fulfillment <= 30 -> Color(0xFFEF4444)
                        fulfillment <= 60 -> Color(0xFFF97316)
                        else -> Color(0xFFEAB308)
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF161F33),
                        border = BorderStroke(1.dp, Color(0xFF1E293B)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProductClick(item) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Top Row: Icon + Name + Deficit Count
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    UniversalProductIcon(product = prod, size = 26.dp)
                                    Column {
                                        Text(
                                            text = prod.getDisplayName(isEnglish),
                                            color = Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = when (prod.tier) {
                                                ProductTier.TIER_1 -> tr("T1 Ham Madde", "T1 Raw Material", isEnglish)
                                                ProductTier.TIER_2 -> tr("T2 Ara Mamul", "T2 Intermediate", isEnglish)
                                                ProductTier.TIER_3 -> tr("T3 Nihai Ürün", "T3 Finished Goods", isEnglish)
                                                ProductTier.TIER_4 -> tr("T4 Stratejik", "T4 Strategic", isEnglish)
                                            },
                                            color = Color(0xFF64748B),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "-${formatNumberTr(item.deficitAmount)} ${tr("açık", "deficit", isEnglish)}",
                                        color = Color(0xFFF87171),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "${formatNumberTr(item.localStock)} / ${formatNumberTr(item.localDemand)} ${tr("adet", "units", isEnglish)}",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp
                                    )
                                }
                            }

                            // % Percentage Fulfillment Bar
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            fulfillment <= 30 -> tr("⚠️ Kritik Açık (Büyük Kâr Fırsatı)", "⚠️ Critical Deficit (High Profit)", isEnglish)
                                            fulfillment <= 60 -> tr("⚡ Yüksek Talep Açığı", "⚡ High Demand Deficit", isEnglish)
                                            else -> tr("Orta Düzey Talep", "Moderate Demand", isEnglish)
                                        },
                                        color = badgeColor,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "%d%% %s".format(fulfillment, tr("Karşılama", "Fulfillment", isEnglish)),
                                        color = badgeColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Visual Progress Bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF1E293B))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animatedFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(barColor)
                                    )
                                }
                            }

                            // Sub-badges (Factories consuming, High margin tag)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (item.demandingFacilityCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFF1E293B),
                                        border = BorderStroke(1.dp, Color(0xFF334155))
                                    ) {
                                        Text(
                                            text = "${item.demandingFacilityCount} ${tr("fabrika tüketiyor", "factories consuming", isEnglish)}",
                                            color = Color(0xFFE2E8F0),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                if (fulfillment <= 35) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFEF4444).copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = "🔥 ${tr("Yüksek Kâr Marjı", "High Margin Opportunity", isEnglish)}",
                                            color = Color(0xFFFF5252),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Facility Setup or Production Routing Strip
                            if (cityId.isNotBlank()) {
                                ProductFacilityActionStrip(
                                    product = prod,
                                    cityId = cityId,
                                    playerBusinesses = playerBusinesses,
                                    onGoToProduction = onGoToProduction,
                                    onOpenFacilitySetup = { onProductClick(item) }
                                )
                            }
                        }
                    }
                }

                // Navigate to Full Demand List Button
                OutlinedButton(
                    onClick = onNavigateToDemand,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Tüm Talep ve Açıkları Gör (%d) →", "View All Demand Items (%d) →", isEnglish)
                            .format(allProducts.count { !it.isZeroDemand && it.deficitAmount > 0 }),
                        color = Color(0xFFFF5252),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Section displaying holding distribution and OSB facilities in the city at a glance.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityOverviewHoldingsSection(
    holdingGroups: List<HoldingFacilityGroup>,
    onNavigateToOsb: () -> Unit,
    modifier: Modifier = Modifier,
    cityId: String = "",
    onGoToProduction: (Product, String) -> Unit = { _, _ -> }
) {
    val isEnglish = isEnglishLanguage()
    val totalFacilities = holdingGroups.sumOf { it.facilityCount }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF111827),
        border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B2D08))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Factory,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column {
                        Text(
                            text = tr("Şehirdeki Holdingler & Tesisler", "Holdings & Plants in City", isEnglish),
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEnglish) "%d holdings, %d active industrial plants".format(holdingGroups.size, totalFacilities)
                                   else "%d holdinge ait %d faal sanayi tesisi".format(holdingGroups.size, totalFacilities),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ThemeGold.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onNavigateToOsb() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tr("Tümü", "All", isEnglish),
                            color = ThemeGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            if (holdingGroups.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "Bu ilde henüz kurulu sanayi tesisi bulunmuyor. İlk fabrikayı kurarak tekel avantajı yakalayın!",
                            "No manufacturing facility operating in this province yet. Build first to secure monopoly advantages!",
                            isEnglish
                        ),
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                holdingGroups.forEach { group ->
                    val isPlayer = group.isPlayerHolding

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPlayer) Color(0xFF1E2638) else Color(0xFF161F33),
                        border = BorderStroke(
                            1.dp,
                            if (isPlayer) ThemeGold.copy(alpha = 0.6f) else Color(0xFF1E293B)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Holding Header Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(group.badge, fontSize = 16.sp)
                                    Column {
                                        Text(
                                            text = if (isPlayer) tr("👑 SİZİN HOLDİNGİNİZ", "👑 YOUR HOLDING", isEnglish) else group.holdingName,
                                            color = if (isPlayer) ThemeGold else Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isEnglish) "%d active plants".format(group.facilityCount)
                                                   else "%d faal tesis".format(group.facilityCount),
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }

                                if (isPlayer) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = ThemePositive.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, ThemePositive.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = tr("Şirketiniz", "Your Company", isEnglish),
                                            color = ThemePositive,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            // Facilities chips in this holding
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                group.facilities.forEach { fac ->
                                    val firstOutProd = fac.outputProducts.firstOrNull()
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFF1E293B),
                                        border = BorderStroke(
                                            1.dp,
                                            if (isPlayer) ThemePositive.copy(alpha = 0.6f) else Color(0xFF334155)
                                        ),
                                        modifier = if (isPlayer && firstOutProd != null && cityId.isNotBlank()) {
                                            Modifier.clickable { onGoToProduction(firstOutProd, cityId) }
                                        } else {
                                            Modifier.clickable { onNavigateToOsb() }
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            firstOutProd?.let { outProd ->
                                                UniversalProductIcon(product = outProd, size = 16.dp)
                                            }
                                            Text(
                                                text = if (isPlayer) "${fac.name} (Sv.${fac.level}) • ⚙️ Üret" else "${fac.name} (Lv.${fac.level})",
                                                color = if (isPlayer) ThemePositive else Color(0xFFE2E8F0),
                                                fontSize = 10.5.sp,
                                                fontWeight = if (isPlayer) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Navigate to Full OSB Facilities Button
                OutlinedButton(
                    onClick = onNavigateToOsb,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Tüm OSB Tesislerini İncele (%d) →", "View All OIZ Plants (%d) →", isEnglish)
                            .format(totalFacilities),
                        color = ThemeGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

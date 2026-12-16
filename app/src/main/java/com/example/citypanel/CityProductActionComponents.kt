package com.example.citypanel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BusinessEntity
import com.example.data.CityProfile
import com.example.data.Product
import com.example.data.ProductTier
import com.example.data.canBeBuiltIn
import com.example.data.canBuildProduct
import com.example.data.cities
import com.example.ui.components.UniversalProductIcon
import com.example.ui.components.formatCredit
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel

/**
 * Resolved facility ownership and buildability status for a [Product] in a specific [cityId].
 */
data class ProductFacilityRoutingInfo(
    val product: Product,
    val cityId: String,
    val cityProfile: CityProfile?,
    val ownedInThisCity: BusinessEntity?,
    val ownedInOtherCities: List<BusinessEntity>,
    val canBuildInThisCity: Boolean,
    val constructionCost: Long,
    val eligibleTurkishCities: List<CityProfile>
) {
    val hasAnyFacility: Boolean
        get() = ownedInThisCity != null || ownedInOtherCities.isNotEmpty()
}

/**
 * Computes [ProductFacilityRoutingInfo] for a given product and province.
 */
fun resolveProductFacilityStatus(
    product: Product,
    cityId: String,
    playerBusinesses: List<BusinessEntity>
): ProductFacilityRoutingInfo {
    val normalizedCityId = cityId.lowercase().trim()
    val cityProfile = cities.find { it.id.equals(normalizedCityId, ignoreCase = true) }
    val matchingBusinesses = playerBusinesses.filter {
        it.type.equals(product.facilityId, ignoreCase = true) ||
        it.type.equals(product.id, ignoreCase = true)
    }
    val ownedInThisCity = matchingBusinesses.find {
        it.cityId.equals(normalizedCityId, ignoreCase = true)
    }
    val ownedInOtherCities = matchingBusinesses.filterNot {
        it.cityId.equals(normalizedCityId, ignoreCase = true)
    }
    val canBuildHere = product.canBeBuiltIn(normalizedCityId) &&
        (cityProfile == null || product.tier.ordinal + 1 <= cityProfile.maxFacilityTier)
    val multiplier = cityProfile?.economicMultiplier ?: 1.0f
    val cost = (product.facilityCost * multiplier).toLong()
    val eligibleCities = cities.filter { !it.isGlobal && it.canBuildProduct(product) }

    return ProductFacilityRoutingInfo(
        product = product,
        cityId = normalizedCityId,
        cityProfile = cityProfile,
        ownedInThisCity = ownedInThisCity,
        ownedInOtherCities = ownedInOtherCities,
        canBuildInThisCity = canBuildHere,
        constructionCost = cost,
        eligibleTurkishCities = eligibleCities
    )
}

/**
 * Compact interactive action strip placed inside Supply (Arz) and Demand (Talep) product rows.
 * Shows whether the player owns the required facility in this province or elsewhere, and provides
 * one-tap buttons to either navigate to the Production Panel or establish the required facility.
 */
@Composable
fun ProductFacilityActionStrip(
    product: Product,
    cityId: String,
    playerBusinesses: List<BusinessEntity>,
    onGoToProduction: (Product, String) -> Unit,
    onOpenFacilitySetup: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current
    val routingInfo = remember(product, cityId, playerBusinesses) {
        resolveProductFacilityStatus(product, cityId, playerBusinesses)
    }

    val ownedHere = routingInfo.ownedInThisCity
    val ownedElsewhere = routingInfo.ownedInOtherCities

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = when {
            ownedHere != null -> Color(0xFF064E3B).copy(alpha = 0.45f)
            ownedElsewhere.isNotEmpty() -> Color(0xFF0F2942).copy(alpha = 0.65f)
            else -> Color(0xFF1E293B).copy(alpha = 0.75f)
        },
        border = BorderStroke(
            0.8.dp,
            when {
                ownedHere != null -> ThemePositive.copy(alpha = 0.55f)
                ownedElsewhere.isNotEmpty() -> ThemeNeonCyan.copy(alpha = 0.5f)
                else -> ThemeGold.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // Left: Facility Status Info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when {
                        ownedHere != null -> Icons.Default.CheckCircle
                        ownedElsewhere.isNotEmpty() -> Icons.Default.PrecisionManufacturing
                        else -> Icons.Default.Factory
                    },
                    contentDescription = null,
                    tint = when {
                        ownedHere != null -> ThemePositive
                        ownedElsewhere.isNotEmpty() -> ThemeNeonCyan
                        else -> ThemeGold
                    },
                    modifier = Modifier.size(15.dp)
                )

                Column {
                    Text(
                        text = when {
                            ownedHere != null -> tr(
                                "Tesisiniz Var (Sv.${ownedHere.level}) • ${product.getFacilityName(isEnglish)}",
                                "Owned Here (Lv.${ownedHere.level}) • ${product.getFacilityName(isEnglish)}",
                                isEnglish
                            )
                            ownedElsewhere.isNotEmpty() -> {
                                val otherCityName = cities.find {
                                    it.id.equals(ownedElsewhere.first().cityId, ignoreCase = true)
                                }?.getDisplayName(isEnglish) ?: ownedElsewhere.first().cityId.replaceFirstChar { it.uppercase() }
                                tr(
                                    "Tesisiniz Var ($otherCityName Sv.${ownedElsewhere.first().level})",
                                    "Owned in $otherCityName (Lv.${ownedElsewhere.first().level})",
                                    isEnglish
                                )
                            }
                            else -> tr(
                                "Gerekli: ${product.getFacilityName(isEnglish)}",
                                "Required: ${product.getFacilityName(isEnglish)}",
                                isEnglish
                            )
                        },
                        color = when {
                            ownedHere != null -> ThemePositive
                            ownedElsewhere.isNotEmpty() -> ThemeNeonCyan
                            else -> Color(0xFFE2E8F0)
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = when {
                            ownedHere != null -> tr(
                                "Bu ilde doğrudan üretim başlatabilirsiniz",
                                "Ready to start production in this province",
                                isEnglish
                            )
                            ownedElsewhere.isNotEmpty() -> if (routingInfo.canBuildInThisCity) {
                                tr(
                                    "Üretime gidin veya bu ile yeni şube kurun",
                                    "Produce or build a new branch here",
                                    isEnglish
                                )
                            } else {
                                tr(
                                    "Mevcut tesisinizde üretim başlatın",
                                    "Start production at your existing plant",
                                    isEnglish
                                )
                            }
                            routingInfo.canBuildInThisCity -> tr(
                                "Kurulum: ${formatCredit(routingInfo.constructionCost)} • Kademe ${product.tier.ordinal + 1}",
                                "Setup: ${formatCredit(routingInfo.constructionCost)} • Tier ${product.tier.ordinal + 1}",
                                isEnglish
                            )
                            else -> tr(
                                "Bölgesel tesis kurulumu için tıklayın",
                                "Tap for regional facility setup",
                                isEnglish
                            )
                        },
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Action CTA Button(s)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (ownedHere != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemePositive,
                        modifier = Modifier
                            .testTag("btn_produce_${product.id}")
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onGoToProduction(product, cityId)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrecisionManufacturing,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr("Üretime Git", "Produce", isEnglish),
                                color = Color(0xFF0F172A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                } else if (ownedElsewhere.isNotEmpty()) {
                    // Button 1: Go to Production at existing plant
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemeNeonCyan,
                        modifier = Modifier
                            .testTag("btn_produce_existing_${product.id}")
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onGoToProduction(product, ownedElsewhere.first().cityId)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PrecisionManufacturing,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = tr("Üret", "Produce", isEnglish),
                                color = Color(0xFF0F172A),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    // Button 2: Build branch here if eligible
                    if (routingInfo.canBuildInThisCity && product.tier != ProductTier.TIER_4) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ThemeGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ThemeGold),
                            modifier = Modifier
                                .testTag("btn_build_branch_${product.id}")
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenFacilitySetup(product)
                                }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddBusiness,
                                    contentDescription = null,
                                    tint = ThemeGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = tr("Tesis Kur", "Build Here", isEnglish),
                                    color = ThemeGold,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // Player does not own the facility yet -> Build Facility CTA
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemeGold,
                        modifier = Modifier
                            .testTag("btn_build_${product.id}")
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenFacilitySetup(product)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddBusiness,
                                contentDescription = null,
                                tint = Color(0xFF0F172A),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tr("Tesis Kur", "Build Facility", isEnglish),
                                color = Color(0xFF0F172A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Modal Dialog opened when the user clicks on any Supply (Arz), Demand (Talep),
 * or Opportunity product in the City Panel.
 *
 * Provides complete supply/demand diagnostics, required facility details, and intelligent routing:
 * - If the player already owns the facility: Direct navigation to the Production Control Panel.
 * - If the player does not own the facility in this province: Instant 1-tap facility construction
 *   right on the map OR navigation to the Facility Setup Screen pre-selected for this province.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityProductActionDialog(
    item: ProductSupplyDemand,
    cityId: String,
    cityName: String,
    plate: Int,
    playerMoney: Long,
    playerBusinesses: List<BusinessEntity>,
    gameViewModel: GameViewModel?,
    onDismiss: () -> Unit,
    onInstantBuildInCity: (product: Product, cityId: String, cost: Long) -> Unit,
    onNavigateToProductionPanel: (productId: String, targetCityId: String) -> Unit,
    onNavigateToFacilitySetupPanel: (productId: String, targetCityId: String) -> Unit,
    onNavigateToMarket: () -> Unit = {}
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current
    val product = item.product

    val routingInfo = remember(product, cityId, playerBusinesses) {
        resolveProductFacilityStatus(product, cityId, playerBusinesses)
    }

    val prereq = remember(product, playerBusinesses, gameViewModel) {
        gameViewModel?.getFacilityPrerequisites(product)
    }
    val isUnlocked = prereq?.isMet ?: true
    val canAfford = playerMoney >= routingInfo.constructionCost
    val ownedHere = routingInfo.ownedInThisCity
    val ownedElsewhere = routingInfo.ownedInOtherCities

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.5.dp, Color(product.colorTint).copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: Product Icon, Name, Facility Name & Close Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(product.colorTint).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(product.colorTint).copy(alpha = 0.5f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            UniversalProductIcon(product = product, size = 30.dp)
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = product.getDisplayName(isEnglish),
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = ThemeGold.copy(alpha = 0.2f),
                                border = BorderStroke(0.8.dp, ThemeGold)
                            ) {
                                Text(
                                    text = "K${product.tier.ordinal + 1}",
                                    color = ThemeGold,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        Text(
                            text = "🏭 ${product.getFacilityName(isEnglish)} • 📍 $cityName (%02d)".format(plate),
                            color = ThemeNeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = tr("Kapat", "Close", isEnglish),
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Local Supply & Demand Snapshot Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF141C2F),
                    border = BorderStroke(1.dp, ThemeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Şehir Stoğu (Arz)", "Local Stock", isEnglish),
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${formatNumberTr(item.localStock)} ${tr("Adet", "Units", isEnglish)}",
                                color = Color(0xFF38BDF8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color(0xFF334155))
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Şehir İhtiyacı (Talep)", "Local Demand", isEnglish),
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${formatNumberTr(item.localDemand)} ${tr("Adet", "Units", isEnglish)}",
                                color = if (item.deficitAmount > 0) Color(0xFFFF5252) else ThemePositive,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color(0xFF334155))
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Pazar Fiyatı", "Market Price", isEnglish),
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${formatNumberTr(item.unitMarketPrice)} ₺",
                                color = ThemeGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }
                    }
                }

                // Deficit / Surplus Opportunity Callout
                if (item.deficitAmount > 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF7F1D1D).copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text("🔥", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        "$cityName ilinde ${formatNumberTr(item.deficitAmount)} adet talep açığı var! (%${item.fulfillmentPercent} karşılanma)",
                                        "$cityName has a deficit of ${formatNumberTr(item.deficitAmount)} units! (${item.fulfillmentPercent}% fulfilled)",
                                        isEnglish
                                    ),
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (item.demandingFacilityTypes.isNotEmpty()) {
                                    Text(
                                        text = tr("Tüketenler: ", "Consumers: ", isEnglish) + item.demandingFacilityTypes.joinToString(", "),
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 10.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (item.surplusAmount > 0 || item.isExportReady) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF064E3B).copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, ThemePositive.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text("📦", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "$cityName ilinde bu ürün bol miktarda üretiliyor (+${formatNumberTr(item.surplusAmount.coerceAtLeast(item.localStock))} arz). Üretim kapasitenizi artırabilir veya ihraç edebilirsiniz.",
                                    "Abundant supply in $cityName (+${formatNumberTr(item.surplusAmount.coerceAtLeast(item.localStock))} units). Expand production or export.",
                                    isEnglish
                                ),
                                color = ThemePositive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Recipe Inputs (if any)
                if (product.recipe.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = tr("Üretim İçin Gereken Hammaddeler (Reçete):", "Required Raw Materials (Recipe):", isEnglish),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            product.recipe.forEach { req ->
                                val reqProd = Product.values().find { it.id == req.productId }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF1E293B),
                                    border = BorderStroke(1.dp, Color(0xFF334155))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        if (reqProd != null) {
                                            UniversalProductIcon(product = reqProd, size = 14.dp)
                                        }
                                        Text(
                                            text = "${req.amountPerUnit}x ${reqProd?.getDisplayName(isEnglish) ?: req.productId}",
                                            color = Color.White,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B))

                // =========================================================================
                // INTELLIGENT ROUTING SECTION: TESİS KURMA vs ÜRETİM PANELİNE YÖNLENDİRME
                // =========================================================================
                if (ownedHere != null) {
                    // CASE 1: Player already owns the facility in THIS province!
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF064E3B).copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, ThemePositive),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = ThemePositive,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        "$cityName OSB'de ${product.getFacilityName(isEnglish)} Tesisiniz Hazır!",
                                        "Your ${product.getFacilityName(isEnglish)} Plant in $cityName is Ready!",
                                        isEnglish
                                    ),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "Seviye ${ownedHere.level} aktif tesis • Doğrudan ürün üretim paneline geçebilirsiniz.",
                                        "Level ${ownedHere.level} active plant • Jump directly to the product production panel.",
                                        isEnglish
                                    ),
                                    color = ThemePositive,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNavigateToProductionPanel(product.id, cityId)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThemePositive,
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("modal_btn_go_to_production")
                    ) {
                        Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("⚙️ Ürün Üretim Paneline Git", "⚙️ Go to Product Production Panel", isEnglish),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.5.sp
                        )
                    }
                } else if (ownedElsewhere.isNotEmpty()) {
                    // CASE 2: Player owns the facility in ANOTHER province
                    val existingCitiesText = ownedElsewhere.mapNotNull { b ->
                        val cName = cities.find { it.id.equals(b.cityId, ignoreCase = true) }?.getDisplayName(isEnglish)
                            ?: b.cityId.replaceFirstChar { it.uppercase() }
                        "$cName (Sv.${b.level})"
                    }.joinToString(", ")

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F2942).copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, ThemeNeonCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = tr(
                                    "🏭 Başka İlde Kurulu Tesisiniz Bulunuyor: $existingCitiesText",
                                    "🏭 You Own This Facility in: $existingCitiesText",
                                    isEnglish
                                ),
                                color = ThemeNeonCyan,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "Mevcut tesisinizde hemen üretim başlatabilir veya $cityName ilinde yeni bir şube kurabilirsiniz.",
                                    "Start producing at your existing facility or build a new branch in $cityName.",
                                    isEnglish
                                ),
                                color = Color(0xFFCBD5E1),
                                fontSize = 11.sp
                            )
                        }
                    }

                    // Primary: Go to Production Panel
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onNavigateToProductionPanel(product.id, ownedElsewhere.first().cityId)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ThemeNeonCyan,
                            contentColor = Color(0xFF0F172A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("modal_btn_produce_existing")
                    ) {
                        Icon(Icons.Default.PrecisionManufacturing, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("⚙️ Mevcut Tesiste Üretim Paneline Git", "⚙️ Produce at Existing Facility", isEnglish),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }

                    // Secondary: Build in THIS province if eligible
                    if (routingInfo.canBuildInThisCity && product.tier != ProductTier.TIER_4) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onInstantBuildInCity(product, cityId, routingInfo.constructionCost)
                                },
                                enabled = isUnlocked && canAfford,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThemeGold,
                                    contentColor = Color(0xFF0F172A),
                                    disabledContainerColor = Color(0xFF334155),
                                    disabledContentColor = Color(0xFF94A3B8)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tr(
                                        "$cityName'da Kur (${formatCredit(routingInfo.constructionCost)})",
                                        "Build in $cityName (${formatCredit(routingInfo.constructionCost)})",
                                        isEnglish
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onNavigateToFacilitySetupPanel(product.id, cityId)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ThemeGold),
                                modifier = Modifier.height(46.dp)
                            ) {
                                Text(
                                    text = tr("Tesis Paneli", "Setup Panel", isEnglish),
                                    color = ThemeGold,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    // CASE 3: Player does NOT own any facility for this product yet -> Guide to Facility Setup!
                    if (product.tier == ProductTier.TIER_4) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF3B2D08),
                            border = BorderStroke(1.dp, ThemeGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = tr("🏛️ Kademe 4 Stratejik Mega Proje Ürünü", "🏛️ Tier 4 Strategic Mega Project Product", isEnglish),
                                    color = ThemeGold,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "${product.getFacilityName(isEnglish)} kurmak için Konsorsiyum / Tesis Kurulum ekranına yönlendirilirsiniz.",
                                        "Navigate to Facility / Consortium Setup to establish ${product.getFacilityName(isEnglish)}.",
                                        isEnglish
                                    ),
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNavigateToFacilitySetupPanel(product.id, cityId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeGold,
                                contentColor = Color(0xFF0F172A)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Factory, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("🏛️ Tesis & Konsorsiyum Paneline Git", "🏛️ Go to Facility & Consortium Panel", isEnglish),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                    } else if (routingInfo.canBuildInThisCity) {
                        // Buildable right here in this province!
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF161F33),
                            border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("Gerekli Tesis Kurulumu:", "Required Facility Setup:", isEnglish),
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp
                                        )
                                        Text(
                                            text = product.getFacilityName(isEnglish),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatCredit(routingInfo.constructionCost),
                                            color = if (canAfford) ThemeGold else Color(0xFFFF5252),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Black,
                                            fontFamily = RobotoMonoFontFamily
                                        )
                                        Text(
                                            text = if (canAfford) tr("Bakiye Yeterli", "Balance Sufficient", isEnglish)
                                                   else tr("Yetersiz Bakiye", "Insufficient Funds", isEnglish),
                                            color = if (canAfford) ThemePositive else Color(0xFFFF5252),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (!isUnlocked && prereq != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color(0xFFEF4444).copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                tint = Color(0xFFF87171),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isEnglish) prereq.reasonEn else prereq.reasonTr,
                                                color = Color(0xFFFCA5A5),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Action Buttons: 1) Instant Build in this Province, 2) Open Facility Setup Panel
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onInstantBuildInCity(product, cityId, routingInfo.constructionCost)
                            },
                            enabled = isUnlocked && canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeGold,
                                contentColor = Color(0xFF0F172A),
                                disabledContainerColor = Color(0xFF334155),
                                disabledContentColor = Color(0xFF94A3B8)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("modal_btn_instant_build")
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "⚡ $cityName İlinde Hemen Tesis Kur (${formatCredit(routingInfo.constructionCost)})",
                                    "⚡ Build Facility in $cityName Now (${formatCredit(routingInfo.constructionCost)})",
                                    isEnglish
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNavigateToFacilitySetupPanel(product.id, cityId)
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ThemeNeonCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("modal_btn_facility_setup_panel")
                        ) {
                            Icon(Icons.Default.Factory, contentDescription = null, tint = ThemeNeonCyan, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("🏗️ Tesis Kurulum & Üretim Panelinde Aç", "🏗️ Open in Facility Setup & Production Panel", isEnglish),
                                color = ThemeNeonCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp
                            )
                        }
                    } else {
                        // Cannot be built directly in this specific province (e.g., geological/tier constraint)
                        val eligibleNames = routingInfo.eligibleTurkishCities.take(5).joinToString(", ") {
                            it.getDisplayName(isEnglish)
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = ThemeGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr(
                                            "${product.getFacilityName(isEnglish)} Bölgesel Kurulum Bilgisi",
                                            "${product.getFacilityName(isEnglish)} Regional Setup Info",
                                            isEnglish
                                        ),
                                        color = ThemeGold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = if (eligibleNames.isNotBlank()) {
                                        tr(
                                            "Bu tesis jeolojik/sanayi profili gereği şu illerde kurulabilir: $eligibleNames.",
                                            "Due to geological/industrial profile, this plant can be built in: $eligibleNames.",
                                            isEnglish
                                        )
                                    } else {
                                        tr(
                                            "Bu ürünü üretmek için Tesis Kurulum ekranından uygun şehri seçebilirsiniz.",
                                            "Select an eligible city in the Facility Setup screen to produce this item.",
                                            isEnglish
                                        )
                                    },
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNavigateToFacilitySetupPanel(product.id, cityId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeGold,
                                contentColor = Color(0xFF0F172A)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("modal_btn_regional_setup_panel")
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("🏗️ Tesis Kurulum Paneline Git (Şehir Seç)", "🏗️ Go to Facility Setup Panel (Select City)", isEnglish),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

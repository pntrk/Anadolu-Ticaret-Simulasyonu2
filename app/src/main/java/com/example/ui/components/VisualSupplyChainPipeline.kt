package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessEntity
import com.example.data.InventoryEntity
import com.example.data.Product
import com.example.data.TechTree
import com.example.data.canBeBuiltIn
import com.example.data.cities
import com.example.data.facilityDrawableRes
import com.example.ui.screens.calculateDistanceKm
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNegative
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel

/**
 * Görsel Tedarik Zinciri & Ar-Ge Bağlantı Diyagramı (Stage 11: VisualSupplyChainPipeline)
 * [ 🔬 Ar-Ge Teknolojisi ] ➔ [ 🏭 Üretim Tesisi (img_*) ] ➔ [ 📦 Hammaddeler & Mesafe ] ➔ [ ⭐ Nihai Ürün (1★–5★) ]
 * Her düğüme tıklandığında ilgili Ar-Ge araştırması, tesis kurulumu veya hammadde tedarik aksiyonunu tetikler.
 */
@Composable
fun VisualSupplyChainPipeline(
    selectedProduct: Product,
    viewModel: GameViewModel,
    businesses: List<BusinessEntity>,
    inventory: List<InventoryEntity>,
    playerCityId: String,
    onSelectProduct: (Product) -> Unit,
    onNavigateToRd: (String?) -> Unit,
    onBuildOrOpenFacility: (Product) -> Unit,
    onProcureMissingMaterials: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnglish = isEnglishLanguage()
    val requiredTechNode = remember(selectedProduct) {
        TechTree.nodes.find { it.unlockedProductIds.contains(selectedProduct.id) }
    }
    val techLevel = remember(requiredTechNode, selectedProduct) {
        if (requiredTechNode != null) viewModel.getTechLevel(requiredTechNode.id) else 1
    }
    val isTechUnlocked = requiredTechNode == null || techLevel >= 1

    val ownedFacilities = remember(businesses, selectedProduct) {
        businesses.filter { it.type == selectedProduct.facilityId || it.type == selectedProduct.id }
    }
    val primaryFacility = ownedFacilities.firstOrNull()
    val facilityCityId = primaryFacility?.cityId ?: playerCityId
    val facilityCity = cities.find { it.id == facilityCityId }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0A1424),
        border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header + Product Selector Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountTree,
                        contentDescription = null,
                        tint = ThemeNeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("🔗 GÖRSEL TEDARİK ZİNCİRİ & ÜRETİM HATTI", "🔗 VISUAL SUPPLY CHAIN & PRODUCTION PIPELINE", isEnglish),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        color = Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(selectedProduct.colorTint).copy(alpha = 0.2f),
                    border = BorderStroke(0.8.dp, Color(selectedProduct.colorTint))
                ) {
                    Text(
                        text = selectedProduct.tier.name.replace("_", " "),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RobotoMonoFontFamily,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            // 4-Node Horizontal Flow Diagram
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // NODE 1: R&D Tech Prerequisite
                PipelineStageCard(
                    stepLabel = tr("1. AR-GE LİSANSI", "1. R&D LICENSE", isEnglish),
                    title = requiredTechNode?.name ?: tr("Temel Sanayi (Açık)", "Standard Tech (Open)", isEnglish),
                    subtitle = if (requiredTechNode == null) tr("Onaylı • Ar-Ge Gerekmez", "Approved • No R&D Needed", isEnglish)
                    else if (isTechUnlocked) tr("Açık (Seviye $techLevel/5)", "Unlocked (Lv.$techLevel/5)", isEnglish)
                    else tr("🔒 Seviye 1 Gerekli", "🔒 Level 1 Required", isEnglish),
                    statusColor = if (isTechUnlocked) ThemePositive else ThemeNegative,
                    onClick = {
                        if (requiredTechNode != null) {
                            onNavigateToRd(requiredTechNode.id)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Science,
                        contentDescription = null,
                        tint = if (isTechUnlocked) ThemeNeonCyan else ThemeNegative,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = ThemeNeonCyan,
                    modifier = Modifier.size(16.dp)
                )

                // NODE 2: Production Facility (img_*)
                PipelineStageCard(
                    stepLabel = tr("2. ÜRETİM TESİSİ", "2. FACILITY", isEnglish),
                    title = selectedProduct.getFacilityName(isEnglish),
                    subtitle = if (primaryFacility != null) {
                        "📍 ${facilityCity?.getDisplayName(isEnglish) ?: facilityCityId} (Lv.${primaryFacility.level})"
                    } else {
                        tr("➕ Tesis Kurulmadı", "➕ Not Constructed", isEnglish)
                    },
                    statusColor = if (primaryFacility != null) ThemeNeonCyan else ThemeGold,
                    onClick = { onBuildOrOpenFacility(selectedProduct) }
                ) {
                    val facRes = selectedProduct.facilityDrawableRes
                    if (facRes != null) {
                        Image(
                            painter = painterResource(id = facRes),
                            contentDescription = selectedProduct.getFacilityName(isEnglish),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Factory,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = ThemeNeonCyan,
                    modifier = Modifier.size(16.dp)
                )

                // NODE 3: Raw Materials & Distance-Based Transit
                val recipe = selectedProduct.recipe
                val missingCount = recipe.count { req ->
                    val stock = inventory.filter { it.baseProductId == req.productId }.sumOf { it.quantity }
                    stock < req.amountPerUnit
                }
                val nearestSourceInfo = remember(recipe, facilityCityId, isEnglish) {
                    if (recipe.isEmpty()) {
                        tr("Doğrudan Çıkarım (Hammadde Yok)", "Direct Extraction (No Inputs)", isEnglish)
                    } else {
                        val firstInput = Product.values().find { it.id == recipe.first().productId }
                        val bestSourceCity = cities.filter { !it.isGlobal && (firstInput != null && firstInput.canBeBuiltIn(it.id)) }
                            .minByOrNull { calculateDistanceKm(facilityCityId, it.id) }
                        if (bestSourceCity != null) {
                            val distKm = calculateDistanceKm(facilityCityId, bestSourceCity.id)
                            val transitSec = viewModel.getEstimatedLogisticsDurationSeconds(bestSourceCity.id, facilityCityId)
                            "🚚 ${bestSourceCity.getDisplayName(isEnglish)} (${distKm}km • ~${transitSec}s)"
                        } else {
                            tr("${recipe.size} Girdi Kalemi", "${recipe.size} Input Items", isEnglish)
                        }
                    }
                }

                PipelineStageCard(
                    stepLabel = tr("3. HAMMADDE & LOJİSTİK", "3. INPUTS & LOGISTICS", isEnglish),
                    title = if (recipe.isEmpty()) tr("Yerel Kaynak", "Local Resource", isEnglish)
                    else recipe.joinToString(" + ") { req ->
                        val p = Product.values().find { it.id == req.productId }
                        "${req.amountPerUnit}x ${p?.getDisplayName(isEnglish) ?: req.productId}"
                    },
                    subtitle = nearestSourceInfo,
                    statusColor = if (missingCount == 0) ThemePositive else ThemeGold,
                    onClick = {
                        if (missingCount > 0) {
                            onProcureMissingMaterials(selectedProduct)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalShipping,
                        contentDescription = null,
                        tint = if (missingCount == 0) ThemePositive else ThemeGold,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = ThemeNeonCyan,
                    modifier = Modifier.size(16.dp)
                )

                // NODE 4: Final Product & Quality Yield (1★ - 5★)
                val centralStock = inventory.filter { it.baseProductId == selectedProduct.id }.sumOf { it.quantity }
                val facilityStock = ownedFacilities.sumOf { biz ->
                    biz.getStoredItemsMap().filter { com.example.data.ItemQuality.extractBaseProductId(it.key) == selectedProduct.id }.values.sum()
                }
                PipelineStageCard(
                    stepLabel = tr("4. NİHAİ ÜRÜN (1★-5★)", "4. FINAL PRODUCT (1★-5★)", isEnglish),
                    title = selectedProduct.getDisplayName(isEnglish),
                    subtitle = tr(
                        "Stok: ${centralStock + facilityStock}t • Baz: ₳${formatMoney(selectedProduct.basePrice)}",
                        "Stock: ${centralStock + facilityStock}t • Base: ₳${formatMoney(selectedProduct.basePrice)}",
                        isEnglish
                    ),
                    statusColor = ThemeGold,
                    onClick = { onBuildOrOpenFacility(selectedProduct) }
                ) {
                    UniversalProductIcon(product = selectedProduct, size = 26.dp)
                }
            }
        }
    }
}

@Composable
private fun PipelineStageCard(
    stepLabel: String,
    title: String,
    subtitle: String,
    statusColor: Color,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF131E32),
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.65f)),
        modifier = Modifier
            .width(156.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stepLabel,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                fontFamily = RobotoMonoFontFamily,
                color = statusColor,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF0A111D)),
                    contentAlignment = Alignment.Center
                ) {
                    iconContent()
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    CurrencyText(
                        text = subtitle,
                        fontSize = 8.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

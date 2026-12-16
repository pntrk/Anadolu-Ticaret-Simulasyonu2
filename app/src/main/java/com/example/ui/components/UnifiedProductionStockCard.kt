package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveProduction
import com.example.data.BusinessEntity
import com.example.data.CompanyManager
import com.example.data.InventoryEntity
import com.example.data.ItemQuality
import com.example.data.Product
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
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameViewModel

/**
 * Birleşik Üretim, Kalite ve Stok Yönetim Kartı (Stage 12: UnifiedProductionStockCard)
 * - Tesis görselini (`img_*`), seviyesini, yıpranma durumunu, yerel depo doluluk çubuğunu (`380 / 500 Adet`)
 *   ve 1★–5★ kalite kırılımını tek kartta birleştirir.
 * - Aktif üretim/inşaat/yükseltme varsa `UniversalTimerSkipController` (1💎=1Saat + Reklam -1Saat) gösterir.
 * - Doğrudan tek tıkla `[ ⚡ Parti Başlat ]`, `[ 📦 Merkez Depoya Aktar ]` ve `[ 💰 Borsada Sat ]` aksiyonlarını sunar.
 * - İçinde açılır `ContextualManagerDrawer` ile Tesis & Bakım Yöneticisi otomasyonunu barındırır.
 */
@Composable
fun UnifiedProductionStockCard(
    business: BusinessEntity,
    product: Product,
    activeProduction: ActiveProduction?,
    productionProgress: Float,
    remainingTimeMs: Long,
    managers: List<CompanyManager>,
    playerMoney: Long,
    playerGems: Int,
    playerHqCityId: String,
    viewModel: GameViewModel,
    onStartProductionClick: () -> Unit,
    onInstantSkipTimer: (Int) -> Unit,
    onReduceOneHourTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current
    val city = remember(business.cityId) { cities.find { it.id == business.cityId } }

    val storedMap = remember(business.storedItemsJson) { business.getStoredItemsMap() }
    val storedTotal = remember(storedMap) { business.getStoredTotalQuantity() }
    val capacity = remember(business.level) { business.getEffectiveStorageCapacity() }
    val fillFraction = remember(storedTotal, capacity) {
        if (capacity > 0) (storedTotal.toFloat() / capacity.toFloat()).coerceIn(0f, 1f) else 0f
    }

    val distanceToHqKm = remember(business.cityId, playerHqCityId) {
        calculateDistanceKm(business.cityId, playerHqCityId)
    }
    val transitSeconds = remember(business.cityId, playerHqCityId) {
        viewModel.getEstimatedLogisticsDurationSeconds(business.cityId, playerHqCityId)
    }

    val isProducing = activeProduction != null || productionProgress > 0f
    val wearPct = (business.wearLevel * 100).toInt()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1726),
        border = BorderStroke(
            1.2.dp,
            when {
                isProducing -> ThemeNeonCyan.copy(alpha = 0.8f)
                fillFraction >= 0.95f -> ThemeNegative.copy(alpha = 0.8f)
                else -> Color(0xFF26354A)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Top Visual Header Row (Facility Thumbnail + Name + City Distance + Wear Status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val facRes = product.facilityDrawableRes
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E293B)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (facRes != null) {
                            Image(
                                painter = painterResource(id = facRes),
                                contentDescription = product.getFacilityName(isEnglish),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            UniversalProductIcon(product = product, size = 30.dp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${product.getFacilityName(isEnglish)} (Lv.${business.level})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "📍 ${city?.countryFlag ?: "🇹🇷"} ${city?.getDisplayName(isEnglish) ?: business.cityId} • " +
                                if (distanceToHqKm == 0) tr("Merkez Depo Şehri", "HQ Depot City", isEnglish)
                                else "🚚 ${distanceToHqKm}km (~${transitSeconds}sn)",
                            fontSize = 9.5.sp,
                            color = ThemeNeonCyan
                        )
                        CurrencyText(
                            text = tr(
                                "Üretilen: ${product.getDisplayName(isEnglish)} • Aşınma: %$wearPct",
                                "Output: ${product.getDisplayName(isEnglish)} • Wear: $wearPct%",
                                isEnglish
                            ),
                            fontSize = 9.sp,
                            color = if (wearPct >= 50) ThemeNegative else Color(0xFF94A3B8)
                        )
                    }
                }

                // Quick Repair Pill if wear > 5%
                if (wearPct > 5) {
                    val maintCost = viewModel.calculateFacilityMaintenanceCost(business)
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.handleIntent(GameIntent.MaintainBusiness(business))
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0xFF1F1610),
                            contentColor = ThemeGold
                        ),
                        border = BorderStroke(0.8.dp, ThemeGold),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 34.dp)
                    ) {
                        Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        CurrencyText(
                            text = "₳${formatMoney(maintCost)}",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily,
                            color = ThemeGold
                        )
                    }
                }
            }

            // 2. Local Depot Fill Bar & 1★–5★ Quality Breakdown
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF09101B),
                border = BorderStroke(0.8.dp, Color(0xFF1E293B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("📦 TESİS YEREL DEPO DOLULUĞU", "📦 FACILITY LOCAL DEPOT CAPACITY", isEnglish),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily,
                            color = Color(0xFFCBD5E1)
                        )
                        Text(
                            text = "$storedTotal / $capacity " + tr("Adet", "Units", isEnglish) + " (%${(fillFraction * 100).toInt()})",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily,
                            color = when {
                                fillFraction >= 0.95f -> ThemeNegative
                                fillFraction >= 0.70f -> ThemeGold
                                else -> ThemePositive
                            }
                        )
                    }

                    LinearProgressIndicator(
                        progress = { fillFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = when {
                            fillFraction >= 0.95f -> ThemeNegative
                            fillFraction >= 0.70f -> ThemeGold
                            else -> ThemePositive
                        },
                        trackColor = Color(0xFF1E293B)
                    )

                    // Quality Breakdown Pills (1★ to 5★)
                    if (storedMap.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            storedMap.entries.filter { it.value > 0 }.forEach { (itemKey, qty) ->
                                val quality = ItemQuality.extractQuality(itemKey)
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = quality.badgeColor.copy(alpha = 0.15f),
                                    border = BorderStroke(0.6.dp, quality.badgeColor)
                                ) {
                                    Text(
                                        text = "${quality.stars}★ ${quality.label}: $qty",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = quality.badgeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Active Production Progress + UniversalTimerSkipController (1💎=1h + Ad -1h)
            if (isProducing) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF0A192E),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("⚡ AKTİF ÜRETİM PARTİSİ", "⚡ ACTIVE PRODUCTION BATCH", isEnglish),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeNeonCyan
                            )
                            Text(
                                text = "%${(productionProgress * 100).toInt()} • ${TimerSkipMath.formatRemainingTimeCompact(remainingTimeMs, isEnglish)}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White
                            )
                        }

                        LinearProgressIndicator(
                            progress = { productionProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = ThemeNeonCyan,
                            trackColor = Color(0xFF0F172A)
                        )

                        UniversalTimerSkipController(
                            remainingTimeMs = remainingTimeMs,
                            onInstantSkipWithGems = onInstantSkipTimer,
                            onReduceOneHourWithAd = onReduceOneHourTimer,
                            compact = true
                        )
                    }
                }
            }

            // 4. Direct Action Row: [ ⚡ Parti Başlat ] | [ 📦 Merkez Depoya Aktar ] | [ 💰 Borsada Sat ]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartProductionClick()
                    },
                    enabled = !isProducing && fillFraction < 1.0f,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeNeonCyan,
                        contentColor = Color(0xFF002026),
                        disabledContainerColor = Color(0xFF1E293B),
                        disabledContentColor = Color(0xFF64748B)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.FlashOn, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isProducing) tr("Üretiliyor", "Producing", isEnglish)
                        else tr("Parti Başlat", "Start Batch", isEnglish),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.handleIntent(GameIntent.TransferAllFacilityStock(business.id))
                    },
                    enabled = storedTotal > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFF112236),
                        contentColor = Color(0xFF38BDF8),
                        disabledContentColor = Color(0xFF475569)
                    ),
                    border = BorderStroke(1.dp, if (storedTotal > 0) Color(0xFF38BDF8) else Color(0xFF1E293B)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = tr("Depoya Aktar", "To Warehouse", isEnglish),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = RobotoMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.handleIntent(GameIntent.SellAllFacilityStockOnBorsa(business.id))
                    },
                    enabled = storedTotal > 0,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF059669),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF1E293B),
                        disabledContentColor = Color(0xFF475569)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = tr("Borsada Sat", "Sell Stock", isEnglish),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 5. Embedded Expandable Manager Drawer (Stage 1: Decentralized Manager Automation)
            ContextualManagerDrawer(
                domainType = ManagerDomainType.FACILITY,
                managers = managers,
                playerMoney = playerMoney,
                playerGems = playerGems,
                viewModel = viewModel,
                customContextKey = "${business.id}_${product.id}"
            )
        }
    }
}

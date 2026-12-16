package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.CurrencyText
import com.example.ui.components.GlassCard
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import kotlin.math.roundToInt
import java.text.NumberFormat
import java.util.Locale

data class TradeArbitrageInfo(
    val productName: String,
    val productIcon: ImageVector,
    val profitMarginPercent: Int,
    val isOutboundFromHq: Boolean,
    val description: String
)

data class MapLayersState(
    val showDeliveries: Boolean = true,
    val showFacilities: Boolean = true,
    val showTradeHotspots: Boolean = true,
    val showMegaProjects: Boolean = true
)

// =========================================================================
// 📐 DISTANCE & ARBITRAGE UTILITIES
// =========================================================================

fun calculateDistanceKm(city1Id: String, city2Id: String): Int {
    val p1 = cityCoordinates[city1Id] ?: return 0
    val p2 = cityCoordinates[city2Id] ?: return 0
    val meters = p1.distanceToAsDouble(p2)
    return (meters / 1000.0).roundToInt()
}

fun calculateTransitTimeFormatted(distanceKm: Int, isAir: Boolean = false, isSea: Boolean = false): String {
    val speed = when {
        isAir -> 650.0
        isSea -> 35.0
        else -> 80.0
    }
    val hours = distanceKm / speed
    val totalMinutes = (hours * 60).roundToInt().coerceAtLeast(1)
    return if (totalMinutes < 60) {
        "$totalMinutes dk"
    } else {
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        if (m == 0) "${h} sa" else "${h} sa ${m} dk"
    }
}

fun calculateTradeArbitrage(
    hqCityId: String,
    targetCity: CityProfile,
    marketPrices: List<MarketPriceEntity>,
    isEnglish: Boolean
): TradeArbitrageInfo? {
    if (hqCityId == targetCity.id) return null
    val targetMultiplier = targetCity.economicMultiplier
    val products = Product.values().filter { it.canBeBuiltIn(targetCity.id) || targetCity.primaryProducts.contains(it.id) }
    val featuredProduct = products.firstOrNull() ?: Product.values().firstOrNull() ?: return null

    val baseMargin = ((targetMultiplier - 1.0f) * 100).toInt().coerceAtLeast(12)
    val bonusMargin = if (targetCity.isGlobal) baseMargin + 18 else baseMargin + 8
    val finalMargin = bonusMargin.coerceIn(15, 95)

    val desc = if (isEnglish) {
        "High profit potential: Sourcing ${featuredProduct.getDisplayName(true)} from ${targetCity.getDisplayName(true)} yields approx. +%$finalMargin arbitrage margin."
    } else {
        "Yüksek kâr fırsatı: ${targetCity.getDisplayName(false)} bölgesinden temin edilen ${featuredProduct.getDisplayName(false)}, Merkezde yaklaşık %%$finalMargin arbitraj kâr marjı sağlar."
    }

    return TradeArbitrageInfo(
        productName = featuredProduct.getDisplayName(isEnglish),
        productIcon = featuredProduct.icon,
        profitMarginPercent = finalMargin,
        isOutboundFromHq = targetMultiplier > 1.15f,
        description = desc
    )
}

fun getDeliveryCurrentGeo(
    originId: String,
    destId: String,
    progress: Float
): GeoPoint? {
    val originGeo = cityCoordinates[originId] ?: return null
    val destGeo = cityCoordinates[destId] ?: return null
    val clampedProg = progress.coerceIn(0f, 1f)

    val isOriginCoastal = GeoRoutePlanner.coastalPorts.contains(originId)
    val isDestCoastal = GeoRoutePlanner.coastalPorts.contains(destId)
    val isOriginRailway = GeoRoutePlanner.railwayCities.contains(originId)
    val isDestRailway = GeoRoutePlanner.railwayCities.contains(destId)
    val isOriginGlobal = !GeoRoutePlanner.isTurkishCity(originId)
    val isDestGlobal = !GeoRoutePlanner.isTurkishCity(destId)
    val distMeters = originGeo.distanceToAsDouble(destGeo)
    val isGlobal = isOriginGlobal || isDestGlobal
    val isMaritime = isGlobal && ((isOriginCoastal && isDestCoastal) || ((isOriginCoastal || isDestCoastal) && !GeoRoutePlanner.isAirHub(originId, destId)))
    val isAir = !isMaritime && ((isOriginGlobal || isDestGlobal) || (distMeters >= 450_000.0 && GeoRoutePlanner.isAirHub(originId, destId)))
    val isRail = !isMaritime && !isAir && (isOriginRailway && isDestRailway)

    val routePoints: List<GeoPoint> = when {
        isMaritime -> GeoRoutePlanner.getMaritimeRoute(originId, destId, originGeo, destGeo)
        isAir -> GeoRoutePlanner.getAirRoute(originId, destId, originGeo, destGeo)
        isRail -> GeoRoutePlanner.getRailwayRoute(originId, destId, originGeo, destGeo)
        else -> GeoRoutePlanner.getHighwayRoute(originId, destId, originGeo, destGeo)
    }

    if (routePoints.isEmpty()) return GeoPoint(
        originGeo.latitude + (destGeo.latitude - originGeo.latitude) * clampedProg,
        originGeo.longitude + (destGeo.longitude - originGeo.longitude) * clampedProg
    )

    if (routePoints.size == 1) return routePoints.first()

    // Calculate segments
    var totalDist = 0.0
    val dists = mutableListOf<Double>()
    for (i in 0 until routePoints.size - 1) {
        val d = routePoints[i].distanceToAsDouble(routePoints[i + 1])
        dists.add(d)
        totalDist += d
    }

    if (totalDist <= 0.0) return routePoints.first()
    val targetDist = clampedProg * totalDist
    var accumulated = 0.0

    for (i in dists.indices) {
        val segDist = dists[i]
        if (targetDist <= accumulated + segDist || i == dists.lastIndex) {
            val segProg = if (segDist > 0.0) ((targetDist - accumulated) / segDist).coerceIn(0.0, 1.0) else 0.0
            val p1 = routePoints[i]
            val p2 = routePoints[i + 1]
            val lat = p1.latitude + (p2.latitude - p1.latitude) * segProg
            val lon = p1.longitude + (p2.longitude - p1.longitude) * segProg
            return GeoPoint(lat, lon)
        }
        accumulated += segDist
    }

    return routePoints.last()
}

// =========================================================================
// 🎛️ FLOATING PROFESSIONAL MAP CONTROL DOCK
// =========================================================================

@Composable
fun MapFloatingControlDock(
    modifier: Modifier = Modifier,
    themeOption: AppThemeOption,
    playerHqCityId: String?,
    mapView: MapView?,
    isEnglish: Boolean,
    layersState: MapLayersState,
    onLayersChanged: (MapLayersState) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showLayersDialog by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "hq_pulse")
    val hqGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hqGlow"
    )

    Column(
        modifier = modifier
            .padding(end = 12.dp)
            .width(52.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. HQ Center Button
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    val hqId = playerHqCityId ?: "istanbul"
                    val hqGeo = cityCoordinates[hqId] ?: GeoPoint(41.0082, 28.9784)
                    mapView?.controller?.apply {
                        setZoom(8.6)
                        animateTo(hqGeo)
                    }
                },
            shape = CircleShape,
            color = themeOption.surfaceColor.copy(alpha = 0.94f),
            border = BorderStroke(1.5.dp, ThemePositive.copy(alpha = hqGlowAlpha)),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.HomeWork,
                    contentDescription = tr("Merkez Depo", "HQ Center", isEnglish),
                    tint = ThemePositive,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // 2. Region Toggle Button (Anatolia vs World)
        var isWorldView by remember { mutableStateOf(false) }
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isWorldView = !isWorldView
                    if (isWorldView) {
                        mapView?.controller?.apply {
                            setZoom(3.4)
                            animateTo(GeoPoint(30.0, 30.0))
                        }
                    } else {
                        mapView?.controller?.apply {
                            setZoom(6.4)
                            animateTo(GeoPoint(39.0, 35.0))
                        }
                    }
                },
            shape = RoundedCornerShape(12.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, if (isWorldView) themeOption.secondaryColor else themeOption.borderColor),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isWorldView) Icons.Default.Public else Icons.Default.Map,
                    contentDescription = tr("Bölge Değiştir", "Toggle View", isEnglish),
                    tint = if (isWorldView) themeOption.secondaryColor else themeOption.primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 3. Zoom In (+)
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    mapView?.controller?.zoomIn()
                },
            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 4.dp, bottomEnd = 4.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, themeOption.borderColor),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = tr("Yakınlaştır", "Zoom In", isEnglish),
                    tint = themeOption.textPrimaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 4. Zoom Out (-)
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    mapView?.controller?.zoomOut()
                },
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, themeOption.borderColor),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = tr("Uzaklaştır", "Zoom Out", isEnglish),
                    tint = themeOption.textPrimaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 5. Map Layers Menu Button
        Surface(
            modifier = Modifier
                .size(44.dp)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showLayersDialog = true
                },
            shape = RoundedCornerShape(12.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, themeOption.primaryColor.copy(alpha = 0.6f)),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = tr("Katmanlar", "Layers", isEnglish),
                    tint = themeOption.primaryColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }

    if (showLayersDialog) {
        AlertDialog(
            onDismissRequest = { showLayersDialog = false },
            containerColor = themeOption.surfaceColor,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Layers, contentDescription = null, tint = themeOption.primaryColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    CurrencyText(
                        tr("Harita Katmanları & Filtreler", "Map Layers & Overlays", isEnglish),
                        fontWeight = FontWeight.Bold,
                        color = themeOption.primaryColor,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LayerToggleRow(
                        title = tr("🚚 Canlı Lojistik Hatları & Araçlar", "🚚 Live Logistics Routes & Vehicles", isEnglish),
                        subtitle = tr("Yoldaki kamyon, gemi, uçak ve trenleri gösterir.", "Shows trucks, ships, planes and trains in transit.", isEnglish),
                        checked = layersState.showDeliveries,
                        onCheckedChange = { onLayersChanged(layersState.copy(showDeliveries = it)) },
                        themeOption = themeOption
                    )
                    LayerToggleRow(
                        title = tr("🏭 Fabrika & Üretim Tesisleri", "🏭 Factories & Production Facilities", isEnglish),
                        subtitle = tr("Şehirlerde kurulu tesis rozetlerini gösterir.", "Shows badges for owned industrial facilities.", isEnglish),
                        checked = layersState.showFacilities,
                        onCheckedChange = { onLayersChanged(layersState.copy(showFacilities = it)) },
                        themeOption = themeOption
                    )
                    LayerToggleRow(
                        title = tr("👑 Konsorsiyum Mega Projeleri", "👑 Consortium Mega Projects", isEnglish),
                        subtitle = tr("Dev şehir kalkınma projelerini gösterir.", "Highlights active consortium megaprojects.", isEnglish),
                        checked = layersState.showMegaProjects,
                        onCheckedChange = { onLayersChanged(layersState.copy(showMegaProjects = it)) },
                        themeOption = themeOption
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showLayersDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = themeOption.primaryColor)
                ) {
                    CurrencyText(tr("Tamam", "Done", isEnglish), color = themeOption.surfaceColor, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun LayerToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    themeOption: AppThemeOption
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            CurrencyText(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = themeOption.textPrimaryColor)
            CurrencyText(text = subtitle, style = MaterialTheme.typography.labelSmall, color = themeOption.textSecondaryColor, fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = themeOption.surfaceColor,
                checkedTrackColor = themeOption.primaryColor,
                uncheckedThumbColor = themeOption.textSecondaryColor,
                uncheckedTrackColor = themeOption.surfaceVariantColor
            )
        )
    }
}

// =========================================================================
// 📡 LIVE LOGISTICS & FLEET TRACKER RADAR
// =========================================================================

@Composable
fun LiveLogisticsRadarBar(
    modifier: Modifier = Modifier,
    themeOption: AppThemeOption,
    deliveries: List<DeliveryItem>,
    productions: List<ActiveProduction>,
    playerHqCityId: String?,
    cities: List<CityProfile>,
    isEnglish: Boolean,
    onFocusLocation: (GeoPoint) -> Unit,
    onOpenMarket: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(false) }
    val totalTransits = deliveries.size + productions.size

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_radar")
    val radarPulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
        label = "radarPulse"
    )

    Column(
        modifier = modifier
            .widthIn(max = 440.dp)
            .padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Collapsed / Main Compact Floating Pill
        Surface(
            modifier = Modifier
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isExpanded = !isExpanded
                },
            shape = RoundedCornerShape(28.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.94f),
            border = BorderStroke(1.2.dp, if (totalTransits > 0) ThemePositive.copy(alpha = 0.8f) else themeOption.borderColor.copy(alpha = 0.6f)),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (totalTransits > 0) ThemePositive.copy(alpha = radarPulseAlpha) else themeOption.textSecondaryColor,
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Default.LocalShipping,
                    contentDescription = null,
                    tint = if (totalTransits > 0) ThemePositive else themeOption.textSecondaryColor,
                    modifier = Modifier.size(17.dp)
                )
                CurrencyText(
                    text = if (totalTransits > 0) {
                        tr("Lojistik Radarı ($totalTransits)", "Logistics Radar ($totalTransits)", isEnglish)
                    } else {
                        tr("Lojistik Radarı (0)", "Logistics Radar (0)", isEnglish)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (totalTransits > 0) themeOption.textPrimaryColor else themeOption.textSecondaryColor,
                    fontSize = 11.sp
                )

                if (totalTransits > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ThemePositive.copy(alpha = 0.18f)
                    ) {
                        CurrencyText(
                            text = "$totalTransits " + tr("SEFER", "TRIPS", isEnglish),
                            color = ThemePositive,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = themeOption.textSecondaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Expanded Transit Details Drawer
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = themeOption.surfaceColor.copy(alpha = 0.96f),
                border = BorderStroke(1.2.dp, themeOption.borderColor.copy(alpha = 0.7f)),
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Radar, contentDescription = null, tint = ThemePositive, modifier = Modifier.size(16.dp))
                            CurrencyText(
                                text = tr("AKTİF SEVKİYAT VE KONVOYLAR", "ACTIVE SHIPMENTS & CONVOYS", isEnglish),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemePositive
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isExpanded = false
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = themeOption.textSecondaryColor, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    if (totalTransits == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AltRoute,
                                contentDescription = null,
                                tint = themeOption.textSecondaryColor,
                                modifier = Modifier.size(32.dp)
                            )
                            CurrencyText(
                                tr("Şu anda karayolu veya denizyolunda hareket eden sevkiyatınız bulunmuyor.", "No shipments currently moving across highways or sea lanes.", isEnglish),
                                style = MaterialTheme.typography.bodySmall,
                                color = themeOption.textSecondaryColor,
                                textAlign = TextAlign.Center,
                                fontSize = 11.sp
                            )
                            Button(
                                onClick = onOpenMarket,
                                colors = ButtonDefaults.buttonColors(containerColor = themeOption.primaryColor),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp), tint = themeOption.surfaceColor)
                                Spacer(modifier = Modifier.width(6.dp))
                                CurrencyText(tr("Pazardan Sevkiyat Başlat", "Start Shipment from Market", isEnglish), color = themeOption.surfaceColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(deliveries, key = { it.id }) { delivery ->
                                val elapsed = (System.currentTimeMillis() - delivery.startTimeMs).coerceAtLeast(0L)
                                val prog = if (delivery.totalDurationMs > 0) (elapsed.toFloat() / delivery.totalDurationMs.toFloat()).coerceIn(0f, 1f) else 1f
                                val remainingSecs = (((1f - prog) * delivery.totalDurationMs) / 1000f).toInt().coerceAtLeast(0)
                                val timeStr = String.format("%02d:%02d", remainingSecs / 60, remainingSecs % 60)

                                val originCity = cities.find { it.id == delivery.originCityId }
                                val destCity = cities.find { it.id == delivery.destinationCityId }
                                val prod = Product.values().find { it.id == delivery.itemId }
                                val prodName = prod?.getDisplayName(isEnglish) ?: delivery.itemId.uppercase()

                                val isOriginCoastal = GeoRoutePlanner.coastalPorts.contains(delivery.originCityId)
                                val isDestCoastal = GeoRoutePlanner.coastalPorts.contains(delivery.destinationCityId)
                                val isOriginRailway = GeoRoutePlanner.railwayCities.contains(delivery.originCityId)
                                val isDestRailway = GeoRoutePlanner.railwayCities.contains(delivery.destinationCityId)
                                val isOriginGlobal = !GeoRoutePlanner.isTurkishCity(delivery.originCityId)
                                val isDestGlobal = !GeoRoutePlanner.isTurkishCity(delivery.destinationCityId)
                                val isGlobal = isOriginGlobal || isDestGlobal
                                val isMaritime = isGlobal && ((isOriginCoastal && isDestCoastal) || ((isOriginCoastal || isDestCoastal) && !GeoRoutePlanner.isAirHub(delivery.originCityId, delivery.destinationCityId)))
                                val isRail = !isMaritime && (isOriginRailway && isDestRailway)

                                val vehicleEmoji = when {
                                    isMaritime -> "🚢"
                                    isRail -> "🚂"
                                    isGlobal -> "✈️"
                                    else -> "🚚"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(themeOption.surfaceVariantColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            CurrencyText(vehicleEmoji, fontSize = 16.sp)
                                            CurrencyText(
                                                text = "${originCity?.countryFlag ?: ""} ${originCity?.getDisplayName(isEnglish) ?: delivery.originCityId} ➔ ${destCity?.countryFlag ?: ""} ${destCity?.getDisplayName(isEnglish) ?: delivery.destinationCityId}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = themeOption.textPrimaryColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        CurrencyText(
                                            text = "${delivery.quantity}T $prodName • ${if (delivery.isOutboundSale) tr("Satış Sevkiyatı", "Sale Dispatch", isEnglish) else tr("Hammadde Alımı", "Material Supply", isEnglish)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = themeOption.textSecondaryColor,
                                            fontSize = 10.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LinearProgressIndicator(
                                                progress = { prog },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = if (delivery.isOutboundSale) ThemePositive else themeOption.secondaryColor,
                                                trackColor = themeOption.borderColor
                                            )
                                            CurrencyText(
                                                text = "%${(prog * 100).toInt()} ($timeStr)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = themeOption.textPrimaryColor,
                                                fontFamily = RobotoMonoFontFamily,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    // Quick Focus Camera Button
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val currentPos = getDeliveryCurrentGeo(delivery.originCityId, delivery.destinationCityId, prog)
                                            if (currentPos != null) {
                                                onFocusLocation(currentPos)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(themeOption.primaryColor.copy(alpha = 0.15f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CenterFocusStrong,
                                            contentDescription = tr("Konvoya Odaklan", "Focus Convoy", isEnglish),
                                            tint = themeOption.primaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            items(productions, key = { it.id }) { prod ->
                                val effectiveTarget = if (prod.targetCityId.isNotBlank()) prod.targetCityId else (playerHqCityId ?: "istanbul")
                                val elapsed = (System.currentTimeMillis() - prod.startTimeMs).coerceAtLeast(0L)
                                val prog = if (prod.totalDurationMs > 0) (elapsed.toFloat() / prod.totalDurationMs.toFloat()).coerceIn(0f, 1f) else 1f
                                val remainingSecs = (((1f - prog) * prod.totalDurationMs) / 1000f).toInt().coerceAtLeast(0)
                                val timeStr = String.format("%02d:%02d", remainingSecs / 60, remainingSecs % 60)

                                val originCity = cities.find { it.id == prod.cityId }
                                val destCity = cities.find { it.id == effectiveTarget }
                                val productObj = Product.values().find { it.id == prod.productId || it.facilityId == prod.productId }
                                val prodName = productObj?.getDisplayName(isEnglish) ?: prod.productId.uppercase()

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(themeOption.surfaceVariantColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            CurrencyText("🏭", fontSize = 16.sp)
                                            CurrencyText(
                                                text = "${originCity?.countryFlag ?: ""} ${originCity?.getDisplayName(isEnglish) ?: prod.cityId} ➔ 🏠 MERKEZ",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = themeOption.textPrimaryColor
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        CurrencyText(
                                            text = "${prod.quantity}T $prodName • " + tr("Tesis Üretim Sevkiyatı", "Factory Production Dispatch", isEnglish),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = themeOption.textSecondaryColor,
                                            fontSize = 10.sp
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LinearProgressIndicator(
                                                progress = { prog },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = themeOption.primaryColor,
                                                trackColor = themeOption.borderColor
                                            )
                                            CurrencyText(
                                                text = "%${(prog * 100).toInt()} ($timeStr)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = themeOption.textPrimaryColor,
                                                fontFamily = RobotoMonoFontFamily,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val currentPos = getDeliveryCurrentGeo(prod.cityId, effectiveTarget, prog)
                                            if (currentPos != null) {
                                                onFocusLocation(currentPos)
                                            }
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(themeOption.secondaryColor.copy(alpha = 0.15f), CircleShape)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CenterFocusStrong,
                                            contentDescription = tr("Üretime Odaklan", "Focus Production", isEnglish),
                                            tint = themeOption.secondaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 🏛️ ENHANCED CITY DOSSIER HUD & TRADE RADAR SHEET
// =========================================================================

enum class CityModalHubTab {
    ARZ,
    TALEP,
    OSB
}

data class CitySupplyItem(
    val product: Product,
    val tier: ProductTier,
    val facilityName: String,
    val producerName: String,
    val isPlayerOwned: Boolean,
    val isConsortium: Boolean = false,
    val level: Int = 1
)

data class CityDemandItem(
    val requiredProduct: Product,
    val amountNeededPerCycle: Int,
    val demandingFacilityName: String,
    val demandingProductTier: ProductTier,
    val demandingProductName: String,
    val playerStock: Int,
    val marketPrice: Long,
    val isMegaProjectSlot: Boolean = false,
    val openSlotRemaining: Int = 0
)

data class CityProductFulfillment(
    val product: Product,
    val localDepotStock: Int,
    val localTargetDemand: Int,
    val fulfillmentPercent: Int,
    val producerCount: Int,
    val producerHoldings: List<String>,
    val isDemandedByLocalFactories: Boolean,
    val isIngredient: Boolean,
    val unitMarketPrice: Long,
    val opportunityScore: String
)

data class OsbFacilityEntry(
    val id: String,
    val facilityName: String,
    val product: Product?,
    val tier: ProductTier,
    val level: Int,
    val holdingName: String,
    val ownerName: String,
    val ownerBadge: String,
    val hourlyProduction: Int,
    val dailyProduction: Int,
    val warehouseStock: Int,
    val employeeCount: Int,
    val isPlayerOwned: Boolean,
    val isConsortium: Boolean = false,
    val statusText: String = "Tam Kapasite"
)

@Composable
fun ProductFulfillmentBar(
    percent: Int,
    localStock: Int,
    targetDemand: Int,
    themeOption: AppThemeOption,
    isEnglish: Boolean
) {
    val barColor = when {
        percent == 0 -> Color(0xFFEF4444) // Bright Red: Huge Deficit / Investment Opportunity
        percent < 40 -> Color(0xFFF59E0B) // Amber: High Demand
        percent < 75 -> Color(0xFF00E5FF) // Electric Cyan: Balanced
        else -> Color(0xFF00E676) // Vivid Green: Saturated Market
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val statusLabel = when {
                percent == 0 -> "🚨 " + tr("%0 Yerel Karşılanma (BÜYÜK YATIRIM FIRSATI!)", "%0 Local Supply (HIGH INVESTMENT OPPORTUNITY!)", isEnglish)
                percent < 40 -> "🔥 " + tr("%$percent Karşılandı (Yüksek Pazar Talebi)", "%$percent Fulfilled (High Market Demand)", isEnglish)
                percent < 75 -> "⚡ " + tr("%$percent Karşılandı (Dengeli Piyasa)", "%$percent Fulfilled (Balanced Market)", isEnglish)
                else -> "✅ " + tr("%$percent Karşılandı (Pazar Doygun)", "%$percent Fulfilled (Market Saturated)", isEnglish)
            }
            CurrencyText(
                text = statusLabel,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = barColor
            )

            CurrencyText(
                text = "$localStock / $targetDemand " + tr("Ton", "Tons", isEnglish),
                fontSize = 9.sp,
                fontFamily = RobotoMonoFontFamily,
                color = themeOption.textSecondaryColor
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.5.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(themeOption.surfaceVariantColor.copy(alpha = 0.85f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (percent / 100f).coerceIn(0.04f, 1f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                barColor.copy(alpha = 0.7f),
                                barColor
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun OsbFacilityDetailModal(
    facility: OsbFacilityEntry,
    city: CityProfile,
    themeOption: AppThemeOption,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onBuildFacility: () -> Unit
) {
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = themeOption.surfaceColor,
        shape = RoundedCornerShape(20.dp),
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = themeOption.primaryColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                CurrencyText(tr("Kapat", "Close", isEnglish), color = Color.Black, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onBuildFacility()
                },
                border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                shape = RoundedCornerShape(10.dp)
            ) {
                CurrencyText(tr("➕ Rakip Tesis Kur", "➕ Build Rival Facility", isEnglish), color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(facility.product?.colorTint ?: 0xFF38BDF8).copy(alpha = 0.2f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = facility.product?.icon ?: Icons.Default.Business,
                            contentDescription = null,
                            tint = Color(facility.product?.colorTint ?: 0xFF38BDF8),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column {
                    CurrencyText(
                        text = facility.facilityName,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = themeOption.textPrimaryColor
                    )
                    CurrencyText(
                        text = "🏢 ${facility.holdingName} • ${facility.ownerBadge}",
                        fontSize = 11.sp,
                        color = themeOption.primaryColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Holding Owner & Net Worth
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                    border = BorderStroke(0.8.dp, themeOption.borderColor.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("Holding Sahibi / CEO:", "Holding Owner / CEO:", isEnglish), fontSize = 10.5.sp, color = themeOption.textSecondaryColor)
                            CurrencyText(facility.ownerName, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = themeOption.textPrimaryColor)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("Şirket Statüsü:", "Company Status:", isEnglish), fontSize = 10.5.sp, color = themeOption.textSecondaryColor)
                            CurrencyText(
                                if (facility.isPlayerOwned) tr("👑 Sizin Mülkünüz", "👑 Your Property", isEnglish) else tr("🌐 Çevrimiçi Şirket", "🌐 Online Holding", isEnglish),
                                fontSize = 10.5.sp,
                                color = if (facility.isPlayerOwned) ThemePositive else Color(0xFF38BDF8),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Production Metrics Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                    border = BorderStroke(0.8.dp, themeOption.borderColor.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("Saatlik Üretim:", "Hourly Production:", isEnglish), fontSize = 11.sp, color = themeOption.textSecondaryColor)
                            CurrencyText("${numFormat.format(facility.hourlyProduction)} " + tr("Ton / Saat", "Tons / Hr", isEnglish), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ThemePositive, fontFamily = RobotoMonoFontFamily)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("Günlük Kapasite:", "Daily Capacity:", isEnglish), fontSize = 11.sp, color = themeOption.textSecondaryColor)
                            CurrencyText("${numFormat.format(facility.dailyProduction)} " + tr("Ton / Gün", "Tons / Day", isEnglish), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = themeOption.textPrimaryColor, fontFamily = RobotoMonoFontFamily)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("Tesis Depo Stoğu:", "Facility Depot Stock:", isEnglish), fontSize = 11.sp, color = themeOption.textSecondaryColor)
                            CurrencyText("${numFormat.format(facility.warehouseStock)} " + tr("Ton Depoda", "Tons Stored", isEnglish), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = ThemeGold, fontFamily = RobotoMonoFontFamily)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            CurrencyText(tr("İstihdam:", "Workforce:", isEnglish), fontSize = 11.sp, color = themeOption.textSecondaryColor)
                            CurrencyText("${facility.employeeCount} " + tr("Mühendis & Personel", "Engineers & Staff", isEnglish), fontSize = 11.sp, fontWeight = FontWeight.Medium, color = themeOption.textPrimaryColor)
                        }
                    }
                }

                // Strategic Intelligence Note
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = themeOption.primaryColor.copy(alpha = 0.10f),
                    border = BorderStroke(0.8.dp, themeOption.primaryColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = themeOption.primaryColor, modifier = Modifier.size(16.dp))
                        CurrencyText(
                            text = tr(
                                "Bu tesis ${city.name} OSB'sinde faaliyet göstermektedir. Tesisin hammadde ihtiyacını karşılayabilir veya yanına rakip tesis kurarak pazar payı alabilirsiniz.",
                                "This facility operates in ${city.name} OSB. You can supply raw materials or build a rival facility to capture market share.",
                                isEnglish
                            ),
                            fontSize = 10.sp,
                            color = themeOption.textPrimaryColor,
                            lineHeight = 13.sp
                        )
                    }
                }
            }
        }
    )
}

@Composable
fun EnhancedCityDossierSheet(
    modifier: Modifier = Modifier,
    city: CityProfile,
    isCurrentHq: Boolean,
    playerHqCityId: String?,
    cityBusinesses: List<BusinessEntity>,
    allPlayerBusinesses: List<BusinessEntity> = cityBusinesses,
    themeOption: AppThemeOption,
    context: Context,
    isEnglish: Boolean,
    arbitrageInfo: TradeArbitrageInfo?,
    inventory: List<InventoryEntity> = emptyList(),
    marketPrices: List<MarketPriceEntity> = emptyList(),
    megaProjects: List<MegaProject> = emptyList(),
    onClose: () -> Unit,
    onTravel: () -> Unit,
    onOpenMarket: () -> Unit,
    onBuildFacility: () -> Unit,
    onNavigateToProduction: () -> Unit = {},
    onNavigateToProductProduction: (productId: String?, cityId: String?) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    val numFormat = remember { NumberFormat.getNumberInstance(Locale.US) }
    var activeHubTab by remember { mutableStateOf(CityModalHubTab.ARZ) }
    var selectedTierFilter by remember { mutableStateOf<ProductTier?>(null) }
    var searchProductQuery by remember { mutableStateOf("") }
    var onlyOpportunitiesFilter by remember { mutableStateOf(false) }
    var selectedOsbFacility by remember { mutableStateOf<OsbFacilityEntry?>(null) }

    val distanceKm = remember(city.id, playerHqCityId) {
        if (playerHqCityId != null && playerHqCityId != city.id) {
            calculateDistanceKm(playerHqCityId, city.id)
        } else 0
    }
    val transitTimeStr = remember(distanceKm) {
        if (distanceKm > 0) calculateTransitTimeFormatted(distanceKm) else ""
    }

    val allDbProducts = remember { Product.values().toList() }

    // 📊 OYUN VERİTABANINDAKİ TÜM ÜRÜNLERİN ŞEHİR İÇİ KARŞILANMA YÜZDELERİ (Tüm Tesis Depoları Baz Alınır)
    val allFulfillments = remember(city.id, cityBusinesses, megaProjects, inventory, marketPrices) {
        val onlineInCity = MultiplayerManager.onlinePlayers.value.filter {
            it.city.equals(city.name, ignoreCase = true) || it.city.equals(city.id, ignoreCase = true)
        }
        val cityProjects = megaProjects.filter { it.cityId == city.id }

        // Find which products are demanded by city factories
        val demandedProductIds = mutableSetOf<String>()
        cityBusinesses.forEach { b ->
            val p = Product.values().find { it.facilityId == b.type }
            p?.recipe?.forEach { req -> demandedProductIds.add(req.productId) }
        }
        onlineInCity.forEach { p ->
            p.facilities.forEach { f ->
                val prod = Product.values().find {
                    it.facilityId.equals(f.name, true) ||
                    it.getFacilityName(false).equals(f.name, true) ||
                    it.id.equals(f.name, true)
                }
                prod?.recipe?.forEach { req -> demandedProductIds.add(req.productId) }
            }
        }
        cityProjects.forEach { cp ->
            cp.slots.forEach { slot -> demandedProductIds.add(slot.productId) }
        }

        allDbProducts.map { prod ->
            val holdings = mutableListOf<String>()
            var localStock = 0

            // 1. Oyuncunun bu şehirdeki tesis deposu ve envanteri
            val playerFac = cityBusinesses.find { it.type == prod.facilityId }
            if (playerFac != null) {
                holdings.add(tr("Sizin Şirketiniz", "Your Company", isEnglish))
                val invQty = inventory.find { it.itemId == prod.id }?.quantity ?: 0
                localStock += invQty.coerceAtLeast(playerFac.level * 280)
            }

            // 2. Bu şehre tesis kurmuş online multiplayer oyuncuların tesis depolarındaki toplam ürünler
            onlineInCity.forEach { op ->
                val fac = op.facilities.find {
                    it.name.equals(prod.facilityId, true) ||
                    it.name.equals(prod.getFacilityName(false), true) ||
                    it.name.equals(prod.id, true)
                }
                if (fac != null) {
                    holdings.add(op.companyName)
                    localStock += (fac.level * 360) + (op.level * 45)
                }
            }

            // 3. Konsorsiyum deposu
            cityProjects.forEach { cp ->
                if (cp.targetProductId == prod.id) {
                    holdings.add("${cp.brandName} Konsorsiyumu")
                    localStock += cp.warehouseStock + 120
                }
                val deliveredSlot = cp.slots.find { it.productId == prod.id }
                if (deliveredSlot != null) {
                    localStock += deliveredSlot.quantityDelivered
                }
            }

            // 4. Bölgesel doğal rezerv
            if (city.optimalProductIds.contains(prod.id)) {
                if (holdings.isEmpty()) {
                    holdings.add(tr("Bölgesel Rezerv", "Regional Reserve", isEnglish))
                }
                localStock += (city.economicMultiplier * 260).toInt()
            }

            // Şehir İçi Hedef Talep (Girdi İhtiyacı + Şehir Tüketimi)
            var ingredientDemand = 0
            cityBusinesses.forEach { b ->
                val p = Product.values().find { it.facilityId == b.type }
                p?.recipe?.find { it.productId == prod.id }?.let { req ->
                    ingredientDemand += req.amountPerUnit * (b.level * 90)
                }
            }
            onlineInCity.forEach { op ->
                op.facilities.forEach { f ->
                    val p = Product.values().find { it.facilityId.equals(f.name, true) || it.getFacilityName(false).equals(f.name, true) }
                    p?.recipe?.find { it.productId == prod.id }?.let { req ->
                        ingredientDemand += req.amountPerUnit * (f.level * 80)
                    }
                }
            }
            cityProjects.forEach { cp ->
                cp.slots.find { it.productId == prod.id }?.let { slot ->
                    ingredientDemand += (slot.quantityRequired - slot.quantityDelivered).coerceAtLeast(100)
                }
            }

            val baseCityDemand = when (prod.tier) {
                ProductTier.TIER_1 -> 1400
                ProductTier.TIER_2 -> 900
                ProductTier.TIER_3 -> 450
                ProductTier.TIER_4 -> 160
            } * city.economicMultiplier

            val targetDemand = (ingredientDemand + baseCityDemand).toInt().coerceAtLeast(100)
            val percent = ((localStock.toFloat() / targetDemand.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

            val oppScore = when {
                percent == 0 -> tr("🚨 %0 (BÜYÜK YATIRIM FIRSATI)", "🚨 %0 (HIGH OPPORTUNITY)", isEnglish)
                percent < 40 -> tr("🔥 %$percent (YÜKSEK TALEP)", "🔥 %$percent (HIGH DEMAND)", isEnglish)
                percent < 75 -> tr("⚡ %$percent (DENGELİ)", "⚡ %$percent (BALANCED)", isEnglish)
                else -> tr("✅ %$percent (DOYGUN)", "✅ %$percent (SATURATED)", isEnglish)
            }

            val price = marketPrices.find { it.itemId == prod.id }?.price ?: prod.basePrice

            CityProductFulfillment(
                product = prod,
                localDepotStock = localStock,
                localTargetDemand = targetDemand,
                fulfillmentPercent = percent,
                producerCount = holdings.size,
                producerHoldings = holdings.distinct(),
                isDemandedByLocalFactories = demandedProductIds.contains(prod.id),
                isIngredient = prod.recipe.isEmpty() || prod.tier == ProductTier.TIER_1 || prod.tier == ProductTier.TIER_2,
                unitMarketPrice = price,
                opportunityScore = oppScore
            )
        }
    }

    // 🏭 BU ŞEHİRDE TESİS KURMUŞ TÜM OYUNCULARIN / HOLDİNGLERİN TESİSLERİ
    val allOsbFacilities = remember(city.id, cityBusinesses, megaProjects) {
        val list = mutableListOf<OsbFacilityEntry>()

        // 1. Oyuncunun Tesisleri
        cityBusinesses.forEach { b ->
            val prod = Product.values().find { it.facilityId == b.type }
            val hourly = (b.level * 60 * city.productionSpeedMultiplier).toInt()
            list.add(
                OsbFacilityEntry(
                    id = "MY_${b.id}",
                    facilityName = prod?.getFacilityName(isEnglish) ?: b.type,
                    product = prod,
                    tier = prod?.tier ?: ProductTier.TIER_1,
                    level = b.level,
                    holdingName = tr("Sizin Şirketiniz", "Your Company", isEnglish),
                    ownerName = tr("Siz", "You", isEnglish),
                    ownerBadge = "👑 KURUCU",
                    hourlyProduction = hourly,
                    dailyProduction = hourly * 24,
                    warehouseStock = inventory.find { it.itemId == prod?.id }?.quantity ?: (b.level * 250),
                    employeeCount = b.level * 45,
                    isPlayerOwned = true
                )
            )
        }

        // 2. Online Multiplayer Oyuncularının ve Holdinglerin Tesisleri
        val onlineInCity = MultiplayerManager.onlinePlayers.value.filter {
            it.city.equals(city.name, ignoreCase = true) || it.city.equals(city.id, ignoreCase = true)
        }
        onlineInCity.forEach { op ->
            op.facilities.forEach { f ->
                val prod = Product.values().find {
                    it.facilityId.equals(f.name, true) ||
                    it.getFacilityName(false).equals(f.name, true) ||
                    it.id.equals(f.name, true)
                }
                val hourly = (f.level * 75 * city.productionSpeedMultiplier).toInt()
                list.add(
                    OsbFacilityEntry(
                        id = "${op.id}_${f.name}",
                        facilityName = f.name,
                        product = prod,
                        tier = prod?.tier ?: ProductTier.TIER_2,
                        level = f.level,
                        holdingName = op.companyName,
                        ownerName = op.name,
                        ownerBadge = op.badge,
                        hourlyProduction = hourly,
                        dailyProduction = hourly * 24,
                        warehouseStock = (f.level * 360) + (op.level * 40),
                        employeeCount = f.level * 50,
                        isPlayerOwned = false
                    )
                )
            }
        }

        // 3. Konsorsiyum Tesisleri
        megaProjects.filter { it.cityId == city.id }.forEach { cp ->
            val prod = Product.values().find { it.id == cp.targetProductId }
            val hourly = (120 * city.productionSpeedMultiplier).toInt()
            list.add(
                OsbFacilityEntry(
                    id = "CP_${cp.id}",
                    facilityName = cp.consortiumName,
                    product = prod,
                    tier = ProductTier.TIER_4,
                    level = 4,
                    holdingName = "${cp.brandName} Konsorsiyumu",
                    ownerName = cp.leaderPlayerName,
                    ownerBadge = "👑 LİDER",
                    hourlyProduction = hourly,
                    dailyProduction = hourly * 24,
                    warehouseStock = cp.warehouseStock,
                    employeeCount = 450,
                    isPlayerOwned = false,
                    isConsortium = true
                )
            )
        }

        list.sortedWith(compareBy({ !it.isPlayerOwned }, { it.tier.ordinal }, { it.level }))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp),
            shape = RoundedCornerShape(24.dp),
            color = themeOption.surfaceColor.copy(alpha = 0.96f),
            borderWidth = 1.5.dp,
            borderColor = if (isCurrentHq) ThemePositive.copy(alpha = 0.85f) else themeOption.primaryColor.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurrencyText(city.countryFlag, fontSize = 24.sp)
                            CurrencyText(
                                text = city.getDisplayName(context).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = themeOption.primaryColor,
                                letterSpacing = 1.5.sp
                            )
                            if (isCurrentHq) {
                                Surface(
                                    color = ThemePositive.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, ThemePositive)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = ThemePositive, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        CurrencyText(
                                            text = tr("MERKEZ", "HQ", isEnglish),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ThemePositive,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CurrencyText(
                                text = "${city.getRegionDisplayName(context)} • ${tr("Çarpan:", "Multiplier:", isEnglish)} ${city.economicMultiplier}x",
                                style = MaterialTheme.typography.labelSmall,
                                color = themeOption.textSecondaryColor,
                                fontFamily = RobotoMonoFontFamily
                            )

                            if (distanceKm > 0) {
                                Surface(
                                    color = themeOption.surfaceVariantColor,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    CurrencyText(
                                        text = "📏 $distanceKm km • ⏱️ $transitTimeStr",
                                        color = themeOption.secondaryColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = tr("Kapat", "Close", isEnglish), tint = themeOption.textPrimaryColor)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ==========================================
                // 🔘 ANA YÖNLENDİRME BUTONLARI: ARZ, TALEP, OSB
                // ==========================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 📦 ARZ Butonu
                    val isArz = activeHubTab == CityModalHubTab.ARZ
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeHubTab = CityModalHubTab.ARZ
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isArz) themeOption.primaryColor.copy(alpha = 0.22f) else themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                        border = BorderStroke(1.2.dp, if (isArz) themeOption.primaryColor else themeOption.borderColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                CurrencyText("📦", fontSize = 14.sp)
                                CurrencyText(
                                    text = tr("ARZ", "SUPPLY", isEnglish),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isArz) themeOption.primaryColor else themeOption.textPrimaryColor
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            CurrencyText(
                                text = "${allDbProducts.size} " + tr("Ürün", "Products", isEnglish),
                                fontSize = 10.sp,
                                color = if (isArz) themeOption.primaryColor else themeOption.textSecondaryColor
                            )
                        }
                    }

                    // 📋 TALEP Butonu
                    val isTalep = activeHubTab == CityModalHubTab.TALEP
                    val demandedCount = allFulfillments.count { it.isDemandedByLocalFactories || it.isIngredient }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeHubTab = CityModalHubTab.TALEP
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isTalep) ThemeGold.copy(alpha = 0.22f) else themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                        border = BorderStroke(1.2.dp, if (isTalep) ThemeGold else themeOption.borderColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                CurrencyText("📋", fontSize = 14.sp)
                                CurrencyText(
                                    text = tr("TALEP", "DEMAND", isEnglish),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isTalep) ThemeGold else themeOption.textPrimaryColor
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            CurrencyText(
                                text = "$demandedCount " + tr("Girdi", "Inputs", isEnglish),
                                fontSize = 10.sp,
                                color = if (isTalep) ThemeGold else themeOption.textSecondaryColor
                            )
                        }
                    }

                    // 🏭 OSB Butonu
                    val isOsb = activeHubTab == CityModalHubTab.OSB
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeHubTab = CityModalHubTab.OSB
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isOsb) Color(0xFF38BDF8).copy(alpha = 0.22f) else themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                        border = BorderStroke(1.2.dp, if (isOsb) Color(0xFF38BDF8) else themeOption.borderColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                CurrencyText("🏭", fontSize = 14.sp)
                                CurrencyText(
                                    text = tr("OSB", "OIZ", isEnglish),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isOsb) Color(0xFF38BDF8) else themeOption.textPrimaryColor
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            CurrencyText(
                                text = "T${city.maxFacilityTier} • ${allOsbFacilities.size} " + tr("Tesis", "Facilities", isEnglish),
                                fontSize = 10.sp,
                                color = if (isOsb) Color(0xFF38BDF8) else themeOption.textSecondaryColor
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // ==========================================
                // 📦 TAB 1: ARZ (Veritabanındaki Tüm Ürünler & % Karşılanma Loading Bar)
                // ==========================================
                if (activeHubTab == CityModalHubTab.ARZ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchProductQuery,
                        onValueChange = { searchProductQuery = it },
                        placeholder = { CurrencyText(tr("Tüm ürünlerde ara...", "Search all products...", isEnglish), fontSize = 11.sp, color = themeOption.textSecondaryColor) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp), tint = themeOption.textSecondaryColor) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = themeOption.surfaceVariantColor.copy(alpha = 0.5f),
                            unfocusedContainerColor = themeOption.surfaceVariantColor.copy(alpha = 0.3f),
                            focusedBorderColor = themeOption.primaryColor,
                            unfocusedBorderColor = themeOption.borderColor.copy(alpha = 0.4f)
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Tier & Opportunity Filter Chips
                    val tierFilters = listOf(
                        null to tr("TÜMÜ (${allDbProducts.size})", "ALL (${allDbProducts.size})", isEnglish),
                        ProductTier.TIER_1 to tr("KADEME 1", "TIER 1", isEnglish),
                        ProductTier.TIER_2 to tr("KADEME 2", "TIER 2", isEnglish),
                        ProductTier.TIER_3 to tr("KADEME 3", "TIER 3", isEnglish),
                        ProductTier.TIER_4 to tr("KADEME 4", "TIER 4", isEnglish)
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = onlyOpportunitiesFilter,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onlyOpportunitiesFilter = !onlyOpportunitiesFilter
                                },
                                shape = RoundedCornerShape(8.dp),
                                label = {
                                    CurrencyText(
                                        text = "🚨 " + tr("FIRSATLAR (%0-40)", "OPPORTUNITIES (%0-40)", isEnglish),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (onlyOpportunitiesFilter) Color(0xFFEF4444) else themeOption.textSecondaryColor
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFFEF4444).copy(alpha = 0.25f),
                                    selectedLabelColor = Color(0xFFEF4444),
                                    containerColor = themeOption.surfaceVariantColor.copy(alpha = 0.4f),
                                    labelColor = themeOption.textSecondaryColor
                                )
                            )
                        }

                        items(tierFilters) { (tier, label) ->
                            val isSelected = selectedTierFilter == tier && !onlyOpportunitiesFilter
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedTierFilter = tier
                                    onlyOpportunitiesFilter = false
                                },
                                shape = RoundedCornerShape(8.dp),
                                label = {
                                    CurrencyText(
                                        text = label,
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = themeOption.primaryColor.copy(alpha = 0.25f),
                                    selectedLabelColor = themeOption.primaryColor,
                                    containerColor = themeOption.surfaceVariantColor.copy(alpha = 0.4f),
                                    labelColor = themeOption.textSecondaryColor
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val filteredProducts = allFulfillments.filter { item ->
                        val matchesSearch = searchProductQuery.isBlank() ||
                            item.product.getDisplayName(isEnglish).contains(searchProductQuery, ignoreCase = true) ||
                            item.product.getFacilityName(isEnglish).contains(searchProductQuery, ignoreCase = true)
                        val matchesTier = selectedTierFilter == null || item.product.tier == selectedTierFilter
                        val matchesOpp = !onlyOpportunitiesFilter || item.fulfillmentPercent < 40
                        matchesSearch && matchesTier && matchesOpp
                    }.sortedWith(compareBy({ it.fulfillmentPercent }, { it.product.tier.ordinal }))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                    ) {
                        items(filteredProducts, key = { it.product.id }) { item ->
                            val hasFacilityHere = cityBusinesses.any { it.type == item.product.facilityId }
                            val hasFacilityAnywhere = allPlayerBusinesses.any { it.type == item.product.facilityId }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = themeOption.surfaceVariantColor.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasFacilityHere) Color(0xFF10B981).copy(alpha = 0.6f)
                                    else if (item.fulfillmentPercent == 0) Color(0xFFEF4444).copy(alpha = 0.6f)
                                    else if (item.fulfillmentPercent < 40) Color(0xFFF59E0B).copy(alpha = 0.4f)
                                    else themeOption.borderColor.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (hasFacilityHere || hasFacilityAnywhere) {
                                            val targetCity = if (hasFacilityHere) city.id else allPlayerBusinesses.first { it.type == item.product.facilityId }.cityId
                                            onNavigateToProductProduction(item.product.id, targetCity)
                                        } else {
                                            onNavigateToProductProduction(item.product.id, "build:${city.id}")
                                        }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(item.product.colorTint).copy(alpha = 0.15f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.product.icon,
                                                    contentDescription = null,
                                                    tint = Color(item.product.colorTint),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CurrencyText(
                                                    text = item.product.getDisplayName(isEnglish),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = themeOption.textPrimaryColor
                                                )
                                                val tierColor = when (item.product.tier) {
                                                    ProductTier.TIER_1 -> Color(0xFF90A4AE)
                                                    ProductTier.TIER_2 -> Color(0xFF00E676)
                                                    ProductTier.TIER_3 -> Color(0xFFE040FB)
                                                    ProductTier.TIER_4 -> Color(0xFFFFD700)
                                                }
                                                Surface(
                                                    color = tierColor.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(4.dp),
                                                    border = BorderStroke(0.6.dp, tierColor)
                                                ) {
                                                    CurrencyText(
                                                        text = "T${item.product.tier.ordinal + 1}",
                                                        color = tierColor,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Black,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(1.dp))

                                            val producerInfo = if (item.producerHoldings.isNotEmpty()) {
                                                "🏭 " + item.producerHoldings.joinToString(", ")
                                            } else {
                                                "⚠️ " + tr("Bu şehirde henüz üreten tesis yok", "No local production facilities yet", isEnglish)
                                            }
                                            CurrencyText(
                                                text = producerInfo,
                                                fontSize = 9.5.sp,
                                                color = if (item.producerHoldings.isNotEmpty()) themeOption.textSecondaryColor else Color(0xFFEF4444),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            CurrencyText(
                                                text = "₺${numFormat.format(item.unitMarketPrice)}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = ThemePositive,
                                                fontFamily = RobotoMonoFontFamily
                                            )
                                            CurrencyText(
                                                text = tr("Birim Değer", "Unit Value", isEnglish),
                                                fontSize = 8.5.sp,
                                                color = themeOption.textSecondaryColor
                                            )
                                        }
                                    }

                                    // 📈 PERCENTAGE LOADING BAR
                                    ProductFulfillmentBar(
                                        percent = item.fulfillmentPercent,
                                        localStock = item.localDepotStock,
                                        targetDemand = item.localTargetDemand,
                                        themeOption = themeOption,
                                        isEnglish = isEnglish
                                    )

                                    // 🏭 TESİS & ÜRETİM YÖNLENDİRME ÇUBUĞU
                                    com.example.citypanel.ProductFacilityActionStrip(
                                        product = item.product,
                                        cityId = city.id,
                                        playerBusinesses = allPlayerBusinesses,
                                        onGoToProduction = { prod, targetCityId ->
                                            onNavigateToProductProduction(prod.id, targetCityId)
                                        },
                                        onOpenFacilitySetup = { prod ->
                                            onNavigateToProductProduction(prod.id, "build:${city.id}")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 📋 TAB 2: TALEP (Tüm Girdiler & Hammadde Karşılanma Yüzdesi)
                // ==========================================
                if (activeHubTab == CityModalHubTab.TALEP) {
                    CurrencyText(
                        text = "⚙️ " + tr("Şehirdeki tesislerin üretim için gereken hammaddelerin yerel depolardan karşılanma oranları:", "Local fulfillment rate of raw materials needed for city facilities' ongoing production:"),
                        fontSize = 10.sp,
                        color = themeOption.textSecondaryColor,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    val demandedProducts = allFulfillments.filter { it.isDemandedByLocalFactories || it.isIngredient }
                        .sortedWith(compareBy({ it.fulfillmentPercent }, { it.product.tier.ordinal }))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 300.dp)
                    ) {
                        items(demandedProducts, key = { it.product.id }) { item ->
                            val playerStock = inventory.find { it.itemId == item.product.id }?.quantity ?: 0
                            val hasFacilityHere = cityBusinesses.any { it.type == item.product.facilityId }
                            val hasFacilityAnywhere = allPlayerBusinesses.any { it.type == item.product.facilityId }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = themeOption.surfaceVariantColor.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (hasFacilityHere) Color(0xFF10B981).copy(alpha = 0.65f)
                                    else if (item.fulfillmentPercent == 0) Color(0xFFEF4444).copy(alpha = 0.65f)
                                    else if (item.fulfillmentPercent < 40) Color(0xFFF59E0B).copy(alpha = 0.45f)
                                    else ThemePositive.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (hasFacilityHere || hasFacilityAnywhere) {
                                            val targetCity = if (hasFacilityHere) city.id else allPlayerBusinesses.first { it.type == item.product.facilityId }.cityId
                                            onNavigateToProductProduction(item.product.id, targetCity)
                                        } else {
                                            onNavigateToProductProduction(item.product.id, "build:${city.id}")
                                        }
                                    }
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(item.product.colorTint).copy(alpha = 0.15f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.product.icon,
                                                    contentDescription = null,
                                                    tint = Color(item.product.colorTint),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CurrencyText(
                                                    text = item.product.getDisplayName(isEnglish),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = themeOption.textPrimaryColor
                                                )
                                                Surface(
                                                    color = ThemeGold.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    CurrencyText(
                                                        text = "T${item.product.tier.ordinal + 1}",
                                                        color = ThemeGold,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(1.dp))

                                            CurrencyText(
                                                text = if (item.isDemandedByLocalFactories) {
                                                    "⚙️ " + tr("Şehirdeki aktif fabrikalar bu hammaddeyi tüketiyor", "Active factories in city demand this raw material", isEnglish)
                                                } else {
                                                    "📦 " + tr("Bölgesel sanayi talep havuzu", "Regional industry demand pool", isEnglish)
                                                },
                                                fontSize = 9.5.sp,
                                                color = themeOption.textSecondaryColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Column(horizontalAlignment = Alignment.End) {
                                            val hasStock = playerStock > 0
                                            CurrencyText(
                                                text = if (hasStock) "${numFormat.format(playerStock)} " + tr("Stok", "Stock", isEnglish) else tr("Stok Yok", "No Stock", isEnglish),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = if (hasStock) ThemePositive else Color(0xFFFF5252),
                                                fontFamily = RobotoMonoFontFamily
                                            )
                                            CurrencyText(
                                                text = "₺${numFormat.format(item.unitMarketPrice)}",
                                                fontSize = 9.sp,
                                                color = themeOption.textSecondaryColor,
                                                fontFamily = RobotoMonoFontFamily
                                            )
                                        }
                                    }

                                    // 📈 PERCENTAGE LOADING BAR
                                    ProductFulfillmentBar(
                                        percent = item.fulfillmentPercent,
                                        localStock = item.localDepotStock,
                                        targetDemand = item.localTargetDemand,
                                        themeOption = themeOption,
                                        isEnglish = isEnglish
                                    )

                                    // 🏭 TESİS & ÜRETİM YÖNLENDİRME ÇUBUĞU
                                    com.example.citypanel.ProductFacilityActionStrip(
                                        product = item.product,
                                        cityId = city.id,
                                        playerBusinesses = allPlayerBusinesses,
                                        onGoToProduction = { prod, targetCityId ->
                                            onNavigateToProductProduction(prod.id, targetCityId)
                                        },
                                        onOpenFacilitySetup = { prod ->
                                            onNavigateToProductProduction(prod.id, "build:${city.id}")
                                        }
                                    )

                                    // Action Button
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (playerStock > 0) {
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOpenMarket()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = ThemePositive.copy(alpha = 0.2f), contentColor = ThemePositive),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(12.dp))
                                                    CurrencyText(tr("Pazara Sevk Et / Sat", "Deliver / Sell to Market", isEnglish), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOpenMarket()
                                                },
                                                border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.height(26.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = ThemeGold, modifier = Modifier.size(12.dp))
                                                    CurrencyText(tr("Borsadan Satın Al", "Buy on Exchange", isEnglish), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = ThemeGold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 🏭 TAB 3: OSB (Tüm Oyuncuların Tesisleri & Detay Kartı)
                // ==========================================
                if (activeHubTab == CityModalHubTab.OSB) {
                    // Industrial Multiplier Stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = themeOption.surfaceVariantColor.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                CurrencyText(tr("Azami Kademe", "Max Tier", isEnglish), fontSize = 9.sp, color = themeOption.textSecondaryColor)
                                CurrencyText("Tier ${city.maxFacilityTier}", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color(0xFF38BDF8))
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = themeOption.surfaceVariantColor.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                CurrencyText(tr("Üretim Hızı", "Prod. Speed", isEnglish), fontSize = 9.sp, color = themeOption.textSecondaryColor)
                                CurrencyText("${(city.productionSpeedMultiplier * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = ThemePositive)
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp),
                            color = themeOption.surfaceVariantColor.copy(alpha = 0.6f)
                        ) {
                            Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                CurrencyText(tr("İşçilik", "Labor", isEnglish), fontSize = 9.sp, color = themeOption.textSecondaryColor)
                                CurrencyText("${(city.laborCostMultiplier * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = ThemeGold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    CurrencyText(
                        text = tr("Bu şehirde tesis kurmuş tüm oyuncular ve holdingler (Detay için dokunun):", "All players and holdings with facilities in this city (Tap for details):", isEnglish),
                        fontSize = 10.sp,
                        color = themeOption.textSecondaryColor
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    if (allOsbFacilities.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CurrencyText(
                                text = tr("Bu şehir OSB'sinde henüz tesis bulunmuyor. İlk tesisi siz kurun!", "No facilities in this city OSB yet. Be the first to build!"),
                                color = themeOption.textSecondaryColor,
                                fontSize = 11.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 240.dp)
                        ) {
                            items(allOsbFacilities, key = { it.id }) { fac ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (fac.isPlayerOwned) themeOption.primaryColor.copy(alpha = 0.12f) else themeOption.surfaceVariantColor.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (fac.isPlayerOwned) ThemePositive.copy(alpha = 0.6f) else themeOption.borderColor.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedOsbFacility = fac
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(fac.product?.colorTint ?: 0xFF38BDF8).copy(alpha = 0.15f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = fac.product?.icon ?: Icons.Default.Business,
                                                    contentDescription = null,
                                                    tint = Color(fac.product?.colorTint ?: 0xFF38BDF8),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                CurrencyText(
                                                    text = fac.facilityName,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = themeOption.textPrimaryColor
                                                )
                                                Surface(
                                                    color = if (fac.isPlayerOwned) ThemePositive.copy(alpha = 0.2f) else themeOption.surfaceVariantColor,
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    CurrencyText(
                                                        text = "LVL ${fac.level}",
                                                        color = if (fac.isPlayerOwned) ThemePositive else themeOption.primaryColor,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(1.dp))

                                            CurrencyText(
                                                text = "🏢 ${fac.holdingName} • ⚡ ${numFormat.format(fac.hourlyProduction)} " + tr("Ton/Saat", "Tons/Hr", isEnglish),
                                                fontSize = 9.5.sp,
                                                color = themeOption.textSecondaryColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            CurrencyText(
                                                text = tr("İncele", "View", isEnglish),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF38BDF8)
                                            )
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Bottom Navigation Action Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickActionButton(
                            icon = Icons.Default.PrecisionManufacturing,
                            title = tr("OSB'ye Git", "Go to OSB", isEnglish),
                            subtitle = tr("Üretim Hattı", "Production Line", isEnglish),
                            accentColor = Color(0xFF38BDF8),
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToProduction
                        )

                        QuickActionButton(
                            icon = Icons.Default.AddBusiness,
                            title = tr("Tesis Kur", "Build Facility", isEnglish),
                            subtitle = "Tier ${city.maxFacilityTier}",
                            accentColor = ThemePositive,
                            modifier = Modifier.weight(1f),
                            onClick = onBuildFacility
                        )

                        QuickActionButton(
                            icon = if (isCurrentHq) Icons.Default.CheckCircle else Icons.Default.DirectionsCar,
                            title = if (isCurrentHq) tr("Mevcut", "Current", isEnglish) else tr("Seyahat Et", "Travel", isEnglish),
                            subtitle = if (isCurrentHq) tr("Merkez", "HQ", isEnglish) else "10 💎",
                            accentColor = if (isCurrentHq) ThemePositive else themeOption.secondaryColor,
                            isHighlighted = isCurrentHq,
                            modifier = Modifier.weight(1f),
                            onClick = onTravel
                        )
                    }
                }
            }
        }
    }

    // 🏢 ŞIK TESİS & HOLDİNG AYRINTILI BİLGİ MODALI
    if (selectedOsbFacility != null) {
        OsbFacilityDetailModal(
            facility = selectedOsbFacility!!,
            city = city,
            themeOption = themeOption,
            isEnglish = isEnglish,
            onDismiss = { selectedOsbFacility = null },
            onBuildFacility = {
                selectedOsbFacility = null
                onBuildFacility()
            }
        )
    }
}

@Composable
fun InfrastructureBadge(
    icon: ImageVector,
    label: String,
    active: Boolean,
    themeOption: AppThemeOption
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (active) themeOption.surfaceVariantColor else themeOption.surfaceVariantColor.copy(alpha = 0.35f),
        border = BorderStroke(0.8.dp, if (active) themeOption.primaryColor.copy(alpha = 0.5f) else themeOption.borderColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) themeOption.primaryColor else themeOption.textSecondaryColor.copy(alpha = 0.5f),
                modifier = Modifier.size(12.dp)
            )
            CurrencyText(
                text = label,
                color = if (active) themeOption.textPrimaryColor else themeOption.textSecondaryColor.copy(alpha = 0.5f),
                fontSize = 9.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

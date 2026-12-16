package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.map.ActiveCityRegistry
import com.example.data.BusinessEntity
import com.example.data.OnlinePlayer
import com.example.map.ProvinceGeometry
import com.example.data.cities
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr

/**
 * Standardized color resolver for provinces across all Turkey vector maps and heatmap modes.
 */
fun computeHeatmapProvinceColor(
    plate: Int,
    prov: ProvinceGeometry?,
    heatmapMode: MapHeatmapMode,
    ownedCityIds: Set<String>,
    businesses: List<BusinessEntity>,
    onlinePlayers: List<OnlinePlayer>
): Color {
    val isActive = ActiveCityRegistry.isCityActive(plate)
    if (!isActive && heatmapMode != MapHeatmapMode.REGIONAL_DOMINANCE) {
        return Color(0xFF131B2A)
    }

    val cityProf = cities.find {
        it.name.equals(prov?.name, ignoreCase = true) ||
        it.id.equals(prov?.id, ignoreCase = true)
    }

    return when (heatmapMode) {
        MapHeatmapMode.REGIONAL_DOMINANCE -> {
            val region = com.example.data.TurkishRegion.fromPlate(plate)
            val regionColor = Color(region.primaryColorHex)
            val hasFacility = prov != null && (
                ownedCityIds.contains(prov.id.lowercase()) ||
                businesses.any { b -> b.cityId.equals(prov.name, ignoreCase = true) }
            )
            when {
                hasFacility -> ThemeGold
                isActive -> regionColor.copy(alpha = 0.85f)
                else -> regionColor.copy(alpha = 0.25f)
            }
        }
        MapHeatmapMode.DEFAULT -> {
            val hasFacility = prov != null && (
                ownedCityIds.contains(prov.id.lowercase()) ||
                businesses.any { b -> b.cityId.equals(prov.name, ignoreCase = true) }
            )
            if (hasFacility) ThemeGold else Color(0xFF1E3A8A)
        }
        MapHeatmapMode.SURPLUS_SUPPLY -> {
            val prodCount = cityProf?.primaryProducts?.size ?: 1
            val multiplier = cityProf?.productionSpeedMultiplier ?: 1.0f
            val score = prodCount * multiplier
            when {
                score >= 5.0f -> ThemeNeonCyan       // Çok yüksek arz fazlası (>%150)
                score >= 3.5f -> ThemePositive       // Yüksek arz fazlası (%110 - %150)
                score >= 2.0f -> Color(0xFF0D9488)   // Yeterli / Kendi kendine yeter (%85 - %110)
                else -> Color(0xFF1E3A8A)            // Düşük / Standart arz (<%85)
            }
        }
        MapHeatmapMode.DEFICIT_DEMAND -> {
            val tier = cityProf?.maxFacilityTier ?: 1
            val isIndustrial = tier >= 3 || (cityProf?.primaryProducts?.any {
                it in listOf("iron", "copper", "coal", "cotton", "crude_oil", "petroleum")
            } == true)
            when {
                tier >= 4 -> Color(0xFFEF4444)      // Kritik açık (<%30 karşılama)
                tier == 3 -> Color(0xFFF97316)      // Yüksek talep (%30 - %60 karşılama)
                isIndustrial -> Color(0xFFF59E0B)   // Orta seviye açık (%60 - %85 karşılama)
                else -> Color(0xFF1E3A8A)           // Dengeli pazar (>%85 karşılama)
            }
        }
        MapHeatmapMode.PLAYER_PRESENCE -> {
            val cityName = prov?.name ?: ""
            val cityId = prov?.id ?: ""
            val count = onlinePlayers.count { p ->
                p.city.equals(cityName, ignoreCase = true) ||
                p.city.equals(cityId, ignoreCase = true) ||
                p.facilities.any { it.city.equals(cityName, ignoreCase = true) || it.city.equals(cityId, ignoreCase = true) }
            }
            when {
                count >= 3 -> ThemeGold             // 3+ Oyuncu / Holding Merkezi
                count == 2 -> Color(0xFFA855F7)      // 2 Oyuncu Aktif
                count == 1 -> Color(0xFF6366F1)      // 1 Oyuncu Faaliyette
                else -> Color(0xFF1E3A8A)            // 0 Oyuncu (Yatırıma Açık)
            }
        }
    }
}

/**
 * Floating Segmented Filter Bar with integrated interactive color legend and guide dialog.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TurkeyMapHeatmapFilterBar(
    currentMode: MapHeatmapMode,
    onModeSelected: (MapHeatmapMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEnglish = isEnglishLanguage()
    var showLegendDialog by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.padding(horizontal = 8.dp),
        shape = RoundedCornerShape(22.dp),
        color = Color(0xEA0B132B),
        border = BorderStroke(1.dp, Color(0x3D38BDF8)),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MapHeatmapMode.values().forEach { mode ->
                val isSelected = currentMode == mode
                val (title, iconEmoji, activeColor) = when (mode) {
                    MapHeatmapMode.DEFAULT -> Triple(tr("Genel", "General", isEnglish), "🇹🇷", ThemeGold)
                    MapHeatmapMode.REGIONAL_DOMINANCE -> Triple(tr("Hakimiyet", "Dominance", isEnglish), "👑", Color(0xFF38BDF8))
                    MapHeatmapMode.SURPLUS_SUPPLY -> Triple(tr("Arz Fazlası", "Surplus", isEnglish), "📦", ThemePositive)
                    MapHeatmapMode.DEFICIT_DEMAND -> Triple(tr("Talep", "Demand", isEnglish), "🔥", Color(0xFFFF5252))
                    MapHeatmapMode.PLAYER_PRESENCE -> Triple(tr("Oyuncular", "Players", isEnglish), "👤", Color(0xFFA855F7))
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) activeColor.copy(alpha = 0.22f) else Color.Transparent,
                    border = BorderStroke(
                        if (isSelected) 1.dp else 0.dp,
                        if (isSelected) activeColor.copy(alpha = 0.85f) else Color.Transparent
                    ),
                    modifier = Modifier.clickable { onModeSelected(mode) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(iconEmoji, fontSize = 11.sp)
                        Text(
                            text = title,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) activeColor else Color(0xFF94A3B8)
                        )
                    }
                }
            }

            // Slim vertical separator
            Box(
                modifier = Modifier
                    .height(16.dp)
                    .width(1.dp)
                    .background(Color(0xFF334155))
            )

            // Compact Rehber (Legend & Guide) Pill Button
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0x33FBBF24),
                border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                modifier = Modifier.clickable { showLegendDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = tr("Renk Rehberi", "Color Legend", isEnglish),
                        tint = ThemeGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = tr("Rehber", "Guide", isEnglish),
                        color = ThemeGold,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    // Explanatory Modal Dialog
    if (showLegendDialog) {
        MapHeatmapLegendModal(
            initialMode = currentMode,
            onDismiss = { showLegendDialog = false }
        )
    }
}

@Composable
private fun HeatmapMiniLegendBadge(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = Color(0xFFCBD5E1),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * Full Detailed Color & Filter Explanation Dialog for the Turkey Map.
 */
@Composable
fun MapHeatmapLegendModal(
    initialMode: MapHeatmapMode,
    onDismiss: () -> Unit
) {
    val isEnglish = isEnglishLanguage()
    var selectedTab by remember { mutableStateOf(initialMode) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0F172A),
            border = BorderStroke(1.dp, ThemeBorder),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🗺️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("Harita Renk & Gösterge Rehberi", "Map Heatmap & Color Guide", isEnglish),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = tr(
                                "Harita filtrelerinin hesaplama mantığı ve renk skalaları",
                                "Calculation logic and color scales of map filter modes",
                                isEnglish
                            ),
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                    ) {
                        Icon(Icons.Default.Close, contentDescription = tr("Kapat", "Close", isEnglish), tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Mode Selector Tabs in Dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MapHeatmapMode.values().forEach { mode ->
                        val isSelected = selectedTab == mode
                        val (title, iconEmoji, activeColor) = when (mode) {
                            MapHeatmapMode.DEFAULT -> Triple(tr("Genel", "General", isEnglish), "🇹🇷", ThemeGold)
                            MapHeatmapMode.REGIONAL_DOMINANCE -> Triple(tr("Hakimiyet", "Dominance", isEnglish), "👑", Color(0xFF38BDF8))
                            MapHeatmapMode.SURPLUS_SUPPLY -> Triple(tr("Arz Fazlası", "Surplus", isEnglish), "📦", ThemePositive)
                            MapHeatmapMode.DEFICIT_DEMAND -> Triple(tr("Talep Açığı", "Demand", isEnglish), "🔥", Color(0xFFFF5252))
                            MapHeatmapMode.PLAYER_PRESENCE -> Triple(tr("Oyuncular", "Players", isEnglish), "👤", Color(0xFFA855F7))
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) activeColor.copy(alpha = 0.25f) else Color(0xFF1E293B),
                            border = BorderStroke(1.dp, if (isSelected) activeColor else Color.Transparent),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedTab = mode }
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                Text(iconEmoji, fontSize = 13.sp)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = title,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) activeColor else Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Content for Selected Mode
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        MapHeatmapMode.SURPLUS_SUPPLY -> {
                            LegendModeDescriptionCard(
                                iconEmoji = "📦",
                                title = tr("Arz Fazlası Modu Nasıl Hesaplanır?", "How Supply Surplus is Computed", isEnglish),
                                description = tr(
                                    "Bu filtrede iller; şehirdeki üretim hızı çarpanı, üretilen ürün çeşitliliği ve depolardaki mevcut stok miktarına göre renklendirilir. Tüketimin üzerinde üretim yapılan illerde ürünler ucuzdur. Buradan ucuza toptan mal alıp talep açığı olan şehirlere taşımak yüksek kâr sağlar.",
                                    "Provinces are colored based on production speed multiplier, diversity of produced goods, and aggregate inventory. Cities with surplus produce cheaper goods. Sourcing here and moving to deficit cities yields great arbitrage margins.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF00E5FF),
                                label = tr("Çok Yüksek Arz Fazlası (>%150)", "Very High Supply Surplus (>150%)", isEnglish),
                                description = tr(
                                    "Şehirde 5x ve üzeri üretim skoru mevcuttur. Yerel depolar taşmış, ihracata hazır en ucuz ürün kaynaklarıdır.",
                                    "5x+ production score. Local warehouses overflow; premier source for cheap bulk exports.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = ThemePositive,
                                label = tr("Yüksek Arz Fazlası (%110 - %150)", "High Supply Surplus (110% - 150%)", isEnglish),
                                description = tr(
                                    "Yerel tüketim ihtiyacının üzerinde istikrarlı sanayi üretimi vardır.",
                                    "Steady industrial output exceeding local municipal consumption.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF0D9488),
                                label = tr("Yeterli / Dengeli Arz (%85 - %110)", "Fair / Self-Sufficient (85% - 110%)", isEnglish),
                                description = tr(
                                    "Şehir içi sanayi üretimi yerel gereksinimlerle dengededir.",
                                    "City output is in equilibrium with local manufacturing needs.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF1E3A8A),
                                label = tr("Düşük / Standart Arz (<%85)", "Low / Standard Output (<85%)", isEnglish),
                                description = tr(
                                    "Üretim hacmi sınırlıdır veya şehir henüz ağır sanayiye kavuşmamıştır.",
                                    "Limited industrial output; municipality relies on imports.",
                                    isEnglish
                                )
                            )
                        }

                        MapHeatmapMode.DEFICIT_DEMAND -> {
                            LegendModeDescriptionCard(
                                iconEmoji = "🔥",
                                title = tr("Talep Açığı Modu Nasıl Hesaplanır?", "How Demand Deficit is Computed", isEnglish),
                                description = tr(
                                    "Bu filtrede iller; şehirdeki sanayi fabrikalarının girdi olarak tükettiği hammaddeler ve kentsel nüfusun tüketim açığına göre renklendirilir. Kırmızı renkli şehirlerde fabrikalar hammadde beklemektedir ve satış fiyatları tavan yapar!",
                                    "Provinces are colored by factory raw material consumption needs and municipal deficit. Red cities indicate raw material shortages where factories eagerly buy at premium prices!",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFFEF4444),
                                label = tr("Kritik Talep Açığı (<%30 Karşılama)", "Critical Deficit (<30% Fulfillment)", isEnglish),
                                description = tr(
                                    "Ağır sanayi tesisleri (Demir, Bakır, Petrol, vb.) hammadde darboğazı yaşamaktadır. Buraya mal satışı en yüksek kâr marjını sunar!",
                                    "Heavy factories face severe bottlenecks. Selling inputs here yields the highest profit margins!",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFFF97316),
                                label = tr("Yüksek Talep Açığı (%30 - %60)", "High Deficit (30% - 60%)", isEnglish),
                                description = tr(
                                    "Orta ve yüksek seviye sanayi tesisleri için düzenli girdi ihtiyacı bulunmaktadır.",
                                    "Regular shortage of components and raw inputs for active factories.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFFF59E0B),
                                label = tr("Orta Seviye Açık (%60 - %85)", "Moderate Deficit (60% - 85%)", isEnglish),
                                description = tr(
                                    "Piyasa hafif açıktır; fabrikalar üretimi sürdürmek için ek hammadde aramaktadır.",
                                    "Slight deficit; factories seek supplemental shipments.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF1E3A8A),
                                label = tr("Dengeli Pazar (>%85 Karşılama)", "Balanced Market (>85% Fulfillment)", isEnglish),
                                description = tr(
                                    "İhtiyaçlar yerel stoklar ve mevcut depolarla karşılanmaktadır.",
                                    "Local inventory and deliveries satisfy current demands.",
                                    isEnglish
                                )
                            )
                        }

                        MapHeatmapMode.PLAYER_PRESENCE -> {
                            LegendModeDescriptionCard(
                                iconEmoji = "👤",
                                title = tr("Oyuncular Modu Nasıl Hesaplanır?", "How Player Presence is Computed", isEnglish),
                                description = tr(
                                    "Bu filtre; şehirde faal tesisi bulunan online oyuncuların ve büyük bot holdinglerin yoğunluğunu gösterir. Çok oyuncunun bulunduğu iller büyük ticaret merkezleridir.",
                                    "Shows the concentration of online players and bot holdings with operating facilities. Highly populated cities serve as active commercial trade hubs.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = ThemeGold,
                                label = tr("3+ Oyuncu / Holding Merkezi", "3+ Players / Holding Hub", isEnglish),
                                description = tr(
                                    "Büyük holdinglerin ve oyuncuların sanayi kümelenmesi. Yoğun rekabet ve devasa ticaret hacmi.",
                                    "Heavy industrial cluster of corporate tycoons. High competition and liquidity.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFFA855F7),
                                label = tr("2 Oyuncu Faaliyette", "2 Players Operating", isEnglish),
                                description = tr(
                                    "Orta düzey oyuncu varlığı. Büyüyen sanayi bölgesi.",
                                    "Growing manufacturing district with multiple corporate holdings.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF6366F1),
                                label = tr("1 Oyuncu Faaliyette", "1 Player Operating", isEnglish),
                                description = tr(
                                    "Bölgesel holding varlığı mevcuttur.",
                                    "Pioneer presence established in this province.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF1E3A8A),
                                label = tr("0 Oyuncu (Bakir Fırsat Bölgesi)", "0 Players (Untapped Opportunity)", isEnglish),
                                description = tr(
                                    "Henüz oyuncu tesisi kurulmamıştır. İlk fabrikayı açarak yerel pazar hakimiyeti kurabilirsiniz!",
                                    "No player plants yet. Build the first factory to establish a local monopoly!",
                                    isEnglish
                                )
                            )
                        }

                        MapHeatmapMode.DEFAULT -> {
                            LegendModeDescriptionCard(
                                iconEmoji = "🇹🇷",
                                title = tr("Genel Harita Modu", "General Map Mode", isEnglish),
                                description = tr(
                                    "Kendi mülklerinizi ve Türkiye'nin 17 stratejik aktif sanayi bölgesini hızlıca ayırt etmenizi sağlar.",
                                    "Allows you to quickly distinguish your personal industrial empire and the 17 active strategic zones.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = ThemeGold,
                                label = tr("Sizin Tesisleriniz (Mülklerim)", "Your Facilities (Owned)", isEnglish),
                                description = tr(
                                    "Holdinginize ait üretim tesisi veya işletmelerin bulunduğu iller altın renginde vurgulanır.",
                                    "Provinces hosting your holding's manufacturing plants are highlighted in gold.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF1E3A8A),
                                label = tr("Aktif OSB Ticaret İlleri", "Active Industrial Cities", isEnglish),
                                description = tr(
                                    "Şehir paneli, pazar fiyatları ve tesis inşaatı açık olan 17 stratejik ticaret ili.",
                                    "The 17 active trade hubs featuring deep city economic panels and facility construction.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF131B2A),
                                label = tr("Pasif / Gelişmekte Olan İller", "Passive / Developing Provinces", isEnglish),
                                description = tr(
                                    "İlerleyen konsorsiyum projeleriyle açılacak geleceğin sanayi bölgeleri.",
                                    "Future industrial territories unlockable via consortium mega-projects.",
                                    isEnglish
                                )
                            )
                        }

                        MapHeatmapMode.REGIONAL_DOMINANCE -> {
                            LegendModeDescriptionCard(
                                iconEmoji = "👑",
                                title = tr("7 Bölge Ticaret Hakimiyeti & Acil İhaleler", "7 Regions Trade Dominance & Urgent Tenders", isEnglish),
                                description = tr(
                                    "Türkiye'nin 7 coğrafi bölgesini kendi renkleriyle ayırır. Bölgelerdeki stratejik sanayi illerinde tesis kurdukça Bölge Hakimiyet yüzdeniz artar ve kalıcı üretim/lojistik prestij bonusları açılır!",
                                    "Highlights Turkey's 7 geographic regions. Building facilities in regional industrial hubs increases your Regional Dominance % and unlocks permanent prestige bonuses!",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = ThemeGold,
                                label = tr("Kurulu Bölge Sanayi Üsleriniz", "Established Regional Hubs", isEnglish),
                                description = tr(
                                    "Tesis kurduğunuz stratejik iller altın renginde parlar ve bölge hakimiyet puanınızı yükseltir.",
                                    "Strategic cities where you own facilities glow in gold and boost your regional dominance score.",
                                    isEnglish
                                )
                            )

                            LegendColorRowItem(
                                color = Color(0xFF38BDF8),
                                label = tr("Aktif Bölge Sanayi Merkezleri", "Active Regional Industrial Centers", isEnglish),
                                description = tr(
                                    "Her bölgenin kendine özgü rengiyle vurgulanan, yatırıma ve ihaleye açık sanayi merkezleri.",
                                    "Open regional industrial centers highlighted in their respective geographic region color.",
                                    isEnglish
                                )
                            )
                        }
                    }

                    // Trading Arbitrage Pro Tip Banner
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1A2642),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = ThemeGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = tr("Tüccar Strateji İpucu", "Trader Strategy Tip", isEnglish),
                                    color = ThemeGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = tr(
                                        "Arz Fazlası (Cyan/Yeşil) olan illerden ucuza hammadde temin edin; Talep Açığı (Kırmızı/Turuncu) olan illere naklederek maksimum arbitraj kârı sağlayın!",
                                        "Procure cheap goods from Supply Surplus (Cyan/Green) cities; deliver to Demand Deficit (Red/Orange) cities for maximum arbitrage profits!",
                                        isEnglish
                                    ),
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Dismiss Button
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("Anladım, Haritaya Dön", "Got it, Return to Map", isEnglish),
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendModeDescriptionCard(
    iconEmoji: String,
    title: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF141C2E),
        border = BorderStroke(1.dp, Color(0xFF1E293B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(iconEmoji, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
private fun LegendColorRowItem(
    color: Color,
    label: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF161F33),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
                    .padding(top = 2.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

/**
 * Floating Bottom Command Strip on TurkeyMapScreen displaying:
 * - 7-Region Dominance Progress & Active Prestige Title
 * - Interactive Urgent City Tenders with 1-Tap Focus, 1-Tap Deliver, or 1-Tap Go To Production
 */
@Composable
fun MapDominanceAndTendersBottomBar(
    regionalDominance: List<com.example.data.RegionalDominanceInfo>,
    urgentTenders: List<com.example.data.MapUrgentTender>,
    onFocusCityPlate: (Int) -> Unit,
    onFulfillTender: (String) -> Unit,
    onProduceForTender: (productId: String, cityId: String) -> Unit,
    onOpenDominanceModal: (initialTab: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEng = isEnglishLanguage()
    val activeRegionsCount = remember(regionalDominance) { regionalDominance.count { it.ownedHubCount > 0 } }
    val topRegion = remember(regionalDominance) { regionalDominance.maxByOrNull { it.dominancePercent } }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF20B132B),
        border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.55f)),
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // TOP ROW: Regional Dominance Summary + Open Full Hub Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenDominanceModal(1) }
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemeGold.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, ThemeGold)
                    ) {
                        Text(
                            text = "👑 $activeRegionsCount/7",
                            color = ThemeGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (topRegion != null && topRegion.dominancePercent > 0) {
                                tr(
                                    "${topRegion.region.shortNameTr} Hakimiyeti: %${topRegion.dominancePercent} (${topRegion.region.badgeTitleTr})",
                                    "${topRegion.region.shortNameEn} Dominance: %${topRegion.dominancePercent} (${topRegion.region.badgeTitleEn})",
                                    isEng
                                )
                            } else {
                                tr("7 Bölge Ticaret Hakimiyeti & Acil İhaleler", "7 Regions Trade Dominance & Urgent Tenders", isEng)
                            },
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (topRegion != null && topRegion.dominancePercent > 0) {
                                if (isEng) topRegion.region.bonusDescEn else topRegion.region.bonusDescTr
                            } else {
                                tr("İllere tıklayarak tesis kurun veya aşağıdaki acil ihaleleri teslim edin", "Tap provinces to build hubs or fulfill urgent tenders below", isEng)
                            },
                            color = ThemePositive,
                            fontSize = 9.5.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ThemeNeonCyan.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.clickable { onOpenDominanceModal(2) }
                ) {
                    Text(
                        text = tr("Tüm İhaleler", "All Tenders", isEng),
                        color = ThemeNeonCyan,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // BOTTOM ROW: Horizontal Scrollable Urgent City Tenders
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                urgentTenders.forEach { tender ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (tender.canFulfillImmediately) Color(0xFF062C1E) else Color(0xFF162038),
                        border = BorderStroke(
                            1.dp,
                            when {
                                tender.isCompleted -> Color(0xFF334155)
                                tender.canFulfillImmediately -> ThemePositive
                                else -> Color(0xFFF59E0B).copy(alpha = 0.7f)
                            }
                        ),
                        modifier = Modifier
                            .width(245.dp)
                            .clickable { onFocusCityPlate(tender.plate) }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⚡ ${tender.cityName} (${tender.requiredQuantity}T ${if (isEng) tender.productNameEn else tender.productNameTr})",
                                    color = Color.White,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                                Text(
                                    text = tender.bonusMultiplierText,
                                    color = ThemeGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "+${com.example.ui.components.formatCredit(tender.rewardMoney)} • +${tender.rewardGems}💎",
                                    color = ThemePositive,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                when {
                                    tender.isCompleted -> {
                                        Text(
                                            text = tr("Teslim ✓", "Done ✓", isEng),
                                            color = ThemePositive,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    tender.canFulfillImmediately -> {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ThemePositive,
                                            modifier = Modifier.clickable { onFulfillTender(tender.id) }
                                        ) {
                                            Text(
                                                text = tr("TESLİM ET", "DELIVER", isEng),
                                                color = Color(0xFF04130B),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ThemeNeonCyan.copy(alpha = 0.2f),
                                            border = BorderStroke(0.8.dp, ThemeNeonCyan),
                                            modifier = Modifier.clickable {
                                                onProduceForTender(tender.productId, tender.cityId)
                                            }
                                        ) {
                                            Text(
                                                text = tr("Üret (${tender.availableQuantityInStock}/${tender.requiredQuantity})", "Produce (${tender.availableQuantityInStock}/${tender.requiredQuantity})", isEng),
                                                color = ThemeNeonCyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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
}


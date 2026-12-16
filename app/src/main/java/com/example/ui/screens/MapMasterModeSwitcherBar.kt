package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.utils.HapticManager

/**
 * High-level Map display mode for the trade empire simulation.
 */
enum class MasterMapMode {
    TURKEY_INTERACTIVE,  // 🇹🇷 81 İl Vektör Haritası (Sınırlar, Arz/Talep Isı Haritaları, OSB)
    WORLD_LOGISTICS      // 🌐 Dünya Lojistik Haritası (Uluslararası Koridorlar, Limanlar, Sevkiyatlar)
}

/**
 * Ergonomic, game-themed top switcher bar for instantly toggling between
 * Turkey Interactive Map and World Logistics Map.
 */
@Composable
fun MapMasterModeSwitcherBar(
    currentMode: MasterMapMode,
    onModeChanged: (MasterMapMode) -> Unit,
    modifier: Modifier = Modifier,
    onOpenWorldCitySheet: (() -> Unit)? = null,
    isEnglish: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF2090E1B),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    if (currentMode == MasterMapMode.TURKEY_INTERACTIVE) ThemeNeonCyan.copy(alpha = 0.8f) else Color(0xFF334155),
                    if (currentMode == MasterMapMode.WORLD_LOGISTICS) ThemeGold.copy(alpha = 0.8f) else Color(0xFF334155)
                )
            )
        ),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 🇹🇷 TAB 1: Türkiye İnteraktif Haritası
            val isTurkeySelected = currentMode == MasterMapMode.TURKEY_INTERACTIVE
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isTurkeySelected) ThemeNeonCyan.copy(alpha = 0.22f) else Color.Transparent,
                border = if (isTurkeySelected) BorderStroke(1.dp, ThemeNeonCyan) else BorderStroke(0.dp, Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (!isTurkeySelected) {
                            HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                            onModeChanged(MasterMapMode.TURKEY_INTERACTIVE)
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
                ) {
                    Text("🇹🇷", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEnglish) "Turkey (81 Hubs)" else "Türkiye (81 İl)",
                        color = if (isTurkeySelected) Color.White else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = if (isTurkeySelected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (isTurkeySelected) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(ThemeNeonCyan)
                        )
                    }
                }
            }

            // Vertical subtle divider
            Box(
                modifier = Modifier
                    .height(18.dp)
                    .width(1.dp)
                    .background(Color(0xFF334155))
            )

            // 🌐 TAB 2: Dünya Lojistik Haritası
            val isWorldSelected = currentMode == MasterMapMode.WORLD_LOGISTICS
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isWorldSelected) ThemeGold.copy(alpha = 0.22f) else Color.Transparent,
                border = if (isWorldSelected) BorderStroke(1.dp, ThemeGold) else BorderStroke(0.dp, Color.Transparent),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (!isWorldSelected) {
                            HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                            onModeChanged(MasterMapMode.WORLD_LOGISTICS)
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp)
                ) {
                    Text("🌐", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isEnglish) "World Logistics" else "Dünya Lojistik",
                        color = if (isWorldSelected) ThemeGold else Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        fontWeight = if (isWorldSelected) FontWeight.Bold else FontWeight.Medium
                    )
                    if (isWorldSelected) {
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(ThemeGold)
                        )
                    }
                }
            }

            // Quick City Sheet launcher if provided
            if (onOpenWorldCitySheet != null && isTurkeySelected) {
                Box(
                    modifier = Modifier
                        .height(18.dp)
                        .width(1.dp)
                        .background(Color(0xFF334155))
                )
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E293B),
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable {
                            HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                            onOpenWorldCitySheet()
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.FormatListBulleted,
                            contentDescription = if (isEnglish) "City List" else "Şehir Listesi",
                            tint = ThemeGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Data item representing a key global logistics trade hub.
 */
data class WorldHubNavEntry(
    val id: String,
    val flag: String,
    val nameTr: String,
    val nameEn: String,
    val tagTr: String,
    val tagEn: String,
    val isPort: Boolean = false,
    val isAirport: Boolean = false,
    val isRail: Boolean = false
)

val WORLD_LOGISTICS_HUBS = listOf(
    WorldHubNavEntry("rotterdam", "🇳🇱", "Rotterdam", "Rotterdam", "Avrupa Ana Limanı", "Europe Mega Port", isPort = true),
    WorldHubNavEntry("shanghai", "🇨🇳", "Şanghay", "Shanghai", "Asya Üretim & Çip", "Asia Mega Hub", isPort = true),
    WorldHubNavEntry("new_york", "🇺🇸", "New York", "New York", "Finans & Sanayi", "Finance & Industry", isPort = true, isAirport = true),
    WorldHubNavEntry("frankfurt", "🇩🇪", "Frankfurt", "Frankfurt", "Hava Kargo & Finans", "Air Cargo & Rail", isAirport = true, isRail = true),
    WorldHubNavEntry("tokyo", "🇯🇵", "Tokyo", "Tokyo", "Yüksek Teknoloji", "High Tech & Port", isPort = true, isAirport = true),
    WorldHubNavEntry("london", "🇬🇧", "Londra", "London", "Ticaret & Bankacılık", "Trade & Banking", isPort = true),
    WorldHubNavEntry("houston", "🇺🇸", "Houston", "Houston", "Enerji & Petrokimya", "Energy Corridor", isPort = true),
    WorldHubNavEntry("essen", "🇩🇪", "Essen", "Essen", "Ruhr Ağır Sanayi", "Steel & Heavy Rail", isRail = true),
    WorldHubNavEntry("santiago", "🇨🇱", "Santiago", "Santiago", "Lityum & Bakır", "Lithium Basin", isPort = true),
    WorldHubNavEntry("sao_paulo", "🇧🇷", "São Paulo", "São Paulo", "Güney Amerika Üssü", "Agro & Industry", isPort = true),
    WorldHubNavEntry("johannesburg", "🇿🇦", "Johannesburg", "Johannesburg", "Maden & Ağır Sanayi", "Mining Hub", isRail = true),
    WorldHubNavEntry("kuala_lumpur", "🇲🇾", "Kuala Lumpur", "Kuala Lumpur", "Mikroçip & Lojistik", "Microchips & Port", isPort = true),
    WorldHubNavEntry("basra", "🇮🇶", "Basra", "Basra", "Petrol & Körfez Limanı", "Gulf Oil Hub", isPort = true),
    // Strategic Turkish Gateway Ports
    WorldHubNavEntry("istanbul", "🇹🇷", "İstanbul", "Istanbul", "Boğaz & Mega Hub", "Straits & Mega Hub", isPort = true, isAirport = true),
    WorldHubNavEntry("mersin", "🇹🇷", "Mersin", "Mersin", "Akdeniz Konteyner", "Med Container Port", isPort = true),
    WorldHubNavEntry("izmir", "🇹🇷", "İzmir", "Izmir", "Ege İhracat Kapısı", "Aegean Export Hub", isPort = true)
)

/**
 * Quick-select horizontal carousel for flying directly to world hubs and Turkish gateway ports.
 */
@Composable
fun WorldHubsQuickBar(
    selectedCityId: String?,
    onSelectCity: (String) -> Unit,
    modifier: Modifier = Modifier,
    isEnglish: Boolean = false
) {
    val scrollState = rememberScrollState()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WORLD_LOGISTICS_HUBS.forEach { hub ->
            val isSelected = hub.id == selectedCityId
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) ThemeGold.copy(alpha = 0.28f) else Color(0xDD0F172A),
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ThemeGold else Color(0xFF334155)
                ),
                shadowElevation = if (isSelected) 4.dp else 1.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        HapticManager.performHaptic(HapticManager.HapticType.LIGHT_CLICK)
                        onSelectCity(hub.id)
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(hub.flag, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Column {
                        Text(
                            text = if (isEnglish) hub.nameEn else hub.nameTr,
                            color = if (isSelected) ThemeGold else Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        Text(
                            text = if (isEnglish) hub.tagEn else hub.tagTr,
                            color = if (isSelected) Color.White.copy(alpha = 0.9f) else Color(0xFF94A3B8),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }
}

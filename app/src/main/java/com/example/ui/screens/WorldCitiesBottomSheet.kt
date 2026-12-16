package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CityProfile
import com.example.data.Product
import com.example.data.cities
import com.example.ui.components.UniversalProductIcon
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive

/**
 * Flag emoji resolver for global world cities.
 */
fun getCountryFlagEmoji(cityId: String): String {
    return when (cityId.lowercase().trim()) {
        "new_york", "houston" -> "🇺🇸"
        "london" -> "🇬🇧"
        "tokyo" -> "🇯🇵"
        "shanghai" -> "🇨🇳"
        "frankfurt", "essen" -> "🇩🇪"
        "rotterdam" -> "🇳🇱"
        "sao_paulo" -> "🇧🇷"
        "basra" -> "🇮🇶"
        "johannesburg" -> "🇿🇦"
        "kuala_lumpur" -> "🇲🇾"
        "santiago" -> "🇨🇱"
        else -> "🌐"
    }
}

/**
 * Bottom sheet modal displaying all global/foreign world trade hubs,
 * their primary and optimal products with real images, currency areas, and trade actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldCitiesBottomSheet(
    onDismissRequest: () -> Unit,
    onSelectCity: (CityProfile) -> Unit,
    onNavigateToBorsa: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val worldCities = remember { cities.filter { it.isGlobal } }

    var searchQuery by remember { mutableStateOf("") }
    var selectedRegionFilter by remember { mutableStateOf<String?>(null) }

    val regions = remember(worldCities) {
        listOf("Tümü") + worldCities.map { it.region }.distinct()
    }

    val filteredCities = remember(worldCities, searchQuery, selectedRegionFilter) {
        worldCities.filter { city ->
            val matchQuery = searchQuery.isBlank() ||
                    city.name.contains(searchQuery, ignoreCase = true) ||
                    city.country.contains(searchQuery, ignoreCase = true) ||
                    city.primaryProducts.any { it.contains(searchQuery, ignoreCase = true) }
            val matchRegion = selectedRegionFilter == null || selectedRegionFilter == "Tümü" || city.region == selectedRegionFilter
            matchQuery && matchRegion
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color(0xFF0B132B),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Surface(
                modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                shape = CircleShape,
                color = Color(0xFF334155)
            ) {
                Box(modifier = Modifier.size(width = 44.dp, height = 4.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B))
                            .border(1.dp, ThemeNeonCyan, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            tint = ThemeNeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Dünya Ticaret Merkezleri",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "13 Küresel Metropol & Dövizli Hammadde Borsaları",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.5.sp
                        )
                    }
                }

                IconButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Kapat",
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Search Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF162035),
                border = BorderStroke(1.dp, ThemeBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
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
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                text = "Dünya şehri, ülke veya ürün ara...",
                                color = Color(0xFF64748B),
                                fontSize = 13.sp
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Regional Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                regions.forEach { reg ->
                    val isSelected = (reg == "Tümü" && selectedRegionFilter == null) || selectedRegionFilter == reg
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedRegionFilter = if (reg == "Tümü") null else reg
                        },
                        label = { Text(reg, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1E293B),
                            selectedLabelColor = ThemeNeonCyan,
                            containerColor = Color(0xFF141C2F),
                            labelColor = Color(0xFF94A3B8)
                        ),
                        border = BorderStroke(1.dp, if (isSelected) ThemeNeonCyan else ThemeBorder)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // World Cities List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredCities, key = { it.id }) { city ->
                    WorldCityCard(
                        city = city,
                        onSelect = {
                            onSelectCity(city)
                            onDismissRequest()
                        },
                        onNavigateToBorsa = {
                            onNavigateToBorsa()
                            onDismissRequest()
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

/**
 * Individual World City Card showing flag, products with real images, currency badge, and details.
 */
@Composable
fun WorldCityCard(
    city: CityProfile,
    onSelect: () -> Unit,
    onNavigateToBorsa: () -> Unit
) {
    val flagEmoji = getCountryFlagEmoji(city.id)
    val allProducts = remember { Product.values().toList() }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF141C2F),
        border = BorderStroke(1.dp, Color(0xFF26334D)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("world_city_card_${city.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header Row: Flag + City Name + Region + Currency Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(flagEmoji, fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = city.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${city.country})",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = city.region,
                            color = ThemeNeonCyan,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Currency Badge (USD / Global Exchange)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0x3310B981),
                    border = BorderStroke(0.5.dp, Color(0x8010B981))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("[$]", color = ThemePositive, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("USD Bölgesi", color = ThemePositive, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Description
            Text(
                text = city.description,
                color = Color(0xFFCBD5E1),
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Optimal & Primary Products Row with REAL IMAGES
            if (city.optimalProductIds.isNotEmpty()) {
                Text(
                    text = "Bölgesel Ana Üretim & Hammaddeler:",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    city.optimalProductIds.forEach { prodId ->
                        val prod = allProducts.find { it.id == prodId }
                        if (prod != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(0.5.dp, Color(0xFF334155))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    UniversalProductIcon(product = prod, size = 18.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(prod.displayNameRes),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Multiplier & Action Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0x33F59E0B)
                    ) {
                        Text(
                            text = "Hacim: %.1fx".format(city.economicMultiplier),
                            color = ThemeGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = RobotoMonoFontFamily,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1E293B)
                    ) {
                        Text(
                            text = "Hız: %.1fx".format(city.productionSpeedMultiplier),
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp,
                            fontFamily = RobotoMonoFontFamily,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Action: Borsa / Market Navigation
                OutlinedButton(
                    onClick = onNavigateToBorsa,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ThemeNeonCyan),
                    border = BorderStroke(1.dp, ThemeNeonCyan),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShowChart,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Global Borsada Gör",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

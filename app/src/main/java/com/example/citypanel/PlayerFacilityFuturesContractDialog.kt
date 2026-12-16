package com.example.citypanel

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.FuturesContract
import com.example.data.InventoryEntity
import com.example.ui.components.UniversalProductIcon
import com.example.data.MarketPriceEntity
import com.example.data.Product
import com.example.ui.components.CurrencyText
import com.example.ui.components.NotificationType
import com.example.ui.components.SmartNotificationManager
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeBorder
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.utils.HapticManager
import java.util.UUID
import kotlin.math.roundToLong

/**
 * Dialog enabling players to draft and propose a binding Futures Contract (Vadeli Tedarik Sözleşmesi)
 * to an online player's facility in an Organized Industrial Zone (OSB).
 */
@Composable
fun PlayerFacilityFuturesContractDialog(
    facility: CityFacility,
    targetCityName: String,
    playerInventory: List<InventoryEntity>,
    marketPrices: List<MarketPriceEntity>,
    onDismiss: () -> Unit,
    onSubmitContract: (FuturesContract) -> Unit = {}
) {
    // Determine candidate products to supply (prioritizing the consumed ingredients of the facility)
    val candidateProducts = remember(facility) {
        if (facility.consumedIngredients.isNotEmpty()) {
            facility.consumedIngredients.map { it.product }
        } else {
            facility.outputProducts.ifEmpty { listOf(Product.IRON, Product.COPPER) }
        }
    }

    var selectedProduct by remember { mutableStateOf(candidateProducts.first()) }

    // User's available inventory for this product
    val ownedStock = remember(selectedProduct, playerInventory) {
        playerInventory.find { it.itemId == selectedProduct.id || it.baseProductId == selectedProduct.id }?.quantity ?: 0
    }

    // Benchmark market price
    val baseMarketPrice = remember(selectedProduct, marketPrices) {
        marketPrices.find { it.itemId == selectedProduct.id }?.price
            ?: selectedProduct.basePrice
    }

    // Default target missing quantity estimation
    val estimatedNeededQuantity = remember(facility, selectedProduct) {
        val ingredient = facility.consumedIngredients.find { it.product.id == selectedProduct.id }
        if (ingredient != null) {
            val deficitRatio = (100 - ingredient.cityFulfillmentPercent).coerceAtLeast(10) / 100f
            (ingredient.amountPerUnit * facility.hourlyProduction * 24 * deficitRatio).toInt().coerceAtLeast(50)
        } else {
            200
        }
    }

    var contractQuantity by remember(estimatedNeededQuantity, ownedStock) {
        val initial = if (ownedStock > 0) minOf(ownedStock, estimatedNeededQuantity) else minOf(100, estimatedNeededQuantity)
        mutableIntStateOf(initial.coerceAtLeast(10))
    }

    var lockedUnitPrice by remember(baseMarketPrice) {
        mutableLongStateOf(baseMarketPrice)
    }

    var durationDays by remember { mutableIntStateOf(14) }

    val totalContractValue = (contractQuantity.toLong() * lockedUnitPrice)
    val estimatedFreightFee = (contractQuantity * 35L) // Est. transport cost

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f)
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(ThemeGold, ThemeNeonCyan)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Facility & Owner Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B))
                                .border(1.dp, ThemeGold, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Factory,
                                contentDescription = null,
                                tint = ThemeGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column {
                            Text(
                                text = facility.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${facility.holdingName} • ${facility.ownerName}",
                                    color = ThemeNeonCyan,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = ThemeGold,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Kapat", tint = Color(0xFF94A3B8))
                    }
                }

                // Subtitle explanation
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.7f),
                    border = BorderStroke(0.5.dp, ThemeBorder)
                ) {
                    Text(
                        text = "📜 Bu tesise eksik girdilerini güvenceye almak için kilitli fiyattan vadeli hammadde tedarik anlaşması teklif ediyorsunuz.",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(10.dp),
                        lineHeight = 15.sp
                    )
                }

                // 1. Supply Product Selection
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "1. Tedarik Edilecek Ürün (Hammadde)",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        candidateProducts.forEach { prod ->
                            val isSelected = prod.id == selectedProduct.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedProduct = prod
                                    lockedUnitPrice = marketPrices.find { it.itemId == prod.id }?.price ?: prod.basePrice
                                },
                                leadingIcon = {
                                    UniversalProductIcon(
                                        product = prod,
                                        size = 18.dp
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(prod.displayNameRes),
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ThemeGold,
                                    selectedLabelColor = Color(0xFF0F172A),
                                    containerColor = Color(0xFF1E293B),
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    // User stock alert
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF141C2F),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Merkez Deponuzdaki Mevcut Stok:",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                            Text(
                                text = "$ownedStock Ton",
                                color = if (ownedStock >= contractQuantity) ThemePositive else Color(0xFFFFB300),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }
                    }
                }

                // 2. Quantity (Ton)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "2. Anlaşma Miktarı",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$contractQuantity Ton",
                            color = ThemeGold,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }

                    // Stepper row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (contractQuantity > 10) contractQuantity -= 10
                            },
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFF475569))
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "-10", tint = Color.White)
                        }

                        Slider(
                            value = contractQuantity.toFloat(),
                            onValueChange = { contractQuantity = it.toInt() },
                            valueRange = 10f..maxOf(500f, ownedStock.toFloat()),
                            steps = 20,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = ThemeGold,
                                activeTrackColor = ThemeGold,
                                inactiveTrackColor = Color(0xFF334155)
                            )
                        )

                        OutlinedButton(
                            onClick = {
                                contractQuantity += 10
                            },
                            modifier = Modifier.size(38.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color(0xFF475569))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "+10", tint = Color.White)
                        }
                    }

                    // Quick percentage chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(50, 100, 250, 500).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (contractQuantity == preset) ThemeGold.copy(alpha = 0.2f) else Color(0xFF1E293B),
                                border = BorderStroke(0.5.dp, if (contractQuantity == preset) ThemeGold else ThemeBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { contractQuantity = preset }
                            ) {
                                Text(
                                    text = "$preset T",
                                    color = if (contractQuantity == preset) ThemeGold else Color.LightGray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 5.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // 3. Locked Unit Price
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "3. Kilitli Birim Fiyat (₺)",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$lockedUnitPrice ₺ / Ton",
                            color = ThemeNeonCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // -5%
                        OutlinedButton(
                            onClick = { lockedUnitPrice = (lockedUnitPrice * 0.95f).roundToLong() },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(0.5.dp, Color(0xFF475569))
                        ) {
                            Text("-%5", fontSize = 11.sp, color = Color.LightGray)
                        }
                        // Spot Fiyat (Reset)
                        Button(
                            onClick = { lockedUnitPrice = baseMarketPrice },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1.4f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Text("Spot ($baseMarketPrice₺)", fontSize = 10.sp, color = ThemeGold)
                        }
                        // +5%
                        OutlinedButton(
                            onClick = { lockedUnitPrice = (lockedUnitPrice * 1.05f).roundToLong() },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(0.5.dp, Color(0xFF475569))
                        ) {
                            Text("+%5", fontSize = 11.sp, color = Color.LightGray)
                        }
                    }
                }

                // 4. Duration
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "4. Sözleşme Vadesi",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(7, 14, 30).forEach { days ->
                            val isSelected = durationDays == days
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) ThemeGold.copy(alpha = 0.2f) else Color(0xFF1E293B),
                                border = BorderStroke(1.dp, if (isSelected) ThemeGold else ThemeBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { durationDays = days }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$days Gün",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (isSelected) ThemeGold else Color.White
                                    )
                                    Text(
                                        text = if (days == 30) "Maks Vade" else "Standart",
                                        fontSize = 9.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }

                // Summary Calculation Card
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF141C2F),
                    border = BorderStroke(1.dp, ThemeBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Toplam Sözleşme Tutarı:", color = Color(0xFF94A3B8), fontSize = 12.sp)
                            Text(
                                text = "${totalContractValue} ₺",
                                color = ThemePositive,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RobotoMonoFontFamily,
                                fontSize = 13.sp
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = ThemeNeonCyan, modifier = Modifier.size(14.dp))
                                Text("Tahmini Nakliye & Sigorta:", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                            }
                            Text(
                                text = "${estimatedFreightFee} ₺",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Hedef Şehir / Fabrika:", color = Color(0xFF94A3B8), fontSize = 11.5.sp)
                            Text(
                                text = "$targetCityName • ${facility.name}",
                                color = ThemeGold,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Text("Vazgeç", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            HapticManager.performHaptic(HapticManager.HapticType.BUY_SELL)
                            val newContract = FuturesContract(
                                id = UUID.randomUUID().toString(),
                                creatorName = "Benim Holdingim",
                                creatorId = "current_user",
                                itemId = selectedProduct.id,
                                quantity = contractQuantity,
                                lockedPricePerUnit = lockedUnitPrice,
                                durationDays = durationDays,
                                cityId = targetCityName.lowercase(),
                                qualityLevel = 1,
                                createdAt = System.currentTimeMillis(),
                                isFulfilled = false
                            )

                            SmartNotificationManager.show(
                                message = "📜 ${facility.name} tesisine $contractQuantity Ton ${selectedProduct.name} vadeli kontrat teklifi iletildi!",
                                enMessage = "📜 Futures contract offer of $contractQuantity Tons ${selectedProduct.name} sent to ${facility.name}!",
                                type = NotificationType.SUCCESS
                            )

                            onSubmitContract(newContract)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1.8f)
                            .height(44.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ThemeGold)
                    ) {
                        Text(
                            text = "📜 Kontratı İmzala & Gönder",
                            color = Color(0xFF0F172A),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.broadcastSupplyTenderForSlot
import com.example.viewmodel.sellProducedConsortiumBatchDirectly

@Composable
fun ConsortiumFounderExecutivePanel(
    project: MegaProject,
    uiState: com.example.viewmodel.GameUiState,
    viewModel: GameViewModel,
    onAdvanceStage: () -> Unit,
    onStartNewBatch: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isEng = isEnglishLanguage()
    val isFinished = project.isAllStagesFinished || project.currentStage == MegaProjectStage.COMPLETED
    val isStageFinished = project.isCurrentStageFinished
    val totalSlots = project.slots.size
    val completedSlots = project.slots.count { it.isFullyDelivered }
    val openSlots = project.slots.count { it.assignedPartnerId == null }

    val channelMultiplier = project.salesChannel.priceMultiplier
    val unitPrice = (project.unitBatchPrice * channelMultiplier).toLong()
    val currentStockValue = project.warehouseStock * unitPrice
    val founderProjectedCut = (currentStockValue * 0.15).toLong()
    val supplierProjectedPool = currentStockValue - founderProjectedCut

    val infiniteTransition = rememberInfiniteTransition(label = "founderPanelShimmer")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF0A1224),
        border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(ThemeGold.copy(alpha = 0.8f), ThemeNeonCyan.copy(alpha = 0.5f))))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ================= 1. EXECUTIVE COCKPIT HEADER =================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(ThemeGold.copy(alpha = 0.35f), Color(0xFF1E293B))))
                            .border(1.5.dp, ThemeGold.copy(alpha = pulseGlow), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CurrencyText(
                                text = tr("👑 KONSORSİYUM KURUCU MASASI", "👑 FOUNDER EXECUTIVE COCKPIT"),
                                color = ThemeGold,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                        CurrencyText(
                            text = project.consortiumName,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ThemeNeonCyan.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.4f)),
                    modifier = Modifier.clickable { onOpenChat() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.Forum, contentDescription = null, tint = ThemeNeonCyan, modifier = Modifier.size(14.dp))
                        CurrencyText(tr("Telsiz", "Radio"), color = ThemeNeonCyan, fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                    }
                }
            }

            // Project Stage & Overall Assembly Progress
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF0F1A30),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UniversalProductIcon(productId = project.targetProductId, size = 20.dp)
                            CurrencyText(
                                text = project.targetProductName,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isFinished) ThemePositive.copy(alpha = 0.2f) else ThemeGold.copy(alpha = 0.15f),
                            border = BorderStroke(0.8.dp, if (isFinished) ThemePositive else ThemeGold)
                        ) {
                            CurrencyText(
                                text = project.currentStage.getTitle(isEng),
                                color = if (isFinished) ThemePositive else ThemeGold,
                                fontWeight = FontWeight.Black,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Progress Bar
                    val overallProgress = if (isFinished) 1.0f else (completedSlots.toFloat() / totalSlots.coerceAtLeast(1).toFloat())
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CurrencyText(
                                text = tr("Montaj ve Tedarik İlerlemesi", "Assembly & Supply Progress"),
                                color = Color.LightGray,
                                fontSize = 10.sp
                            )
                            CurrencyText(
                                text = "%${(overallProgress * 100).toInt()} ($completedSlots/$totalSlots)",
                                color = ThemeNeonCyan,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                fontFamily = RobotoMonoFontFamily
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1E293B))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(overallProgress)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(ThemeNeonCyan, ThemeGold)
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            // ================= 2. DIRECT-TO-MARKET BATCH SALE PANEL =================
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF131F38),
                border = BorderStroke(1.dp, if (project.warehouseStock > 0) ThemeGold.copy(alpha = 0.7f) else Color(0xFF24324D)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = ThemeGold, modifier = Modifier.size(18.dp))
                            CurrencyText(
                                text = tr("PAZARA SÜRÜM & GELİR MERKEZİ", "MARKET RELEASE & REVENUE DESK"),
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (project.warehouseStock > 0) ThemePositive.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, if (project.warehouseStock > 0) ThemePositive else Color.Gray)
                        ) {
                            CurrencyText(
                                text = "${project.warehouseStock} / ${project.warehouseCapacity} " + tr("Adet Hazır", "Ready"),
                                color = if (project.warehouseStock > 0) ThemePositive else Color.LightGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Profit breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0B1426),
                            border = BorderStroke(0.8.dp, ThemeGold.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                CurrencyText(tr("Birim Satış Fiyatı", "Unit Sale Price"), color = Color.Gray, fontSize = 9.sp)
                                CurrencyText(
                                    text = "₳${formatCredit(unitPrice)}",
                                    color = ThemeGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    fontFamily = RobotoMonoFontFamily
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0B1426),
                            border = BorderStroke(0.8.dp, ThemePositive.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                CurrencyText(tr("Kurucu Payı (%15)", "Founder Cut (15%)"), color = Color.Gray, fontSize = 9.sp)
                                CurrencyText(
                                    text = "+₳${formatCredit((unitPrice * 0.15).toLong())} / adet",
                                    color = ThemePositive,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp,
                                    fontFamily = RobotoMonoFontFamily
                                )
                            }
                        }
                    }

                    // Direct Market Action Button
                    if (project.warehouseStock > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.sellProducedConsortiumBatchDirectly(project.id, 1)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ThemeGold, contentColor = Color.Black),
                                modifier = Modifier.weight(1f).height(40.dp)
                            ) {
                                Icon(Icons.Rounded.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                CurrencyText(
                                    text = tr("1 Adet Sat (+₳${formatCredit((unitPrice * 0.15).toLong())})", "Sell 1 (+₳${formatCredit((unitPrice * 0.15).toLong())})"),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp
                                )
                            }

                            if (project.warehouseStock > 1) {
                                AppButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.sellProducedConsortiumBatchDirectly(project.id, project.warehouseStock)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ThemeNeonCyan, contentColor = Color(0xFF00222B)),
                                    modifier = Modifier.weight(1f).height(40.dp)
                                ) {
                                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    CurrencyText(
                                        text = tr("Tümünü Sat (${project.warehouseStock} Adet)", "Sell All (${project.warehouseStock})"),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF0F172A),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.05f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.HourglassEmpty, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                                CurrencyText(
                                    text = tr("Depoda stok yok. Tedarikçilerin sevkiyatı bitirmesini bekleyin veya ihale açın.", "No stock. Wait for suppliers to finish shipment or broadcast tenders."),
                                    color = Color.LightGray,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }
            }

            // ================= 3. SUPPLY NEEDS & BROADCAST TENDERS =================
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.PrecisionManufacturing, contentDescription = null, tint = ThemeNeonCyan, modifier = Modifier.size(16.dp))
                        CurrencyText(
                            text = tr("TEDARİK İHTİYAÇLARI & İHALE MASASI", "SUPPLY NEEDS & TENDER DESK"),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                    CurrencyText(
                        text = "$openSlots " + tr("Açık İhale", "Open Slots"),
                        color = if (openSlots > 0) ThemeGold else ThemePositive,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }

                project.slots.forEach { slot ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF0D1729),
                        border = BorderStroke(
                            1.dp,
                            if (slot.isFullyDelivered) ThemePositive.copy(alpha = 0.4f)
                            else if (slot.isBottleneckWarning || slot.assignedPartnerId == null) ThemeGold.copy(alpha = 0.5f)
                            else Color.White.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                                UniversalProductIcon(productId = slot.productId, size = 26.dp)
                                Column {
                                    CurrencyText(
                                        text = slot.productName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                    CurrencyText(
                                        text = "${slot.quantityDelivered} / ${slot.quantityRequired} Ton • " +
                                                (slot.assignedPartnerName ?: tr("Boş (Ortak Bekleniyor)", "Unassigned")),
                                        color = if (slot.assignedPartnerId != null) Color.LightGray else ThemeGold,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Tender broadcast or status action
                            if (slot.isFullyDelivered) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ThemePositive.copy(alpha = 0.2f),
                                    border = BorderStroke(0.8.dp, ThemePositive)
                                ) {
                                    CurrencyText(
                                        text = tr("✓ Hazır", "✓ Delivered"),
                                        color = ThemePositive,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                AppButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.broadcastSupplyTenderForSlot(project.id, slot.slotId)
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (slot.isBottleneckWarning) ThemeGold else ThemeNeonCyan.copy(alpha = 0.2f),
                                        contentColor = if (slot.isBottleneckWarning) Color.Black else ThemeNeonCyan
                                    ),
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    CurrencyText(
                                        text = if (slot.isBottleneckWarning) tr("İhale Yayında", "Tender Live") else tr("İhale Aç", "Broadcast"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ================= 4. STAGE ADVANCE / NEW BATCH COCKPIT =================
            if (!isFinished && isStageFinished) {
                AppButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAdvanceStage()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeNeonCyan, contentColor = Color(0xFF00222B)),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CurrencyText(
                        text = tr("AŞAMAYI TAMAMLA & MONTAJI BAŞLAT", "COMPLETE STAGE & START ASSEMBLY"),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    )
                }
            } else if (isFinished || project.currentStage == MegaProjectStage.STAGE_4_MASS_PRODUCTION) {
                AppButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onStartNewBatch()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ThemeGold, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Icon(Icons.Rounded.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    CurrencyText(
                        text = tr("YENİ SERİ ÜRETİM PARTİSİ BAŞLAT", "LAUNCH NEW BATCH PRODUCTION"),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

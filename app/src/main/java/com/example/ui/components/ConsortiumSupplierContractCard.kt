package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.text.style.TextAlign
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
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.claimSupplierSlotPayout
import com.example.viewmodel.joinConsortiumSlot

data class SupplierContractEntry(
    val project: MegaProject,
    val slot: ConsortiumSupplierSlot,
    val isBotConsortium: Boolean,
    val availableStock: Int,
    val hasFacility: Boolean
)

/**
 * 3 Adımlı Doğrudan Tedarikçi Konsolu:
 * 1. Açık İlan Seç & Tek Tıkla Sözleşme İmzala (Oyuncu & Bot Konsorsiyumları Tek Listede)
 * 2. Tek Tıkla Hammadde Sevk Et & Canlı Yüzdelik Loading Bar (%0 -> %100) Takibi
 * 3. Yüzdelik Bar %100 Dolduğunda Kârlı Kazancı Al & Sözleşmeyi Sonlandır
 */
@Composable
fun ConsortiumSimpleSupplierConsole(
    megaProjects: List<MegaProject>,
    uiState: com.example.viewmodel.GameUiState,
    viewModel: GameViewModel,
    focusedProject: MegaProject? = null,
    onClearFocusedProject: () -> Unit = {},
    onDeliverClick: (MegaProject, ConsortiumSupplierSlot) -> Unit = { _, _ -> },
    onNavigateToMarket: () -> Unit = {},
    onNavigateToFacilities: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val pId = uiState.playerState.player?.id ?: "local_player"
    val pName = uiState.playerState.player?.name ?: ""
    val pEmail = viewModel.onlineEmail.value
    val cleanEmail = pEmail.replace(".", "_")

    // Filter state for open contracts: 0 = Tümü, 1 = Stoğumda Olanlar, 2 = Tesisimde Üretilenler, 3 = Bot İhaleleri
    var selectedFilter by remember { mutableIntStateOf(0) }

    fun isUserSlot(slot: ConsortiumSupplierSlot): Boolean {
        if (slot.assignedPartnerId == "local_player" || slot.assignedPartnerId == pId) return true
        if (pName.isNotBlank() && slot.assignedPartnerName == pName) return true
        if (cleanEmail.isNotBlank() && slot.assignedPartnerId?.contains(cleanEmail) == true) return true
        return false
    }

    fun isBotProject(proj: MegaProject): Boolean {
        return proj.id.startsWith("bot-guild") ||
                proj.leaderPlayerId.endsWith("_leader") ||
                proj.leaderPlayerId.startsWith("BOT")
    }

    val sourceProjects = remember(megaProjects, focusedProject) {
        if (focusedProject != null) {
            megaProjects.filter { it.id == focusedProject.id }
        } else {
            megaProjects
        }
    }

    fun getProductStock(productId: String): Int {
        return uiState.inventoryState.items
            .filter {
                val baseId = ItemQuality.extractBaseProductId(it.itemId)
                baseId == productId || it.itemId == productId || it.itemId.startsWith(productId + "_")
            }
            .sumOf { it.quantity }
    }

    fun hasProductFacility(productId: String): Boolean {
        val prodObj = Product.values().find { it.id == productId }
        val targetFacId = prodObj?.facilityId ?: ""
        return uiState.businesses.any { biz ->
            biz.type == productId ||
            (targetFacId.isNotBlank() && biz.type == targetFacId) ||
            biz.type.contains(productId, ignoreCase = true) ||
            (targetFacId.isNotBlank() && biz.type.contains(targetFacId, ignoreCase = true))
        }
    }

    // Active signed contracts belonging to the player (not yet claimed/terminated)
    val myActiveContracts = remember(megaProjects, uiState.inventoryState.items, uiState.businesses, pId, pName, cleanEmail) {
        val list = mutableListOf<SupplierContractEntry>()
        for (proj in megaProjects) {
            val isBot = isBotProject(proj)
            for (slot in proj.slots) {
                if (isUserSlot(slot) && !slot.isPayoutClaimed) {
                    val stock = getProductStock(slot.productId)
                    val fac = hasProductFacility(slot.productId)
                    list.add(SupplierContractEntry(proj, slot, isBot, stock, fac))
                }
            }
        }
        // Sort so 100% ready-to-claim contracts appear first, then by highest progress
        list.sortedWith(compareByDescending<SupplierContractEntry> { it.slot.isFullyDelivered }.thenByDescending { it.slot.progressFraction })
    }

    // All open unassigned contracts across both Bot and Player consortiums
    val allOpenContracts = remember(sourceProjects, uiState.inventoryState.items, uiState.businesses) {
        val list = mutableListOf<SupplierContractEntry>()
        for (proj in sourceProjects) {
            if (proj.isAllStagesFinished) continue
            val isBot = isBotProject(proj)
            for (slot in proj.slots) {
                if (slot.assignedPartnerId == null && !slot.isFullyDelivered) {
                    val stock = getProductStock(slot.productId)
                    val fac = hasProductFacility(slot.productId)
                    list.add(SupplierContractEntry(proj, slot, isBot, stock, fac))
                }
            }
        }
        // Prioritize slots where player already has stock or facility
        list.sortedWith(
            compareByDescending<SupplierContractEntry> { it.availableStock > 0 }
                .thenByDescending { it.hasFacility }
                .thenByDescending { it.slot.isBottleneckWarning }
        )
    }

    val inStockCount = remember(allOpenContracts) { allOpenContracts.count { it.availableStock > 0 } }
    val inFacilityCount = remember(allOpenContracts) { allOpenContracts.count { it.hasFacility } }
    val botOpenCount = remember(allOpenContracts) { allOpenContracts.count { it.isBotConsortium } }

    val filteredOpenContracts = remember(allOpenContracts, selectedFilter) {
        when (selectedFilter) {
            1 -> allOpenContracts.filter { it.availableStock > 0 }
            2 -> allOpenContracts.filter { it.hasFacility }
            3 -> allOpenContracts.filter { it.isBotConsortium }
            else -> allOpenContracts
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        // ================= 3 ADIMLI SÜREÇ REHBER BARI =================
        item(key = "supplier_3step_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0B1528),
                border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SupplierStepPill(
                            stepNumber = "1",
                            title = tr("İlan Seç & İmzala", "Pick & Sign"),
                            isActive = myActiveContracts.isEmpty(),
                            activeColor = ThemeNeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        SupplierStepPill(
                            stepNumber = "2",
                            title = tr("% Bar & Sevkiyat", "% Bar & Ship"),
                            isActive = myActiveContracts.any { !it.slot.isFullyDelivered },
                            activeColor = ThemeNeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        SupplierStepPill(
                            stepNumber = "3",
                            title = tr("Kazancı Al & Bitir", "Claim & Finish"),
                            isActive = myActiveContracts.any { it.slot.isFullyDelivered },
                            activeColor = ThemeGold,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // If focused on a single consortium, show a clear filter badge with 1-tap reset
                    if (focusedProject != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ThemeGold.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.FilterAlt, contentDescription = null, tint = ThemeGold, modifier = Modifier.size(16.dp))
                                    CurrencyText(
                                        text = tr("Seçili Konsorsiyum: ", "Selected Consortium: ") + focusedProject.consortiumName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1E293B),
                                    modifier = Modifier.clickable { onClearFocusedProject() }
                                ) {
                                    CurrencyText(
                                        text = tr("Tüm İlanları Göster ✕", "Show All ✕"),
                                        color = ThemeNeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ================= BÖLÜM 1: AKTİF SÖZLEŞMELERİM (% LOADING BAR TAKİBİ) =================
        item(key = "active_contracts_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.AssignmentTurnedIn,
                        contentDescription = null,
                        tint = if (myActiveContracts.isNotEmpty()) ThemePositive else Color.Gray,
                        modifier = Modifier.size(18.dp)
                    )
                    CurrencyText(
                        text = tr("AKTİF TEDARİK SÖZLEŞMELERİM (% LOADING BAR)", "MY ACTIVE SUPPLY CONTRACTS (% LOADING BAR)"),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (myActiveContracts.isNotEmpty()) ThemePositive.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f)
                ) {
                    CurrencyText(
                        text = "${myActiveContracts.size} " + tr("Aktif", "Active"),
                        color = if (myActiveContracts.isNotEmpty()) ThemePositive else Color.LightGray,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (myActiveContracts.isEmpty()) {
            item(key = "no_active_contracts_hint") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0E182B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            CurrencyText(
                                text = tr("Şu An İmza Attığınız Aktif Bir Sözleşme Yok", "No Active Signed Contracts Right Now"),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            )
                            CurrencyText(
                                text = tr("Aşağıdaki açık konsorsiyum ilanlarından birine tıklayıp 'Sözleşme İmzala' butonuyla hemen sevkiyata başlayın.", "Pick any open consortium tender below and tap 'Sign Contract' to start shipping immediately."),
                                color = Color.LightGray,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        } else {
            items(
                items = myActiveContracts,
                key = { "active_${it.project.id}_${it.slot.slotId}" }
            ) { entry ->
                ConsortiumSupplierContractCard(
                    project = entry.project,
                    slot = entry.slot,
                    uiState = uiState,
                    viewModel = viewModel,
                    onDeliverClick = { s -> onDeliverClick(entry.project, s) },
                    onNavigateToMarket = onNavigateToMarket,
                    onNavigateToFacilities = onNavigateToFacilities
                )
            }
        }

        // ================= BÖLÜM 2: AÇIK TEDARİK SÖZLEŞME İLANLARI (BOT & OYUNCU TEK LİSTE) =================
        item(key = "open_contracts_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = ThemeGold,
                            modifier = Modifier.size(18.dp)
                        )
                        CurrencyText(
                            text = tr("AÇIK TEDARİK İHALELERİ VE SÖZLEŞMELER", "OPEN SUPPLY TENDERS & CONTRACTS"),
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                    CurrencyText(
                        text = "${filteredOpenContracts.size} " + tr("İlan", "Tenders"),
                        color = ThemeGold,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp
                    )
                }

                // Hızlı Filtre Sekmeleri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupplierFilterChip(
                        label = tr("Tümü (${allOpenContracts.size})", "All (${allOpenContracts.size})"),
                        selected = selectedFilter == 0,
                        onClick = { selectedFilter = 0 }
                    )
                    SupplierFilterChip(
                        label = tr("📦 Deponda Hazır ($inStockCount)", "📦 In Depot ($inStockCount)"),
                        selected = selectedFilter == 1,
                        onClick = { selectedFilter = 1 },
                        accentColor = ThemePositive
                    )
                    SupplierFilterChip(
                        label = tr("🏭 Tesisinde Üretilen ($inFacilityCount)", "🏭 My Facilities ($inFacilityCount)"),
                        selected = selectedFilter == 2,
                        onClick = { selectedFilter = 2 },
                        accentColor = ThemeNeonCyan
                    )
                    SupplierFilterChip(
                        label = tr("🏛️ Kurumsal İhaleler ($botOpenCount)", "🏛️ Corporate Tenders ($botOpenCount)"),
                        selected = selectedFilter == 3,
                        onClick = { selectedFilter = 3 },
                        accentColor = ThemeGold
                    )
                }
            }
        }

        if (filteredOpenContracts.isEmpty()) {
            item(key = "no_open_contracts") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0E182B),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyText(
                            text = tr("Bu filtrede açık sözleşme ilanı bulunamadı.", "No open contract tenders found in this filter."),
                            color = Color.LightGray,
                            fontSize = 11.5.sp
                        )
                        if (selectedFilter != 0) {
                            AppButton(
                                onClick = { selectedFilter = 0 },
                                colors = ButtonDefaults.buttonColors(containerColor = ThemeNeonCyan.copy(alpha = 0.2f), contentColor = ThemeNeonCyan),
                                modifier = Modifier.height(32.dp)
                            ) {
                                CurrencyText(tr("Tüm İlanları Göster", "Show All Tenders"), fontWeight = FontWeight.Bold, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        } else {
            items(
                items = filteredOpenContracts,
                key = { "open_${it.project.id}_${it.slot.slotId}" }
            ) { entry ->
                ConsortiumSupplierContractCard(
                    project = entry.project,
                    slot = entry.slot,
                    uiState = uiState,
                    viewModel = viewModel,
                    onDeliverClick = { s -> onDeliverClick(entry.project, s) },
                    onNavigateToMarket = onNavigateToMarket,
                    onNavigateToFacilities = onNavigateToFacilities
                )
            }
        }
    }
}

@Composable
private fun SupplierStepPill(
    stepNumber: String,
    title: String,
    isActive: Boolean,
    activeColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isActive) activeColor.copy(alpha = 0.18f) else Color(0xFF162238),
        border = BorderStroke(1.dp, if (isActive) activeColor else Color.White.copy(alpha = 0.08f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(if (isActive) activeColor else Color.Gray.copy(alpha = 0.3f)),
                contentAlignment = Alignment.Center
            ) {
                CurrencyText(
                    text = stepNumber,
                    color = if (isActive) Color.Black else Color.LightGray,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.5.sp
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            CurrencyText(
                text = title,
                color = if (isActive) Color.White else Color.LightGray,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SupplierFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentColor: Color = ThemeNeonCyan
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.28f) else Color(0xFF141F35),
        border = BorderStroke(1.dp, if (selected) accentColor else Color.White.copy(alpha = 0.12f))
    ) {
        CurrencyText(
            text = label,
            color = if (selected) Color.White else Color.LightGray,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Medium,
            fontSize = 10.5.sp,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

/**
 * Basitleştirilmiş, Oyunlaştırılmış Tedarikçi Sözleşme ve Yüzdelik Loading Bar Kartı
 */
@Composable
fun ConsortiumSupplierContractCard(
    project: MegaProject,
    slot: ConsortiumSupplierSlot,
    uiState: com.example.viewmodel.GameUiState,
    viewModel: GameViewModel,
    onDeliverClick: (ConsortiumSupplierSlot) -> Unit,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToFacilities: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val pId = uiState.playerState.player?.id ?: "local_player"
    val pName = uiState.playerState.player?.name ?: ""
    val cleanEmail = viewModel.onlineEmail.value.replace(".", "_")

    // Canlı 1 Saniyelik Ticker (Gerçek zamanlı nakliye ve kalite kontrol sayacı)
    var currentTimeMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTimeMs = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }

    val isMyContract = slot.assignedPartnerId == pId ||
            slot.assignedPartnerId == "local_player" ||
            (pName.isNotBlank() && slot.assignedPartnerName == pName) ||
            (cleanEmail.isNotBlank() && slot.assignedPartnerId?.contains(cleanEmail) == true)
    val isUnassigned = slot.assignedPartnerId == null
    val isSlotFinished = slot.isFullyDelivered

    val isBotConsortium = project.id.startsWith("bot-guild") ||
            project.leaderPlayerId.endsWith("_leader") ||
            project.leaderPlayerId.startsWith("BOT")

    // Canlı Aşama Durumları (Nakliye, Kalite Kontrol, Tesis Üretimi)
    val isTransitActive = slot.inTransitQuantity > 0 &&
            slot.shipmentEndTimeMs != null &&
            currentTimeMs < slot.shipmentEndTimeMs!!

    val isQcActive = slot.inTransitQuantity > 0 &&
            slot.shipmentEndTimeMs != null &&
            currentTimeMs >= slot.shipmentEndTimeMs!! &&
            slot.qcEndTimeMs != null &&
            currentTimeMs < slot.qcEndTimeMs!!

    val transitStart = slot.shipmentStartTimeMs ?: (currentTimeMs - 1000L)
    val transitEnd = slot.shipmentEndTimeMs ?: (currentTimeMs + 1000L)
    val transitTotal = (transitEnd - transitStart).coerceAtLeast(1L)
    val transitElapsed = (currentTimeMs - transitStart).coerceIn(0L, transitTotal)
    val transitFraction = (transitElapsed.toFloat() / transitTotal).coerceIn(0f, 1f)
    val transitRemainingSec = ((transitEnd - currentTimeMs) / 1000L).coerceAtLeast(0L)

    val qcStart = slot.shipmentEndTimeMs ?: (currentTimeMs - 1000L)
    val qcEnd = slot.qcEndTimeMs ?: (currentTimeMs + 1000L)
    val qcTotal = (qcEnd - qcStart).coerceAtLeast(1L)
    val qcElapsed = (currentTimeMs - qcStart).coerceIn(0L, qcTotal)
    val qcFraction = (qcElapsed.toFloat() / qcTotal).coerceIn(0f, 1f)
    val qcRemainingSec = ((qcEnd - currentTimeMs) / 1000L).coerceAtLeast(0L)

    // Depondaki tüm hammadde miktarı
    val availableInInventory = remember(uiState.inventoryState.items, slot.productId) {
        uiState.inventoryState.items
            .filter { ItemQuality.extractBaseProductId(it.itemId) == slot.productId && it.quantity > 0 }
            .sumOf { it.quantity }
    }
    val remainingRequired = (slot.quantityRequired - slot.quantityDelivered).coerceAtLeast(0)
    val quickDeliverAmount = minOf(availableInInventory, remainingRequired)

    // Tesis ve Aktif Üretim Bilgisi
    val relatedFacility = remember(uiState.businesses, slot.productId) {
        val targetFacId = Product.values().find { it.id == slot.productId }?.facilityId ?: ""
        uiState.businesses.find { biz -> biz.type == slot.productId || (targetFacId.isNotBlank() && biz.type == targetFacId) }
    }

    val activeProd = remember(uiState.inventoryState.activeProductions, slot.productId, currentTimeMs) {
        uiState.inventoryState.activeProductions.find {
            !it.isCompleted(currentTimeMs) &&
                    (ItemQuality.extractBaseProductId(it.productId) == slot.productId || it.productId == slot.productId)
        }
    }
    val isFacilityProducing = activeProd != null
    val prodFraction = activeProd?.getProgress(currentTimeMs) ?: 0f
    val prodRemainingSec = (activeProd?.getRemainingTimeMs(currentTimeMs) ?: 0L) / 1000L

    // Canlı Yüzdelik Loading Bar Hedefi ve Animasyonu
    val targetBarProgress = when {
        isSlotFinished -> 1.0f
        isQcActive -> qcFraction
        isTransitActive -> transitFraction
        isFacilityProducing && availableInInventory == 0 -> prodFraction
        else -> slot.progressFraction
    }

    val animatedProgress by animateFloatAsState(
        targetValue = targetBarProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "slotProgress"
    )
    val progressPercent = (animatedProgress * 100).toInt().coerceIn(0, 100)

    // Net Hakediş Hesabı
    val baseValue = slot.costContributionValue.coerceAtLeast(slot.quantityRequired.toLong() * 10_000L)
    val qualityMultiplier = when (slot.deliveredQualityTier) {
        5 -> 1.50f
        4 -> 1.35f
        3 -> 1.25f
        2 -> 1.15f
        else -> 1.10f
    }
    val estimatedPayout = (baseValue * qualityMultiplier).toLong() + 25_000_000L

    val infiniteTransition = rememberInfiniteTransition(label = "payoutPulse")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseGlow"
    )

    val cardBorderColor = when {
        isMyContract && isSlotFinished && !slot.isPayoutClaimed -> ThemeGold
        isMyContract && isQcActive -> Color(0xFFF59E0B)
        isMyContract && isTransitActive -> ThemeNeonCyan
        isMyContract -> ThemeNeonCyan
        isUnassigned && availableInInventory > 0 -> ThemePositive
        isUnassigned -> Color(0xFF3B82F6)
        else -> Color(0xFF334155)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = when {
            isMyContract && isSlotFinished && !slot.isPayoutClaimed -> Color(0xFF0A2E23)
            isMyContract && isQcActive -> Color(0xFF261904)
            isMyContract && isTransitActive -> Color(0xFF062338)
            isMyContract -> Color(0xFF0C1E36)
            isUnassigned -> Color(0xFF0F192D)
            else -> Color(0xFF0B1322).copy(alpha = 0.7f)
        },
        border = BorderStroke(
            width = if (isMyContract) 1.5.dp else 1.dp,
            color = cardBorderColor.copy(alpha = if (isMyContract && isSlotFinished) pulseGlow else 0.75f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ================= 1. ÜST SATIR: HAMMADDE, KONSORSİYUM ADI VE NET KAZANÇ =================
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
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF16243D))
                            .border(1.dp, cardBorderColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        UniversalProductIcon(productId = slot.productId, size = 26.dp)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyText(
                                text = "${slot.productName} • ${slot.quantityRequired} Ton",
                                color = Color.White,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (isBotConsortium) ThemeGold.copy(alpha = 0.18f) else ThemeNeonCyan.copy(alpha = 0.18f)
                            ) {
                                CurrencyText(
                                    text = if (isBotConsortium) tr("🏛️ Kurumsal", "🏛️ Corporate") else tr("👤 Özel Girişim", "👤 Private Venture"),
                                    color = if (isBotConsortium) ThemeGold else ThemeNeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.5.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            CurrencyText(
                                text = project.consortiumName,
                                color = Color.LightGray,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Garanti Kazanç Rozeti
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF14261E),
                    border = BorderStroke(1.dp, ThemePositive.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        CurrencyText(
                            text = tr("NET KAZANÇ", "NET PAYOUT"),
                            color = Color(0xFFA7F3D0),
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp
                        )
                        CurrencyText(
                            text = "+₳${formatCredit(estimatedPayout)}",
                            color = ThemePositive,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }
                }
            }

            // Konsorsiyum Kalite Standardı Rozeti
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFF111C2E),
                border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = ThemeGold, modifier = Modifier.size(13.dp))
                    CurrencyText(
                        text = tr(
                            "Kalite Standardı: ${project.qualityTier.gradeCode} Sınıfı ZORUNLU (${project.qualityTier.allowedQualityRangeTextTr})",
                            "Quality Std: ${project.qualityTier.gradeCode} Grade REQUIRED (${project.qualityTier.allowedQualityRangeTextEn})"
                        ),
                        color = Color(0xFFFCD34D),
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp
                    )
                }
            }

            // ================= 2. DURUMA GÖRE İÇERİK (AKTİF SÖZLEŞME vs AÇIK İLAN vs DİĞER ORTAK) =================
            if (isMyContract) {
                // --- OYUNCUNUN İMZALADIĞI SÖZLEŞME: BÜYÜK AŞAMALI YÜZDELİK LOADING BAR ---
                val barHeaderText = when {
                    isSlotFinished -> tr("✅ SEVKİYAT %100 TAMAMLANDI!", "✅ SHIPMENT 100% COMPLETED!")
                    isQcActive -> tr("🔬 KALİTE KONTROL SÜRECİ (${slot.inTransitQuantity} Ton)", "🔬 QUALITY CONTROL PROCESS (${slot.inTransitQuantity} Tons)")
                    isTransitActive -> tr("🚚 ŞEHİRLER ARASI NAKLİYE SEVKİYATI (${slot.inTransitQuantity} Ton)", "🚚 INTERCITY LOGISTICS TRANSIT (${slot.inTransitQuantity} Tons)")
                    isFacilityProducing && availableInInventory == 0 -> tr("⚙️ TESİS ÜRETİM SÜRECİ", "⚙️ FACILITY PRODUCTION PROCESS")
                    else -> tr("🚚 SEVKİYAT İLERLEMESİ", "🚚 SHIPMENT PROGRESS")
                }

                val barHeaderColor = when {
                    isSlotFinished -> ThemeGold
                    isQcActive -> Color(0xFFF59E0B)
                    isTransitActive -> ThemeNeonCyan
                    isFacilityProducing && availableInInventory == 0 -> Color(0xFF818CF8)
                    else -> ThemeNeonCyan
                }

                val barLabelText = when {
                    isSlotFinished -> tr("%100 DOLDU — HAKEDİŞ HAZIR!", "100% FULL — PAYOUT READY!")
                    isQcActive -> tr("🔬 KALİTE KONTROLDE (%$progressPercent • ${qcRemainingSec}s Kalan)", "🔬 IN QUALITY CONTROL (%$progressPercent • ${qcRemainingSec}s Left)")
                    isTransitActive -> tr("🚚 NAKLİYEDE SEVK EDİLİYOR (%$progressPercent • ${transitRemainingSec}s Varış)", "🚚 IN LOGISTICS TRANSIT (%$progressPercent • ${transitRemainingSec}s Arrival)")
                    isFacilityProducing && availableInInventory == 0 -> tr("⚙️ TESİSTE ÜRETİLİYOR (%$progressPercent • ${prodRemainingSec}s Kalan)", "⚙️ IN FACILITY PRODUCTION (%$progressPercent • ${prodRemainingSec}s Left)")
                    else -> "%$progressPercent (${slot.quantityDelivered} / ${slot.quantityRequired} Ton)"
                }

                val barGradient = when {
                    isSlotFinished -> listOf(Color(0xFF059669), Color(0xFF10B981), ThemeGold)
                    isQcActive -> listOf(Color(0xFFD97706), Color(0xFFF59E0B), ThemeGold)
                    isTransitActive -> listOf(Color(0xFF0284C7), ThemeNeonCyan, Color(0xFF38BDF8))
                    isFacilityProducing && availableInInventory == 0 -> listOf(Color(0xFF4F46E5), Color(0xFF818CF8), Color(0xFFC084FC))
                    else -> listOf(Color(0xFF0284C7), ThemeNeonCyan, Color(0xFF34D399))
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CurrencyText(
                            text = barHeaderText,
                            color = barHeaderColor,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.5.sp
                        )
                        CurrencyText(
                            text = "%$progressPercent  (${slot.quantityDelivered} / ${slot.quantityRequired} Ton)",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }

                    // Büyük Oyunlaştırılmış Yüzdelik Loading Bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xFF071020))
                            .border(
                                1.dp,
                                barHeaderColor.copy(alpha = 0.7f),
                                RoundedCornerShape(11.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress.coerceIn(0.03f, 1f))
                                .align(Alignment.CenterStart)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.horizontalGradient(barGradient))
                        )
                        CurrencyText(
                            text = barLabelText,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }

                    // Aşama Özel Bilgi Kartları veya İşlem Butonları
                    if (isSlotFinished && !slot.isPayoutClaimed) {
                        // ADIM 3: YÜZDELİK BAR DOLDUĞUNDA TEK TIKLA KAZANCI AL VE SÖZLEŞMEYİ SONLANDIR
                        AppButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.claimSupplierSlotPayout(project.id, slot.slotId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeGold,
                                contentColor = Color(0xFF051020)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(Icons.Rounded.Paid, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            CurrencyText(
                                text = tr(
                                    "💰 KAZANCI AL & SÖZLEŞMEYİ BİTİR (+₳${formatCredit(estimatedPayout)})",
                                    "💰 CLAIM PAYOUT & FINISH CONTRACT (+₳${formatCredit(estimatedPayout)})"
                                ),
                                fontWeight = FontWeight.Black,
                                fontSize = 11.5.sp
                            )
                        }
                    } else if (isTransitActive) {
                        // Aktif Nakliye Kartı
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF082238),
                            border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.size(24.dp),
                                    color = ThemeNeonCyan,
                                    strokeWidth = 3.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    CurrencyText(
                                        text = tr("🚚 Lojistik Filo Yolda!", "🚚 Logistics Convoy En Route!"),
                                        color = ThemeNeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    CurrencyText(
                                        text = tr(
                                            "Konsorsiyum şantiyesine varışa ${transitRemainingSec} saniye kaldı. Haritadan araçları takip edebilirsiniz.",
                                            "${transitRemainingSec} seconds until arrival at consortium site. Live tracked on map."
                                        ),
                                        color = Color.LightGray,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    } else if (isQcActive) {
                        // Aktif Kalite Kontrol Kartı
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF2B1D04),
                            border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.size(24.dp),
                                    color = Color(0xFFF59E0B),
                                    strokeWidth = 3.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    CurrencyText(
                                        text = tr("🔬 Kalite Kontrol Analizi Yapılıyor", "🔬 Quality Control Analysis In Progress"),
                                        color = Color(0xFFFCD34D),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    CurrencyText(
                                        text = tr(
                                            "Konsorsiyum laboratuvarı ${project.qualityTier.gradeCode} Sınıfı kalite standardına uygunluğu inceliyor. Onaya ${qcRemainingSec}s kaldı.",
                                            "Consortium lab verifying ${project.qualityTier.gradeCode} Grade standards. ${qcRemainingSec}s until approval."
                                        ),
                                        color = Color.LightGray,
                                        fontSize = 9.5.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // Bekleyen / Sevkiyata Hazır Durum
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = tr("📦 Depondaki Stok: ", "📦 Depot Stock: ") + "$availableInInventory Ton",
                                color = if (availableInInventory > 0) ThemePositive else Color.LightGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp
                            )
                            CurrencyText(
                                text = tr("Sözleşmeyi İptal Et", "Cancel Contract"),
                                color = Color(0xFF94A3B8),
                                fontSize = 9.5.sp,
                                modifier = Modifier.clickable {
                                    viewModel.handleIntent(GameIntent.LeaveConsortiumSlot(project.id, slot.slotId))
                                }
                            )
                        }

                        if (quickDeliverAmount > 0) {
                            val addPercent = ((quickDeliverAmount.toFloat() / slot.quantityRequired.coerceAtLeast(1)) * 100).toInt().coerceAtLeast(1)
                            AppButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeliverClick(slot)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ThemeNeonCyan,
                                    contentColor = Color(0xFF04151F)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                CurrencyText(
                                    text = tr(
                                        "🚚 TEK TIKLA SEVKİYAT BAŞLAT (+$quickDeliverAmount Ton • +%$addPercent)",
                                        "🚚 1-TAP START SHIPMENT (+$quickDeliverAmount Tons • +$addPercent%)"
                                    ),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp
                                )
                            }
                        } else {
                            // Depoda stok yoksa yardım mesajı
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF131D2D),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                CurrencyText(
                                    text = tr("📦 Deponuzda teslim edilecek hammadde bulunmuyor. Tesisinizde üreterek veya pazardan alarak sevkiyat başlatın.", "📦 No stock in depot. Produce in facility or purchase from market to start shipment."),
                                    color = Color.LightGray,
                                    fontSize = 9.5.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Tesis Üretimi & Pazar Kısayol Butonları (Her Zaman Erişilebilir)
                    if (!isSlotFinished) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigateToFacilities(slot.productId)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1E293B),
                                    contentColor = ThemeNeonCyan
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Icon(Icons.Rounded.Factory, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                CurrencyText(
                                    text = if (relatedFacility != null) {
                                        tr("🏭 Tesisimde Üret (Sv.${relatedFacility.level})", "🏭 Produce (Lv.${relatedFacility.level})")
                                    } else {
                                        tr("🏭 Tesis Kur / Üret", "🏭 Build / Produce")
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }

                            AppButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNavigateToMarket()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1E293B),
                                    contentColor = ThemeGold
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                            ) {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                CurrencyText(
                                    text = tr("🛒 Pazardan Tedarik Et", "🛒 Buy from Market"),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            } else if (isUnassigned) {
                // --- ADIM 1: AÇIK İLAN — TEK TIKLA SÖZLEŞME İMZALA VEYA ÜRET/PAZARDAN AL ---
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (availableInInventory > 0) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.joinConsortiumSlot(project.id, slot.slotId, pId, pName.ifBlank { "Tüccar" })
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = ThemePositive.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ThemePositive.copy(alpha = 0.6f))
                                ) {
                                    CurrencyText(
                                        text = tr("📦 Deponda $availableInInventory Ton Hazır!", "📦 $availableInInventory Tons Ready!"),
                                        color = Color(0xFFA7F3D0),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            } else if (relatedFacility != null) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onNavigateToFacilities(slot.productId)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    color = ThemeNeonCyan.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.6f))
                                ) {
                                    CurrencyText(
                                        text = tr("🏭 Tesisin Hazır (Sv.${relatedFacility.level})", "🏭 Facility Ready (Lv.${relatedFacility.level})"),
                                        color = ThemeNeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            } else {
                                CurrencyText(
                                    text = tr("📦 Deponda: 0 Ton", "📦 Depot: 0 Tons"),
                                    color = Color.LightGray,
                                    fontSize = 10.sp
                                )
                            }
                        }

                        AppButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.joinConsortiumSlot(project.id, slot.slotId, pId, pName.ifBlank { "Tüccar" })
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ThemeGold,
                                contentColor = Color(0xFF0A101D)
                            ),
                            modifier = Modifier.height(38.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            CurrencyText(
                                text = tr("✍️ SÖZLEŞME İMZALA", "✍️ SIGN CONTRACT"),
                                fontWeight = FontWeight.Black,
                                fontSize = 10.5.sp
                            )
                        }
                    }

                    // Direct Facility & Market Action Row for Open Contract Tender Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateToFacilities(slot.productId)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF142238),
                                contentColor = ThemeNeonCyan
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(Icons.Rounded.Factory, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            CurrencyText(
                                text = if (relatedFacility != null) tr("🏭 Tesisinde Üret", "🏭 Produce in Facility") else tr("🏭 Tesis Kur", "🏭 Build Facility"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }

                        AppButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNavigateToMarket()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF142238),
                                contentColor = ThemeGold
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                        ) {
                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            CurrencyText(
                                text = tr("🛒 Pazardan Al", "🛒 Buy from Market"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            } else {
                // Başka bir ortağın yürüttüğü sözleşme (Sade bilgi satırı)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CurrencyText(
                        text = tr("Tedarikçi: ", "Supplier: ") + (slot.assignedPartnerName ?: tr("Ortak", "Partner")),
                        color = Color.LightGray,
                        fontSize = 10.sp
                    )
                    CurrencyText(
                        text = "%$progressPercent (${slot.quantityDelivered}/${slot.quantityRequired} Ton)",
                        color = if (isSlotFinished) ThemePositive else ThemeNeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        fontFamily = RobotoMonoFontFamily
                    )
                }
            }
        }
    }
}


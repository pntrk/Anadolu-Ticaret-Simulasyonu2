package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanyManager
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNegative
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameViewModel
import kotlin.math.abs

/**
 * Görev Alanı Türü (Stage 1: Decentralized Manager Automation)
 * Bağımsız İ.K. menüsü kaldırılarak yöneticiler doğrudan ilgili operasyon kartlarının içine gömülür:
 * - FACILITY: Tesis & Üretim Otomasyonu (mgr_prod & mgr_maintenance)
 * - LOGISTICS: Depo & Lojistik Sevkiyat Otomasyonu (mgr_logistics)
 * - RD_LAB: Ar-Ge & İnovasyon Otomasyonu (mgr_rd)
 * - CONSORTIUM: Konsorsiyum & Tedarik / Hazine Otomasyonu (mgr_contracts, mgr_borsa, mgr_treasury)
 */
enum class ManagerDomainType {
    FACILITY,
    LOGISTICS,
    RD_LAB,
    CONSORTIUM
}

/**
 * Tüm `e1..e10` (Erkek) ve `k1..k10` (Kadın) yönetici portrelerini deterministik olarak eşleştirir.
 */
@DrawableRes
fun resolveContextualManagerPortrait(managerId: String, customSeedKey: String = ""): Int {
    val malePortraits = listOf(
        R.drawable.e1, R.drawable.e2, R.drawable.e3, R.drawable.e4, R.drawable.e5,
        R.drawable.e6, R.drawable.e7, R.drawable.e8, R.drawable.e9, R.drawable.e10
    )
    val femalePortraits = listOf(
        R.drawable.k1, R.drawable.k2, R.drawable.k3, R.drawable.k4, R.drawable.k5,
        R.drawable.k6, R.drawable.k7, R.drawable.k8, R.drawable.k9, R.drawable.k10
    )
    val allPortraits = malePortraits + femalePortraits

    return when (managerId) {
        "mgr_treasury" -> R.drawable.k7
        "mgr_contracts" -> R.drawable.k8
        "mgr_borsa" -> R.drawable.e2
        "mgr_logistics" -> R.drawable.k9
        "mgr_hr" -> R.drawable.k10
        "mgr_rd" -> R.drawable.e3
        "mgr_prod" -> if (customSeedKey.isNotBlank()) {
            allPortraits[abs(customSeedKey.hashCode()) % allPortraits.size]
        } else R.drawable.e5
        "mgr_maintenance" -> if (customSeedKey.isNotBlank()) {
            malePortraits[abs((customSeedKey + "_maint").hashCode()) % malePortraits.size]
        } else R.drawable.e6
        else -> {
            val hash = abs((managerId + customSeedKey).hashCode())
            allPortraits[hash % allPortraits.size]
        }
    }
}

/**
 * Kart İçinde Açılır Kompakt Yönetici Çekmecesi ("Kart içinde açılır kompakt yönetici çekmecesi")
 * Kullanıcı tercihine göre Tam Otomatik ("Tam otomatik: hammadde çekimi, bakım ve sevkiyatı kendi yapsın")
 * yetkilerini ve Elmas (💎) ile atama/yükseltme işlemlerini doğrudan ilgili kart içinde sunar.
 */
@Composable
fun ContextualManagerDrawer(
    domainType: ManagerDomainType,
    managers: List<CompanyManager>,
    playerMoney: Long,
    playerGems: Int,
    viewModel: GameViewModel? = null,
    onIntent: (GameIntent) -> Unit = { intent -> viewModel?.handleIntent(intent) },
    modifier: Modifier = Modifier,
    customContextKey: String = "",
    contextTitleOverrideTr: String? = null,
    contextTitleOverrideEn: String? = null,
    customTitleTr: String? = null,
    customTitleEn: String? = null,
    initiallyExpanded: Boolean = false
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current
    var isExpanded by remember { mutableStateOf(initiallyExpanded) }
    val resolvedTitleTr = customTitleTr ?: contextTitleOverrideTr
    val resolvedTitleEn = customTitleEn ?: contextTitleOverrideEn

    val targetManagerIds = remember(domainType) {
        when (domainType) {
            ManagerDomainType.FACILITY -> listOf("mgr_prod", "mgr_maintenance")
            ManagerDomainType.LOGISTICS -> listOf("mgr_logistics", "mgr_borsa")
            ManagerDomainType.RD_LAB -> listOf("mgr_rd")
            ManagerDomainType.CONSORTIUM -> listOf("mgr_contracts", "mgr_treasury")
        }
    }

    val domainManagers = remember(managers, targetManagerIds) {
        targetManagerIds.mapNotNull { id -> managers.find { it.id == id } }
    }
    val primaryManager = domainManagers.firstOrNull() ?: return
    val secondaryManager = domainManagers.getOrNull(1)

    val anyHiredAndActive = domainManagers.any { it.isHired && it.isActive }
    val allHiredAndActive = domainManagers.all { it.isHired && it.isActive }

    val headerTitle = when (domainType) {
        ManagerDomainType.FACILITY -> tr(
            resolvedTitleTr ?: "👔 Tesis Otomasyon & Bakım Yöneticisi",
            resolvedTitleEn ?: "👔 Facility Automation & Maintenance Director",
            isEnglish
        )
        ManagerDomainType.LOGISTICS -> tr(
            resolvedTitleTr ?: "🚚 Lojistik & Sevkiyat Otomasyon Direktörü",
            resolvedTitleEn ?: "🚚 Logistics & Freight Automation Director",
            isEnglish
        )
        ManagerDomainType.RD_LAB -> tr(
            resolvedTitleTr ?: "🔬 Baş Ar-Ge & İnovasyon Direktörü",
            resolvedTitleEn ?: "🔬 Chief R&D & Innovation Director",
            isEnglish
        )
        ManagerDomainType.CONSORTIUM -> tr(
            resolvedTitleTr ?: "🤝 Konsorsiyum Tedarik & Hazine Direktörü",
            resolvedTitleEn ?: "🤝 Consortium Supply & Treasury Director",
            isEnglish
        )
    }

    val automationCapabilities = remember(domainType, isEnglish) {
        when (domainType) {
            ManagerDomainType.FACILITY -> listOf(
                tr("✔ Otomatik Hammadde Çekimi & Kesintisiz Parti Başlatma", "✔ Auto Raw Material Pull & Continuous Batch Start", isEnglish),
                tr("✔ Önleyici Otomatik Bakım (Yıpranmayı %15 altında tutar)", "✔ Preventive Auto-Maintenance (Keeps wear below 15%)", isEnglish),
                tr("✔ +%25 4★ ve 5★ Üstün Kalite Üretim İhtimali", "✔ +25% 4★ and 5★ Premium Quality Yield Boost", isEnglish),
                tr("✔ Tesis Deposu Dolduğunda Merkez Depoya Otomatik Aktarım", "✔ Auto-Transfer to Central Warehouse When Local Depot Fills", isEnglish)
            )
            ManagerDomainType.LOGISTICS -> listOf(
                tr("✔ Tesislerden Merkez Depoya Otomatik Stok Toplama", "✔ Auto Stock Consolidation from Facilities to Central Depot", isEnglish),
                tr("✔ Kıtlık Olan İllere & İhalelere Otomatik Kârlı Sevkiyat", "✔ Auto Profitable Dispatch to Deficit Cities & Tenders", isEnglish),
                tr("✔ +%15-%75 Lojistik Navlun İndirimi & Hız Bonusu", "✔ +15%-75% Freight Cost Discount & Transit Speed Bonus", isEnglish)
            )
            ManagerDomainType.RD_LAB -> listOf(
                tr("✔ 4 Ar-Ge İstasyonunda Otomatik Sıralı Araştırma Başlatma", "✔ Auto Sequential Research Across 4 R&D Stations", isEnglish),
                tr("✔ +%20 Ar-Ge Araştırma Hızı & Kalite Kontrol Sinerjisi", "✔ +20% R&D Research Speed & Quality Control Synergy", isEnglish)
            )
            ManagerDomainType.CONSORTIUM -> listOf(
                tr("✔ Açık Konsorsiyum Kotalarına Otomatik Malzeme Sevkiyatı", "✔ Auto Material Delivery to Active Consortium Quotas", isEnglish),
                tr("✔ Eksik Girdileri Piyasadan En Uygun Fiyatla Tedarik Etme", "✔ Auto Procurement of Missing Inputs at Best Market Price", isEnglish)
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = if (anyHiredAndActive) Color(0xFF0E1D34) else Color(0xFF111827),
        border = BorderStroke(
            1.dp,
            when {
                allHiredAndActive -> Color(0xFF10B981).copy(alpha = 0.8f)
                anyHiredAndActive -> ThemeNeonCyan.copy(alpha = 0.7f)
                else -> ThemeGold.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Header Row (Always visible, clickable to expand/collapse)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isExpanded = !isExpanded
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Manager Portrait Avatar
                    val portraitRes = resolveContextualManagerPortrait(primaryManager.id, customContextKey)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = portraitRes),
                            contentDescription = primaryManager.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = headerTitle,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = if (primaryManager.isHired) {
                            "${primaryManager.name} (Lv.${primaryManager.level}) • " +
                                (if (primaryManager.purchasedWithDiamonds) "💎 " else "") +
                                (if (primaryManager.isActive) tr("Tam Otomasyon Aktif", "Full Automation Active", isEnglish)
                                else tr("İzinli (Pasif)", "Paused", isEnglish))
                        } else {
                            tr(
                                "Atanmadı • 💎 ${primaryManager.hireGemCost} Elmas ile Tam Otomasyon Başlat",
                                "Unassigned • Hire for 💎 ${primaryManager.hireGemCost} Gems for Full Automation",
                                isEnglish
                            )
                        }
                        Text(
                            text = subtitle,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                primaryManager.isHired && primaryManager.isActive -> Color(0xFF34D399)
                                primaryManager.isHired -> ThemeGold
                                else -> Color(0xFF94A3B8)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Quick Action Pill when collapsed
                    if (!primaryManager.isHired) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF6D28D9),
                            border = BorderStroke(0.8.dp, Color(0xFFA78BFA)),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIntent(GameIntent.HireManager(primaryManager.id, customContextKey))
                            }
                        ) {
                            Text(
                                text = "💎 ${primaryManager.hireGemCost} " + tr("Ata", "Hire", isEnglish),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (primaryManager.isActive) Color(0xFF065F46) else Color(0xFF334155),
                            border = BorderStroke(
                                0.8.dp,
                                if (primaryManager.isActive) Color(0xFF34D399) else Color(0xFF64748B)
                            ),
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIntent(GameIntent.ToggleManagerActive(primaryManager.id))
                            }
                        ) {
                            Text(
                                text = if (primaryManager.isActive) tr("AKTİF", "ACTIVE", isEnglish) else tr("PASİF", "PAUSED", isEnglish),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = ThemeNeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Expandable Drawer Body
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF09111E))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                    // Capabilities Checklist
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F1B2D),
                        border = BorderStroke(0.5.dp, Color(0xFF1E3A5F)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = tr(
                                    "⚡ TAM OTOMASYON YETKİLERİ (Hammadde, Bakım & Sevkiyat):",
                                    "⚡ FULL AUTOMATION AUTHORITY (Materials, Maintenance & Dispatch):",
                                    isEnglish
                                ),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeNeonCyan
                            )
                            automationCapabilities.forEach { cap ->
                                Text(
                                    text = cap,
                                    fontSize = 8.5.sp,
                                    color = if (anyHiredAndActive) Color(0xFFA7F3D0) else Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }

                    // Render each manager in this domain (e.g. Production Manager + Maintenance Engineer)
                    domainManagers.forEach { mgr ->
                        ContextualSingleManagerRow(
                            manager = mgr,
                            customContextKey = customContextKey,
                            playerMoney = playerMoney,
                            playerGems = playerGems,
                            isEnglish = isEnglish,
                            onHire = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIntent(GameIntent.HireManager(mgr.id, customContextKey))
                            },
                            onUpgrade = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onIntent(GameIntent.UpgradeManager(mgr.id))
                            },
                            onToggleActive = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIntent(GameIntent.ToggleManagerActive(mgr.id))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextualSingleManagerRow(
    manager: CompanyManager,
    customContextKey: String,
    playerMoney: Long,
    playerGems: Int,
    isEnglish: Boolean,
    onHire: () -> Unit,
    onUpgrade: () -> Unit,
    onToggleActive: () -> Unit
) {
    val portraitRes = resolveContextualManagerPortrait(manager.id, customContextKey)
    val upgradeCost = manager.dailySalary * 5L * manager.level

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF131E30),
        border = BorderStroke(
            0.8.dp,
            if (manager.isHired && manager.isActive) Color(0xFF10B981).copy(alpha = 0.5f)
            else Color(0xFF28364A)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = portraitRes),
                        contentDescription = manager.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (manager.isHired && manager.name.isNotBlank()) "${manager.name} • ${manager.title}" else manager.title,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = manager.description,
                            fontSize = 8.5.sp,
                            color = Color(0xFF94A3B8),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (manager.isHired) {
                            CurrencyText(
                                text = tr(
                                    "Seviye ${manager.level}/5 • Verim: x${"%.2f".format(manager.efficiency)} • Maaş: ₳${formatMoney(manager.dailySalary)}/gün",
                                    "Level ${manager.level}/5 • Eff: x${"%.2f".format(manager.efficiency)} • Salary: ₳${formatMoney(manager.dailySalary)}/day",
                                    isEnglish
                                ),
                                fontSize = 8.sp,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeGold
                            )
                        }
                    }
                }

                if (!manager.isHired) {
                    Button(
                        onClick = onHire,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (playerGems >= manager.hireGemCost) Color(0xFF6D28D9) else Color(0xFF334155),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 38.dp)
                    ) {
                        Text(
                            text = "💎 ${manager.hireGemCost} " + tr("Ata", "Hire", isEnglish),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily
                        )
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (manager.level < 5) {
                            OutlinedButton(
                                onClick = onUpgrade,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFF0F263C),
                                    contentColor = ThemeGold
                                ),
                                border = BorderStroke(0.8.dp, ThemeGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.heightIn(min = 36.dp)
                            ) {
                                CurrencyText(
                                    text = "⬆️ Lv.${manager.level + 1} (₳${formatMoney(upgradeCost)})",
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = RobotoMonoFontFamily,
                                    color = ThemeGold
                                )
                            }
                        }

                        Button(
                            onClick = onToggleActive,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (manager.isActive) Color(0xFF059669) else Color(0xFF475569),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Text(
                                text = if (manager.isActive) tr("Aktif", "Active", isEnglish) else tr("İzinli", "Paused", isEnglish),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Recent Automated Action Log (if available)
            val latestLog = manager.actionLogs.firstOrNull()
            if (manager.isHired && latestLog != null) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF0A121E),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CurrencyText(
                        text = "🤖 ${latestLog.description}",
                        fontSize = 8.sp,
                        fontFamily = RobotoMonoFontFamily,
                        color = Color(0xFF38BDF8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

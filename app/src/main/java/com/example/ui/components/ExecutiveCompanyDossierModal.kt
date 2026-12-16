package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GrowthPointDto
import com.example.data.XpLevelEngine
import com.example.data.cities
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNegative
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel

/**
 * Birleşik Şirket Künyesi, Finansal Bilanço ve Büyüme Dosyası Modalı (Stage 3: ExecutiveCompanyDossierModal)
 * Üst bardaki Şirket/Seviye rozetine tıklandığında açılır:
 * 1. Şirket Kimlik Kartı (Holding Adı, CEO, Merkez Üs, Seviye / 100, Kurumsal Unvan, Aktif Tesis & Yönetici sayısı)
 * 2. Finansal Özet & Varlık Dağılımı (Nakit, Mevduat, Tesis Değerlemesi, Envanter, Konsorsiyum Hisseleri, Kredi Borcu, Net Değer)
 * 3. Canlı Vektörel Büyüme Grafiği (growthHistory / WeeklyGrowthDataStore verilerine bağlı)
 * 4. Hesap & Bulut Ayarları Geçiş Butonu
 */
@Composable
fun ExecutiveCompanyDossierModal(
    viewModel: GameViewModel,
    onDismiss: () -> Unit,
    onOpenAccountSettings: () -> Unit
) {
    val isEnglish = isEnglishLanguage()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val player by viewModel.player.collectAsStateWithLifecycle()
    val businesses by viewModel.businesses.collectAsStateWithLifecycle()
    val managers by viewModel.managers.collectAsStateWithLifecycle()
    val growthHistory by viewModel.growthHistory.collectAsStateWithLifecycle()
    val isIpoActive by viewModel.isIpoActive.collectAsStateWithLifecycle()
    val publicSharePct by viewModel.publicSharePercent.collectAsStateWithLifecycle()

    val pName = player?.name?.ifBlank { "Anadolu Holding" } ?: "Anadolu Holding"
    val pLevel = player?.level ?: 1
    val pXp = (player?.xp ?: 0).toLong()
    val xpProgress = XpLevelEngine.getLevelProgress(pXp)
    val nextLevelXp = XpLevelEngine.getXpForNextLevel(pLevel)
    val rankTitle = XpLevelEngine.getLevelRankTitle(pLevel, isEnglish)
    val hqCity = cities.find { it.id == (player?.currentCity ?: "istanbul") }

    val cash = player?.money ?: 0L
    val deposit = (player?.depositBalance ?: 0L) + (player?.lockedDepositBalance ?: 0L)
    val loanDebt = player?.loanAmount ?: 0L
    val facVal = uiState.facilityValuation
    val invVal = uiState.inventoryValuation
    val conVal = uiState.consortiumValuation + uiState.consortiumDeliveredValuation
    val netWorth = uiState.netWorth
    val activeManagersCount = managers.count { it.isHired && it.isActive }
    val totalDailySalary = managers.filter { it.isHired && it.isActive }.sumOf { it.dailySalary }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0A111E),
            border = BorderStroke(1.5.dp, ThemeNeonCyan.copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Top Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ThemeGold.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ThemeGold),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.BusinessCenter,
                                    contentDescription = null,
                                    tint = ThemeGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = tr("HOLDİNG KÜNYESİ & BÜYÜME DOSYASI", "EXECUTIVE COMPANY & GROWTH DOSSIER", isEnglish),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White
                            )
                            Text(
                                text = rankTitle,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemeGold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(
                            onClick = onOpenAccountSettings,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFF132238),
                                contentColor = ThemeNeonCyan
                            ),
                            border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("Hesap & Bulut", "Account & Cloud", isEnglish),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.LightGray)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. ŞİRKET KİMLİK KARTI & 100 SEVİYE İLERLEME BARI
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF111C2E),
                        border = BorderStroke(1.dp, Color(0xFF243552)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$pName Holding A.Ş.",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "📍 ${hqCity?.countryFlag ?: "🇹🇷"} ${hqCity?.getDisplayName(isEnglish) ?: "İstanbul"} • " +
                                            if (isIpoActive) tr("BIST Kote (%$publicSharePct Halka Açık)", "BIST Listed ($publicSharePct% Public)", isEnglish)
                                            else tr("Özel Sermayeli Holding", "Privately Held Corporation", isEnglish),
                                        fontSize = 10.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ThemeGold.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ThemeGold)
                                ) {
                                    Text(
                                        text = "LV.$pLevel / ${XpLevelEngine.MAX_LEVEL}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = ThemeGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            // XP Progress Bar
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "XP: ${formatMoney(pXp)} / ${formatMoney(nextLevelXp)}",
                                        fontSize = 9.5.sp,
                                        fontFamily = RobotoMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = ThemeNeonCyan
                                    )
                                    Text(
                                        text = "%${(xpProgress * 100).toInt()} • " +
                                            tr(
                                                "Sonraki Seviye Ödülü: +₳${formatMoney(XpLevelEngine.getLevelUpRewardMoney(pLevel + 1))} & +${XpLevelEngine.getLevelUpRewardGems(pLevel + 1)}💎",
                                                "Next Level Reward: +₳${formatMoney(XpLevelEngine.getLevelUpRewardMoney(pLevel + 1))} & +${XpLevelEngine.getLevelUpRewardGems(pLevel + 1)}💎",
                                                isEnglish
                                            ),
                                        fontSize = 9.sp,
                                        color = ThemeGold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { xpProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = ThemeNeonCyan,
                                    trackColor = Color(0xFF0A101D)
                                )
                            }

                            // 4 Quick Operational Badges
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DossierMetricPill(
                                    label = tr("Tesis Sayısı", "Facilities", isEnglish),
                                    value = "${businesses.size}",
                                    color = ThemeNeonCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                DossierMetricPill(
                                    label = tr("Aktif Yönetici", "Managers", isEnglish),
                                    value = "$activeManagersCount / ${managers.size}",
                                    color = Color(0xFFA78BFA),
                                    modifier = Modifier.weight(1f)
                                )
                                DossierMetricPill(
                                    label = tr("Yönetici Maaşı", "Payroll/Day", isEnglish),
                                    value = "₳${formatMoney(totalDailySalary)}",
                                    color = ThemeGold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 2. FİNANSAL BİLANÇO & NET DEĞER TABLOSU
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF111C2E),
                        border = BorderStroke(1.dp, Color(0xFF243552)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("📊 KURUMSAL FİNANSAL BİLANÇO", "📊 CORPORATE FINANCIAL BALANCE SHEET", isEnglish),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = RobotoMonoFontFamily,
                                    color = ThemeNeonCyan
                                )
                                CurrencyText(
                                    text = "${tr("Net Değer:", "Net Worth:", isEnglish)} ₳${formatMoney(netWorth)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = RobotoMonoFontFamily,
                                    color = ThemePositive
                                )
                            }

                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

                            FinancialBalanceRow(tr("💰 Kasa Nakit Likiditesi", "💰 Liquid Vault Cash", isEnglish), cash, ThemePositive)
                            FinancialBalanceRow(tr("🏦 Banka Vadeli/Vadesiz Mevduat", "🏦 Bank Time & Sight Deposits", isEnglish), deposit, Color(0xFF38BDF8))
                            FinancialBalanceRow(tr("🏭 Sanayi Tesisleri Özsermaye Değeri", "🏭 Industrial Facilities Valuation", isEnglish), facVal, ThemeGold)
                            FinancialBalanceRow(tr("📦 Merkez & Yerel Depo Stok Değeri", "📦 Warehouse & Facility Stock Value", isEnglish), invVal, Color(0xFFC084FC))
                            FinancialBalanceRow(tr("🤝 Konsorsiyum Yatırım & Stok Payı", "🤝 Consortium Equity & Delivered Value", isEnglish), conVal, Color(0xFF34D399))
                            if (loanDebt > 0L) {
                                FinancialBalanceRow(tr("📉 Merkez Bankası Kredi Borcu", "📉 Central Bank Credit Liability", isEnglish), -loanDebt, ThemeNegative)
                            }
                        }
                    }

                    // 3. CANLI VEKTÖREL BÜYÜME GRAFİĞİ (GROWTH CHART)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF111C2E),
                        border = BorderStroke(1.dp, Color(0xFF243552)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("📈 HOLDİNG NET DEĞER & NAKİT BÜYÜME GRAFİĞİ", "📈 HOLDING NET WORTH & CASH GROWTH CHART", isEnglish),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = RobotoMonoFontFamily,
                                    color = Color.White
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("● Net Değer", fontSize = 8.5.sp, color = ThemeNeonCyan, fontWeight = FontWeight.Bold)
                                    Text("● Nakit", fontSize = 8.5.sp, color = ThemeGold, fontWeight = FontWeight.Bold)
                                }
                            }

                            ExecutiveVectorGrowthChart(
                                history = growthHistory,
                                currentNetWorth = netWorth.toDouble(),
                                currentCash = cash.toDouble(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DossierMetricPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFF0A1220),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 8.sp, color = Color(0xFF94A3B8), maxLines = 1)
            CurrencyText(
                text = value,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                fontFamily = RobotoMonoFontFamily,
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FinancialBalanceRow(
    label: String,
    amount: Long,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 10.5.sp,
            color = Color(0xFFCBD5E1)
        )
        val prefix = if (amount < 0L) "-₳" else "₳"
        CurrencyText(
            text = "$prefix${formatMoney(kotlin.math.abs(amount))}",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = RobotoMonoFontFamily,
            color = valueColor
        )
    }
}

@Composable
private fun ExecutiveVectorGrowthChart(
    history: List<GrowthPointDto>,
    currentNetWorth: Double,
    currentCash: Double,
    modifier: Modifier = Modifier
) {
    val points = remember(history, currentNetWorth, currentCash) {
        if (history.size >= 2) {
            history.takeLast(14)
        } else {
            // Seed synthetic baseline + current state so the vector chart is always informative
            listOf(
                GrowthPointDto(
                    timestampMs = System.currentTimeMillis() - 86_400_000L,
                    dayLabel = "Başlangıç",
                    netWorth = (currentNetWorth * 0.75).coerceAtLeast(100_000.0),
                    cashBalance = (currentCash * 0.80).coerceAtLeast(50_000.0),
                    totalAssets = currentNetWorth
                ),
                GrowthPointDto(
                    timestampMs = System.currentTimeMillis(),
                    dayLabel = "Bugün",
                    netWorth = currentNetWorth.coerceAtLeast(100_000.0),
                    cashBalance = currentCash.coerceAtLeast(0.0),
                    totalAssets = currentNetWorth
                )
            )
        }
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF070D19))
            .padding(10.dp)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f || points.isEmpty()) return@Canvas

        // Horizontal grid lines
        for (i in 0..3) {
            val y = h * (i / 3f)
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1f
            )
        }

        val maxVal = points.maxOf { maxOf(it.netWorth, it.cashBalance) }.coerceAtLeast(1.0)
        val minVal = (points.minOf { minOf(it.netWorth, it.cashBalance) } * 0.85).coerceAtLeast(0.0)
        val span = (maxVal - minVal).coerceAtLeast(1.0)

        val nwPath = Path()
        val nwFillPath = Path()
        val cashPath = Path()

        points.forEachIndexed { index, pt ->
            val x = if (points.size > 1) w * (index.toFloat() / (points.size - 1).toFloat()) else w / 2f
            val nwY = (h - ((pt.netWorth - minVal) / span).toFloat() * h).coerceIn(4f, h - 4f)
            val cashY = (h - ((pt.cashBalance - minVal) / span).toFloat() * h).coerceIn(4f, h - 4f)

            if (index == 0) {
                nwPath.moveTo(x, nwY)
                nwFillPath.moveTo(x, h)
                nwFillPath.lineTo(x, nwY)
                cashPath.moveTo(x, cashY)
            } else {
                nwPath.lineTo(x, nwY)
                nwFillPath.lineTo(x, nwY)
                cashPath.lineTo(x, cashY)
            }

            if (index == points.lastIndex) {
                nwFillPath.lineTo(x, h)
                nwFillPath.close()
            }
        }

        drawPath(
            path = nwFillPath,
            brush = Brush.verticalGradient(
                listOf(ThemeNeonCyan.copy(alpha = 0.28f), Color.Transparent)
            )
        )
        drawPath(
            path = nwPath,
            color = ThemeNeonCyan,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = cashPath,
            color = ThemeGold,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

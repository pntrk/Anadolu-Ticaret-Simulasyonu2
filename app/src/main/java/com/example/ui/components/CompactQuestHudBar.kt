package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.data.quest.DailyQuest
import com.example.data.quest.DailyQuestManager
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import com.example.viewmodel.GameIntent
import com.example.viewmodel.GameUiState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

/**
 * Compact Mini Quest & Prestige Strip integrated directly inside GameTopBar.
 * Displays the highest-priority active or claimable daily contract, claimable achievement badges,
 * and active urgent map tenders in a sleek single-line bar.
 */
@Composable
fun TopBarMiniQuestStrip(
    viewModel: GameViewModel,
    onNavigateRoute: (String) -> Unit,
    onOpenAchievementsModal: (initialTab: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val questState by viewModel.dailyQuestState.collectAsStateWithLifecycle()
    val claimedAchievementTiers by GamificationEngine.claimedAchievementTiers.collectAsStateWithLifecycle()
    val completedTenderIds by GamificationEngine.completedTenderIds.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val isEng = isEnglishLanguage()

    val regionalDominance = remember(uiState.businesses) {
        GamificationEngine.computeRegionalDominance(uiState.businesses)
    }
    val achievements = remember(
        uiState.playerState.player,
        uiState.businesses,
        uiState.inventoryState.items,
        regionalDominance,
        questState,
        uiState.hrState.researchLevels,
        uiState.netWorth,
        claimedAchievementTiers
    ) {
        GamificationEngine.computeAchievements(
            player = uiState.playerState.player,
            businesses = uiState.businesses,
            inventory = uiState.inventoryState.items,
            regionalDominance = regionalDominance,
            questState = questState,
            researchLevels = uiState.hrState.researchLevels,
            netWorth = uiState.netWorth,
            claimedTiers = claimedAchievementTiers
        )
    }

    val urgentTenders = remember(
        uiState.playerState.player?.level,
        uiState.inventoryState.items,
        uiState.marketState.prices,
        completedTenderIds
    ) {
        GamificationEngine.computeActiveUrgentTenders(
            playerLevel = uiState.playerState.player?.level ?: 1,
            inventory = uiState.inventoryState.items,
            marketPrices = uiState.marketState.prices,
            completedIds = completedTenderIds
        )
    }

    // Prioritize claimable quest first, otherwise highest progress uncompleted quest
    val featuredQuest: DailyQuest? = remember(questState.quests, questState.claimedQuestIdsToday) {
        questState.quests.firstOrNull {
            it.isCompleted && !it.isClaimed && !questState.claimedQuestIdsToday.contains(it.id)
        } ?: questState.quests
            .filter { !it.isClaimed && !questState.claimedQuestIdsToday.contains(it.id) }
            .maxByOrNull { it.progressFraction }
        ?: questState.quests.firstOrNull()
    }

    val claimableAchievementsCount = achievements.count { it.isClaimable }
    val activeTendersCount = urgentTenders.count { !it.isCompleted }
    val readyTendersCount = urgentTenders.count { it.canFulfillImmediately }
    val highestBadge = achievements.maxByOrNull { it.currentTier.rank }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF0B132B).copy(alpha = 0.94f),
        border = BorderStroke(
            0.9.dp,
            Brush.horizontalGradient(
                listOf(
                    ThemeGold.copy(alpha = 0.45f),
                    ThemeNeonCyan.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .testTag("topbar_mini_quest_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // LEFT: Featured Contract Progress & Quick Action
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.openDailyQuestsDialog()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val isQuestClaimable = featuredQuest != null &&
                    featuredQuest.isCompleted &&
                    !featuredQuest.isClaimed &&
                    !questState.claimedQuestIdsToday.contains(featuredQuest.id)

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isQuestClaimable) ThemePositive.copy(alpha = 0.22f) else ThemeGold.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, if (isQuestClaimable) ThemePositive else ThemeGold.copy(alpha = 0.6f))
                ) {
                    CurrencyText(
                        text = "${questState.completedQuestsCount}/5🎯",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        color = if (isQuestClaimable) ThemePositive else ThemeGold,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }

                if (featuredQuest != null) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = if (isEng) featuredQuest.titleEn else featuredQuest.title,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            CurrencyText(
                                text = "${(featuredQuest.progressFraction * 100).toInt()}%",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = if (isQuestClaimable) ThemePositive else ThemeNeonCyan
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF1E293B))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(featuredQuest.progressFraction)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        if (isQuestClaimable) ThemePositive else ThemeNeonCyan
                                    )
                            )
                        }
                    }

                    if (isQuestClaimable) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ThemePositive,
                            modifier = Modifier.clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.claimDailyQuestReward(featuredQuest)
                            }
                        ) {
                            CurrencyText(
                                text = tr("AL", "CLAIM", isEng),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF04130B),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // DIVIDER
            Box(
                modifier = Modifier
                    .height(18.dp)
                    .width(1.dp)
                    .background(Color(0xFF334155))
            )

            // MIDDLE: Urgent Map Tenders Pill
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (readyTendersCount > 0) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFF1E293B),
                border = BorderStroke(
                    0.8.dp,
                    if (readyTendersCount > 0) ThemePositive else Color(0xFFF59E0B).copy(alpha = 0.6f)
                ),
                modifier = Modifier.clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenAchievementsModal(2) // Open Urgent Tenders tab
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CurrencyText(
                        text = if (readyTendersCount > 0) "⚡$readyTendersCount" else "⚡$activeTendersCount",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        color = if (readyTendersCount > 0) ThemePositive else Color(0xFFFBBF24)
                    )
                    CurrencyText(
                        text = tr("İhale", "Tender", isEng),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE2E8F0)
                    )
                }
            }

            // RIGHT: Achievements & Regional Dominance Badge Button
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (claimableAchievementsCount > 0) ThemeGold.copy(alpha = 0.22f) else Color(0xFF1E293B),
                border = BorderStroke(
                    0.8.dp,
                    if (claimableAchievementsCount > 0) ThemeGold else ThemeNeonCyan.copy(alpha = 0.5f)
                ),
                modifier = Modifier.clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenAchievementsModal(0)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CurrencyText(
                        text = highestBadge?.badgeEmoji ?: "🏅",
                        fontSize = 10.sp
                    )
                    CurrencyText(
                        text = if (claimableAchievementsCount > 0) {
                            tr("+$claimableAchievementsCount Ödül", "+$claimableAchievementsCount Claim", isEng)
                        } else {
                            tr("Prestij", "Prestige", isEng)
                        },
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (claimableAchievementsCount > 0) ThemeGold else Color.White
                    )
                }
            }
        }
    }
}

/**
 * Compact & Expandable Quest, Achievement & Regional Dominance Card for DashboardScreen.
 */
@Composable
fun DashboardCompactQuestHubCard(
    uiState: GameUiState,
    viewModel: GameViewModel,
    onIntent: (GameIntent) -> Unit,
    onNavigateRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val questState by viewModel.dailyQuestState.collectAsStateWithLifecycle()
    val claimedAchievementTiers by GamificationEngine.claimedAchievementTiers.collectAsStateWithLifecycle()
    val completedTenderIds by GamificationEngine.completedTenderIds.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val isEng = isEnglishLanguage()

    var showDominanceModalTab by remember { mutableStateOf<Int?>(null) }

    val regionalDominance = remember(uiState.businesses) {
        GamificationEngine.computeRegionalDominance(uiState.businesses)
    }
    val activeRegionsCount = remember(regionalDominance) {
        regionalDominance.count { it.ownedHubCount > 0 }
    }
    val avgNationalDominance = remember(regionalDominance) {
        if (regionalDominance.isEmpty()) 0 else regionalDominance.sumOf { it.dominancePercent } / regionalDominance.size
    }

    val achievements = remember(
        uiState.playerState.player,
        uiState.businesses,
        uiState.inventoryState.items,
        regionalDominance,
        questState,
        uiState.hrState.researchLevels,
        uiState.netWorth,
        claimedAchievementTiers
    ) {
        GamificationEngine.computeAchievements(
            player = uiState.playerState.player,
            businesses = uiState.businesses,
            inventory = uiState.inventoryState.items,
            regionalDominance = regionalDominance,
            questState = questState,
            researchLevels = uiState.hrState.researchLevels,
            netWorth = uiState.netWorth,
            claimedTiers = claimedAchievementTiers
        )
    }

    val urgentTenders = remember(
        uiState.playerState.player?.level,
        uiState.inventoryState.items,
        uiState.marketState.prices,
        completedTenderIds
    ) {
        GamificationEngine.computeActiveUrgentTenders(
            playerLevel = uiState.playerState.player?.level ?: 1,
            inventory = uiState.inventoryState.items,
            marketPrices = uiState.marketState.prices,
            completedIds = completedTenderIds
        )
    }

    val displayQuests = remember(questState.quests, questState.claimedQuestIdsToday) {
        questState.quests
            .sortedWith(
                compareByDescending<DailyQuest> {
                    it.isCompleted && !it.isClaimed && !questState.claimedQuestIdsToday.contains(it.id)
                }.thenBy {
                    it.isClaimed || questState.claimedQuestIdsToday.contains(it.id)
                }.thenByDescending {
                    it.progressFraction
                }
            )
            .take(3)
    }

    val claimableBadgesCount = achievements.count { it.isClaimable }
    val readyTendersCount = urgentTenders.count { it.canFulfillImmediately }
    val streakBonusPct = DailyQuestManager.getStreakBonusPercent(questState.currentStreak)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A1224).copy(alpha = 0.88f)),
        border = BorderStroke(
            1.2.dp,
            Brush.horizontalGradient(
                listOf(
                    ThemeGold.copy(alpha = 0.65f),
                    ThemeNeonCyan.copy(alpha = 0.55f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dashboard_compact_quest_hub_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // HEADER ROW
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
                        color = ThemeGold.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f)),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = ThemeGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        CurrencyText(
                            text = tr("KONTRAT, HAKİMİYET & PRESTİJ MERKEZİ", "CONTRACTS, DOMINANCE & PRESTIGE HUB", isEng),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = ThemeGold
                        )
                        CurrencyText(
                            text = tr(
                                "🔥 ${questState.currentStreak} Gün Seri (+%$streakBonusPct Bonus) • ${questState.completedQuestsCount}/5 Günlük Kontrat",
                                "🔥 ${questState.currentStreak}d Streak (+$streakBonusPct% Bonus) • ${questState.completedQuestsCount}/5 Daily Contracts",
                                isEng
                            ),
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ThemeNeonCyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        viewModel.openDailyQuestsDialog()
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CurrencyText(
                            text = tr("Tümü (${questState.completedQuestsCount}/5)", "All (${questState.completedQuestsCount}/5)", isEng),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = ThemeNeonCyan
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = ThemeNeonCyan,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            // 3 GAMIFIED PILL METRICS (REGIONAL DOMINANCE | URGENT TENDERS | ACHIEVEMENT BADGES)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Regional Dominance Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF111C35),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDominanceModalTab = 1
                        }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = tr("👑 Hakimiyet", "👑 Dominance", isEng),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF93C5FD)
                            )
                            CurrencyText(
                                text = "$activeRegionsCount/7",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        CurrencyText(
                            text = tr("Ulusal Etki: %$avgNationalDominance", "National: %$avgNationalDominance", isEng),
                            fontSize = 9.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                // 2. Urgent Map Tenders Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF111C35),
                    border = BorderStroke(
                        1.dp,
                        if (readyTendersCount > 0) ThemePositive else Color(0xFFF59E0B).copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDominanceModalTab = 2
                        }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = tr("⚡ Acil İhale", "⚡ Tenders", isEng),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (readyTendersCount > 0) ThemePositive else Color(0xFFFBBF24)
                            )
                            CurrencyText(
                                text = "${urgentTenders.count { !it.isCompleted }}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        CurrencyText(
                            text = if (readyTendersCount > 0) {
                                tr("$readyTendersCount Teslime Hazır!", "$readyTendersCount Ready!", isEng)
                            } else {
                                tr("+%65 İhale Primi", "+65% Tender Bonus", isEng)
                            },
                            fontSize = 9.sp,
                            color = if (readyTendersCount > 0) ThemePositive else Color(0xFFCBD5E1)
                        )
                    }
                }

                // 3. Achievement Badges Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF111C35),
                    border = BorderStroke(
                        1.dp,
                        if (claimableBadgesCount > 0) ThemeGold else Color(0xFFA855F7).copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showDominanceModalTab = 0
                        }
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = tr("🏅 Başarımlar", "🏅 Badges", isEng),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (claimableBadgesCount > 0) ThemeGold else Color(0xFFD8B4FE)
                            )
                            CurrencyText(
                                text = "${achievements.count { it.currentTier != AchievementTier.LOCKED }}/${achievements.size}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        CurrencyText(
                            text = if (claimableBadgesCount > 0) {
                                tr("$claimableBadgesCount Ödül Hazır!", "$claimableBadgesCount Claimable!", isEng)
                            } else {
                                tr("Unvan & Rozetler", "Titles & Badges", isEng)
                            },
                            fontSize = 9.sp,
                            color = if (claimableBadgesCount > 0) ThemeGold else Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            // COMPACT ACTIVE QUEST ROWS
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                displayQuests.forEach { quest ->
                    val isClaimed = quest.isClaimed || questState.claimedQuestIdsToday.contains(quest.id)
                    val isClaimable = quest.isCompleted && !isClaimed

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isClaimable) Color(0xFF062C1E) else Color(0xFF0F172A),
                        border = BorderStroke(
                            0.9.dp,
                            when {
                                isClaimable -> ThemePositive
                                isClaimed -> Color(0xFF334155)
                                else -> Color(0xFF1E293B)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CurrencyText(
                                        text = if (isEng) quest.titleEn else quest.title,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isClaimed) Color(0xFF64748B) else Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    CurrencyText(
                                        text = "+${formatCredit(quest.rewardMoney)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = ThemeGold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(4.5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF1E293B))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(quest.progressFraction)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    when {
                                                        isClaimed -> Color(0xFF475569)
                                                        isClaimable -> ThemePositive
                                                        else -> ThemeNeonCyan
                                                    }
                                                )
                                        )
                                    }
                                    CurrencyText(
                                        text = "${quest.currentProgress}/${quest.targetAmount}",
                                        fontSize = 9.sp,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }

                            when {
                                isClaimable -> {
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.claimDailyQuestReward(quest)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ThemePositive),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        CurrencyText(
                                            text = tr("Tahsil Et", "Claim", isEng),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF04130B)
                                        )
                                    }
                                }
                                isClaimed -> {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = ThemePositive.copy(alpha = 0.65f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                else -> {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNavigateRoute(quest.targetRoute)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        CurrencyText(
                                            text = tr("Git", "Go", isEng),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ThemeNeonCyan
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

    showDominanceModalTab?.let { initialTab ->
        AchievementsAndDominanceModal(
            initialTab = initialTab,
            uiState = uiState,
            onIntent = onIntent,
            onNavigateRoute = { route ->
                showDominanceModalTab = null
                onNavigateRoute(route)
            },
            onDismiss = { showDominanceModalTab = null }
        )
    }
}

/**
 * Full Gamified Modal with 3 Tabs:
 * 0 -> Başarım Rozetleri & Unvanlar (Achievements & Prestige Titles)
 * 1 -> 7 Bölge Ticaret Hakimiyeti (Regional Trade Dominance & Passive Bonuses)
 * 2 -> Harita Acil İhaleleri (Urgent Map Tenders with 1-Tap Fulfill or Go To Production)
 */
@Composable
fun AchievementsAndDominanceModal(
    initialTab: Int = 0,
    uiState: GameUiState,
    onIntent: (GameIntent) -> Unit,
    onNavigateRoute: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val claimedAchievementTiers by GamificationEngine.claimedAchievementTiers.collectAsStateWithLifecycle()
    val completedTenderIds by GamificationEngine.completedTenderIds.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val isEng = isEnglishLanguage()
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    val regionalDominance = remember(uiState.businesses) {
        GamificationEngine.computeRegionalDominance(uiState.businesses)
    }
    val achievements = remember(
        uiState.playerState.player,
        uiState.businesses,
        uiState.inventoryState.items,
        regionalDominance,
        uiState.hrState.researchLevels,
        uiState.netWorth,
        claimedAchievementTiers
    ) {
        GamificationEngine.computeAchievements(
            player = uiState.playerState.player,
            businesses = uiState.businesses,
            inventory = uiState.inventoryState.items,
            regionalDominance = regionalDominance,
            questState = com.example.data.quest.DailyQuestState(),
            researchLevels = uiState.hrState.researchLevels,
            netWorth = uiState.netWorth,
            claimedTiers = claimedAchievementTiers
        )
    }
    val urgentTenders = remember(
        uiState.playerState.player?.level,
        uiState.inventoryState.items,
        uiState.marketState.prices,
        completedTenderIds
    ) {
        GamificationEngine.computeActiveUrgentTenders(
            playerLevel = uiState.playerState.player?.level ?: 1,
            inventory = uiState.inventoryState.items,
            marketPrices = uiState.marketState.prices,
            completedIds = completedTenderIds
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD9060B16))
                .padding(horizontal = 14.dp, vertical = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.92f),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(ThemeGold, ThemeNeonCyan))
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // MODAL HEADER
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CurrencyText(
                                text = tr("PRESTİJ, HAKİMİYET & İHALE MERKEZİ", "PRESTIGE, DOMINANCE & TENDER HUB", isEng),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = ThemeGold
                            )
                            CurrencyText(
                                text = tr(
                                    "Unvan rozetlerini topla, 7 bölgede hakimiyet kur ve acil ihaleleri tamamla",
                                    "Unlock prestige badges, dominate 7 regions, and fulfill urgent tenders",
                                    isEng
                                ),
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 3-TAB BAR
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF090F1E), RoundedCornerShape(12.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val tabs = listOf(
                            tr("🏅 Başarımlar", "🏅 Badges", isEng),
                            tr("👑 7 Bölge", "👑 7 Regions", isEng),
                            tr("⚡ Acil İhaleler", "⚡ Tenders", isEng)
                        )
                        tabs.forEachIndexed { idx, title ->
                            val isSelected = selectedTab == idx
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (isSelected) ThemeGold.copy(alpha = 0.22f) else Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) ThemeGold else Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTab = idx
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CurrencyText(
                                        text = title,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Medium,
                                        color = if (isSelected) ThemeGold else Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // TAB CONTENT
                    when (selectedTab) {
                        0 -> {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(achievements, key = { it.id }) { badge ->
                                    val tierColor = Color(badge.currentTier.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF162038),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (badge.isClaimable) ThemePositive else tierColor.copy(alpha = 0.55f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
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
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = tierColor.copy(alpha = 0.18f),
                                                        border = BorderStroke(1.dp, tierColor),
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            CurrencyText(text = badge.badgeEmoji, fontSize = 18.sp)
                                                        }
                                                    }
                                                    Column {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            CurrencyText(
                                                                text = if (isEng) badge.titleEn else badge.titleTr,
                                                                fontSize = 13.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = Color.White
                                                            )
                                                            Surface(
                                                                shape = RoundedCornerShape(5.dp),
                                                                color = tierColor.copy(alpha = 0.2f),
                                                                border = BorderStroke(0.8.dp, tierColor)
                                                            ) {
                                                                CurrencyText(
                                                                    text = if (isEng) badge.currentTier.labelEn else badge.currentTier.labelTr,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = tierColor,
                                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                                )
                                                            }
                                                        }
                                                        CurrencyText(
                                                            text = if (isEng) badge.descriptionEn else badge.descriptionTr,
                                                            fontSize = 10.5.sp,
                                                            color = Color(0xFF94A3B8)
                                                        )
                                                        CurrencyText(
                                                            text = tr(
                                                                "Unvan: ${badge.prestigeTitleTr}",
                                                                "Title: ${badge.prestigeTitleEn}",
                                                                isEng
                                                            ),
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = ThemeNeonCyan
                                                        )
                                                    }
                                                }

                                                if (badge.isClaimable) {
                                                    Button(
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            onIntent(GameIntent.ClaimAchievementReward(badge.id))
                                                        },
                                                        colors = ButtonDefaults.buttonColors(containerColor = ThemePositive),
                                                        shape = RoundedCornerShape(10.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                            CurrencyText(
                                                                text = tr("ÖDÜLÜ AL", "CLAIM", isEng),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = Color(0xFF04130B)
                                                            )
                                                            CurrencyText(
                                                                text = "+${formatCredit(badge.rewardMoney)} +${badge.rewardGems}💎",
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF04130B)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(6.dp)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(Color(0xFF0B132B))
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(badge.progressFraction)
                                                            .fillMaxHeight()
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(tierColor)
                                                    )
                                                }
                                                CurrencyText(
                                                    text = "${badge.currentValue}/${badge.nextTargetValue}",
                                                    fontSize = 10.sp,
                                                    fontFamily = RobotoMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFCBD5E1)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(regionalDominance, key = { it.region.id }) { dom ->
                                    val regColor = Color(dom.region.primaryColorHex)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF162038),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (dom.isDominant) ThemeGold else regColor.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CurrencyText(
                                                            text = if (isEng) dom.region.nameEn else dom.region.nameTr,
                                                            fontSize = 13.5.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White
                                                        )
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = regColor.copy(alpha = 0.2f),
                                                            border = BorderStroke(0.8.dp, regColor)
                                                        ) {
                                                            CurrencyText(
                                                                text = "%${dom.dominancePercent}",
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Black,
                                                                fontFamily = RobotoMonoFontFamily,
                                                                color = regColor,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    CurrencyText(
                                                        text = if (isEng) dom.region.badgeTitleEn else dom.region.badgeTitleTr,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (dom.isDominant) ThemeGold else Color(0xFF94A3B8)
                                                    )
                                                    CurrencyText(
                                                        text = if (isEng) dom.region.bonusDescEn else dom.region.bonusDescTr,
                                                        fontSize = 10.sp,
                                                        color = ThemePositive
                                                    )
                                                }

                                                OutlinedButton(
                                                    onClick = {
                                                        onNavigateRoute("map")
                                                    },
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, regColor),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                                ) {
                                                    CurrencyText(
                                                        text = tr("Harita (${dom.ownedHubCount}/${dom.totalHubCount})", "Map (${dom.ownedHubCount}/${dom.totalHubCount})", isEng),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = regColor
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFF0B132B))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth((dom.dominancePercent / 100f).coerceIn(0f, 1f))
                                                        .fillMaxHeight()
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(regColor)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(urgentTenders, key = { it.id }) { tender ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF162038),
                                        border = BorderStroke(
                                            1.2.dp,
                                            when {
                                                tender.isCompleted -> Color(0xFF334155)
                                                tender.canFulfillImmediately -> ThemePositive
                                                else -> Color(0xFFF59E0B).copy(alpha = 0.7f)
                                            }
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        CurrencyText(
                                                            text = "${tender.cityName} • ${if (isEng) tender.titleEn else tender.titleTr}",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White
                                                        )
                                                    }
                                                    Spacer(modifier = Modifier.height(2.dp))
                                                    CurrencyText(
                                                        text = tr(
                                                            "Talep: ${tender.requiredQuantity}T ${tender.productNameTr} (Stok: ${tender.availableQuantityInStock}T) • ⏳ ${tender.remainingMinutes} dk",
                                                            "Need: ${tender.requiredQuantity}T ${tender.productNameEn} (Stock: ${tender.availableQuantityInStock}T) • ⏳ ${tender.remainingMinutes}m",
                                                            isEng
                                                        ),
                                                        fontSize = 10.5.sp,
                                                        color = Color(0xFFCBD5E1)
                                                    )
                                                    CurrencyText(
                                                        text = "+${formatCredit(tender.rewardMoney)} • +${tender.rewardXp} TP • +${tender.rewardGems} 💎 (${tender.bonusMultiplierText})",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        fontFamily = RobotoMonoFontFamily,
                                                        color = ThemeGold
                                                    )
                                                }

                                                when {
                                                    tender.isCompleted -> {
                                                        Surface(
                                                            shape = RoundedCornerShape(8.dp),
                                                            color = ThemePositive.copy(alpha = 0.15f)
                                                        ) {
                                                            CurrencyText(
                                                                text = tr("Tamamlandı ✓", "Fulfilled ✓", isEng),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = ThemePositive,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                            )
                                                        }
                                                    }
                                                    tender.canFulfillImmediately -> {
                                                        Button(
                                                            onClick = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                onIntent(GameIntent.FulfillUrgentTender(tender.id))
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = ThemePositive),
                                                            shape = RoundedCornerShape(9.dp),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            CurrencyText(
                                                                text = tr("TESLİM ET", "DELIVER", isEng),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Black,
                                                                color = Color(0xFF04130B)
                                                            )
                                                        }
                                                    }
                                                    else -> {
                                                        OutlinedButton(
                                                            onClick = {
                                                                onNavigateRoute("production?productId=${tender.productId}&cityId=${tender.cityId}")
                                                            },
                                                            shape = RoundedCornerShape(9.dp),
                                                            border = BorderStroke(1.dp, ThemeNeonCyan),
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            CurrencyText(
                                                                text = tr("Üretime Git", "Produce", isEng),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = ThemeNeonCyan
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
            }
        }
    }
}

/**
 * Non-intrusive, balanced Modern Tycoon Floating Reward Pill Overlay
 * rendered at the top of MainScreen when quests, milestones, tenders, or badges are claimed.
 */
@Composable
fun FloatingRewardOverlay(
    modifier: Modifier = Modifier
) {
    val events by GamificationEngine.floatingRewards.collectAsStateWithLifecycle()
    val isEng = isEnglishLanguage()

    LaunchedEffect(events) {
        if (events.isNotEmpty()) {
            val oldest = events.first()
            delay(2800L)
            GamificationEngine.dismissFloatingReward(oldest.id)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 16.dp, end = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        events.forEach { ev ->
            AnimatedVisibility(
                visible = true,
                enter = fadeIn(tween(220)) + slideInVertically(initialOffsetY = { -it / 2 }),
                exit = fadeOut(tween(220)) + slideOutVertically(targetOffsetY = { -it / 2 })
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF20B132B),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.horizontalGradient(listOf(ThemeGold, ThemePositive, ThemeNeonCyan))
                    ),
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CurrencyText(text = ev.badgeEmoji, fontSize = 14.sp)
                        CurrencyText(
                            text = if (isEng) ev.titleEn else ev.titleTr,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ev.moneyDelta > 0L) {
                            CurrencyText(
                                text = "+${formatCredit(ev.moneyDelta)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemePositive
                            )
                        }
                        if (ev.xpDelta > 0) {
                            CurrencyText(
                                text = "+${ev.xpDelta} TP",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeNeonCyan
                            )
                        }
                        if (ev.gemsDelta > 0) {
                            CurrencyText(
                                text = "+${ev.gemsDelta} 💎",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeGold
                            )
                        }
                    }
                }
            }
        }
    }
}

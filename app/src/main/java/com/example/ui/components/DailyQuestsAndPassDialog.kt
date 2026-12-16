package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.quest.DailyCompletionMilestone
import com.example.data.quest.DailyQuest
import com.example.data.quest.DailyQuestManager
import com.example.data.quest.DailyQuestState
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.tr
import com.example.viewmodel.GameViewModel

/**
 * Daily Quests & Grand Streak Chest Dialog.
 * Replaces the legacy Season Pass with a focused 5-quest daily command center,
 * consecutive streak multiplier, progressive 2/5 & 4/5 milestones, and a 5/5 Grand Streak Chest.
 */
@Composable
fun DailyQuestsAndPassDialog(
    viewModel: GameViewModel,
    onDismiss: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {}
) {
    val questState by viewModel.dailyQuestState.collectAsState()
    val player by viewModel.player.collectAsState()
    val haptic = LocalHapticFeedback.current

    val playerLevel = player?.level ?: 1
    val currentStreak = questState.currentStreak.coerceAtLeast(1)
    val streakBonusPercent = DailyQuestManager.getStreakBonusPercent(currentStreak)
    val milestones = remember(playerLevel, currentStreak) {
        DailyQuestManager.getDailyMilestones(playerLevel, currentStreak)
    }

    val completedCount = questState.completedQuestsCount
    val freeRerollsLeft = (DailyQuestManager.MAX_FREE_REROLLS_PER_DAY - questState.questRerollsUsedToday).coerceAtLeast(0)

    // Default selected milestone is the first unclaimed one, or the 5/5 Grand Chest
    var selectedMilestoneIndex by remember(questState.claimedMilestonesToday, completedCount) {
        val firstUnclaimedIdx = milestones.indexOfFirst {
            !questState.claimedMilestonesToday.contains(it.requiredCompletedCount)
        }
        mutableIntStateOf(if (firstUnclaimedIdx >= 0) firstUnclaimedIdx else milestones.lastIndex)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD90A0F1D))
                .padding(horizontal = 14.dp, vertical = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.95f)
                    .testTag("daily_quests_dialog_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(ThemeGold.copy(alpha = 0.85f), ThemeNeonCyan.copy(alpha = 0.55f)))
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // TOP HEADER: Title + Streak Multiplier Badge + Close Button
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(ThemeGold, Color(0xFFD97706))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = tr("Günlük Görevler", "Daily Quests"),
                                    tint = Color(0xFF0A0F1D),
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tr("GÜNLÜK GÖREV MERKEZİ", "DAILY QUEST CENTER"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ThemeGold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(0xFFF59E0B).copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.6f))
                                    ) {
                                        Text(
                                            text = tr(
                                                "🔥 $currentStreak Günlük Seri",
                                                "🔥 $currentStreak Day Streak"
                                            ),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ThemeGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = if (streakBonusPercent > 0) {
                                            tr("+%$streakBonusPercent Sandık Bonusu", "+$streakBonusPercent% Chest Bonus")
                                        } else {
                                            tr("Seri Çarpanı Aktif", "Streak Multiplier Active")
                                        },
                                        fontSize = 11.sp,
                                        color = ThemeNeonCyan,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_daily_quests_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = tr("Kapat", "Close"),
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // HERO MILESTONE & 5/5 GRAND CHEST TRACK CARD
                    DailyStreakAndChestHeroCard(
                        completedCount = completedCount,
                        totalQuests = questState.quests.size.coerceAtLeast(5),
                        milestones = milestones,
                        claimedMilestones = questState.claimedMilestonesToday,
                        selectedMilestoneIndex = selectedMilestoneIndex,
                        onSelectMilestone = { idx ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMilestoneIndex = idx
                        },
                        onClaimMilestone = { milestone ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.claimDailyMilestoneReward(milestone)
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // SUBHEADER: Daily Quests Count + Free Reroll Status
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("🎯 BUGÜNÜN 5 STRATEJİK GÖREVİ", "🎯 TODAY'S 5 STRATEGIC QUESTS"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Text(
                                text = if (freeRerollsLeft > 0) {
                                    tr("🔄 $freeRerollsLeft Ücretsiz Değiştirme", "🔄 $freeRerollsLeft Free Reroll")
                                } else {
                                    tr(
                                        "🔄 Değiştirme: ₳${formatCompact(DailyQuestManager.PAID_REROLL_COST)}",
                                        "🔄 Reroll: ₳${formatCompact(DailyQuestManager.PAID_REROLL_COST)}"
                                    )
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (freeRerollsLeft > 0) ThemePositive else Color(0xFF94A3B8),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // QUESTS LIST
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(questState.quests, key = { it.id }) { quest ->
                            val isClaimed = quest.isClaimed || questState.claimedQuestIdsToday.contains(quest.id)
                            DailyQuestCard(
                                quest = quest.copy(isClaimed = isClaimed),
                                isFreeRerollAvailable = freeRerollsLeft > 0,
                                onClaim = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.claimDailyQuestReward(quest)
                                },
                                onReroll = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.rerollDailyQuest(quest)
                                },
                                onNavigateToRoute = { route ->
                                    onDismiss()
                                    onNavigateToRoute(route)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyStreakAndChestHeroCard(
    completedCount: Int,
    totalQuests: Int,
    milestones: List<DailyCompletionMilestone>,
    claimedMilestones: Set<Int>,
    selectedMilestoneIndex: Int,
    onSelectMilestone: (Int) -> Unit,
    onClaimMilestone: (DailyCompletionMilestone) -> Unit
) {
    val progressTarget = (completedCount.toFloat() / totalQuests.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "daily_chest_progress"
    )

    val selectedMilestone = milestones.getOrNull(selectedMilestoneIndex) ?: milestones.last()
    val isSelectedUnlocked = completedCount >= selectedMilestone.requiredCompletedCount
    val isSelectedClaimed = claimedMilestones.contains(selectedMilestone.requiredCompletedCount)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF162032)),
        border = BorderStroke(
            1.2.dp,
            if (completedCount >= 5 && !claimedMilestones.contains(5)) {
                ThemeGold
            } else {
                Color(0xFF334155)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top status row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = ThemeGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tr("AŞAMALI TAMAMLAMA & BÜYÜK SANDIK", "PROGRESSIVE MILESTONES & GRAND CHEST"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ThemeGold
                    )
                }
                Text(
                    text = tr("$completedCount / $totalQuests Görev", "$completedCount / $totalQuests Quests"),
                    fontSize = 12.sp,
                    fontFamily = RobotoMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = if (completedCount >= totalQuests) ThemePositive else ThemeNeonCyan
                )
            }

            // Progress Bar + 3 Milestone Nodes (2/5, 4/5, 5/5)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp)),
                    color = if (completedCount >= totalQuests) ThemePositive else ThemeGold,
                    trackColor = Color(0xFF0B1220)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Spacer for start of bar
                    Spacer(modifier = Modifier.width(8.dp))

                    milestones.forEachIndexed { index, milestone ->
                        val unlocked = completedCount >= milestone.requiredCompletedCount
                        val claimed = claimedMilestones.contains(milestone.requiredCompletedCount)
                        val isSelected = selectedMilestoneIndex == index

                        val nodeBg by animateColorAsState(
                            targetValue = when {
                                claimed -> ThemePositive
                                unlocked -> ThemeGold
                                else -> Color(0xFF1E293B)
                            },
                            label = "milestone_bg_$index"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectMilestone(index) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (milestone.isGrandChest) 38.dp else 32.dp)
                                    .clip(CircleShape)
                                    .background(nodeBg)
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(
                                                Brush.radialGradient(
                                                    listOf(nodeBg, Color.White.copy(alpha = 0.25f))
                                                )
                                            )
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    claimed -> Icon(
                                        Icons.Default.Check,
                                        contentDescription = tr("Alındı", "Claimed"),
                                        tint = Color(0xFF0A0F1D),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    milestone.isGrandChest -> Icon(
                                        Icons.Default.WorkspacePremium,
                                        contentDescription = tr("Büyük Sandık", "Grand Chest"),
                                        tint = if (unlocked) Color(0xFF0A0F1D) else ThemeGold,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    else -> Text(
                                        text = "${milestone.requiredCompletedCount}/5",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (unlocked) Color(0xFF0A0F1D) else Color.White.copy(alpha = 0.75f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (milestone.isGrandChest) {
                                    tr("5/5 Sandık", "5/5 Chest")
                                } else {
                                    "${milestone.requiredCompletedCount}/5"
                                },
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                                color = when {
                                    claimed -> ThemePositive
                                    unlocked -> ThemeGold
                                    isSelected -> ThemeNeonCyan
                                    else -> Color(0xFF94A3B8)
                                }
                            )
                        }
                    }
                }
            }

            // Selected Milestone Detail & Claim Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selectedMilestone.isGrandChest) {
                    Color(0xFF1E293B)
                } else {
                    Color(0xFF0F172A).copy(alpha = 0.85f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        isSelectedClaimed -> ThemePositive.copy(alpha = 0.5f)
                        isSelectedUnlocked -> ThemeGold.copy(alpha = 0.85f)
                        else -> Color(0xFF334155)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = tr(selectedMilestone.titleTr, selectedMilestone.titleEn),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedMilestone.isGrandChest) ThemeGold else Color.White
                        )
                        Text(
                            text = tr(selectedMilestone.subtitleTr, selectedMilestone.subtitleEn),
                            fontSize = 10.sp,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CurrencyText(
                                text = "💰 +${formatCredit(selectedMilestone.baseRewardMoney)}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemeGold
                            )
                            if (selectedMilestone.bonusCommodityQuantity > 0) {
                                Text(
                                    text = tr(
                                        "📦 +${selectedMilestone.bonusCommodityQuantity}T ${selectedMilestone.bonusCommodityNameTr}",
                                        "📦 +${selectedMilestone.bonusCommodityQuantity}T ${selectedMilestone.bonusCommodityNameEn}"
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ThemeNeonCyan
                                )
                            }
                            if (selectedMilestone.rewardGems > 0) {
                                Text(
                                    text = "💎 +${selectedMilestone.rewardGems}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF38BDF8)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    when {
                        isSelectedClaimed -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ThemePositive.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, ThemePositive.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = tr("✅ Alındı", "✅ Claimed"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ThemePositive,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                        isSelectedUnlocked -> {
                            Button(
                                onClick = { onClaimMilestone(selectedMilestone) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedMilestone.isGrandChest) ThemeGold else ThemePositive
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("claim_milestone_${selectedMilestone.requiredCompletedCount}")
                            ) {
                                Text(
                                    text = if (selectedMilestone.isGrandChest) {
                                        tr("🎁 Sandığı Aç", "🎁 Open Chest")
                                    } else {
                                        tr("Ödülü Al", "Claim")
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0A0F1D)
                                )
                            }
                        }
                        else -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Text(
                                    text = tr(
                                        "🔒 ${selectedMilestone.requiredCompletedCount}/5 Görev",
                                        "🔒 ${selectedMilestone.requiredCompletedCount}/5 Quests"
                                    ),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF94A3B8),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyQuestCard(
    quest: DailyQuest,
    isFreeRerollAvailable: Boolean,
    onClaim: () -> Unit,
    onReroll: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val isCompleted = quest.isCompleted
    val isClaimed = quest.isClaimed

    val categoryColor = when (quest.categoryEn.uppercase()) {
        "EXCHANGE", "BORSA" -> Color(0xFFF59E0B)
        "TRADE" -> Color(0xFF10B981)
        "PRODUCTION" -> Color(0xFF38BDF8)
        "LOGISTICS" -> Color(0xFFA855F7)
        "R&D & INVEST" -> Color(0xFFEC4899)
        else -> ThemeNeonCyan
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isCompleted && !isClaimed && quest.targetRoute.isNotEmpty()) {
                    Modifier.clickable { onNavigateToRoute(quest.targetRoute) }
                } else Modifier
            ),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isClaimed -> Color(0xFF131D2E).copy(alpha = 0.6f)
                isCompleted -> Color(0xFF1B2D3B)
                else -> Color(0xFF1E293B)
            }
        ),
        border = BorderStroke(
            1.dp,
            when {
                isClaimed -> Color(0xFF334155)
                isCompleted -> ThemePositive.copy(alpha = 0.85f)
                else -> categoryColor.copy(alpha = 0.35f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Top Category & Difficulty Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = categoryColor.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, categoryColor.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = tr(quest.categoryTr, quest.categoryEn),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = categoryColor,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = tr(quest.difficultyTr, quest.difficultyEn),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Optional Reroll button for uncompleted quests
                if (!isCompleted && !isClaimed) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier
                            .clickable { onReroll() }
                            .testTag("reroll_${quest.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = tr("Görevi Değiştir", "Reroll Quest"),
                                tint = if (isFreeRerollAvailable) ThemePositive else Color(0xFF94A3B8),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isFreeRerollAvailable) {
                                    tr("Değiştir (Ücretsiz)", "Reroll (Free)")
                                } else {
                                    tr("Değiştir", "Reroll")
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isFreeRerollAvailable) ThemePositive else Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Icon + Title + Description
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val iconVector = when (quest.iconName) {
                    "storefront" -> Icons.Default.ShoppingCart
                    "trending_up" -> Icons.Default.ShowChart
                    "factory" -> Icons.Default.Factory
                    "local_shipping" -> Icons.Default.LocalShipping
                    "account_balance" -> Icons.Default.AccountBalance
                    "science" -> Icons.Default.Science
                    else -> Icons.Default.Verified
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCompleted) ThemePositive.copy(alpha = 0.2f)
                            else categoryColor.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = if (isCompleted) ThemePositive else categoryColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(quest.title, quest.titleEn),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = tr(quest.description, quest.descriptionEn),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr("Görev İlerlemesi", "Quest Progress"),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Text(
                        text = "${formatCompact(quest.currentProgress)} / ${formatCompact(quest.targetAmount)} (%${(quest.progressFraction * 100).toInt()})",
                        fontSize = 11.sp,
                        fontFamily = RobotoMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = if (isCompleted) ThemePositive else categoryColor
                    )
                }

                LinearProgressIndicator(
                    progress = { quest.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (isCompleted) ThemePositive else categoryColor,
                    trackColor = Color(0xFF0B1220),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Rewards & Primary CTA Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CurrencyText(
                        text = "🎁 +${formatCredit(quest.rewardMoney)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ThemeGold
                    )
                    Text(
                        text = tr("⭐ +${quest.rewardSeasonXp} Prestij TP", "⭐ +${quest.rewardSeasonXp} Prestige XP"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFA855F7)
                    )
                }

                when {
                    isClaimed -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = ThemePositive,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = tr("Alındı", "Claimed"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ThemePositive
                            )
                        }
                    }
                    isCompleted -> {
                        Button(
                            onClick = onClaim,
                            colors = ButtonDefaults.buttonColors(containerColor = ThemePositive),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("claim_${quest.id}")
                        ) {
                            Text(
                                text = tr("Ödülü Al", "Claim"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = { onNavigateToRoute(quest.targetRoute) },
                            colors = ButtonDefaults.buttonColors(containerColor = categoryColor.copy(alpha = 0.18f)),
                            border = BorderStroke(1.dp, categoryColor),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = tr("Göreve Git ➔", "Go to Quest ➔"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = categoryColor
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatCompact(value: Long): String {
    return when {
        value >= 1_000_000_000_000L -> "%.1fT".format(value / 1_000_000_000_000.0)
        value >= 1_000_000_000L -> "%.1fMr".format(value / 1_000_000_000.0)
        value >= 1_000_000L -> "%.1fM".format(value / 1_000_000.0)
        value >= 1_000L -> "%.1fB".format(value / 1_000.0)
        else -> value.toString()
    }
}

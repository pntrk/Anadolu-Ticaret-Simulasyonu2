package com.example.data.quest

import kotlinx.serialization.Serializable

/**
 * Quest Action Types for Tracking and Progress Evaluation.
 */
@Serializable
enum class QuestType {
    SELL_COMMODITY,
    BORSA_TRADE,
    FACILITY_PRODUCE,
    LOGISTICS_DELIVERY,
    BANK_DEPOSIT,
    MUSEUM_BID,
    RD_INVEST,
    DAILY_LOGIN
}

/**
 * Individual Daily Quest Model.
 */
@Serializable
data class DailyQuest(
    val id: String,
    val title: String,
    val titleEn: String,
    val description: String,
    val descriptionEn: String,
    val iconName: String,
    val targetAmount: Long,
    val currentProgress: Long = 0L,
    val rewardMoney: Long = 250_000L,
    val rewardGems: Int = 0,
    val rewardSeasonXp: Int = 120,
    val isClaimed: Boolean = false,
    val type: QuestType,
    val targetRoute: String = "home",
    val categoryTr: String = "TİCARET",
    val categoryEn: String = "TRADE",
    val difficultyTr: String = "Normal",
    val difficultyEn: String = "Standard"
) {
    val isCompleted: Boolean
        get() = currentProgress >= targetAmount

    val progressFraction: Float
        get() = if (targetAmount <= 0L) 1.0f else (currentProgress.toFloat() / targetAmount.toFloat()).coerceIn(0.0f, 1.0f)
}

/**
 * Progressive Daily Milestone & Grand Chest Model (2/5, 4/5, 5/5).
 */
@Serializable
data class DailyCompletionMilestone(
    val requiredCompletedCount: Int,
    val titleTr: String,
    val titleEn: String,
    val subtitleTr: String,
    val subtitleEn: String,
    val baseRewardMoney: Long,
    val rewardXp: Int,
    val rewardGems: Int = 0,
    val bonusCommodityId: String = "",
    val bonusCommodityNameTr: String = "",
    val bonusCommodityNameEn: String = "",
    val bonusCommodityQuantity: Int = 0,
    val isGrandChest: Boolean = false
)

/**
 * Legacy SeasonPassTier kept only for JSON deserialization backward-compatibility if needed.
 */
@Serializable
data class SeasonPassTier(
    val tierLevel: Int,
    val requiredXp: Int,
    val freeRewardName: String,
    val freeRewardNameEn: String,
    val freeRewardMoney: Long,
    val freeRewardGems: Int,
    val vipRewardName: String,
    val vipRewardNameEn: String,
    val isFreeClaimed: Boolean = false,
    val isVipClaimed: Boolean = false
)

/**
 * Consolidated State of Daily Quests, Daily Streak, and Progressive Milestone Chests.
 */
@Serializable
data class DailyQuestState(
    val quests: List<DailyQuest> = emptyList(),
    val seasonXp: Int = 0,
    val seasonLevel: Int = 1,
    val lastResetDateKey: String = "",
    val isVipPassUnlocked: Boolean = false,
    val claimedFreeTiers: Set<Int> = emptySet(),
    val claimedVipTiers: Set<Int> = emptySet(),
    val claimedQuestIdsToday: Set<String> = emptySet(),
    val currentStreak: Int = 1,
    val lastStreakDateKey: String = "",
    val claimedMilestonesToday: Set<Int> = emptySet(),
    val isGrandChestClaimedToday: Boolean = false,
    val questRerollsUsedToday: Int = 0
) {
    val completedQuestsCount: Int
        get() = quests.count { it.isCompleted || it.isClaimed || claimedQuestIdsToday.contains(it.id) }

    val claimedQuestsCount: Int
        get() = quests.count { it.isClaimed || claimedQuestIdsToday.contains(it.id) }
}

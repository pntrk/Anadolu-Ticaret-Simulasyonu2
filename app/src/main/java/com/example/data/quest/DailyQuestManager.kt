package com.example.data.quest

import com.example.data.security.TimeSecurityManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Daily Quests, Streak Multiplier & Grand Chest Domain Engine.
 * Generates 5 balanced daily objectives across Trade, Logistics, Borsa, Production, and Finance,
 * tracks consecutive daily streaks, and computes progressive 2/5, 4/5, and 5/5 Grand Chest rewards.
 */
object DailyQuestManager {

    const val MAX_FREE_REROLLS_PER_DAY = 1
    const val PAID_REROLL_COST = 250_000L

    /**
     * Returns today's unique date key (e.g. "2026-10-26") based on secure time.
     */
    fun getTodayDateKey(): String {
        val now = TimeSecurityManager.getSecureCurrentTimeMs()
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(now))
    }

    /**
     * Checks whether [previousKey] is the exact calendar day before [todayKey].
     */
    fun isYesterday(previousKey: String, todayKey: String): Boolean {
        if (previousKey.isBlank() || todayKey.isBlank() || previousKey == todayKey) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val prevDate = sdf.parse(previousKey) ?: return false
            val currDate = sdf.parse(todayKey) ?: return false
            val calPrev = Calendar.getInstance().apply { time = prevDate }
            calPrev.add(Calendar.DAY_OF_YEAR, 1)
            val calCurr = Calendar.getInstance().apply { time = currDate }
            calPrev.get(Calendar.YEAR) == calCurr.get(Calendar.YEAR) &&
                calPrev.get(Calendar.DAY_OF_YEAR) == calCurr.get(Calendar.DAY_OF_YEAR)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Computes the streak reward multiplier (1.0x up to 1.50x at 6+ days).
     */
    fun getStreakMultiplier(streakDays: Int): Float {
        val bonusSteps = (streakDays.coerceAtLeast(1) - 1).coerceAtMost(5)
        return 1.0f + (bonusSteps * 0.10f)
    }

    /**
     * Returns human-readable streak bonus percentage (e.g., 0, 10, 20, 30, 40, 50).
     */
    fun getStreakBonusPercent(streakDays: Int): Int {
        val bonusSteps = (streakDays.coerceAtLeast(1) - 1).coerceAtMost(5)
        return bonusSteps * 10
    }

    /**
     * Builds the 3 progressive daily completion milestones (2/5, 4/5, and 5/5 Grand Chest)
     * scaled by player level and active daily streak multiplier.
     */
    fun getDailyMilestones(playerLevel: Int = 1, currentStreak: Int = 1): List<DailyCompletionMilestone> {
        val lvl = playerLevel.coerceAtLeast(1)
        val levelMult = 1.0f + (lvl - 1) * 0.22f
        val streakMult = getStreakMultiplier(currentStreak)
        val combinedMult = levelMult * streakMult

        val step2Money = (450_000L * combinedMult).toLong()
        val step4Money = (950_000L * combinedMult).toLong()
        val grandChestMoney = (2_250_000L * combinedMult).toLong()

        val step4FuelTons = (150 + lvl * 25).coerceAtMost(1000)
        val grandChestSteelTons = (300 + lvl * 50).coerceAtMost(2000)

        return listOf(
            DailyCompletionMilestone(
                requiredCompletedCount = 2,
                titleTr = "2/5 İkmal Destek Paketi",
                titleEn = "2/5 Supply Support Crate",
                subtitleTr = "2 günlük görevi tamamla, ara sermaye desteğini kazan.",
                subtitleEn = "Complete 2 daily quests to claim the interim capital grant.",
                baseRewardMoney = step2Money,
                rewardXp = 150 + lvl * 10,
                rewardGems = 0,
                isGrandChest = false
            ),
            DailyCompletionMilestone(
                requiredCompletedCount = 4,
                titleTr = "4/5 Lojistik & Hazine Paketi",
                titleEn = "4/5 Logistics & Treasury Pack",
                subtitleTr = "4 görevi tamamla; nakit fon ve rafine akaryakıt ikmali al.",
                subtitleEn = "Complete 4 quests for treasury cash and refined fuel supply.",
                baseRewardMoney = step4Money,
                rewardXp = 300 + lvl * 15,
                rewardGems = 0,
                bonusCommodityId = "refined_fuel",
                bonusCommodityNameTr = "İşlenmiş Akaryakıt",
                bonusCommodityNameEn = "Refined Fuel",
                bonusCommodityQuantity = step4FuelTons,
                isGrandChest = false
            ),
            DailyCompletionMilestone(
                requiredCompletedCount = 5,
                titleTr = "5/5 BÜYÜK SERİ SANDIĞI",
                titleEn = "5/5 GRAND STREAK CHEST",
                subtitleTr = "5 görevin tamamını bitir! Seri çarpanlı büyük nakit, çelik stoku ve elmas ödülü!",
                subtitleEn = "Complete all 5 quests! Streak-boosted grand cash, steel reserves & diamonds!",
                baseRewardMoney = grandChestMoney,
                rewardXp = 600 + lvl * 25,
                rewardGems = 5,
                bonusCommodityId = "steel",
                bonusCommodityNameTr = "Çelik",
                bonusCommodityNameEn = "Steel",
                bonusCommodityQuantity = grandChestSteelTons,
                isGrandChest = true
            )
        )
    }

    /**
     * Generates a fresh balanced set of 5 dynamic daily quests for today based on the player's level
     * and date seed so each day offers fresh variety across Trade, Borsa, Production, Logistics, and Finance.
     */
    fun generateFreshDailyQuests(playerLevel: Int = 1): List<DailyQuest> {
        val lvl = playerLevel.coerceAtLeast(1)
        val todayKey = getTodayDateKey()
        val daySeed = abs(todayKey.hashCode())
        val levelMult = 1.0f + (lvl - 1) * 0.20f

        // 1. KURUMSAL / FİNANS (Instant HQ or Treasury Action)
        val financeQuest = if (daySeed % 2 == 0) {
            val loginMoney = (300_000L * levelMult).toLong()
            DailyQuest(
                id = "quest_daily_login",
                title = "Holding Merkezini Denetle & Günlük Teşviki Al",
                titleEn = "Inspect Holding HQ & Claim Daily Grant",
                description = "Şirket merkezini ziyaret ederek günlük ₳${com.example.ui.components.formatMoney(loginMoney)} operasyon teşvikini onayla.",
                descriptionEn = "Visit your company HQ to approve today's ₳${com.example.ui.components.formatMoney(loginMoney)} operational grant.",
                iconName = "login",
                targetAmount = 1L,
                currentProgress = 1L,
                rewardMoney = loginMoney,
                rewardGems = 0,
                rewardSeasonXp = 120,
                type = QuestType.DAILY_LOGIN,
                targetRoute = "home",
                categoryTr = "KURUMSAL",
                categoryEn = "CORPORATE",
                difficultyTr = "Kolay",
                difficultyEn = "Easy"
            )
        } else {
            val depositTarget = (250_000L * lvl).coerceAtLeast(250_000L).coerceAtMost(15_000_000L)
            val depositReward = (420_000L * levelMult).toLong()
            DailyQuest(
                id = "quest_bank_deposit",
                title = "Bankaya ₳${com.example.ui.components.formatMoney(depositTarget)} Vadeli Mevduat Yatır",
                titleEn = "Deposit ₳${com.example.ui.components.formatMoney(depositTarget)} into Term Deposit",
                description = "Merkez Bankası ekranından şirket fonlarını vadeli mevduata yatırarak faiz geliri başlat.",
                descriptionEn = "Deposit company funds into a bank term account to generate interest yield.",
                iconName = "account_balance",
                targetAmount = depositTarget,
                currentProgress = 0L,
                rewardMoney = depositReward,
                rewardGems = 0,
                rewardSeasonXp = 140 + lvl * 5,
                type = QuestType.BANK_DEPOSIT,
                targetRoute = "bank",
                categoryTr = "FİNANS",
                categoryEn = "FINANCE",
                difficultyTr = "Normal",
                difficultyEn = "Standard"
            )
        }

        // 2. BORSA (Exchange Trading)
        val borsaVariant = daySeed % 2
        val borsaTarget = if (borsaVariant == 0) {
            (3 + (lvl / 3)).toLong().coerceAtMost(18L)
        } else {
            (5 + (lvl / 2)).toLong().coerceAtMost(25L)
        }
        val borsaMoney = ((if (borsaVariant == 0) 480_000L else 620_000L) * levelMult).toLong()
        val borsaXp = 150 + lvl * 6
        val borsaQuest = DailyQuest(
            id = if (borsaVariant == 0) "quest_borsa_trades" else "quest_borsa_volume",
            title = if (borsaVariant == 0) {
                "Emtia Borsasında $borsaTarget Spot İşlem Gerçekleştir"
            } else {
                "Borsa Seansında $borsaTarget Aktif Alım/Satım Hamlesi Yap"
            },
            titleEn = if (borsaVariant == 0) {
                "Execute $borsaTarget Spot Trades on Borsa Exchange"
            } else {
                "Complete $borsaTarget Active Buy/Sell Moves on Borsa"
            },
            description = "Borsa ekranında fiyat dalgalanmalarını değerlendirerek $borsaTarget işlem tamamla.",
            descriptionEn = "Capitalize on price movements by completing $borsaTarget transactions on the Borsa screen.",
            iconName = "trending_up",
            targetAmount = borsaTarget,
            currentProgress = 0L,
            rewardMoney = borsaMoney,
            rewardGems = 0,
            rewardSeasonXp = borsaXp,
            type = QuestType.BORSA_TRADE,
            targetRoute = "borsa",
            categoryTr = "BORSA",
            categoryEn = "EXCHANGE",
            difficultyTr = if (borsaVariant == 0) "Normal" else "Zorlu",
            difficultyEn = if (borsaVariant == 0) "Standard" else "Hard"
        )

        // 3. TİCARET (Commodity Sales & Market Volume)
        val tradeVariant = (daySeed / 2) % 2
        val sellTarget = if (tradeVariant == 0) {
            (200L * lvl).coerceAtLeast(200L).coerceAtMost(10_000L)
        } else {
            (350L * lvl).coerceAtLeast(350L).coerceAtMost(15_000L)
        }
        val sellMoney = ((if (tradeVariant == 0) 420_000L else 580_000L) * levelMult).toLong()
        val sellXp = 140 + lvl * 6
        val tradeQuest = DailyQuest(
            id = if (tradeVariant == 0) "quest_sell_commodities" else "quest_export_volume",
            title = if (tradeVariant == 0) {
                "Pazarda veya Borsada $sellTarget Ton Emtia Satışı Yap"
            } else {
                "Ticaret Piyasasına $sellTarget Ton Ürün Arz Et"
            },
            titleEn = if (tradeVariant == 0) {
                "Sell $sellTarget Tons of Commodities in Market or Borsa"
            } else {
                "Supply $sellTarget Tons of Goods to the Trade Market"
            },
            description = "Pazar, kontratlar veya Borsa üzerinden toplam $sellTarget ton ürün satışı gerçekleştir.",
            descriptionEn = "Achieve $sellTarget tons of total commodity sales via Market, contracts, or Borsa.",
            iconName = "storefront",
            targetAmount = sellTarget,
            currentProgress = 0L,
            rewardMoney = sellMoney,
            rewardGems = 0,
            rewardSeasonXp = sellXp,
            type = QuestType.SELL_COMMODITY,
            targetRoute = "market",
            categoryTr = "TİCARET",
            categoryEn = "TRADE",
            difficultyTr = if (tradeVariant == 0) "Normal" else "Zorlu",
            difficultyEn = if (tradeVariant == 0) "Standard" else "Hard"
        )

        // 4. ÜRETİM (Industrial Facility Production)
        val prodVariant = (daySeed / 3) % 2
        val produceTarget = if (prodVariant == 0) {
            (150L * lvl).coerceAtLeast(100L).coerceAtMost(5_000L)
        } else {
            (250L * lvl).coerceAtLeast(200L).coerceAtMost(8_000L)
        }
        val produceMoney = ((if (prodVariant == 0) 520_000L else 680_000L) * levelMult).toLong()
        val produceXp = 160 + lvl * 6
        val productionQuest = DailyQuest(
            id = if (prodVariant == 0) "quest_factory_produce" else "quest_industrial_output",
            title = if (prodVariant == 0) {
                "OSB Tesislerinde $produceTarget Birim Üretim Tamamla"
            } else {
                "Sanayi Bantlarında $produceTarget Ton Hammadde/Ürün İşle"
            },
            titleEn = if (prodVariant == 0) {
                "Produce $produceTarget Units in Industrial Facilities"
            } else {
                "Process $produceTarget Tons on Industrial Production Lines"
            },
            description = "Tesisler ekranındaki fabrika, çiftlik veya madenlerinde toplam $produceTarget birim üretim yap.",
            descriptionEn = "Complete $produceTarget total units of production across your factories, farms, or mines.",
            iconName = "factory",
            targetAmount = produceTarget,
            currentProgress = 0L,
            rewardMoney = produceMoney,
            rewardGems = 0,
            rewardSeasonXp = produceXp,
            type = QuestType.FACILITY_PRODUCE,
            targetRoute = "production",
            categoryTr = "ÜRETİM",
            categoryEn = "PRODUCTION",
            difficultyTr = if (prodVariant == 0) "Normal" else "Zorlu",
            difficultyEn = if (prodVariant == 0) "Standard" else "Hard"
        )

        // 5. LOJİSTİK (Intercity & Global Cargo Shipments)
        val logVariant = (daySeed / 5) % 2
        val deliveryTarget = if (logVariant == 0) {
            (2 + (lvl / 4)).toLong().coerceAtMost(10L)
        } else {
            (3 + (lvl / 3)).toLong().coerceAtMost(14L)
        }
        val deliveryMoney = ((if (logVariant == 0) 600_000L else 780_000L) * levelMult).toLong()
        val deliveryXp = 175 + lvl * 8
        val logisticsQuest = DailyQuest(
            id = if (logVariant == 0) "quest_logistics_deliveries" else "quest_fleet_convoy",
            title = if (logVariant == 0) {
                "$deliveryTarget Şehirlerarası Lojistik Sevkiyatı Çıkar"
            } else {
                "Lojistik Filosuyla $deliveryTarget Konvoy Teslimatı Başlat"
            },
            titleEn = if (logVariant == 0) {
                "Dispatch $deliveryTarget Intercity Cargo Shipments"
            } else {
                "Launch $deliveryTarget Fleet Convoy Deliveries"
            },
            description = "Harita veya Borsa üzerinden şehirlerarası/uluslararası $deliveryTarget sevkiyat başlat.",
            descriptionEn = "Dispatch $deliveryTarget intercity or international cargo shipments via Map or Exchange.",
            iconName = "local_shipping",
            targetAmount = deliveryTarget,
            currentProgress = 0L,
            rewardMoney = deliveryMoney,
            rewardGems = 0,
            rewardSeasonXp = deliveryXp,
            type = QuestType.LOGISTICS_DELIVERY,
            targetRoute = "map",
            categoryTr = "LOJİSTİK",
            categoryEn = "LOGISTICS",
            difficultyTr = if (logVariant == 0) "Normal" else "Uzman",
            difficultyEn = if (logVariant == 0) "Standard" else "Expert"
        )

        return listOf(
            financeQuest,
            borsaQuest,
            tradeQuest,
            productionQuest,
            logisticsQuest
        )
    }

    /**
     * Generates an alternative quest when the player uses their daily Reroll on an uncompleted quest.
     */
    fun generateReplacementQuest(
        currentQuests: List<DailyQuest>,
        questToReplace: DailyQuest,
        playerLevel: Int = 1,
        rerollCount: Int = 0
    ): DailyQuest {
        val lvl = playerLevel.coerceAtLeast(1)
        val levelMult = 1.0f + (lvl - 1) * 0.20f
        val existingTypes = currentQuests.filter { it.id != questToReplace.id }.map { it.type }.toSet()

        val candidatePool = listOf(
            DailyQuest(
                id = "quest_reroll_trade_${rerollCount}",
                title = "Serbest Piyasada ${(150L * lvl).coerceAtMost(6000L)} Ton Hızlı Satış Yap",
                titleEn = "Quick-Sell ${(150L * lvl).coerceAtMost(6000L)} Tons on the Open Market",
                description = "Pazar veya Borsa üzerinden acil emtia satışı gerçekleştirerek nakit akışı sağla.",
                descriptionEn = "Execute commodity sales on the Market or Borsa to generate immediate cash flow.",
                iconName = "storefront",
                targetAmount = (150L * lvl).coerceAtLeast(150L).coerceAtMost(6000L),
                currentProgress = 0L,
                rewardMoney = (460_000L * levelMult).toLong(),
                rewardSeasonXp = 150 + lvl * 5,
                type = QuestType.SELL_COMMODITY,
                targetRoute = "market",
                categoryTr = "TİCARET",
                categoryEn = "TRADE",
                difficultyTr = "Normal",
                difficultyEn = "Standard"
            ),
            DailyQuest(
                id = "quest_reroll_borsa_${rerollCount}",
                title = "Borsa Tahtasında ${(2 + lvl / 4).coerceAtMost(10)} Arbitraj İşlemi Yap",
                titleEn = "Execute ${(2 + lvl / 4).coerceAtMost(10)} Arbitrage Trades on Borsa",
                description = "Borsa ekranından alım veya satım emri vererek piyasa hacmine katkıda bulun.",
                descriptionEn = "Place buy or sell orders on the Borsa Exchange to capture market spread.",
                iconName = "trending_up",
                targetAmount = (2 + lvl / 4).toLong().coerceAtMost(10L),
                currentProgress = 0L,
                rewardMoney = (500_000L * levelMult).toLong(),
                rewardSeasonXp = 155 + lvl * 5,
                type = QuestType.BORSA_TRADE,
                targetRoute = "borsa",
                categoryTr = "BORSA",
                categoryEn = "EXCHANGE",
                difficultyTr = "Normal",
                difficultyEn = "Standard"
            ),
            DailyQuest(
                id = "quest_reroll_prod_${rerollCount}",
                title = "Fabrikalarda ${(120L * lvl).coerceAtMost(4000L)} Birim Ek Vardiya Üretimi",
                titleEn = "Produce ${(120L * lvl).coerceAtMost(4000L)} Extra Shift Units in Factories",
                description = "Üretim tesislerinde yeni bir üretim partisi başlat veya tamamla.",
                descriptionEn = "Start or complete a production batch across your industrial facilities.",
                iconName = "factory",
                targetAmount = (120L * lvl).coerceAtLeast(100L).coerceAtMost(4000L),
                currentProgress = 0L,
                rewardMoney = (540_000L * levelMult).toLong(),
                rewardSeasonXp = 160 + lvl * 5,
                type = QuestType.FACILITY_PRODUCE,
                targetRoute = "production",
                categoryTr = "ÜRETİM",
                categoryEn = "PRODUCTION",
                difficultyTr = "Normal",
                difficultyEn = "Standard"
            ),
            DailyQuest(
                id = "quest_reroll_logistics_${rerollCount}",
                title = "Harita Üzerinden ${(1 + lvl / 5).coerceAtMost(8)} Lojistik Rota Sevkiyatı",
                titleEn = "Dispatch ${(1 + lvl / 5).coerceAtMost(8)} Logistics Route Shipments",
                description = "Şehirlerarası veya uluslararası ticaret rotasında nakliye aracı yola çıkar.",
                descriptionEn = "Send out cargo trucks on intercity or international trade routes.",
                iconName = "local_shipping",
                targetAmount = (1 + lvl / 5).toLong().coerceAtMost(8L),
                currentProgress = 0L,
                rewardMoney = (580_000L * levelMult).toLong(),
                rewardSeasonXp = 165 + lvl * 5,
                type = QuestType.LOGISTICS_DELIVERY,
                targetRoute = "map",
                categoryTr = "LOJİSTİK",
                categoryEn = "LOGISTICS",
                difficultyTr = "Normal",
                difficultyEn = "Standard"
            ),
            DailyQuest(
                id = "quest_reroll_rd_${rerollCount}",
                title = "Ar-Ge veya Tesis Geliştirmesine Yatırım Hamlesi Yap",
                titleEn = "Complete an R&D or Facility Upgrade Investment",
                description = "Ar-Ge laboratuvarında teknoloji geliştir veya bir tesisinin seviyesini yükselt.",
                descriptionEn = "Research a technology in the R&D lab or upgrade one of your facilities.",
                iconName = "science",
                targetAmount = 1L,
                currentProgress = 0L,
                rewardMoney = (650_000L * levelMult).toLong(),
                rewardSeasonXp = 180 + lvl * 6,
                type = QuestType.RD_INVEST,
                targetRoute = "rd",
                categoryTr = "AR-GE & YATIRIM",
                categoryEn = "R&D & INVEST",
                difficultyTr = "Uzman",
                difficultyEn = "Expert"
            )
        )

        // Prefer a quest type different from the one being replaced, and ideally not duplicating existing types
        val filtered = candidatePool.filter { it.type != questToReplace.type && !existingTypes.contains(it.type) }
        val fallback = candidatePool.filter { it.type != questToReplace.type }
        val pickList = if (filtered.isNotEmpty()) filtered else fallback
        return pickList[(rerollCount + lvl) % pickList.size]
    }

    /**
     * Updates progress on quests matching the given [type].
     */
    fun updateQuestProgress(
        currentState: DailyQuestState,
        type: QuestType,
        amount: Long,
        playerLevel: Int = 1
    ): DailyQuestState {
        if (amount <= 0L) return currentState
        val todayKey = getTodayDateKey()

        val isFirstTime = currentState.quests.isEmpty()
        val activeQuests = if (isFirstTime) {
            generateFreshDailyQuests(playerLevel)
        } else {
            currentState.quests
        }

        val currentClaimedIds = currentState.claimedQuestIdsToday

        val updatedQuests = activeQuests.map { quest ->
            val isAlreadyClaimed = quest.isClaimed || currentClaimedIds.contains(quest.id)
            if (quest.type == type && !isAlreadyClaimed) {
                val newProg = (quest.currentProgress + amount).coerceAtMost(quest.targetAmount)
                quest.copy(currentProgress = newProg, isClaimed = false)
            } else {
                quest.copy(isClaimed = isAlreadyClaimed)
            }
        }

        return currentState.copy(
            quests = updatedQuests,
            lastResetDateKey = if (currentState.lastResetDateKey.isBlank()) todayKey else currentState.lastResetDateKey,
            claimedQuestIdsToday = currentClaimedIds
        )
    }

    /**
     * Computes cumulative quest mastery rank based on total earned quest XP.
     */
    fun computeSeasonLevel(totalXp: Int): Int {
        return (1 + (totalXp.coerceAtLeast(0) / 500)).coerceAtLeast(1)
    }
}

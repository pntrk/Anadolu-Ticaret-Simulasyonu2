package com.example.data

import kotlin.math.pow

/**
 * 100 Seviyeli (Level 1 -> Level 100) Üstel XP ve İlerleme Motoru.
 * Erken seviyelerde hızlı tatmin ve ödül döngüsü, orta/ileri seviyelerde derin holding gelişimi sunar.
 */
object XpLevelEngine {

    const val MAX_LEVEL = 100

    /**
     * Belirtilen seviyeye ulaşmak için gereken kümülatif toplam XP miktarını döner.
     * Level 1: 0 XP
     * Level 2: 500 XP
     * Level 5: ~4,200 XP
     * Level 10: ~22,500 XP
     * Level 20: ~135,000 XP
     * Level 50: ~1,650,000 XP
     * Level 100: ~11,500,000 XP
     */
    fun getRequiredTotalXpForLevel(level: Int): Long {
        if (level <= 1) return 0L
        val clamped = level.coerceIn(1, MAX_LEVEL)
        var total = 0L
        for (lvl in 1 until clamped) {
            total += getStepXpForNextLevel(lvl)
        }
        return total
    }

    /**
     * `level` seviyesinden `level + 1` seviyesine geçmek için gereken adım XP miktarı.
     */
    fun getStepXpForNextLevel(level: Int): Long {
        val l = level.coerceIn(1, MAX_LEVEL)
        return when {
            l < 10 -> (500.0 * l.toDouble().pow(1.38)).toLong()
            l < 30 -> (650.0 * l.toDouble().pow(1.52)).toLong()
            l < 60 -> (850.0 * l.toDouble().pow(1.62)).toLong()
            else -> (1100.0 * l.toDouble().pow(1.70)).toLong()
        }
    }

    fun calculateLevel(xp: Long): Int {
        if (xp <= 0L) return 1
        var lvl = 1
        var accumulated = 0L
        while (lvl < MAX_LEVEL) {
            val step = getStepXpForNextLevel(lvl)
            if (xp >= accumulated + step) {
                accumulated += step
                lvl++
            } else {
                break
            }
        }
        return lvl
    }

    fun getXpForCurrentLevel(level: Int): Long {
        return getRequiredTotalXpForLevel(level.coerceIn(1, MAX_LEVEL))
    }

    fun getXpForNextLevel(level: Int): Long {
        if (level >= MAX_LEVEL) return getRequiredTotalXpForLevel(MAX_LEVEL)
        return getRequiredTotalXpForLevel((level + 1).coerceIn(1, MAX_LEVEL))
    }

    fun getLevelProgress(xp: Long): Float {
        val currentLevel = calculateLevel(xp)
        if (currentLevel >= MAX_LEVEL) return 1.0f
        val currentLevelStartXp = getXpForCurrentLevel(currentLevel)
        val nextLevelStartXp = getXpForNextLevel(currentLevel)
        val neededForThisLevel = (nextLevelStartXp - currentLevelStartXp).coerceAtLeast(1L)
        val earnedInThisLevel = (xp - currentLevelStartXp).coerceAtLeast(0L)
        return (earnedInThisLevel.toFloat() / neededForThisLevel.toFloat()).coerceIn(0f, 1f)
    }

    fun getRemainingXpForNextLevel(xp: Long): Long {
        val currentLevel = calculateLevel(xp)
        if (currentLevel >= MAX_LEVEL) return 0L
        val nextLevelStartXp = getXpForNextLevel(currentLevel)
        return (nextLevelStartXp - xp).coerceAtLeast(0L)
    }

    data class LevelProgress(
        val level: Int,
        val currentLevelXp: Long,
        val targetLevelXp: Long,
        val progressFraction: Float
    )

    fun getProgress(xp: Long): LevelProgress {
        val lvl = calculateLevel(xp)
        val curStart = getXpForCurrentLevel(lvl)
        val nextStart = getXpForNextLevel(lvl)
        val needed = (nextStart - curStart).coerceAtLeast(1L)
        val earned = (xp - curStart).coerceAtLeast(0L)
        val fraction = if (lvl >= MAX_LEVEL) 1.0f else (earned.toFloat() / needed.toFloat()).coerceIn(0f, 1f)
        return LevelProgress(
            level = lvl,
            currentLevelXp = earned,
            targetLevelXp = needed,
            progressFraction = fraction
        )
    }

    /**
     * Seviye atlandığında verilen Nakit Sermaye (₳) ödülü.
     */
    fun getLevelUpRewardMoney(newLevel: Int): Long {
        val l = newLevel.coerceIn(2, MAX_LEVEL)
        val baseReward = 75_000L * l + (l.toDouble().pow(2.15) * 18_000.0).toLong()
        val milestoneMultiplier = if (l % 10 == 0) 2.5 else if (l % 5 == 0) 1.5 else 1.0
        return ((baseReward.toDouble() * milestoneMultiplier).toLong() / 1000L) * 1000L
    }

    /**
     * Seviye atlandığında verilen Elmas (💎) ödülü.
     */
    fun getLevelUpRewardGems(newLevel: Int): Int {
        val l = newLevel.coerceIn(2, MAX_LEVEL)
        return when {
            l % 25 == 0 -> 50
            l % 10 == 0 -> 25
            l % 5 == 0 -> 15
            else -> 5 + (l / 15)
        }
    }

    /**
     * Seviyeye göre kurumsal unvan (Rank Title).
     */
    fun getLevelRankTitle(level: Int, isEnglish: Boolean = false): String {
        return when {
            level >= 90 -> if (isEnglish) "Sovereign Economic Titan" else "Küresel Ekonomi İmparatoru"
            level >= 75 -> if (isEnglish) "Global Syndicate Chairman" else "Uluslararası Sendika Başkanı"
            level >= 60 -> if (isEnglish) "Continental Holding Magnate" else "Kıtalararası Holding Patronu"
            level >= 45 -> if (isEnglish) "Anatolian Industrial Baron" else "Anadolu Sanayi Baronu"
            level >= 30 -> if (isEnglish) "Chief Executive Oligarch" else "Yönetim Kurulu Başkanı"
            level >= 20 -> if (isEnglish) "Regional Trade Tycoon" else "Bölgesel Ticaret Devi"
            level >= 12 -> if (isEnglish) "Industrial Operations Director" else "Organize Sanayi Direktörü"
            level >= 6 -> if (isEnglish) "Certified Commodity Broker" else "Lisanslı Borsa & Emtia Tüccarı"
            else -> if (isEnglish) "Venture Entrepreneur" else "Girişimci Tüccar"
        }
    }

    /**
     * Yeni seviyede veya bir sonraki önemli kademede açılan kilometre taşı özeti.
     */
    fun getMilestoneUnlockDescription(level: Int, isEnglish: Boolean = false): String {
        return when {
            level == 2 -> if (isEnglish) "OSB Industrial Parcel Expansion & Commodity Trading Bonus" else "OSB Sanayi Parseli Genişletme & Emtia Ticaret Bonusu"
            level == 3 -> if (isEnglish) "Central Bank Credit Line & Time Deposit Desk" else "Merkez Bankası Kredi Hattı & Vadeli Mevduat Masası"
            level == 5 -> if (isEnglish) "R&D Innovation Lab & Tier-2 Advanced Facilities" else "Ar-Ge İnovasyon Laboratuvarı & Kademe-2 İleri Sanayi"
            level == 8 -> if (isEnglish) "Foreclosure Bankruptcy Auctions & Regional Capacity Lens" else "İcralık Tesis Müzayedeleri (%50 Kelepir) & Bölgesel Kapasite Merceği"
            level == 10 -> if (isEnglish) "Tier-4 Mega Consortiums & Multi-Partner Quotas" else "Kademe-4 Mega Konsorsiyumlar & Çoklu Ortaklık Kotaları"
            level == 15 -> if (isEnglish) "BIST Public Offering (IPO) & Holding Dividend Desk" else "BIST Halka Arz (IPO) & Holding Temettü Masası"
            level == 20 -> if (isEnglish) "Global Export Corridors & High-Tech Tier-3 Automation" else "Küresel İhracat Koridorları & Tam Otomasyon Yetkisi"
            level % 10 == 0 -> if (isEnglish) "Executive Tier-$level Capital Multiplier & +10% Credit Limit" else "Seviye $level Kurumsal Kredi Limiti & +%10 Üretim Verimi"
            level % 5 == 0 -> if (isEnglish) "Milestone Bonus: +5% Logistics & Facility Storage Efficiency" else "Kilometre Taşı: +%5 Lojistik Hızı & Tesis Depo Verimliliği"
            else -> if (isEnglish) "Next Milestone at Level ${((level / 5) + 1) * 5}: Executive Dividend & Gem Bonus" else "Sonraki Hedef Seviye ${((level / 5) + 1) * 5}: Özel Elmas & Kâr Çarpanı Ödülü"
        }
    }
}

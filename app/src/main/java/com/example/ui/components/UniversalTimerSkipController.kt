package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr
import kotlin.math.ceil

/**
 * Standart Zamanlayıcı Hızlandırma Kontrolcüsü (Stage 4: Universal Timer Skip Controller)
 * - 1 Elmas (💎) = 1 Saat kuralı: ceil(remainingTimeMs / 3_600_000.0).toInt().coerceAtLeast(1)
 * - Ödüllü Reklam İzle (-1 Saat): RewardedAdDialog tetikleyerek kalan süreden 1 saat (3_600_000 ms) düşer.
 * Üretim, İnşaat/Yükseltme, Ar-Ge Araştırması ve Lojistik Teslimat sayaçlarında ortak kullanılır.
 */
object TimerSkipMath {
    const val ONE_HOUR_MS = 3_600_000L

    fun calculateDiamondSkipCost(remainingTimeMs: Long): Int {
        if (remainingTimeMs <= 0L) return 1
        return ceil(remainingTimeMs.toDouble() / ONE_HOUR_MS.toDouble()).toInt().coerceAtLeast(1)
    }

    fun formatRemainingTimeCompact(remainingTimeMs: Long, isEnglish: Boolean = false): String {
        val totalSec = (remainingTimeMs.coerceAtLeast(0L)) / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return when {
            h > 0L -> if (isEnglish) "${h}h ${m}m ${s}s" else "${h}sa ${m}dk ${s}sn"
            m > 0L -> if (isEnglish) "${m}m ${s}s" else "${m}dk ${s}sn"
            else -> if (isEnglish) "${s}s" else "${s}sn"
        }
    }
}

@Composable
fun UniversalTimerSkipController(
    remainingTimeMs: Long,
    onSkipWithGems: () -> Unit = {},
    onInstantSkipWithGems: (gemCost: Int) -> Unit = { _ -> onSkipWithGems() },
    onReduceOneHourWithAd: () -> Unit = {},
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    totalDurationMs: Long = 0L,
    playerGems: Int = 0,
    timerLabel: String = ""
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current
    val gemCost = remember(remainingTimeMs) { TimerSkipMath.calculateDiamondSkipCost(remainingTimeMs) }
    var showRewardedAdDialog by remember { mutableStateOf(false) }

    if (showRewardedAdDialog) {
        RewardedAdDialog(
            onRewardEarned = {
                showRewardedAdDialog = false
                onReduceOneHourWithAd()
            },
            onDismiss = {
                showRewardedAdDialog = false
            }
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1. Elmasla Anında Bitir (1 💎 = 1 Saat)
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onInstantSkipWithGems(gemCost)
            },
            modifier = Modifier
                .weight(1.1f)
                .heightIn(min = if (compact) 38.dp else 44.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6D28D9),
                contentColor = Color.White
            ),
            border = BorderStroke(1.dp, Color(0xFFA78BFA)),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.FlashOn,
                    contentDescription = null,
                    tint = ThemeGold,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tr(
                        "💎 $gemCost Elmasla Bitir (1💎=1s)",
                        "💎 Finish ($gemCost 💎 • 1💎=1h)",
                        isEnglish
                    ),
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = RobotoMonoFontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2. Reklam İzle (-1 Saat)
        OutlinedButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showRewardedAdDialog = true
            },
            modifier = Modifier
                .weight(0.95f)
                .heightIn(min = if (compact) 38.dp else 44.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0xFF0F2942),
                contentColor = ThemeNeonCyan
            ),
            border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.75f)),
            shape = RoundedCornerShape(8.dp),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.OndemandVideo,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tr(
                        "📺 Reklam (-1 Saat)",
                        "📺 Watch Ad (-1h)",
                        isEnglish
                    ),
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = RobotoMonoFontFamily,
                    color = Color(0xFFE0F2FE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

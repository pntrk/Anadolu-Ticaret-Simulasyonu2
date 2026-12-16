package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.XpLevelEngine
import com.example.ui.theme.RobotoMonoFontFamily
import com.example.ui.theme.ThemeGold
import com.example.ui.theme.ThemeNeonCyan
import com.example.ui.theme.ThemePositive
import com.example.ui.theme.isEnglishLanguage
import com.example.ui.theme.tr

data class LevelUpCelebrationData(
    val previousLevel: Int,
    val newLevel: Int,
    val rewardMoney: Long,
    val rewardGems: Int,
    val rankTitleTr: String,
    val rankTitleEn: String,
    val milestoneUnlockTr: String,
    val milestoneUnlockEn: String
)

/**
 * 100 Seviyeli İlerleme Sistemi - Seviye Atlama Kutlama Ekranı (Stage 2: GrandLevelUpCelebrationModal)
 * Oyuncu her seviye atladığında tetiklenir; kazanılan Nakit (₳), Elmas (💎), yeni Kurumsal Unvan
 * ve açılan Kilometre Taşı özelliklerini yüksek prestijli bir tören ekranıyla sunar.
 */
@Composable
fun GrandLevelUpCelebrationModal(
    data: LevelUpCelebrationData,
    onDismiss: () -> Unit = {},
    onClaimAndDismiss: () -> Unit = onDismiss
) {
    val isEnglish = isEnglishLanguage()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(data.newLevel) {
        ParticleManager.spawnCelebration()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "level_up_pulse")
    val badgeScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    Dialog(
        onDismissRequest = onClaimAndDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF0B1324),
            border = BorderStroke(
                2.dp,
                Brush.linearGradient(
                    listOf(ThemeGold, ThemeNeonCyan, ThemeGold)
                )
            ),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1A2942),
                                Color(0xFF0B1324),
                                Color(0xFF070C18)
                            )
                        )
                    )
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Trophy Crest
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .scale(badgeScale)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ThemeGold.copy(alpha = 0.35f),
                                    ThemeNeonCyan.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E293B),
                        border = BorderStroke(2.dp, ThemeGold),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ThemeGold,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                }

                // Header Title
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = tr("🎉 SEVİYE ATLADINIZ! 🎉", "🎉 LEVEL UP ACHIEVED! 🎉", isEnglish),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        color = ThemeNeonCyan,
                        letterSpacing = 1.2.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${tr("SEVİYE", "LEVEL", isEnglish)} ${data.newLevel} / ${XpLevelEngine.MAX_LEVEL}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        color = ThemeGold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ThemeGold.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, ThemeGold.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = ThemeGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isEnglish) data.rankTitleEn else data.rankTitleTr,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Rewards Showcase Box (₳ Cash + 💎 Diamonds)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF111C30),
                    border = BorderStroke(1.dp, Color(0xFF283A56)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("🏆 KİLOMETRE TAŞI HAZİNE ÖDÜLLERİ", "🏆 MILESTONE TREASURY REWARDS", isEnglish),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = RobotoMonoFontFamily,
                            color = Color(0xFF94A3B8)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Cash Reward Card
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0A2E24),
                                border = BorderStroke(1.dp, ThemePositive),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = tr("SERMAYE PRİMİ", "CAPITAL BONUS", isEnglish),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA7F3D0)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    CurrencyText(
                                        text = "+₳${formatMoney(data.rewardMoney)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = ThemePositive
                                    )
                                }
                            }

                            // Diamond Reward Card
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF261447),
                                border = BorderStroke(1.dp, Color(0xFFA78BFA)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = tr("ELMAS ÖDÜLÜ", "DIAMOND BONUS", isEnglish),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFDDD6FE)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "+${data.rewardGems} 💎",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = RobotoMonoFontFamily,
                                        color = Color(0xFFC4B5FD)
                                    )
                                }
                            }
                        }
                    }
                }

                // Unlocked Milestone & Next Target Preview
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF0F2238),
                    border = BorderStroke(1.dp, ThemeNeonCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ThemeNeonCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = tr("AÇILAN YETKİ & BÜYÜME HEDEFİ", "UNLOCKED AUTHORITY & MILESTONE", isEnglish),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = RobotoMonoFontFamily,
                                color = ThemeNeonCyan
                            )
                            Text(
                                text = if (isEnglish) data.milestoneUnlockEn else data.milestoneUnlockTr,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Claim Button
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClaimAndDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ThemeGold,
                        contentColor = Color(0xFF1E1000)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stars,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("ÖDÜLLERİ KASAYA AKTAR VE DEVAM ET", "CLAIM REWARDS & CONTINUE", isEnglish),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = RobotoMonoFontFamily,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

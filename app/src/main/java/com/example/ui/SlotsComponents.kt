package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.GameConstants
import com.example.model.ProgressiveJackpot
import com.example.model.SlotSymbol
import com.example.model.SpinOutcome
import com.example.ui.theme.BengalRuby
import com.example.ui.theme.BengalRubyGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DarkInk
import com.example.ui.theme.DeepAmber
import com.example.ui.theme.DhakaTeal
import com.example.ui.theme.EmeraldAbyss
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldElevated
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedMint
import com.example.ui.theme.RoyalGold
import kotlinx.coroutines.delay

@Composable
fun RoyalHeaderBar(
    displayName: String,
    coins: Long,
    isBonusReady: Boolean,
    onBonusBellClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedCoins by animateIntAsState(
        targetValue = coins.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 450),
        label = "walletCoinsAnim"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "BD SLOTS",
                style = MaterialTheme.typography.titleLarge,
                color = RoyalGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = displayName,
                style = MaterialTheme.typography.labelMedium,
                color = MutedMint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = EmeraldCard,
                border = BorderStroke(1.5.dp, RoyalGold),
                modifier = Modifier
                    .height(40.dp)
                    .testTag("wallet_balance_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp)
                ) {
                    Text(
                        text = "৳",
                        style = MaterialTheme.typography.titleMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$animatedCoins TK",
                        style = MaterialTheme.typography.labelLarge,
                        color = IvoryText
                    )
                }
            }

            IconButton(
                onClick = onBonusBellClick,
                modifier = Modifier.testTag("bonus_notification_bell")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isBonusReady) Icons.Filled.NotificationsActive else Icons.Filled.Notifications,
                        contentDescription = "Daily bonus notifications",
                        tint = if (isBonusReady) RoyalGold else MutedMint,
                        modifier = Modifier.size(24.dp)
                    )
                    if (isBonusReady) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = 2.dp, y = (-2).dp)
                                .clip(CircleShape)
                                .background(BengalRubyGlow)
                        )
                    }
                }
            }

            IconButton(
                onClick = onSignOutClick,
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    tint = MutedMint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun ProgressiveJackpotBanner(
    jackpot: ProgressiveJackpot?,
    lastContribution: Long?,
    modifier: Modifier = Modifier
) {
    val poolCoins = jackpot?.poolCoins ?: GameConstants.JACKPOT_SEED_COINS
    val animatedPool by animateIntAsState(
        targetValue = poolCoins.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = tween(durationMillis = 550),
        label = "jackpotPoolAnim"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "jackpotGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jackpotGlowAlpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("progressive_jackpot_banner"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldCard),
        border = BorderStroke(
            2.dp,
            Brush.horizontalGradient(
                colors = listOf(
                    RoyalGold.copy(alpha = glowAlpha),
                    BengalRubyGlow.copy(alpha = glowAlpha),
                    GoldShimmer.copy(alpha = glowAlpha)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeepAmber.copy(alpha = 0.28f),
                            EmeraldCard
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "GRAND PROGRESSIVE JACKPOT • 🐯🐯🐯",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldShimmer
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "৳ ${String.format("%,d", animatedPool)} TK",
                    style = MaterialTheme.typography.displayMedium,
                    color = RoyalGold,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmeraldElevated,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldBorder)
                    ) {
                        Text(
                            text = "${GameConstants.JACKPOT_CONTRIBUTION_PERCENT}% of every bet feeds pool",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedMint,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    if (lastContribution != null && lastContribution > 0L) {
                        Surface(
                            color = DhakaTeal.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, DhakaTeal)
                        ) {
                            Text(
                                text = "+৳$lastContribution → Pool",
                                style = MaterialTheme.typography.labelSmall,
                                color = DhakaTeal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (!jackpot?.lastWinnerName.isNullOrBlank() && (jackpot?.lastWonAmount ?: 0L) > 0L) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Last Grand Win: ${jackpot?.lastWinnerName} won ৳${jackpot?.lastWonAmount} TK",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldShimmer
                    )
                }
            }
        }
    }
}

private data class PromoBannerItem(
    val tag: String,
    val badge: String,
    val title: String,
    val subtitle: String,
    val ctaLabel: String,
    val accent: Color,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun BonusAdsCarousel(
    jackpotPool: Long,
    isDailyBonusReady: Boolean,
    dailyCountdownFormatted: String,
    isTopUpReady: Boolean,
    topUpCountdownFormatted: String,
    onOpenRewardsTab: () -> Unit,
    onClaimDailyNow: () -> Unit,
    onClaimTopUpNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val promos = listOf(
        PromoBannerItem(
            tag = "promo_banner_topup_50",
            badge = "PROMO • 50% BONUS",
            title = "ডিপোজিট ৫০% ভার্চুয়াল বুস্ট",
            subtitle = if (isTopUpReady) {
                "Get ৳100 + ৳50 (50% Bonus) = ৳150 TK virtual coins now!"
            } else {
                "50% Virtual Boost (+৳150 TK) unlocks in $topUpCountdownFormatted"
            },
            ctaLabel = if (isTopUpReady) "CLAIM ৳150" else "VIEW BOOST",
            accent = BengalRubyGlow,
            icon = Icons.Filled.Bolt,
            onClick = if (isTopUpReady) onClaimTopUpNow else onOpenRewardsTab
        ),
        PromoBannerItem(
            tag = "promo_banner_daily_20",
            badge = "24H FREE REWARD",
            title = "Daily ৳20 TK Coin Drop",
            subtitle = if (isDailyBonusReady) {
                "Your 24-hour free coin chest is unlocked!"
            } else {
                "Next free ৳20 TK bonus unlocks in $dailyCountdownFormatted"
            },
            ctaLabel = if (isDailyBonusReady) "CLAIM ৳20" else "TIMER",
            accent = DhakaTeal,
            icon = Icons.Filled.CardGiftcard,
            onClick = if (isDailyBonusReady) onClaimDailyNow else onOpenRewardsTab
        ),
        PromoBannerItem(
            tag = "promo_banner_jackpot",
            badge = "LIVE GRAND POOL",
            title = "Win ৳${String.format("%,d", jackpotPool)} TK Jackpot!",
            subtitle = "Land 🐯 🐯 🐯 on center payline for 50x + full pool!",
            ctaLabel = "PAYTABLE",
            accent = RoyalGold,
            icon = Icons.Filled.EmojiEvents,
            onClick = onOpenRewardsTab
        ),
        PromoBannerItem(
            tag = "promo_banner_referral",
            badge = "INVITE & EARN",
            title = "৳500 TK Friend Referral",
            subtitle = "Share your BD code or redeem a friend's code for +৳500 TK",
            ctaLabel = "REDEEM",
            accent = GoldShimmer,
            icon = Icons.Filled.GroupAdd,
            onClick = onOpenRewardsTab
        )
    )

    val pagerState = rememberPagerState(pageCount = { promos.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(4500L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % promos.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 0.dp),
            pageSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bonus_ads_carousel")
        ) { page ->
            val item = promos[page]
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldVelvet),
                border = BorderStroke(1.dp, item.accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = item.onClick)
                    .testTag(item.tag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    item.accent.copy(alpha = 0.16f),
                                    EmeraldCard
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = item.accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.accent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = item.accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedMint,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        color = item.accent,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = item.ctaLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = DarkInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(promos.size) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (selected) 18.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) RoyalGold else EmeraldBorder)
                )
            }
        }
    }
}

@Composable
fun DailyBonusNotificationBanner(
    visible: Boolean,
    isClaiming: Boolean,
    onClaimClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { -it / 2 } + fadeIn(),
        exit = slideOutVertically { -it / 2 } + fadeOut(),
        modifier = modifier
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldElevated),
            border = BorderStroke(1.5.dp, RoyalGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_bonus_notification_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_daily_bonus_chest),
                    contentDescription = "Daily Bonus Chest",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FREE DAILY BONUS READY!",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Claim ৳20 TK virtual coins now",
                        style = MaterialTheme.typography.bodyMedium,
                        color = IvoryText
                    )
                }

                Button(
                    onClick = onClaimClick,
                    enabled = !isClaiming,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = DarkInk
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("banner_claim_daily_button")
                ) {
                    Text(
                        text = if (isClaiming) "..." else "CLAIM ৳20",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_bonus_banner_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss notification",
                        tint = MutedMint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SlotMachineCabinet(
    grid: List<List<SlotSymbol>>,
    isSpinning: Boolean,
    lastOutcome: SpinOutcome?,
    modifier: Modifier = Modifier
) {
    val winState = !isSpinning && (lastOutcome?.winAmount ?: 0L) > 0L
    val scaleFactor = if (winState) 1.03f else 1.0f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("slot_machine_cabinet"),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldVelvet),
        border = BorderStroke(
            2.dp,
            Brush.verticalGradient(
                colors = listOf(RoyalGold, BurnishedGold, DeepAmber)
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 3x3 Reels Matrix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (col in 0..2) {
                    val columnSymbols = grid.getOrElse(col) { listOf(SlotSymbol.COIN, SlotSymbol.TIGER, SlotSymbol.LOTUS) }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(EmeraldAbyss.copy(alpha = 0.85f))
                            .border(1.dp, EmeraldBorder, RoundedCornerShape(16.dp))
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        for (row in 0..2) {
                            val symbol = columnSymbols.getOrElse(row) { SlotSymbol.COIN }
                            val isCenter = row == 1
                            val cellHighlight = isCenter && winState

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (isCenter) 74.dp else 54.dp)
                                    .scale(if (cellHighlight) scaleFactor else 1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isCenter) {
                                            symbol.accentColor.copy(alpha = if (cellHighlight) 0.24f else 0.11f)
                                        } else {
                                            EmeraldCard.copy(alpha = 0.45f)
                                        }
                                    )
                                    .then(
                                        if (isCenter) {
                                            Modifier.border(
                                                width = if (cellHighlight) 2.dp else 1.dp,
                                                color = if (cellHighlight) RoyalGold else RoyalGold.copy(alpha = 0.4f),
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                        } else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = symbol.glyph,
                                    fontSize = if (isCenter) 34.sp else 24.sp,
                                    color = if (symbol == SlotSymbol.SEVEN || symbol == SlotSymbol.RICKSHAW || symbol == SlotSymbol.COIN) {
                                        symbol.accentColor
                                    } else {
                                        IvoryText
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.then(
                                        if (!isCenter) Modifier else Modifier
                                    )
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Payline Outcome Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = when {
                    isSpinning -> EmeraldCard
                    lastOutcome?.isGrandJackpot == true -> DeepAmber
                    winState -> EmeraldElevated
                    else -> EmeraldAbyss.copy(alpha = 0.7f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        lastOutcome?.isGrandJackpot == true -> RoyalGold
                        winState -> DhakaTeal
                        else -> EmeraldBorder
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isSpinning -> "Reels spinning... Good luck!"
                            lastOutcome != null -> lastOutcome.headline
                            else -> "Center Payline • Land 🐯🐯🐯 for Grand Jackpot"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = when {
                            lastOutcome?.isGrandJackpot == true -> GoldShimmer
                            winState -> RoyalGold
                            else -> IvoryText
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isSpinning && (lastOutcome?.winAmount ?: 0L) > 0L) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "+৳${lastOutcome?.winAmount} TK",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldShimmer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BettingControlDeck(
    selectedBet: Long,
    isSpinning: Boolean,
    autoSpin: Boolean,
    coins: Long,
    onSelectBet: (Long) -> Unit,
    onMaxBet: () -> Unit,
    onSpinClick: () -> Unit,
    onToggleAuto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contribution = GameConstants.calculateJackpotContribution(selectedBet)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bet chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameConstants.BET_OPTIONS.forEach { amount ->
                val isSelected = selectedBet == amount
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) RoyalGold else EmeraldCard,
                    border = BorderStroke(1.dp, if (isSelected) GoldShimmer else EmeraldBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !isSpinning) { onSelectBet(amount) }
                        .testTag("bet_chip_$amount")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "৳$amount",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) DarkInk else IvoryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = EmeraldElevated,
                border = BorderStroke(1.dp, DhakaTeal),
                modifier = Modifier
                    .weight(1.1f)
                    .minimumInteractiveComponentSize()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isSpinning) { onMaxBet() }
                    .testTag("bet_max_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "MAX",
                        style = MaterialTheme.typography.labelLarge,
                        color = DhakaTeal,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Primary Spin & Auto Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onToggleAuto,
                border = BorderStroke(1.5.dp, if (autoSpin) BengalRubyGlow else EmeraldBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (autoSpin) BengalRuby.copy(alpha = 0.25f) else EmeraldCard,
                    contentColor = if (autoSpin) IvoryText else MutedMint
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .height(60.dp)
                    .width(106.dp)
                    .testTag("auto_spin_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "Auto spin",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (autoSpin) "STOP" else "AUTO",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onSpinClick,
                enabled = !isSpinning && coins >= selectedBet,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = DarkInk,
                    disabledContainerColor = EmeraldCard,
                    disabledContentColor = MutedMint
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .testTag("spin_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = if (isSpinning) "SPINNING..." else "SPIN • ৳$selectedBet TK",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Feeds +৳$contribution TK to Jackpot",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (!isSpinning && coins >= selectedBet) DarkInk.copy(alpha = 0.78f) else MutedMint
                    )
                }
            }
        }
    }
}

@Composable
fun BonusCelebrationDialog(
    celebration: BonusCelebration,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldVelvet),
            border = BorderStroke(
                2.dp,
                if (celebration.isGrandJackpot) RoyalGold else DhakaTeal
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("celebration_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (celebration.isGrandJackpot) RoyalGold else DhakaTeal).copy(alpha = 0.18f),
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (celebration.isGrandJackpot) Icons.Filled.EmojiEvents else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (celebration.isGrandJackpot) RoyalGold else DhakaTeal,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = celebration.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = RoyalGold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "+৳ ${String.format("%,d", celebration.amountTk)} TK",
                    style = MaterialTheme.typography.displayLarge,
                    color = GoldShimmer,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = celebration.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = IvoryText,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = DarkInk
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("celebration_dismiss_button")
                ) {
                    Text(
                        text = "COLLECT & SPIN",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

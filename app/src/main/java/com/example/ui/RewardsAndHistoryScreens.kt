package com.example.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.GameConstants
import com.example.model.PlayerWallet
import com.example.model.ProgressiveJackpot
import com.example.model.SlotSymbol
import com.example.model.SpinRecord
import com.example.model.SpinRecordType
import com.example.model.UiState
import com.example.ui.theme.BengalRubyGlow
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DarkInk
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
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun RewardsTabScreen(
    wallet: PlayerWallet,
    jackpot: ProgressiveJackpot?,
    remainingDailyMillis: Long,
    isDailyBonusReady: Boolean,
    isClaimingDaily: Boolean,
    remainingTopUpMillis: Long,
    isTopUpReady: Boolean,
    isClaimingTopUp: Boolean,
    isRedeemingReferral: Boolean,
    onClaimDailyBonus: () -> Unit,
    onClaimVirtualTopUp: () -> Unit,
    onToggleDailyReminder: (Boolean) -> Unit,
    onRedeemReferralCode: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var referralInput by remember { mutableStateOf("") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleDailyReminder(true)
        } else {
            onToggleDailyReminder(false)
            onCopyFeedback("Notification permission denied. In-app bonus alerts remain active.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. 24-Hour Daily Bonus & Countdown Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldCard),
            border = BorderStroke(1.5.dp, if (isDailyBonusReady) RoyalGold else EmeraldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("daily_bonus_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_daily_bonus_chest),
                        contentDescription = "Daily Bonus Treasure Chest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = if (isDailyBonusReady) RoyalGold else EmeraldElevated,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (isDailyBonusReady) "UNLOCKED NOW" else "24H COOLDOWN",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDailyBonusReady) DarkInk else DhakaTeal,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Daily ৳${GameConstants.DAILY_BONUS_COINS} TK Free Bonus",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "Streak: ${wallet.dailyStreak} days claimed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedMint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldAbyss.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = if (isDailyBonusReady) RoyalGold else DhakaTeal,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isDailyBonusReady) "Ready to Claim" else "Next Bonus In",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedMint
                            )
                        }

                        Text(
                            text = if (isDailyBonusReady) "00:00:00" else SlotsViewModel.formatCountdown(remainingDailyMillis),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isDailyBonusReady) RoyalGold else IvoryText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("daily_countdown_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onClaimDailyBonus,
                    enabled = isDailyBonusReady && !isClaimingDaily,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = DarkInk,
                        disabledContainerColor = EmeraldElevated,
                        disabledContentColor = MutedMint
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("claim_daily_bonus_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            isClaimingDaily -> "CLAIMING..."
                            isDailyBonusReady -> "CLAIM ৳${GameConstants.DAILY_BONUS_COINS} TK FREE COINS"
                            else -> "COME BACK IN ${SlotsViewModel.formatCountdown(remainingDailyMillis)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = EmeraldBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Notification UI Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = DhakaTeal,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "24-Hour Bonus Alert",
                                style = MaterialTheme.typography.titleMedium,
                                color = IvoryText
                            )
                            Text(
                                text = "Notify me when free ৳20 TK coins unlock",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedMint
                            )
                        }
                    }

                    Switch(
                        checked = wallet.dailyReminderEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (wantEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onToggleDailyReminder(true)
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                onToggleDailyReminder(wantEnabled)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DarkInk,
                            checkedTrackColor = RoyalGold
                        ),
                        modifier = Modifier.testTag("daily_reminder_switch")
                    )
                }
            }
        }

        // 2. 50% Virtual Top-Up Boost Card (ডিপোজিট ৫০%)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldCard),
            border = BorderStroke(1.5.dp, BengalRubyGlow.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("topup_50_bonus_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(BengalRubyGlow.copy(alpha = 0.14f), EmeraldCard)
                        )
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = BengalRubyGlow.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = BengalRubyGlow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ডিপোজিট ৫০% ভার্চুয়াল বোনাস",
                            style = MaterialTheme.typography.titleLarge,
                            color = GoldShimmer
                        )
                        Text(
                            text = "50% Virtual Coin Boost • Entertainment Only",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedMint
                        )
                    }
                }

                Text(
                    text = "Claim a free ৳${GameConstants.VIRTUAL_TOPUP_BASE_COINS} virtual refill + ৳${GameConstants.VIRTUAL_TOPUP_BONUS_COINS} (50% Bonus) = ৳${GameConstants.VIRTUAL_TOPUP_TOTAL_COINS} TK coins every hour. No real-money deposits or bKash/Nagad charges.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryText
                )

                Button(
                    onClick = onClaimVirtualTopUp,
                    enabled = isTopUpReady && !isClaimingTopUp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BengalRubyGlow,
                        contentColor = IvoryText,
                        disabledContainerColor = EmeraldElevated,
                        disabledContentColor = MutedMint
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("claim_topup_50_button")
                ) {
                    Text(
                        text = when {
                            isClaimingTopUp -> "ADDING +৳150 TK..."
                            isTopUpReady -> "CLAIM ৳100 + 50% BONUS (৳150 TK)"
                            else -> "NEXT 50% BOOST IN ${SlotsViewModel.formatCountdown(remainingTopUpMillis)}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 3. Friend Referral Bonus (+500 TK)
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldCard),
            border = BorderStroke(1.dp, EmeraldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("referral_bonus_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.GroupAdd,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "৳${GameConstants.REFERRAL_BONUS_COINS} TK Friend Referral",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText
                        )
                        Text(
                            text = "Share your code & redeem a friend's code once",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedMint
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldAbyss.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "YOUR CODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedMint
                            )
                            Text(
                                text = wallet.referralCode,
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("BD Slots Referral", wallet.referralCode))
                                onCopyFeedback("Copied referral code ${wallet.referralCode}")
                            },
                            modifier = Modifier.testTag("copy_referral_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy referral code",
                                tint = RoyalGold
                            )
                        }
                    }
                }

                if (wallet.referralClaimed) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = DhakaTeal,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "৳500 TK referral bonus redeemed (${wallet.referredByCode ?: ""})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DhakaTeal
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = referralInput,
                            onValueChange = { referralInput = it.uppercase().take(16) },
                            label = { Text("Friend's Code") },
                            placeholder = { Text("BD1A2B3C") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalGold,
                                unfocusedBorderColor = EmeraldBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("referral_code_input")
                        )

                        Button(
                            onClick = { onRedeemReferralCode(referralInput) },
                            enabled = referralInput.isNotBlank() && !isRedeemingReferral,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DhakaTeal,
                                contentColor = DarkInk
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("redeem_referral_button")
                        ) {
                            Text(
                                text = if (isRedeemingReferral) "..." else "REDEEM",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 4. Royal Paytable & Progressive Jackpot Rules
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = EmeraldCard),
            border = BorderStroke(1.dp, EmeraldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("paytable_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Paytable & Progressive Jackpot",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalGold
                    )
                }

                Text(
                    text = "Live Pool: ৳${String.format("%,d", jackpot?.poolCoins ?: GameConstants.JACKPOT_SEED_COINS)} TK • Land 3x Bengal Tiger (🐯🐯🐯) on the center line to win 50x + 100% of the Grand Progressive Pool!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedMint
                )

                HorizontalDivider(color = EmeraldBorder)

                SlotSymbol.entries.forEach { symbol ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = symbol.glyph,
                                style = MaterialTheme.typography.titleLarge,
                                color = symbol.accentColor
                            )
                            Column {
                                Text(
                                    text = symbol.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = symbol.banglaTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedMint
                                )
                            }
                        }

                        Text(
                            text = if (symbol == SlotSymbol.TIGER) {
                                "3x: ${symbol.multiplier3x}x + GRAND POOL"
                            } else {
                                "2x: ${symbol.multiplier2x}x  •  3x: ${symbol.multiplier3x}x"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (symbol == SlotSymbol.TIGER) RoyalGold else GoldShimmer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun HistoryTabScreen(
    wallet: PlayerWallet,
    spinsState: UiState<List<SpinRecord>>,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                border = BorderStroke(1.dp, EmeraldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_stats_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Royal Stats",
                        style = MaterialTheme.typography.titleLarge,
                        color = RoyalGold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCell("Total Spins", "${wallet.totalSpins}", Modifier.weight(1f))
                        StatCell("Total Won", "৳${wallet.totalWon}", Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCell("Biggest Win", "৳${wallet.biggestWin}", Modifier.weight(1f))
                        StatCell("Daily Streak", "${wallet.dailyStreak}d", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text(
                text = "Recent Spins & Bonuses",
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        when (spinsState) {
            is UiState.Loading -> {
                item {
                    Text(
                        text = "Loading activity ledger...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedMint
                    )
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = spinsState.message,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val records = spinsState.data
                if (records.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldVelvet),
                            border = BorderStroke(1.dp, EmeraldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No spins yet!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = IvoryText
                                )
                                Text(
                                    text = "Hit SPIN on the slot machine to feed the Progressive Jackpot and record your wins.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedMint,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(records, key = { it.id }) { record ->
                        val type = SpinRecordType.fromRaw(record.type)
                        val timeText = record.createdAt?.toDate()?.let { dateFormat.format(it) } ?: "Just now"
                        val accent = when {
                            record.jackpotPayout > 0L -> RoyalGold
                            type == SpinRecordType.DAILY_BONUS -> DhakaTeal
                            type == SpinRecordType.DEPOSIT_BONUS -> BengalRubyGlow
                            type == SpinRecordType.REFERRAL_BONUS -> GoldShimmer
                            record.winAmount > 0L -> BurnishedGold
                            else -> EmeraldBorder
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EmeraldCard),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (type == SpinRecordType.SPIN) Icons.Filled.History else Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = record.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = IvoryText
                                        )
                                        val sub = buildString {
                                            append(timeText)
                                            if (record.betAmount > 0L) append(" • Bet ৳${record.betAmount}")
                                            if (record.jackpotContribution > 0L) append(" • +৳${record.jackpotContribution} Pool")
                                        }
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedMint
                                        )
                                    }
                                }

                                if (record.winAmount > 0L) {
                                    Text(
                                        text = "+৳${record.winAmount}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = RoyalGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "-৳${record.betAmount}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedMint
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

@Composable
private fun StatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmeraldAbyss.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, EmeraldBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedMint
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = IvoryText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

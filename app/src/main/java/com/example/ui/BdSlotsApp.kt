package com.example.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.SlotsRepository
import com.example.model.GameConstants
import com.example.model.PlayerWallet
import com.example.model.ProgressiveJackpot
import com.example.model.UiState
import com.example.ui.theme.DarkInk
import com.example.ui.theme.EmeraldAbyss
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.EmeraldVelvet
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedMint
import com.example.ui.theme.RoyalGold
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

enum class SlotsTab(
    val label: String,
    val testTag: String
) {
    SLOTS("Slots", "tab_slots"),
    REWARDS("Bonuses", "tab_rewards"),
    HISTORY("History", "tab_history")
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { })
    } else {
        key(user.uid) {
            BdSlotsMainScreen(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Royal Player"
            )
        }
    }
}

@Composable
fun BdSlotsMainScreen(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SlotsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as Application
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                SlotsViewModel(
                    repository = SlotsRepository(db),
                    currentUserId = currentUserId,
                    displayName = userDisplayName
                )
            }
        }
    )

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val jackpotState by viewModel.jackpotState.collectAsStateWithLifecycle()
    val recentSpinsState by viewModel.recentSpinsState.collectAsStateWithLifecycle()
    val remainingDailyMillis by viewModel.remainingBonusMillis.collectAsStateWithLifecycle()
    val isDailyBonusReady by viewModel.isDailyBonusReady.collectAsStateWithLifecycle()
    val remainingTopUpMillis by viewModel.remainingTopUpMillis.collectAsStateWithLifecycle()
    val isTopUpReady by viewModel.isTopUpBonusReady.collectAsStateWithLifecycle()

    val reelGrid by viewModel.reelGrid.collectAsStateWithLifecycle()
    val isSpinning by viewModel.isSpinning.collectAsStateWithLifecycle()
    val selectedBet by viewModel.selectedBet.collectAsStateWithLifecycle()
    val autoSpin by viewModel.autoSpin.collectAsStateWithLifecycle()
    val lastOutcome by viewModel.lastOutcome.collectAsStateWithLifecycle()
    val lastJackpotContribution by viewModel.lastJackpotContribution.collectAsStateWithLifecycle()
    val isClaimingBonus by viewModel.isClaimingBonus.collectAsStateWithLifecycle()
    val isClaimingTopUp by viewModel.isClaimingTopUp.collectAsStateWithLifecycle()
    val isRedeemingReferral by viewModel.isRedeemingReferral.collectAsStateWithLifecycle()
    val bannerDismissed by viewModel.bannerDismissed.collectAsStateWithLifecycle()
    val celebration by viewModel.celebration.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(SlotsTab.SLOTS) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val wallet = (walletState as? UiState.Success)?.data ?: PlayerWallet(
        userId = currentUserId,
        displayName = userDisplayName,
        coins = GameConstants.STARTING_COINS
    )
    val jackpot = (jackpotState as? UiState.Success)?.data ?: ProgressiveJackpot()
    val useRail = LocalConfiguration.current.screenWidthDp >= 720

    Scaffold(
        containerColor = EmeraldAbyss,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!useRail) {
                NavigationBar(
                    containerColor = EmeraldVelvet,
                    contentColor = IvoryText,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    SlotsTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            modifier = Modifier.testTag(tab.testTag),
                            icon = {
                                TabIcon(tab = tab, selected = selected, showBadge = tab == SlotsTab.REWARDS && (isDailyBonusReady || isTopUpReady))
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DarkInk,
                                selectedTextColor = RoyalGold,
                                indicatorColor = RoyalGold,
                                unselectedIconColor = MutedMint,
                                unselectedTextColor = MutedMint
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(EmeraldAbyss, EmeraldVelvet, Color(0xFF03100B))
                    )
                )
                .padding(innerPadding)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = EmeraldVelvet,
                        contentColor = IvoryText,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        SlotsTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                modifier = Modifier.testTag(tab.testTag),
                                icon = {
                                    TabIcon(tab = tab, selected = selected, showBadge = tab == SlotsTab.REWARDS && (isDailyBonusReady || isTopUpReady))
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DarkInk,
                                    selectedTextColor = RoyalGold,
                                    indicatorColor = RoyalGold,
                                    unselectedIconColor = MutedMint,
                                    unselectedTextColor = MutedMint
                                )
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxSize()
                    ) {
                        RoyalHeaderBar(
                            displayName = wallet.displayName,
                            coins = wallet.coins,
                            isBonusReady = isDailyBonusReady,
                            onBonusBellClick = { selectedTab = SlotsTab.REWARDS },
                            onSignOutClick = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )

                        when (walletState) {
                            is UiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = RoyalGold)
                                }
                            }
                            is UiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = (walletState as UiState.Error).message,
                                        color = IvoryText,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                            is UiState.Success -> {
                                when (selectedTab) {
                                    SlotsTab.SLOTS -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(rememberScrollState())
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ProgressiveJackpotBanner(
                                                jackpot = jackpot,
                                                lastContribution = lastJackpotContribution
                                            )

                                            DailyBonusNotificationBanner(
                                                visible = isDailyBonusReady && !bannerDismissed,
                                                isClaiming = isClaimingBonus,
                                                onClaimClick = { viewModel.claimDailyBonus(context) },
                                                onDismiss = { viewModel.dismissBanner() }
                                            )

                                            BonusAdsCarousel(
                                                jackpotPool = jackpot.poolCoins,
                                                isDailyBonusReady = isDailyBonusReady,
                                                dailyCountdownFormatted = SlotsViewModel.formatCountdown(remainingDailyMillis),
                                                isTopUpReady = isTopUpReady,
                                                topUpCountdownFormatted = SlotsViewModel.formatCountdown(remainingTopUpMillis),
                                                onOpenRewardsTab = { selectedTab = SlotsTab.REWARDS },
                                                onClaimDailyNow = { viewModel.claimDailyBonus(context) },
                                                onClaimTopUpNow = { viewModel.claimVirtualTopUpBonus() }
                                            )

                                            SlotMachineCabinet(
                                                grid = reelGrid,
                                                isSpinning = isSpinning,
                                                lastOutcome = lastOutcome
                                            )

                                            BettingControlDeck(
                                                selectedBet = selectedBet,
                                                isSpinning = isSpinning,
                                                autoSpin = autoSpin,
                                                coins = wallet.coins,
                                                onSelectBet = { viewModel.selectBet(it) },
                                                onMaxBet = { viewModel.setMaxBet() },
                                                onSpinClick = { viewModel.spin() },
                                                onToggleAuto = { viewModel.toggleAutoSpin() }
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))
                                        }
                                    }

                                    SlotsTab.REWARDS -> {
                                        RewardsTabScreen(
                                            wallet = wallet,
                                            jackpot = jackpot,
                                            remainingDailyMillis = remainingDailyMillis,
                                            isDailyBonusReady = isDailyBonusReady,
                                            isClaimingDaily = isClaimingBonus,
                                            remainingTopUpMillis = remainingTopUpMillis,
                                            isTopUpReady = isTopUpReady,
                                            isClaimingTopUp = isClaimingTopUp,
                                            isRedeemingReferral = isRedeemingReferral,
                                            onClaimDailyBonus = { viewModel.claimDailyBonus(context) },
                                            onClaimVirtualTopUp = { viewModel.claimVirtualTopUpBonus() },
                                            onToggleDailyReminder = { enabled ->
                                                viewModel.toggleDailyReminder(enabled, context)
                                            },
                                            onRedeemReferralCode = { code ->
                                                viewModel.redeemReferralCode(code)
                                            },
                                            onCopyFeedback = { msg ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(msg)
                                                }
                                            }
                                        )
                                    }

                                    SlotsTab.HISTORY -> {
                                        HistoryTabScreen(
                                            wallet = wallet,
                                            spinsState = recentSpinsState
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            celebration?.let { item ->
                BonusCelebrationDialog(
                    celebration = item,
                    onDismiss = { viewModel.dismissCelebration() }
                )
            }
        }
    }
}

@Composable
private fun TabIcon(
    tab: SlotsTab,
    selected: Boolean,
    showBadge: Boolean
) {
    val icon = when (tab) {
        SlotsTab.SLOTS -> if (selected) Icons.Filled.Casino else Icons.Outlined.Casino
        SlotsTab.REWARDS -> if (selected) Icons.Filled.CardGiftcard else Icons.Outlined.CardGiftcard
        SlotsTab.HISTORY -> if (selected) Icons.Filled.History else Icons.Outlined.History
    }

    if (showBadge) {
        BadgedBox(badge = { Badge() }) {
            Icon(imageVector = icon, contentDescription = tab.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = tab.label)
    }
}

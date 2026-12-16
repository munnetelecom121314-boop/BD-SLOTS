package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SlotsRepository
import com.example.model.GameConstants
import com.example.model.PlayerWallet
import com.example.model.ProgressiveJackpot
import com.example.model.SlotSymbol
import com.example.model.SpinOutcome
import com.example.model.SpinRecord
import com.example.model.UiState
import com.example.notifications.DailyBonusReminderScheduler
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

object SlotsEngine {
    private val weightedPool: List<SlotSymbol> = SlotSymbol.entries.flatMap { symbol ->
        List(symbol.weight) { symbol }
    }

    fun randomSymbol(): SlotSymbol = weightedPool[Random.nextInt(weightedPool.size)]

    fun initialGrid(): List<List<SlotSymbol>> = listOf(
        listOf(SlotSymbol.LOTUS, SlotSymbol.TIGER, SlotSymbol.COIN),
        listOf(SlotSymbol.CROWN, SlotSymbol.SEVEN, SlotSymbol.MANGO),
        listOf(SlotSymbol.RICKSHAW, SlotSymbol.TIGER, SlotSymbol.LOTUS)
    )

    fun spin(betAmount: Long): SpinOutcome {
        val grid = List(3) { List(3) { randomSymbol() } }
        val center = listOf(grid[0][1], grid[1][1], grid[2][1])
        val contribution = GameConstants.calculateJackpotContribution(betAmount)

        val c0 = center[0]
        val c1 = center[1]
        val c2 = center[2]

        return when {
            c0 == c1 && c1 == c2 -> {
                val payout = betAmount * c0.multiplier3x
                val grandJackpot = c0 == SlotSymbol.TIGER
                val jackpot = grandJackpot || c0 == SlotSymbol.SEVEN
                SpinOutcome(
                    grid = grid,
                    centerPayline = center,
                    betAmount = betAmount,
                    winAmount = payout,
                    jackpotContribution = if (grandJackpot) 0L else contribution,
                    headline = when {
                        grandJackpot -> "GRAND BENGAL JACKPOT! 🐯🐯🐯"
                        c0 == SlotSymbol.SEVEN -> "RUBY 777 JACKPOT!"
                        else -> "TRIPLE ${c0.title.uppercase()}!"
                    },
                    isJackpot = jackpot,
                    isGrandJackpot = grandJackpot
                )
            }
            c0 == c1 || c1 == c2 || c0 == c2 -> {
                val matched = if (c0 == c1 || c0 == c2) c0 else c1
                val payout = maxOf(betAmount, betAmount * matched.multiplier2x)
                SpinOutcome(
                    grid = grid,
                    centerPayline = center,
                    betAmount = betAmount,
                    winAmount = payout,
                    jackpotContribution = contribution,
                    headline = "Double ${matched.title} Match!",
                    isJackpot = false,
                    isGrandJackpot = false
                )
            }
            else -> {
                SpinOutcome(
                    grid = grid,
                    centerPayline = center,
                    betAmount = betAmount,
                    winAmount = 0L,
                    jackpotContribution = contribution,
                    headline = "+৳$contribution TK fed to Grand Jackpot Pool",
                    isJackpot = false,
                    isGrandJackpot = false
                )
            }
        }
    }
}

data class BonusCelebration(
    val title: String,
    val amountTk: Long,
    val subtitle: String,
    val isGrandJackpot: Boolean = false
)

class SlotsViewModel(
    private val repository: SlotsRepository,
    private val currentUserId: String,
    private val displayName: String
) : ViewModel() {

    val walletState: StateFlow<UiState<PlayerWallet?>> = repository.observeWallet(currentUserId)
        .map<PlayerWallet?, UiState<PlayerWallet?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing wallet", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val jackpotState: StateFlow<UiState<ProgressiveJackpot?>> = repository.observeProgressiveJackpot()
        .map<ProgressiveJackpot?, UiState<ProgressiveJackpot?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing progressive jackpot", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load progressive jackpot"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val recentSpinsState: StateFlow<UiState<List<SpinRecord>>> = repository.observeRecentSpins(currentUserId)
        .map<List<SpinRecord>, UiState<List<SpinRecord>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing spin records", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())

    val remainingBonusMillis: StateFlow<Long> = combine(walletState, _nowMillis) { state, now ->
        val wallet = (state as? UiState.Success)?.data ?: return@combine GameConstants.DAILY_COOLDOWN_MILLIS
        val lastClaim = wallet.lastDailyClaimAt ?: return@combine 0L
        val targetMillis = lastClaim.toDate().time + GameConstants.DAILY_COOLDOWN_MILLIS
        (targetMillis - now).coerceAtLeast(0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GameConstants.DAILY_COOLDOWN_MILLIS
    )

    val isDailyBonusReady: StateFlow<Boolean> = combine(walletState, remainingBonusMillis) { state, rem ->
        val wallet = (state as? UiState.Success)?.data
        wallet != null && rem == 0L
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    val remainingTopUpMillis: StateFlow<Long> = combine(walletState, _nowMillis) { state, now ->
        val wallet = (state as? UiState.Success)?.data ?: return@combine GameConstants.VIRTUAL_TOPUP_COOLDOWN_MILLIS
        val lastTopUp = wallet.lastTopUpAt ?: return@combine 0L
        val targetMillis = lastTopUp.toDate().time + GameConstants.VIRTUAL_TOPUP_COOLDOWN_MILLIS
        (targetMillis - now).coerceAtLeast(0L)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = GameConstants.VIRTUAL_TOPUP_COOLDOWN_MILLIS
    )

    val isTopUpBonusReady: StateFlow<Boolean> = combine(walletState, remainingTopUpMillis) { state, rem ->
        val wallet = (state as? UiState.Success)?.data
        wallet != null && rem == 0L
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = false
    )

    private val _reelGrid = MutableStateFlow(SlotsEngine.initialGrid())
    val reelGrid: StateFlow<List<List<SlotSymbol>>> = _reelGrid.asStateFlow()

    private val _isSpinning = MutableStateFlow(false)
    val isSpinning: StateFlow<Boolean> = _isSpinning.asStateFlow()

    private val _selectedBet = MutableStateFlow(5L)
    val selectedBet: StateFlow<Long> = _selectedBet.asStateFlow()

    private val _autoSpin = MutableStateFlow(false)
    val autoSpin: StateFlow<Boolean> = _autoSpin.asStateFlow()

    private val _lastOutcome = MutableStateFlow<SpinOutcome?>(null)
    val lastOutcome: StateFlow<SpinOutcome?> = _lastOutcome.asStateFlow()

    private val _lastJackpotContribution = MutableStateFlow<Long?>(null)
    val lastJackpotContribution: StateFlow<Long?> = _lastJackpotContribution.asStateFlow()

    private val _isClaimingBonus = MutableStateFlow(false)
    val isClaimingBonus: StateFlow<Boolean> = _isClaimingBonus.asStateFlow()

    private val _isClaimingTopUp = MutableStateFlow(false)
    val isClaimingTopUp: StateFlow<Boolean> = _isClaimingTopUp.asStateFlow()

    private val _isRedeemingReferral = MutableStateFlow(false)
    val isRedeemingReferral: StateFlow<Boolean> = _isRedeemingReferral.asStateFlow()

    private val _bannerDismissed = MutableStateFlow(false)
    val bannerDismissed: StateFlow<Boolean> = _bannerDismissed.asStateFlow()

    private val _celebration = MutableStateFlow<BonusCelebration?>(null)
    val celebration: StateFlow<BonusCelebration?> = _celebration.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureWalletExists(currentUserId, displayName).onFailure { err ->
                _statusMessage.value = err.localizedMessage ?: "Could not initialize wallet"
            }
        }
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    fun selectBet(amount: Long) {
        if (!_isSpinning.value) {
            _selectedBet.value = amount
        }
    }

    fun setMaxBet() {
        if (_isSpinning.value) return
        val coins = (walletState.value as? UiState.Success)?.data?.coins ?: 0L
        val maxAffordable = GameConstants.BET_OPTIONS.lastOrNull { it <= coins } ?: GameConstants.BET_OPTIONS.first()
        _selectedBet.value = maxAffordable
    }

    fun toggleAutoSpin() {
        val next = !_autoSpin.value
        _autoSpin.value = next
        if (next && !_isSpinning.value) {
            spin()
        }
    }

    fun dismissBanner() {
        _bannerDismissed.value = true
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun dismissCelebration() {
        _celebration.value = null
    }

    fun spin() {
        if (_isSpinning.value) return
        val wallet = (walletState.value as? UiState.Success)?.data ?: return
        val bet = _selectedBet.value
        if (wallet.coins < bet) {
            _autoSpin.value = false
            _statusMessage.value = if (isDailyBonusReady.value) {
                "Low balance! Claim your free ৳20 Daily Bonus now."
            } else {
                "Not enough TK coins for ৳$bet bet. Lower your bet or wait for your ৳20 Daily Bonus."
            }
            return
        }

        viewModelScope.launch {
            _isSpinning.value = true
            _statusMessage.value = null
            _lastJackpotContribution.value = null

            val finalOutcome = SlotsEngine.spin(bet)
            // Animate reel spin ticks with staggered column lock
            repeat(10) { step ->
                _reelGrid.value = List(3) { col ->
                    if (step >= 7 && col == 0) finalOutcome.grid[0]
                    else if (step >= 9 && col == 1) finalOutcome.grid[1]
                    else List(3) { SlotsEngine.randomSymbol() }
                }
                delay(95L)
            }
            _reelGrid.value = finalOutcome.grid
            _lastOutcome.value = finalOutcome

            repository.recordSpin(currentUserId, finalOutcome)
                .onSuccess { syncResult ->
                    if (syncResult.jackpotWonAmount > 0L) {
                        val totalPayout = finalOutcome.winAmount + syncResult.jackpotWonAmount
                        _lastOutcome.value = finalOutcome.copy(
                            winAmount = totalPayout,
                            jackpotPayout = syncResult.jackpotWonAmount,
                            headline = "GRAND BENGAL JACKPOT! +৳$totalPayout TK"
                        )
                        _celebration.value = BonusCelebration(
                            title = "GRAND PROGRESSIVE JACKPOT!",
                            amountTk = totalPayout,
                            subtitle = "Triple Bengal Tiger 🐯🐯🐯 awarded the ৳${syncResult.jackpotWonAmount} TK Royal Jackpot Pool + ৳${finalOutcome.winAmount} TK line payout!",
                            isGrandJackpot = true
                        )
                    } else if (finalOutcome.jackpotContribution > 0L) {
                        _lastJackpotContribution.value = finalOutcome.jackpotContribution
                    }
                }
                .onFailure { err ->
                    _autoSpin.value = false
                    _statusMessage.value = err.localizedMessage ?: "Spin sync failed"
                }

            _isSpinning.value = false

            if (_autoSpin.value && _celebration.value == null) {
                delay(750L)
                val refreshedCoins = (walletState.value as? UiState.Success)?.data?.coins ?: 0L
                if (_autoSpin.value && refreshedCoins >= _selectedBet.value) {
                    spin()
                } else {
                    _autoSpin.value = false
                }
            }
        }
    }

    fun claimDailyBonus(appContext: Context) {
        if (_isClaimingBonus.value || !isDailyBonusReady.value) return
        viewModelScope.launch {
            _isClaimingBonus.value = true
            _statusMessage.value = null
            repository.claimDailyBonus(currentUserId)
                .onSuccess {
                    _bannerDismissed.value = false
                    _celebration.value = BonusCelebration(
                        title = "Daily Bonus Claimed!",
                        amountTk = GameConstants.DAILY_BONUS_COINS,
                        subtitle = "Next ৳20 TK free bonus unlocks in 24 hours."
                    )
                    val reminderOn = (walletState.value as? UiState.Success)?.data?.dailyReminderEnabled == true
                    if (reminderOn) {
                        DailyBonusReminderScheduler.scheduleReminder(
                            appContext.applicationContext,
                            System.currentTimeMillis() + GameConstants.DAILY_COOLDOWN_MILLIS
                        )
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Unable to claim daily bonus"
                }
            _isClaimingBonus.value = false
        }
    }

    fun claimVirtualTopUpBonus() {
        if (_isClaimingTopUp.value || !isTopUpBonusReady.value) return
        viewModelScope.launch {
            _isClaimingTopUp.value = true
            _statusMessage.value = null
            repository.claimVirtualTopUpBonus(currentUserId)
                .onSuccess {
                    _celebration.value = BonusCelebration(
                        title = "50% Virtual Boost Claimed!",
                        amountTk = GameConstants.VIRTUAL_TOPUP_TOTAL_COINS,
                        subtitle = "৳100 base + ৳50 (50% bonus) virtual TK coins added! Next boost unlocks in 1 hour."
                    )
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Unable to claim 50% virtual boost"
                }
            _isClaimingTopUp.value = false
        }
    }

    fun redeemReferralCode(rawCode: String) {
        if (_isRedeemingReferral.value) return
        viewModelScope.launch {
            _isRedeemingReferral.value = true
            _statusMessage.value = null
            repository.redeemReferralCode(currentUserId, rawCode)
                .onSuccess {
                    _celebration.value = BonusCelebration(
                        title = "Referral Bonus Unlocked!",
                        amountTk = GameConstants.REFERRAL_BONUS_COINS,
                        subtitle = "৳500 TK virtual coins added to your wallet!"
                    )
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Unable to redeem referral code"
                }
            _isRedeemingReferral.value = false
        }
    }

    fun toggleDailyReminder(enabled: Boolean, appContext: Context) {
        viewModelScope.launch {
            repository.setDailyReminderEnabled(currentUserId, enabled)
                .onSuccess {
                    if (enabled) {
                        val rem = remainingBonusMillis.value
                        if (rem > 0L) {
                            DailyBonusReminderScheduler.scheduleReminder(
                                appContext.applicationContext,
                                System.currentTimeMillis() + rem
                            )
                        }
                        _statusMessage.value = "24-hour Daily Bonus reminder enabled."
                    } else {
                        DailyBonusReminderScheduler.cancelReminder(appContext.applicationContext)
                        _statusMessage.value = "24-hour reminder turned off."
                    }
                }
                .onFailure { err ->
                    _statusMessage.value = err.localizedMessage ?: "Failed to update notification setting"
                }
        }
    }

    companion object {
        private const val TAG = "SlotsVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun formatCountdown(millis: Long): String {
            val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return String.format("%02d:%02d:%02d", hours, minutes, seconds)
        }
    }
}

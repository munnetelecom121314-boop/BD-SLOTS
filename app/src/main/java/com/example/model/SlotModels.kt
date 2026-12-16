package com.example.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BengalRuby
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.DhakaTeal
import com.example.ui.theme.GoldShimmer
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.ShaplaPink
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SlotSymbol(
    val id: String,
    val title: String,
    val banglaTitle: String,
    val glyph: String,
    val multiplier3x: Int,
    val multiplier2x: Int,
    val weight: Int,
    val accentColor: Color
) {
    TIGER(
        id = "TIGER",
        title = "Bengal Tiger",
        banglaTitle = "রয়্যাল টাইগার",
        glyph = "🐯",
        multiplier3x = 50,
        multiplier2x = 5,
        weight = 5,
        accentColor = RoyalGold
    ),
    LOTUS(
        id = "LOTUS",
        title = "Shapla Lily",
        banglaTitle = "শাপলা ফুল",
        glyph = "🪷",
        multiplier3x = 25,
        multiplier2x = 3,
        weight = 6,
        accentColor = ShaplaPink
    ),
    SEVEN(
        id = "SEVEN",
        title = "Ruby 777",
        banglaTitle = "লাকি ৭৭৭",
        glyph = "7",
        multiplier3x = 20,
        multiplier2x = 3,
        weight = 8,
        accentColor = BengalRuby
    ),
    CROWN(
        id = "CROWN",
        title = "Nawab Crown",
        banglaTitle = "নবাব ক্রাউন",
        glyph = "👑",
        multiplier3x = 15,
        multiplier2x = 2,
        weight = 11,
        accentColor = GoldShimmer
    ),
    RICKSHAW(
        id = "RICKSHAW",
        title = "Dhaka Star",
        banglaTitle = "ঢাকা স্টার",
        glyph = "✦",
        multiplier3x = 10,
        multiplier2x = 2,
        weight = 16,
        accentColor = DhakaTeal
    ),
    MANGO(
        id = "MANGO",
        title = "Rajshahi Mango",
        banglaTitle = "রাজশাহী আম",
        glyph = "🥭",
        multiplier3x = 6,
        multiplier2x = 1,
        weight = 24,
        accentColor = BurnishedGold
    ),
    COIN(
        id = "COIN",
        title = "Taka Coin",
        banglaTitle = "টাকা কয়েন",
        glyph = "৳",
        multiplier3x = 4,
        multiplier2x = 1,
        weight = 30,
        accentColor = RoyalGold
    );

    companion object {
        fun fromId(raw: String): SlotSymbol =
            entries.firstOrNull { it.id == raw } ?: COIN
    }
}

data class SpinOutcome(
    val grid: List<List<SlotSymbol>>, // 3 columns, each 3 rows [top, center, bottom]
    val centerPayline: List<SlotSymbol>,
    val betAmount: Long,
    val winAmount: Long,
    val jackpotContribution: Long,
    val jackpotPayout: Long = 0L,
    val headline: String,
    val isJackpot: Boolean,
    val isGrandJackpot: Boolean = false
)

data class SpinSyncResult(
    val updatedCoins: Long,
    val jackpotWonAmount: Long
)

@Keep
@IgnoreExtraProperties
data class PlayerWallet(
    val userId: String = "",
    val displayName: String = "Royal Player",
    val coins: Long = 100L,
    val totalSpins: Long = 0L,
    val totalWon: Long = 0L,
    val biggestWin: Long = 0L,
    val dailyStreak: Long = 0L,
    val lastDailyClaimAt: Timestamp? = null,
    val lastTopUpAt: Timestamp? = null,
    val dailyReminderEnabled: Boolean = false,
    val referralCode: String = "",
    val referralClaimed: Boolean = false,
    val referredByCode: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProgressiveJackpot(
    @DocumentId val id: String = "",
    val jackpotId: String = GameConstants.JACKPOT_ID,
    val poolCoins: Long = GameConstants.JACKPOT_SEED_COINS,
    val totalContributions: Long = 0L,
    val totalJackpotsWon: Long = 0L,
    val lastWinnerUid: String? = null,
    val lastWinnerName: String? = null,
    val lastWonAmount: Long = 0L,
    @ServerTimestamp val lastWonAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SpinRecordType {
    SPIN,
    DAILY_BONUS,
    REFERRAL_BONUS,
    DEPOSIT_BONUS;

    companion object {
        fun fromRaw(raw: String): SpinRecordType =
            entries.firstOrNull { it.name == raw } ?: SPIN
    }
}

@Keep
@IgnoreExtraProperties
data class SpinRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = SpinRecordType.SPIN.name,
    val betAmount: Long = 0L,
    val winAmount: Long = 0L,
    val jackpotContribution: Long = 0L,
    val jackpotPayout: Long = 0L,
    val reels: List<String> = emptyList(),
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

object GameConstants {
    const val STARTING_COINS = 100L
    const val DAILY_BONUS_COINS = 20L
    const val REFERRAL_BONUS_COINS = 500L
    const val VIRTUAL_TOPUP_BASE_COINS = 100L
    const val VIRTUAL_TOPUP_BONUS_COINS = 50L
    const val VIRTUAL_TOPUP_TOTAL_COINS = 150L
    const val DAILY_COOLDOWN_MILLIS = 24L * 60L * 60L * 1000L
    const val VIRTUAL_TOPUP_COOLDOWN_MILLIS = 60L * 60L * 1000L
    const val JACKPOT_ID = "royal_grand"
    const val JACKPOT_SEED_COINS = 5000L
    const val JACKPOT_CONTRIBUTION_PERCENT = 10L
    val BET_OPTIONS = listOf(1L, 2L, 5L, 10L, 20L)

    fun calculateJackpotContribution(betAmount: Long): Long =
        maxOf(1L, (betAmount * JACKPOT_CONTRIBUTION_PERCENT + 99L) / 100L)
}

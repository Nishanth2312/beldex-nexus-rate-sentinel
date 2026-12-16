package com.sentrix.beldex.data

import kotlin.math.abs

enum class SentrixTab(val title: String) {
    NEXUS_PORTAL("Nexus Portal"),
    AGGREGATOR("Aggregator"),
    ALERTS_ADMIN("Alerts & Admin"),
}

data class IntervalDiff(
    val label: String,
    val badge: String?,
    val diffInr: Double,
    val diffPct: Double,
    val highlighted: Boolean = false,
)

data class PricePoint(
    val label: String,
    val priceInr: Double,
    val priceUsd: Double,
    val refInr: Double,
    val refUsd: Double,
)

data class MarketSnapshot(
    val currentInr: Double = 6.41,
    val currentUsd: Double = 0.0697,
    val fxUsdInr: Double = 91.95,
    val past30mInr: Double = 6.38,
    val past30mUsd: Double = 0.0694,
    val indianExchangeInr: Double? = null,
    val sourceLabel: String = "KuCoin / CoinGecko",
    val isLiveFeed: Boolean = false,
    val updatedAtLabel: String = "--:--",
    val intervals: List<IntervalDiff> = emptyList(),
    val chartPoints: List<PricePoint> = emptyList(),
) {
    val diff30mInr: Double get() = currentInr - past30mInr
    val diff30mUsd: Double get() = currentUsd - past30mUsd
    val diff30mPct: Double get() = if (past30mInr > 0.0) ((currentInr - past30mInr) / past30mInr) * 100.0 else 0.0
    val isPositive30m: Boolean get() = diff30mInr >= 0.0
}

data class SentrixSettings(
    val nexusPremiumInr: Double = 0.45,
    val userHoldingsBdx: Double = 10000.0,
    val surgeThresholdPct: Double = 3.0,
    val targetPeakInr: Double = 7.50,
    val emailCooldownMinutes: Int = 30,
    val updateIntervalSeconds: Int = 120,
    val emailEnabled: Boolean = true,
    val emailTo: String = "nishanthvs23@gmail.com",
    val smtpHost: String = "smtp.gmail.com",
    val smsEnabled: Boolean = false,
    val smsTo: String = "",
    val telegramEnabled: Boolean = false,
    val discordEnabled: Boolean = false,
    val cloudBackendUrl: String = "",
    val themeMode: String = "system",
)

data class AlertRecord(
    val id: String,
    val timestamp: String,
    val alertType: String,
    val priceInr: Double,
    val diffPct: Double,
    val message: String,
    val channels: List<String>,
)

fun formatInr(amount: Double, decimals: Int = 2): String {
    val pattern = if (decimals == 0) "%,.0f" else "%,.${decimals}f"
    val formatted = String.format(java.util.Locale.US, pattern, abs(amount))
    return if (amount < 0) "-₹$formatted" else "₹$formatted"
}

fun formatSignedInr(amount: Double, decimals: Int = 2): String {
    val pattern = "%,.${decimals}f"
    val formatted = String.format(java.util.Locale.US, pattern, abs(amount))
    return if (amount < 0) "-₹$formatted" else "+₹$formatted"
}

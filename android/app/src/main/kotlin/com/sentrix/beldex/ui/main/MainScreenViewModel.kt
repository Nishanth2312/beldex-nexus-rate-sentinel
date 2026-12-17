package com.sentrix.beldex.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentrix.beldex.data.AlertRecord
import com.sentrix.beldex.data.DataRepository
import com.sentrix.beldex.data.MarketSnapshot
import com.sentrix.beldex.data.SentrixSettings
import com.sentrix.beldex.data.SentrixTab
import com.sentrix.beldex.data.SettingsStore
import com.sentrix.beldex.data.formatSignedInr
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SentrixUiState(
    val activeTab: SentrixTab = SentrixTab.NEXUS_PORTAL,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val snapshot: MarketSnapshot = MarketSnapshot(),
    val settings: SentrixSettings = SentrixSettings(),
    val bdxQuantityInput: String = "10000",
    val swapModeFloating: Boolean = true,
    val manualNexusOverrideInr: Double? = null,
    val chartHours: Int = 1,
    val chartInrPrimary: Boolean = true,
    val countdownSeconds: Int = 120,
    val isAdminUnlocked: Boolean = false,
    val adminUsername: String? = null,
    val adminToken: String? = null,
    val adminError: String? = null,
    val showAdminDialog: Boolean = false,
    val showNexusSyncDialog: Boolean = false,
    val scrollToLadderRequested: Boolean = false,
    val alertsHistory: List<AlertRecord> = emptyList(),
    val pendingNotification: Pair<String, String>? = null,
    val toastMessage: String? = null,
) {
    val parsedQuantity: Double
        get() {
            val trimmed = bdxQuantityInput.trim()
            if (trimmed.isEmpty() || trimmed == ".") return 0.0
            return (trimmed.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        }

    val actualInr: Double
        get() = snapshot.currentInr

    val nexusSellingPriceInr: Double
        get() = manualNexusOverrideInr ?: (snapshot.currentInr + settings.nexusPremiumInr)

    val effectiveMarginInr: Double
        get() = nexusSellingPriceInr - actualInr

    val effectiveMarginPaise: Int
        get() = (effectiveMarginInr * 100.0).roundToInt()

    val signedMarginInrText: String
        get() = formatSignedInr(effectiveMarginInr, 2)

    val paiseSignedText: String
        get() = if (effectiveMarginPaise >= 0) "+${effectiveMarginPaise}p" else "${effectiveMarginPaise}p"

    val paiseWordText: String
        get() = "${effectiveMarginPaise} Paise"

    val configPaiseText: String
        get() {
            val paise = (settings.nexusPremiumInr * 100.0).roundToInt()
            return if (paise >= 0) "+${paise}p" else "${paise}p"
        }

    val nexusSellingPriceUsd: Double
        get() = if (snapshot.fxUsdInr > 0.0) nexusSellingPriceInr / snapshot.fxUsdInr else snapshot.currentUsd

    val nexusSpreadPct: Double
        get() = if (snapshot.currentInr > 0.0) ((nexusSellingPriceInr - snapshot.currentInr) / snapshot.currentInr) * 100.0 else 0.0

    val regularPayoutInr: Double
        get() = snapshot.currentInr * parsedQuantity

    val nexusTotalPayoutInr: Double
        get() = nexusSellingPriceInr * parsedQuantity

    val nexusExtraProfitInr: Double
        get() = nexusTotalPayoutInr - regularPayoutInr

    val indianExchangeRateInr: Double
        get() = snapshot.indianExchangeInr ?: snapshot.currentInr

    val indianExchangePayoutInr: Double
        get() = indianExchangeRateInr * parsedQuantity

    val swapReceiveHeroInr: Double
        get() = if (swapModeFloating) nexusTotalPayoutInr else (settings.targetPeakInr * parsedQuantity)

    val countdownFormatted: String
        get() {
            val mins = countdownSeconds / 60
            val secs = countdownSeconds % 60
            return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
}

class MainScreenViewModel(
    private val repository: DataRepository,
    private val settingsStore: SettingsStore? = null,
    enableAutoLoop: Boolean = true,
) : ViewModel() {

    private val initialSettings = settingsStore?.loadSettings() ?: SentrixSettings()
    private val initialOverride = settingsStore?.loadManualOverride()

    private val _uiState = MutableStateFlow(
        SentrixUiState(
            settings = initialSettings,
            bdxQuantityInput = initialSettings.userHoldingsBdx.toLong().toString(),
            manualNexusOverrideInr = initialOverride,
            countdownSeconds = initialSettings.updateIntervalSeconds,
        ),
    )
    val uiState: StateFlow<SentrixUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null

    init {
        if (enableAutoLoop) {
            refreshAll(showSpinner = true)
            startCountdownTicker()
        }
    }

    fun selectTab(tab: SentrixTab) {
        _uiState.update { it.copy(activeTab = tab, scrollToLadderRequested = false) }
    }

    fun openSellingLadder() {
        _uiState.update { it.copy(activeTab = SentrixTab.AGGREGATOR, scrollToLadderRequested = true) }
    }

    fun consumeLadderScroll() {
        _uiState.update { it.copy(scrollToLadderRequested = false) }
    }

    fun updateBdxQuantity(input: String) {
        val sb = StringBuilder(input.length)
        var seenDot = false
        for (ch in input) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !seenDot) {
                sb.append(ch)
                seenDot = true
            }
        }
        _uiState.update { it.copy(bdxQuantityInput = sb.toString()) }
    }

    fun selectPresetQuantity(amount: Int) {
        _uiState.update { it.copy(bdxQuantityInput = amount.toString()) }
    }

    fun setSwapModeFloating(floating: Boolean) {
        _uiState.update { it.copy(swapModeFloating = floating) }
    }

    fun setChartHours(hours: Int) {
        _uiState.update { it.copy(chartHours = hours) }
    }

    fun toggleChartCurrency() {
        _uiState.update { it.copy(chartInrPrimary = !it.chartInrPrimary) }
    }

    fun setAdminDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showAdminDialog = visible, adminError = null) }
    }

    fun setThemeMode(mode: String) {
        val normalized = when (mode.lowercase()) {
            "light", "dark" -> mode.lowercase()
            else -> "system"
        }
        val updated = _uiState.value.settings.copy(themeMode = normalized)
        settingsStore?.saveSettings(updated)
        _uiState.update {
            it.copy(
                settings = updated,
                toastMessage = "Theme switched to ${normalized.replaceFirstChar { c -> c.uppercase() }} mode",
            )
        }
    }

    fun toggleThemeMode(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) "light" else "dark")
    }

    fun setNexusSyncDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showNexusSyncDialog = visible) }
    }

    fun applyManualNexusRate(rateInr: Double?) {
        val cleanOverride = rateInr?.takeIf { r -> r > 0.0 }
        settingsStore?.saveManualOverride(cleanOverride)
        val cfgMargin = String.format(java.util.Locale.US, "%.2f", _uiState.value.settings.nexusPremiumInr)
        _uiState.update {
            it.copy(
                manualNexusOverrideInr = cleanOverride,
                showNexusSyncDialog = false,
                toastMessage = if (cleanOverride != null) {
                    "Nexus manual rate synced: ₹${String.format(java.util.Locale.US, "%.4f", cleanOverride)}"
                } else {
                    "Reverted to dynamic Actual + ₹$cfgMargin formula"
                },
            )
        }
    }

    fun refreshAll(showSpinner: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = showSpinner && it.isLoading, isRefreshing = true) }
            val currentSettings = _uiState.value.settings
            val snapshot = repository.fetchMarketSnapshot(currentSettings)
            val alerts = repository.fetchAlertsHistory(currentSettings.cloudBackendUrl)
            _uiState.update { state ->
                val combinedAlerts = if (alerts.isNotEmpty()) alerts else state.alertsHistory
                val maybePeakAlert = checkAutomaticPeakOrSurge(snapshot, currentSettings, state.alertsHistory)
                state.copy(
                    isLoading = false,
                    isRefreshing = false,
                    snapshot = snapshot,
                    countdownSeconds = currentSettings.updateIntervalSeconds,
                    alertsHistory = if (maybePeakAlert != null) listOf(maybePeakAlert.first) + combinedAlerts else combinedAlerts,
                    pendingNotification = maybePeakAlert?.second ?: state.pendingNotification,
                )
            }
        }
    }

    fun attemptAdminLogin(username: String, password: String) {
        val cleanUser = username.trim()
        viewModelScope.launch {
            val res = repository.loginAdmin(cleanUser, password, _uiState.value.settings.cloudBackendUrl)
            res.onSuccess { token ->
                _uiState.update {
                    it.copy(
                        isAdminUnlocked = true,
                        adminUsername = cleanUser,
                        adminToken = token,
                        adminError = null,
                        showAdminDialog = false,
                        toastMessage = "Admin session unlocked ($cleanUser)",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(adminError = err.message ?: "Authentication failed")
                }
            }
        }
    }

    fun lockAdminSession() {
        _uiState.update {
            it.copy(
                isAdminUnlocked = false,
                adminUsername = null,
                adminToken = null,
                toastMessage = "Admin session locked",
            )
        }
    }

    fun updateAdminSettings(newSettings: SentrixSettings) {
        if (!_uiState.value.isAdminUnlocked) {
            _uiState.update { it.copy(showAdminDialog = true) }
            return
        }
        val cloudChanged = newSettings.cloudBackendUrl.trim() != _uiState.value.settings.cloudBackendUrl.trim()
        val sanitized = newSettings.copy(cloudBackendUrl = newSettings.cloudBackendUrl.trim())
        settingsStore?.saveSettings(sanitized)
        settingsStore?.saveManualOverride(null)
        _uiState.update {
            it.copy(
                settings = sanitized,
                manualNexusOverrideInr = null,
                toastMessage = "Admin configuration saved (+₹${String.format(java.util.Locale.US, "%.2f", sanitized.nexusPremiumInr)})",
            )
        }
        if (cloudChanged) {
            refreshAll(showSpinner = false)
        }
    }

    fun triggerSimulatedSurge(pct: Double, dispatchAlerts: Boolean = true) {
        if (!_uiState.value.isAdminUnlocked) {
            _uiState.update { it.copy(showAdminDialog = true) }
            return
        }
        viewModelScope.launch {
            val baseInr = _uiState.value.snapshot.currentInr
            val token = _uiState.value.adminToken
            val (simSnapshot, record) = repository.simulateSurge(
                pct,
                dispatchAlerts,
                baseInr,
                token,
                _uiState.value.settings.cloudBackendUrl,
            )
            val notifTitle = if (simSnapshot.currentInr >= _uiState.value.settings.targetPeakInr) {
                "URGENT PEAK ₹7.50+ BELDEX SELL ALERT!"
            } else {
                "SENTRIX: +${String.format(java.util.Locale.US, "%.1f", pct)}% 30m Surge Alert"
            }
            val notifBody = "BDX reached ₹${String.format(java.util.Locale.US, "%.2f", simSnapshot.currentInr)} (Nexus Sell: ₹${String.format(java.util.Locale.US, "%.2f", simSnapshot.currentInr + _uiState.value.settings.nexusPremiumInr)})"
            _uiState.update {
                it.copy(
                    snapshot = simSnapshot,
                    alertsHistory = listOf(record) + it.alertsHistory,
                    pendingNotification = if (dispatchAlerts) (notifTitle to notifBody) else null,
                    toastMessage = "Simulated +$pct% surge applied (${record.alertType})",
                )
            }
        }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun consumeNotification() {
        _uiState.update { it.copy(pendingNotification = null) }
    }

    private fun checkAutomaticPeakOrSurge(
        snapshot: MarketSnapshot,
        settings: SentrixSettings,
        existing: List<AlertRecord>,
    ): Pair<AlertRecord, Pair<String, String>>? {
        val peakCrossed = snapshot.currentInr >= settings.targetPeakInr
        val surgeCrossed = snapshot.diff30mPct >= settings.surgeThresholdPct
        if (!peakCrossed && !surgeCrossed) return null
        if (existing.isNotEmpty()) return null

        val alertType = if (peakCrossed) "PEAK ₹7.50+" else "30M SURGE"
        val title = if (peakCrossed) {
            "URGENT PEAK ₹${String.format(java.util.Locale.US, "%.2f", settings.targetPeakInr)}+ BELDEX SELL ALERT!"
        } else {
            "SENTRIX: BDX +${String.format(java.util.Locale.US, "%.2f", snapshot.diff30mPct)}% 30m Surge"
        }
        val msg = "Spot ₹${String.format(java.util.Locale.US, "%.2f", snapshot.currentInr)} | Nexus Sell ₹${String.format(java.util.Locale.US, "%.2f", snapshot.currentInr + settings.nexusPremiumInr)}"
        val record = AlertRecord(
            id = "auto-${System.currentTimeMillis()}",
            timestamp = snapshot.updatedAtLabel,
            alertType = alertType,
            priceInr = snapshot.currentInr,
            diffPct = snapshot.diff30mPct,
            message = msg,
            channels = buildList {
                add("PUSH")
                if (settings.emailEnabled) add("EMAIL")
                if (settings.smsEnabled) add("SMS")
                if (settings.telegramEnabled) add("TELEGRAM")
            },
        )
        return record to (title to msg)
    }

    private fun startCountdownTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val next = _uiState.value.countdownSeconds - 1
                if (next <= 0) {
                    refreshAll(showSpinner = false)
                } else {
                    _uiState.update { it.copy(countdownSeconds = next) }
                }
            }
        }
    }
}

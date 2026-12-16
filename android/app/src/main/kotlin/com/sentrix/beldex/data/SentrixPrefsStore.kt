package com.sentrix.beldex.data

import android.content.Context

interface SettingsStore {
    fun loadSettings(): SentrixSettings
    fun saveSettings(settings: SentrixSettings)
    fun loadManualOverride(): Double?
    fun saveManualOverride(rateInr: Double?)
}

class AndroidPrefsStore(context: Context) : SettingsStore {
    private val prefs = context.getSharedPreferences("sentrix_beldex_prefs", Context.MODE_PRIVATE)

    override fun loadSettings(): SentrixSettings {
        return SentrixSettings(
            nexusPremiumInr = prefs.getString("nexus_premium_inr", null)?.toDoubleOrNull() ?: 0.45,
            userHoldingsBdx = prefs.getString("user_holdings_bdx", null)?.toDoubleOrNull() ?: 10000.0,
            surgeThresholdPct = prefs.getString("surge_threshold_pct", null)?.toDoubleOrNull() ?: 3.0,
            targetPeakInr = prefs.getString("target_peak_inr", null)?.toDoubleOrNull() ?: 7.50,
            emailCooldownMinutes = prefs.getInt("email_cooldown_minutes", 30),
            updateIntervalSeconds = prefs.getInt("update_interval_seconds", 120),
            emailEnabled = prefs.getBoolean("email_enabled", true),
            emailTo = prefs.getString("email_to", "nishanthvs23@gmail.com") ?: "nishanthvs23@gmail.com",
            smsEnabled = prefs.getBoolean("sms_enabled", false),
            cloudBackendUrl = prefs.getString("cloud_backend_url", "") ?: "",
            themeMode = prefs.getString("theme_mode", "system") ?: "system",
        )
    }

    override fun saveSettings(settings: SentrixSettings) {
        prefs.edit()
            .putString("nexus_premium_inr", settings.nexusPremiumInr.toString())
            .putString("user_holdings_bdx", settings.userHoldingsBdx.toString())
            .putString("surge_threshold_pct", settings.surgeThresholdPct.toString())
            .putString("target_peak_inr", settings.targetPeakInr.toString())
            .putInt("email_cooldown_minutes", settings.emailCooldownMinutes)
            .putInt("update_interval_seconds", settings.updateIntervalSeconds)
            .putBoolean("email_enabled", settings.emailEnabled)
            .putString("email_to", settings.emailTo)
            .putBoolean("sms_enabled", settings.smsEnabled)
            .putString("cloud_backend_url", settings.cloudBackendUrl.trim())
            .putString("theme_mode", settings.themeMode)
            .apply()
    }

    override fun loadManualOverride(): Double? {
        val raw = prefs.getString("manual_nexus_override_inr", null)?.toDoubleOrNull()
        return raw?.takeIf { it > 0.0 }
    }

    override fun saveManualOverride(rateInr: Double?) {
        prefs.edit().apply {
            if (rateInr != null && rateInr > 0.0) {
                putString("manual_nexus_override_inr", rateInr.toString())
            } else {
                remove("manual_nexus_override_inr")
            }
        }.apply()
    }
}

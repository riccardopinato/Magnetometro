package com.tuonome.magnetometalli

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class AppSettings(
    val language: String = "system",
    val theme: String = "system",
    val unit: String = "ut",
    val threshold: Float = 15f,
    val baseline: Float? = null,
    val sessionRunning: Boolean = false,
    val adsFreeUntilMs: Long = 0L,
    val proVerifiedCache: Boolean = false,
    val onboardingDone: Boolean = false
)

class SettingsStore(context: Context) {
    private val preferences: SharedPreferences =
        context.applicationContext.getSharedPreferences("magnetometalli_prefs", Context.MODE_PRIVATE)

    private fun read(): AppSettings = AppSettings(
        language = preferences.getString("app_language", "system") ?: "system",
        theme = preferences.getString("theme_mode", "system") ?: "system",
        unit = (preferences.getString("app_unit", "ut") ?: "ut").let { if (it == "gauss") "gauss" else "ut" },
        threshold = preferences.getFloat("alarm_threshold", 15f).coerceIn(2f, 200f),
        baseline = if (preferences.contains("environment_baseline")) preferences.getFloat("environment_baseline", 0f) else null,
        sessionRunning = false,
        adsFreeUntilMs = preferences.getLong("reward_until_ms", 0L),
        proVerifiedCache = preferences.getBoolean("pro_verified_cache", false),
        onboardingDone = preferences.getBoolean("onboarding_completed", false)
    )

    private val mutable = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = mutable

    fun language(value: String) {
        if (value !in setOf("system", "en", "it", "fr", "es", "de", "pt")) return
        preferences.edit().putString("app_language", value).apply()
        mutable.value = mutable.value.copy(language = value)
    }

    fun theme(value: String) {
        if (value !in setOf("system", "dark", "light")) return
        preferences.edit().putString("theme_mode", value).apply()
        mutable.value = mutable.value.copy(theme = value)
    }

    fun unit(value: String) {
        if (value !in setOf("ut", "gauss")) return
        preferences.edit().putString("app_unit", value).apply()
        mutable.value = mutable.value.copy(unit = value)
    }

    fun threshold(value: Float) {
        val safe = value.coerceIn(2f, 200f)
        preferences.edit().putFloat("alarm_threshold", safe).apply()
        mutable.value = mutable.value.copy(threshold = safe)
    }

    fun baseline(value: Float?) {
        val editor = preferences.edit()
        if (value == null) editor.remove("environment_baseline")
        else editor.putFloat("environment_baseline", value)
        editor.apply()
        mutable.value = mutable.value.copy(baseline = value)
    }

    fun sessionRunning(value: Boolean) { mutable.value = mutable.value.copy(sessionRunning = value) }

    fun grantNoAds24Hours() {
        val expiry = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
        preferences.edit().putLong("reward_until_ms", expiry).apply()
        mutable.value = mutable.value.copy(adsFreeUntilMs = expiry)
    }

    fun setVerifiedPro(value: Boolean) {
        // Only BillingManager may invoke this method after an authoritative Play query.
        preferences.edit().putBoolean("pro_verified_cache", value).apply()
        mutable.value = mutable.value.copy(proVerifiedCache = value)
    }

    /** Clears only app-owned local settings. Google Play entitlements and Google SDK data live with their providers. */
    fun resetAllLocalSettings() {
        preferences.edit().clear().commit()
        mutable.value = AppSettings()
    }

    fun onboardingDone() {
        preferences.edit().putBoolean("onboarding_completed", true).apply()
        mutable.value = mutable.value.copy(onboardingDone = true)
    }

    fun adsSuppressed(now: Long = System.currentTimeMillis()): Boolean =
        mutable.value.proVerifiedCache || mutable.value.adsFreeUntilMs > now
}

data class Reading(
    val timestampMs: Long,
    val fieldMicroTesla: Float,
    val anomalyMicroTesla: Float,
    val accuracy: Int
)

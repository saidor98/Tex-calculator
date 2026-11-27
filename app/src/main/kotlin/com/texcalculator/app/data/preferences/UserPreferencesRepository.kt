package com.texcalculator.app.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    BENGALI("bn", "বাংলা")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class NumberFormatStyle {
    SOUTH_ASIAN,
    INTERNATIONAL
}

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val numberFormatStyle: NumberFormatStyle = NumberFormatStyle.SOUTH_ASIAN,
    val defaultCountryCode: String = "BD",
    val defaultTaxYear: String = "2025-2026",
    val defaultCurrencyCode: String = "BDT",
    val hasCompletedOnboarding: Boolean = false,
    val lastRuleSyncEpochMillis: Long = 0L,
    val lastRuleSyncStatus: String = "Offline Bundled"
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NUMBER_FORMAT = stringPreferencesKey("number_format_style")
        val DEFAULT_COUNTRY = stringPreferencesKey("default_country_code")
        val DEFAULT_TAX_YEAR = stringPreferencesKey("default_tax_year")
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency_code")
        val ONBOARDING_DONE = booleanPreferencesKey("has_completed_onboarding")
        val LAST_RULE_SYNC = longPreferencesKey("last_rule_sync_epoch")
        val LAST_RULE_SYNC_STATUS = stringPreferencesKey("last_rule_sync_status")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] }
                ?: AppLanguage.ENGLISH,
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
            }.getOrDefault(ThemeMode.SYSTEM),
            numberFormatStyle = runCatching {
                NumberFormatStyle.valueOf(prefs[Keys.NUMBER_FORMAT] ?: NumberFormatStyle.SOUTH_ASIAN.name)
            }.getOrDefault(NumberFormatStyle.SOUTH_ASIAN),
            defaultCountryCode = prefs[Keys.DEFAULT_COUNTRY] ?: "BD",
            defaultTaxYear = prefs[Keys.DEFAULT_TAX_YEAR] ?: "2025-2026",
            defaultCurrencyCode = prefs[Keys.DEFAULT_CURRENCY] ?: "BDT",
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            lastRuleSyncEpochMillis = prefs[Keys.LAST_RULE_SYNC] ?: 0L,
            lastRuleSyncStatus = prefs[Keys.LAST_RULE_SYNC_STATUS] ?: "Offline Bundled"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setNumberFormatStyle(style: NumberFormatStyle) {
        dataStore.edit { it[Keys.NUMBER_FORMAT] = style.name }
    }

    suspend fun setDefaultJurisdiction(countryCode: String, currencyCode: String) {
        dataStore.edit {
            it[Keys.DEFAULT_COUNTRY] = countryCode
            it[Keys.DEFAULT_CURRENCY] = currencyCode
        }
    }

    suspend fun setDefaultTaxYear(taxYear: String) {
        dataStore.edit { it[Keys.DEFAULT_TAX_YEAR] = taxYear }
    }

    suspend fun setDefaultCurrency(currencyCode: String) {
        dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currencyCode }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
    }

    suspend fun updateRuleSyncStatus(epochMillis: Long, status: String) {
        dataStore.edit {
            it[Keys.LAST_RULE_SYNC] = epochMillis
            it[Keys.LAST_RULE_SYNC_STATUS] = status
        }
    }
}

package com.texcalculator.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.data.preferences.ThemeMode
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.ui.ActiveCalculationState
import com.texcalculator.app.ui.screens.*
import com.texcalculator.app.ui.theme.TexCalculatorTheme
import com.texcalculator.engine.TaxCalculationEngine
import com.texcalculator.engine.model.CalculationOutcome
import com.texcalculator.engine.model.PersonalIncomeTaxRequest
import com.texcalculator.engine.model.TaxpayerCategory
import com.texcalculator.engine.rules.BundledRuleCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class ComposeScreensUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun onboardingScreen_stepsAndCompletionWork() {
        var finished = false
        composeRule.setContent {
            TexCalculatorTheme(ThemeMode.LIGHT) {
                OnboardingScreen(
                    onFinish = { finished = true },
                    onOpenLanguage = {}
                )
            }
        }
        composeRule.onNodeWithText("Official Rules. Exact Numbers.").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Zero Floating-Point Drift").assertIsDisplayed()
        composeRule.onNodeWithText("Continue").performClick()
        composeRule.onNodeWithText("Get Started").performClick()
        assertTrue(finished)
    }

    @Test
    fun languageSelection_switchesToBengali() {
        var selected = AppLanguage.ENGLISH
        composeRule.setContent {
            TexCalculatorTheme(ThemeMode.LIGHT) {
                LanguageSelectionScreen(
                    currentLanguage = selected,
                    numberFormatStyle = NumberFormatStyle.SOUTH_ASIAN,
                    onSelectLanguage = { selected = it },
                    onBack = null,
                    onContinue = {}
                )
            }
        }
        composeRule.onNodeWithText("বাংলা").performClick()
        assertEquals(AppLanguage.BENGALI, selected)
    }

    @Test
    fun countrySelection_showsUnsupportedBannerForUnverifiedCountry() {
        composeRule.setContent {
            TexCalculatorTheme(ThemeMode.LIGHT) {
                CountrySelectionScreen(
                    jurisdictions = BundledRuleCatalog.jurisdictions,
                    preferences = UserPreferences(),
                    onSelectJurisdiction = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("Bangladesh").assertIsDisplayed()
        composeRule.onNodeWithText("United States").assertIsDisplayed()
        composeRule.onAllNodesWithText("Tax rules are not yet verified for this country.").onFirst().assertIsDisplayed()
    }

    @Test
    fun incomeTaxInputAndResultScreens_renderRealCalculatedTax() {
        val bd = BundledRuleCatalog.jurisdictions.first { it.countryCode == "BD" }
        val pack = BundledRuleCatalog.rulePacks.first { it.id == "bd-income-tax-2026-27" }
        val outcome = TaxCalculationEngine().calculatePersonalIncomeTax(
            bd,
            pack,
            PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("1200000"),
                eligibleInvestments = BigDecimal("240000")
            )
        ) as CalculationOutcome.Success

        composeRule.setContent {
            TexCalculatorTheme(ThemeMode.DARK) {
                IncomeTaxResultScreen(
                    preferences = UserPreferences(themeMode = ThemeMode.DARK),
                    state = ActiveCalculationState(
                        recordId = 1L,
                        title = "Salary Estimate",
                        output = outcome.result
                    ),
                    onToggleSave = {},
                    onOpenBracketBreakdown = {},
                    onOpenRuleDetails = {},
                    onExportPdf = {},
                    onPrintPdf = {},
                    onShareText = {},
                    onBack = {}
                )
            }
        }
        composeRule.onAllNodesWithText("৳ 21,000.00").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("View Bracket Breakdown").assertIsDisplayed()
    }

    @Test
    fun settingsAndHistoryEmptyStates_renderCleanly() {
        composeRule.setContent {
            TexCalculatorTheme(ThemeMode.LIGHT) {
                SettingsScreen(
                    preferences = UserPreferences(),
                    onSetThemeMode = {},
                    onSetNumberFormat = {},
                    onSetDefaultCurrency = {},
                    onOpenLanguage = {},
                    onOpenCountry = {},
                    onOpenTaxYear = {},
                    onOpenRuleDetails = {},
                    onExportCsv = {},
                    onClearHistory = {},
                    onOpenAbout = {},
                    onOpenPrivacy = {}
                )
            }
        }
        composeRule.onNodeWithText("Settings").assertIsDisplayed()
        composeRule.onNodeWithText("Dark").assertIsDisplayed()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText("Privacy & Disclaimer"))
        composeRule.onNodeWithText("Privacy & Disclaimer").assertIsDisplayed()
    }
}

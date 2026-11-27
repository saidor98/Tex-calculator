package com.texcalculator.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.texcalculator.app.R
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.ui.TexAppViewModel
import com.texcalculator.app.ui.screens.*
import com.texcalculator.engine.model.TaxType

private data class BottomTabItem(
    val route: String,
    val labelRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val bottomTabs = listOf(
    BottomTabItem(TexRoutes.HOME, R.string.nav_home, Icons.Filled.Home),
    BottomTabItem(TexRoutes.CATEGORIES, R.string.nav_calculators, Icons.Filled.Calculate),
    BottomTabItem(TexRoutes.HISTORY, R.string.nav_history, Icons.Filled.History),
    BottomTabItem(TexRoutes.SETTINGS, R.string.nav_settings, Icons.Filled.Settings)
)

@Composable
fun TexNavHost(viewModel: TexAppViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val prefs by viewModel.preferences.collectAsState()
    val jurisdictions by viewModel.jurisdictions.collectAsState()
    val activeRulePacks by viewModel.activeRulePacks.collectAsState()
    val recentCalculations by viewModel.recentCalculations.collectAsState()
    val savedCalculations by viewModel.savedCalculations.collectAsState()
    val allCalculations by viewModel.allCalculations.collectAsState()
    val activeCalculation by viewModel.activeCalculation.collectAsState()
    val selectedRuleVersions by viewModel.selectedRuleVersions.collectAsState()
    val isSyncingRules by viewModel.isSyncingRules.collectAsState()

    val activeJurisdiction = remember(jurisdictions, prefs.defaultCountryCode) {
        jurisdictions.firstOrNull { it.countryCode == prefs.defaultCountryCode }
            ?: jurisdictions.firstOrNull { it.countryCode == "BD" }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TexRoutes.SPLASH,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TexRoutes.SPLASH) {
                SplashScreen(
                    hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                    onNavigateNext = { onboarded ->
                        val next = if (onboarded) TexRoutes.HOME else TexRoutes.ONBOARDING
                        navController.navigate(next) {
                            popUpTo(TexRoutes.SPLASH) { inclusive = true }
                        }
                    }
                )
            }

            composable(TexRoutes.ONBOARDING) {
                OnboardingScreen(
                    onFinish = {
                        viewModel.completeOnboarding()
                        navController.navigate(TexRoutes.HOME) {
                            popUpTo(TexRoutes.ONBOARDING) { inclusive = true }
                        }
                    },
                    onOpenLanguage = { navController.navigate(TexRoutes.LANGUAGE) }
                )
            }

            composable(TexRoutes.LANGUAGE) {
                LanguageSelectionScreen(
                    currentLanguage = prefs.language,
                    numberFormatStyle = prefs.numberFormatStyle,
                    onSelectLanguage = viewModel::setLanguage,
                    onBack = { navController.popBackStack() },
                    onContinue = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.COUNTRY) {
                CountrySelectionScreen(
                    jurisdictions = jurisdictions,
                    preferences = prefs,
                    onSelectJurisdiction = { j -> viewModel.selectJurisdiction(j.countryCode, j.currencyCode) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.TAX_YEAR) {
                TaxYearSelectionScreen(
                    rulePacks = activeRulePacks,
                    preferences = prefs,
                    onSelectTaxYear = viewModel::selectTaxYear,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.HOME) {
                HomeDashboardScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeRulePacks = activeRulePacks,
                    recentCalculations = recentCalculations,
                    savedCalculations = savedCalculations,
                    onToggleLanguage = {
                        val next = if (prefs.language == AppLanguage.ENGLISH) AppLanguage.BENGALI else AppLanguage.ENGLISH
                        viewModel.setLanguage(next)
                    },
                    onOpenCountry = { navController.navigate(TexRoutes.COUNTRY) },
                    onOpenTaxYear = { navController.navigate(TexRoutes.TAX_YEAR) },
                    onOpenRuleDetails = { id ->
                        viewModel.inspectRulePack(id)
                        navController.navigate(TexRoutes.ruleDetails(id))
                    },
                    onOpenSaved = { navController.navigate(TexRoutes.SAVED) },
                    onOpenHistory = { navController.navigate(TexRoutes.HISTORY) },
                    onOpenCalculationDetails = { id -> navController.navigate(TexRoutes.calculationDetails(id)) },
                    onNavigateRoute = { route -> navController.navigate(route) }
                )
            }

            composable(TexRoutes.CATEGORIES) {
                CalculatorCategoriesScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    onNavigateRoute = { route -> navController.navigate(route) }
                )
            }

            composable(TexRoutes.INCOME_TAX_INPUT) {
                PersonalIncomeTaxInputScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onOpenCountry = { navController.navigate(TexRoutes.COUNTRY) },
                    onOpenTaxYear = { navController.navigate(TexRoutes.TAX_YEAR) },
                    onOpenRuleDetails = {
                        viewModel.inspectRulePack("bd-income-tax-2026-27")
                        navController.navigate(TexRoutes.ruleDetails("bd-income-tax-2026-27"))
                    },
                    onCalculate = { req, title ->
                        viewModel.calculatePersonalIncomeTax(req, title) {
                            navController.navigate(TexRoutes.INCOME_TAX_RESULT)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.INCOME_TAX_RESULT) {
                IncomeTaxResultScreen(
                    preferences = prefs,
                    state = activeCalculation,
                    onToggleSave = viewModel::toggleSavedActive,
                    onOpenBracketBreakdown = { navController.navigate(TexRoutes.BRACKET_BREAKDOWN) },
                    onOpenRuleDetails = { id ->
                        viewModel.inspectRulePack(id)
                        navController.navigate(TexRoutes.ruleDetails(id))
                    },
                    onExportPdf = {
                        activeCalculation.output?.let { out ->
                            viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis)
                        }
                    },
                    onPrintPdf = {
                        activeCalculation.output?.let { out ->
                            viewModel.printSummaryPdf(context, activeCalculation.title, out, activeCalculation.timestampMillis)
                        }
                    },
                    onShareText = {
                        activeCalculation.output?.let { out ->
                            viewModel.shareSummaryText(context, activeCalculation.title, out)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.BRACKET_BREAKDOWN) {
                TaxBracketBreakdownScreen(
                    preferences = prefs,
                    state = activeCalculation,
                    onExportPdf = {
                        activeCalculation.output?.let { out ->
                            viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis)
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.VAT) {
                VatCalculatorScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculateVat = { req, title -> viewModel.calculateVat(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.GST) {
                IndirectCustomTaxScreen(
                    taxType = TaxType.GST,
                    screenTitle = stringResource(R.string.calc_gst),
                    noticeText = stringResource(R.string.gst_bd_notice),
                    showLocalSurtax = false,
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculate = { req, title -> viewModel.calculateIndirect(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.INCLUSIVE_EXCLUSIVE) {
                IndirectCustomTaxScreen(
                    taxType = TaxType.INCLUSIVE_EXCLUSIVE,
                    screenTitle = stringResource(R.string.calc_inclusive_exclusive),
                    noticeText = null,
                    showLocalSurtax = false,
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculate = { req, title -> viewModel.calculateIndirect(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.BUSINESS_TAX) {
                BusinessTaxScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculateBusiness = { req, title -> viewModel.calculateBusinessTax(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.SALES_TAX) {
                IndirectCustomTaxScreen(
                    taxType = TaxType.SALES_TAX,
                    screenTitle = stringResource(R.string.calc_sales_tax),
                    noticeText = stringResource(R.string.sales_tax_notice),
                    showLocalSurtax = true,
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculate = { req, title -> viewModel.calculateIndirect(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.WITHHOLDING_TAX) {
                WithholdingTaxScreen(
                    preferences = prefs,
                    activeJurisdiction = activeJurisdiction,
                    activeCalculation = activeCalculation,
                    onCalculateWithholding = { req, title -> viewModel.calculateWithholding(req, title) },
                    onToggleSave = viewModel::toggleSavedActive,
                    onExportPdf = { out -> viewModel.exportPdfAndShare(context, activeCalculation.title, out, activeCalculation.timestampMillis) },
                    onShare = { out -> viewModel.shareSummaryText(context, activeCalculation.title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.HISTORY) {
                CalculationHistoryScreen(
                    records = allCalculations,
                    preferences = prefs,
                    onOpenDetails = { id -> navController.navigate(TexRoutes.calculationDetails(id)) },
                    onToggleSave = viewModel::toggleSavedById,
                    onDuplicate = viewModel::duplicateCalculation,
                    onRecalculate = { id ->
                        viewModel.recalculateCalculation(id) { newId ->
                            navController.navigate(TexRoutes.calculationDetails(newId))
                        }
                    },
                    onDelete = viewModel::deleteCalculation,
                    onClearAll = viewModel::clearAllHistory,
                    onExportCsv = { viewModel.exportAllHistoryCsv(context) }
                )
            }

            composable(TexRoutes.SAVED) {
                SavedCalculationsScreen(
                    records = savedCalculations,
                    preferences = prefs,
                    onOpenDetails = { id -> navController.navigate(TexRoutes.calculationDetails(id)) },
                    onRename = viewModel::renameCalculation,
                    onDuplicate = viewModel::duplicateCalculation,
                    onRecalculate = { id ->
                        viewModel.recalculateCalculation(id) { newId ->
                            navController.navigate(TexRoutes.calculationDetails(newId))
                        }
                    },
                    onRemoveSave = viewModel::toggleSavedById,
                    onExportCsv = { viewModel.exportAllHistoryCsv(context) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = TexRoutes.CALCULATION_DETAILS,
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { backStackEntry ->
                val id = backStackEntry.arguments?.getLong("id") ?: -1L
                val entity by viewModel.observeCalculationEntity(id).collectAsState(initial = null)
                val decoded = remember(entity) { entity?.let { viewModel.decodeOutput(it) } }
                CalculationDetailsScreen(
                    entity = entity,
                    decodedOutput = decoded,
                    preferences = prefs,
                    onRename = viewModel::renameCalculation,
                    onDuplicate = viewModel::duplicateCalculation,
                    onRecalculate = { recId ->
                        viewModel.recalculateCalculation(recId) { newId ->
                            navController.navigate(TexRoutes.calculationDetails(newId))
                        }
                    },
                    onOpenRuleDetails = { rulePackId ->
                        viewModel.inspectRulePack(rulePackId)
                        navController.navigate(TexRoutes.ruleDetails(rulePackId))
                    },
                    onExportPdf = { title, out, ts -> viewModel.exportPdfAndShare(context, title, out, ts) },
                    onPrintPdf = { title, out, ts -> viewModel.printSummaryPdf(context, title, out, ts) },
                    onShareText = { title, out -> viewModel.shareSummaryText(context, title, out) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = TexRoutes.RULE_DETAILS,
                arguments = listOf(navArgument("rulePackId") { type = NavType.StringType })
            ) { backStackEntry ->
                val packId = backStackEntry.arguments?.getString("rulePackId") ?: "bd-income-tax-2026-27"
                LaunchedEffect(packId) { viewModel.inspectRulePack(packId) }
                TaxRuleDetailsScreen(
                    activeRulePacks = activeRulePacks,
                    selectedVersions = selectedRuleVersions,
                    isSyncing = isSyncingRules,
                    lastSyncStatus = prefs.lastRuleSyncStatus,
                    onSelectRulePack = viewModel::inspectRulePack,
                    onSyncRules = viewModel::syncRulesNow,
                    onRollbackVersion = viewModel::rollbackRuleVersion,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(TexRoutes.SETTINGS) {
                SettingsScreen(
                    preferences = prefs,
                    onSetThemeMode = viewModel::setThemeMode,
                    onSetNumberFormat = viewModel::setNumberFormatStyle,
                    onSetDefaultCurrency = viewModel::setDefaultCurrency,
                    onOpenLanguage = { navController.navigate(TexRoutes.LANGUAGE) },
                    onOpenCountry = { navController.navigate(TexRoutes.COUNTRY) },
                    onOpenTaxYear = { navController.navigate(TexRoutes.TAX_YEAR) },
                    onOpenRuleDetails = { navController.navigate(TexRoutes.ruleDetails("bd-income-tax-2026-27")) },
                    onExportCsv = { viewModel.exportAllHistoryCsv(context) },
                    onClearHistory = viewModel::clearAllHistory,
                    onOpenAbout = { navController.navigate(TexRoutes.ABOUT) },
                    onOpenPrivacy = { navController.navigate(TexRoutes.PRIVACY) }
                )
            }

            composable(TexRoutes.ABOUT) {
                AboutScreen(onBack = { navController.popBackStack() })
            }

            composable(TexRoutes.PRIVACY) {
                PrivacyDisclaimerScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

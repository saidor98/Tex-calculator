package com.texcalculator.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.texcalculator.app.R
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.domain.format.MoneyFormatter
import com.texcalculator.app.ui.ActiveCalculationState
import com.texcalculator.app.ui.components.*
import com.texcalculator.app.ui.theme.*
import com.texcalculator.engine.model.PersonalIncomeTaxRequest
import com.texcalculator.engine.model.TaxJurisdiction
import com.texcalculator.engine.model.TaxpayerCategory
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonalIncomeTaxInputScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeCalculation: ActiveCalculationState,
    onOpenCountry: () -> Unit,
    onOpenTaxYear: () -> Unit,
    onOpenRuleDetails: () -> Unit,
    onCalculate: (PersonalIncomeTaxRequest, String) -> Unit,
    onBack: () -> Unit
) {
    var category by remember { mutableStateOf(TaxpayerCategory.GENERAL) }
    var isMonthly by remember { mutableStateOf(false) }
    var salaryText by remember { mutableStateOf("1200000") }
    var businessText by remember { mutableStateOf("") }
    var rentalText by remember { mutableStateOf("") }
    var otherText by remember { mutableStateOf("") }
    var applySalaryExemption by remember { mutableStateOf(true) }
    var customExemptText by remember { mutableStateOf("") }
    var investmentsText by remember { mutableStateOf("240000") }
    var tdsText by remember { mutableStateOf("") }
    var netWealthText by remember { mutableStateOf("") }
    var disabledDependent by remember { mutableStateOf(false) }
    var newTaxpayer by remember { mutableStateOf(false) }
    var multiVehicleOrProperty by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val symbol = activeJurisdiction?.currencySymbol ?: "৳"
    val invalidNumMsg = stringResource(R.string.invalid_number_error)
    val defaultTitle = stringResource(R.string.calc_personal_income) + " (${preferences.defaultTaxYear})"

    fun parseOrError(text: String): BigDecimal? {
        if (text.isBlank()) return BigDecimal.ZERO
        val bd = text.toBigDecimalOrNull() ?: return null
        return if (bd < BigDecimal.ZERO) null else bd
    }

    Scaffold(
        topBar = {
            TexTopBar(
                title = stringResource(R.string.calc_personal_income),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenRuleDetails) {
                        Icon(Icons.Filled.Info, contentDescription = stringResource(R.string.view_rule_details))
                    }
                    TextButton(onClick = {
                        salaryText = ""
                        businessText = ""
                        rentalText = ""
                        otherText = ""
                        customExemptText = ""
                        investmentsText = ""
                        tdsText = ""
                        netWealthText = ""
                        validationError = null
                    }) {
                        Text(stringResource(R.string.reset_fields))
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                Box(modifier = Modifier.fillMaxWidth().padding(TexSpacing.md)) {
                    Button(
                        onClick = {
                            val sal = parseOrError(salaryText)
                            val bus = parseOrError(businessText)
                            val ren = parseOrError(rentalText)
                            val oth = parseOrError(otherText)
                            val cex = parseOrError(customExemptText)
                            val inv = parseOrError(investmentsText)
                            val tds = parseOrError(tdsText)
                            val wealth = parseOrError(netWealthText)
                            if (listOf(sal, bus, ren, oth, cex, inv, tds, wealth).any { it == null }) {
                                validationError = invalidNumMsg
                                return@Button
                            }
                            validationError = null
                            onCalculate(
                                PersonalIncomeTaxRequest(
                                    jurisdictionCode = preferences.defaultCountryCode,
                                    taxYear = preferences.defaultTaxYear,
                                    taxpayerCategory = category,
                                    hasDisabledDependent = disabledDependent,
                                    isNewTaxpayer = newTaxpayer,
                                    isMonthlyInput = isMonthly,
                                    salaryIncome = sal!!,
                                    businessIncome = bus!!,
                                    rentalIncome = ren!!,
                                    otherIncome = oth!!,
                                    applyStandardSalaryExemption = applySalaryExemption,
                                    customExemptions = cex!!,
                                    eligibleInvestments = inv!!,
                                    tdsAndAdvanceTaxPaid = tds!!,
                                    declaredNetWealth = wealth!!,
                                    hasMultipleVehiclesOrLargeProperty = multiVehicleOrProperty
                                ),
                                defaultTitle
                            )
                        },
                        enabled = !activeCalculation.isLoading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        if (activeCalculation.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.calculate_income_tax))
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = onOpenCountry,
                    label = { Text("${activeJurisdiction?.flagEmoji ?: "🇧🇩"} ${preferences.defaultCountryCode} ($symbol)") }
                )
                AssistChip(
                    onClick = onOpenTaxYear,
                    label = { Text(preferences.defaultTaxYear) }
                )
            }

            if (activeJurisdiction != null && !activeJurisdiction.isEnabled) {
                TexInfoBanner(
                    message = stringResource(R.string.unsupported_country_msg),
                    actionLabel = stringResource(R.string.switch_to_verified),
                    onAction = onOpenCountry
                )
            }

            val err = validationError ?: activeCalculation.errorMessage
            if (err != null) {
                TexErrorBanner(message = err)
            }

            TexCard {
                Text(stringResource(R.string.taxpayer_category), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val cats = listOf(
                        TaxpayerCategory.GENERAL to R.string.cat_general,
                        TaxpayerCategory.WOMAN_OR_SENIOR_65 to R.string.cat_woman_senior,
                        TaxpayerCategory.DISABLED_OR_THIRD_GENDER to R.string.cat_disabled_third,
                        TaxpayerCategory.GAZETTED_FREEDOM_FIGHTER to R.string.cat_freedom_fighter
                    )
                    cats.forEach { (item, res) ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(stringResource(res)) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isMonthly,
                        onClick = { isMonthly = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(stringResource(R.string.period_annual)) }
                    SegmentedButton(
                        selected = isMonthly,
                        onClick = { isMonthly = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(stringResource(R.string.period_monthly)) }
                }
            }

            TexCard {
                Text(stringResource(R.string.income_sources), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.salary_income), salaryText, { salaryText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.business_income), businessText, { businessText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.rental_income), rentalText, { rentalText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.other_income), otherText, { otherText = it }, prefixText = symbol)
            }

            TexCard {
                Text(stringResource(R.string.deductions_exemptions), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        stringResource(R.string.apply_salary_exemption),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Switch(checked = applySalaryExemption, onCheckedChange = { applySalaryExemption = it })
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.custom_exemptions), customExemptText, { customExemptText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.eligible_investments), investmentsText, { investmentsText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.tds_advance_paid), tdsText, { tdsText = it }, prefixText = symbol)
            }

            TexCard {
                Text(stringResource(R.string.additional_info), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.net_wealth), netWealthText, { netWealthText = it }, prefixText = symbol)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.disabled_dependent), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Checkbox(checked = disabledDependent, onCheckedChange = { disabledDependent = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.new_taxpayer), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Checkbox(checked = newTaxpayer, onCheckedChange = { newTaxpayer = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.multiple_vehicles_property), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Checkbox(checked = multiVehicleOrProperty, onCheckedChange = { multiVehicleOrProperty = it })
                }
            }
        }
    }
}

@Composable
fun IncomeTaxResultScreen(
    preferences: UserPreferences,
    state: ActiveCalculationState,
    onToggleSave: () -> Unit,
    onOpenBracketBreakdown: () -> Unit,
    onOpenRuleDetails: (String) -> Unit,
    onExportPdf: () -> Unit,
    onPrintPdf: () -> Unit,
    onShareText: () -> Unit,
    onBack: () -> Unit
) {
    val output = state.output
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TexTopBar(
                title = stringResource(R.string.income_tax_summary),
                onBack = onBack,
                actions = {
                    if (output != null) {
                        IconButton(onClick = onShareText) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share_summary))
                        }
                        IconButton(onClick = onExportPdf) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(padding).padding(TexSpacing.md)) {
                TexLoadingState("Calculating…")
            }
            return@Scaffold
        }
        if (output == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(TexSpacing.md)) {
                TexEmptyState(
                    title = stringResource(R.string.income_tax_summary),
                    subtitle = state.errorMessage ?: "No active calculation found.",
                    actionLabel = stringResource(R.string.continue_label),
                    onAction = onBack
                )
            }
            return@Scaffold
        }

        fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, output.currencySymbol, preferences.numberFormatStyle, preferences.language)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexHeroCard {
                Text(
                    text = stringResource(R.string.estimated_annual_tax),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF99F6E4)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = fmt(output.finalPayableAmount),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.monthly_estimate_label, fmt(output.monthlyEstimate)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(stringResource(R.string.effective_rate), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(
                                MoneyFormatter.formatPercent(output.effectiveTaxRatePercent, preferences.language),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            Text(stringResource(R.string.marginal_rate), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(
                                output.marginalTaxRatePercent?.let { MoneyFormatter.formatPercent(it, preferences.language) } ?: "—",
                                style = MaterialTheme.typography.titleMedium,
                                color = DarkTealPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onToggleSave,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (state.isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(if (state.isSaved) R.string.saved_label else R.string.save_calculation))
                }
                OutlinedButton(
                    onClick = onOpenBracketBreakdown,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.view_bracket_breakdown))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onExportPdf, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.export_pdf))
                }
                OutlinedButton(onClick = onPrintPdf, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.print_summary))
                }
                OutlinedButton(onClick = onShareText, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.share_summary))
                }
            }

            TexCard {
                TexLedgerRow(stringResource(R.string.total_annual_income), fmt(output.grossAmount))
                TexLedgerRow(stringResource(R.string.statutory_exemptions), "-${fmt(output.exemptionsAmount)}")
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                TexLedgerRow(stringResource(R.string.taxable_income), fmt(output.taxableBase), highlight = true)
                val threshold = output.appliedBrackets.firstOrNull()?.upperBound ?: BigDecimal.ZERO
                TexLedgerRow(stringResource(R.string.tax_free_threshold), fmt(threshold))
                TexLedgerRow(stringResource(R.string.gross_slab_tax), fmt(output.grossTaxAmount))
                TexLedgerRow(stringResource(R.string.investment_rebate), "-${fmt(output.taxCreditsAndRebates)}")
                TexLedgerRow(stringResource(R.string.wealth_surcharge), fmt(output.surchargeAmount))
                if (output.minimumTaxApplied) {
                    TexLedgerRow(stringResource(R.string.min_tax_applied), fmt(output.minimumTaxAmount))
                }
                TexLedgerRow(stringResource(R.string.tax_already_paid), "-${fmt(output.taxAlreadyPaid)}")
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                TexLedgerRow(stringResource(R.string.estimated_annual_tax), fmt(output.finalPayableAmount), highlight = true)
                if (output.refundableAmount > BigDecimal.ZERO) {
                    TexLedgerRow(stringResource(R.string.refundable_tax), fmt(output.refundableAmount), valueColor = EmeraldVerified)
                }
            }

            TexCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(output.sourceTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onOpenRuleDetails(output.rulePackId) }) {
                        Text(stringResource(R.string.view_rule_details))
                    }
                }
                Text(
                    text = "${output.assessmentYear} • ${output.ruleVersion} • Verified ${output.lastVerifiedAt}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (preferences.language == AppLanguage.BENGALI) output.disclaimerBn else output.disclaimerEn,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = { uriHandler.openUri(output.sourceUrl) }, contentPadding = PaddingValues(0.dp)) {
                    Text(output.sourceUrl)
                }
            }
        }
    }
}

@Composable
fun TaxBracketBreakdownScreen(
    preferences: UserPreferences,
    state: ActiveCalculationState,
    onExportPdf: () -> Unit,
    onBack: () -> Unit
) {
    val output = state.output
    Scaffold(
        topBar = {
            TexTopBar(
                title = stringResource(R.string.tax_bracket_breakdown),
                onBack = onBack,
                actions = {
                    if (output != null) {
                        IconButton(onClick = onExportPdf) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (output == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(TexSpacing.md)) {
                TexEmptyState(stringResource(R.string.tax_bracket_breakdown), "No calculation selected.")
            }
            return@Scaffold
        }
        fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, output.currencySymbol, preferences.numberFormatStyle, preferences.language)

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                TexHeroCard {
                    TexLedgerRow(stringResource(R.string.taxable_income), fmt(output.taxableBase), highlight = true, valueColor = Color.White)
                    TexLedgerRow(stringResource(R.string.gross_slab_tax), fmt(output.grossTaxAmount), highlight = true, valueColor = DarkTealPrimary)
                }
            }
            items(output.appliedBrackets) { bracket ->
                val bandWidth = bracket.upperBound?.subtract(bracket.lowerBound)
                val fillFraction = when {
                    bracket.taxableInBracket <= BigDecimal.ZERO -> 0f
                    bandWidth == null || bandWidth <= BigDecimal.ZERO -> 1f
                    else -> bracket.taxableInBracket.toFloat() / bandWidth.toFloat()
                }.coerceIn(0f, 1f)

                TexCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (preferences.language == AppLanguage.BENGALI) bracket.labelBn else bracket.labelEn,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = MoneyFormatter.formatPercent(bracket.ratePercent, preferences.language),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { fillFraction },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (bracket.ratePercent > BigDecimal.ZERO) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    TexLedgerRow(stringResource(R.string.taxable_income), fmt(bracket.taxableInBracket))
                    TexLedgerRow(stringResource(R.string.tax_amount), fmt(bracket.taxAmount), highlight = true)
                }
            }
        }
    }
}

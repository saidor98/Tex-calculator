package com.texcalculator.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.texcalculator.engine.model.*
import java.math.BigDecimal

@Composable
private fun QuickTaxResultCard(
    output: TaxCalculationOutput,
    preferences: UserPreferences,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onExportPdf: () -> Unit,
    onShare: () -> Unit
) {
    fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, output.currencySymbol, preferences.numberFormatStyle, preferences.language)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TexHeroCard {
            Text(stringResource(R.string.tax_amount), style = MaterialTheme.typography.labelLarge, color = Color(0xFF99F6E4))
            Text(
                text = fmt(output.finalPayableAmount),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            TexLedgerRow(stringResource(R.string.net_amount), fmt(output.taxableBase), valueColor = Color.White)
            if (output.supplementaryDutyAmount > BigDecimal.ZERO && output.calculationType == TaxType.VAT) {
                TexLedgerRow(stringResource(R.string.supplementary_duty_percent), fmt(output.supplementaryDutyAmount), valueColor = Color.White)
            }
            TexLedgerRow(stringResource(R.string.gross_amount), fmt(output.grossAmount), highlight = true, valueColor = DarkTealPrimary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = onToggleSave, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                Icon(if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(if (isSaved) R.string.saved_label else R.string.save_calculation))
            }
            OutlinedButton(onClick = onExportPdf, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.export_pdf))
            }
            OutlinedButton(onClick = onShare, shape = RoundedCornerShape(12.dp)) {
                Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share_summary))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VatCalculatorScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeCalculation: ActiveCalculationState,
    onCalculateVat: (VatCalculationRequest, String) -> Unit,
    onToggleSave: () -> Unit,
    onExportPdf: (TaxCalculationOutput) -> Unit,
    onShare: (TaxCalculationOutput) -> Unit,
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(CalculationMode.EXCLUSIVE_TO_INCLUSIVE) }
    var amountText by remember { mutableStateOf("10000") }
    var vatRateText by remember { mutableStateOf("15") }
    var sdRateText by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val symbol = activeJurisdiction?.currencySymbol ?: "৳"
    val invalidNum = stringResource(R.string.invalid_number_error)
    val invalidRate = stringResource(R.string.invalid_rate_error)
    val titlePrefix = stringResource(R.string.calc_vat)

    Scaffold(topBar = { TexTopBar(title = titlePrefix, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = mode == CalculationMode.EXCLUSIVE_TO_INCLUSIVE,
                    onClick = { mode = CalculationMode.EXCLUSIVE_TO_INCLUSIVE },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(stringResource(R.string.mode_add_tax)) }
                SegmentedButton(
                    selected = mode == CalculationMode.INCLUSIVE_TO_EXCLUSIVE,
                    onClick = { mode = CalculationMode.INCLUSIVE_TO_EXCLUSIVE },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(stringResource(R.string.mode_remove_tax)) }
            }

            TexCard {
                TexNumericField(stringResource(R.string.base_amount), amountText, { amountText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("15", "10", "7.5", "5", "4", "0").forEach { preset ->
                        FilterChip(
                            selected = vatRateText == preset,
                            onClick = { vatRateText = preset },
                            label = { Text("$preset%") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.tax_rate_percent), vatRateText, { vatRateText = it }, suffixText = "%")
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.supplementary_duty_percent), sdRateText, { sdRateText = it }, suffixText = "%")
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val amt = amountText.toBigDecimalOrNull()
                        val vat = vatRateText.toBigDecimalOrNull()
                        val sd = (if (sdRateText.isBlank()) "0" else sdRateText).toBigDecimalOrNull()
                        if (amt == null || amt < BigDecimal.ZERO) {
                            errorMsg = invalidNum; return@Button
                        }
                        if (vat == null || sd == null || vat < BigDecimal.ZERO || vat > BigDecimal("100") || sd < BigDecimal.ZERO || sd > BigDecimal("100")) {
                            errorMsg = invalidRate; return@Button
                        }
                        errorMsg = null
                        onCalculateVat(
                            VatCalculationRequest(
                                jurisdictionCode = preferences.defaultCountryCode,
                                taxYear = preferences.defaultTaxYear,
                                mode = mode,
                                amount = amt,
                                vatRatePercent = vat,
                                supplementaryDutyPercent = sd,
                                isCustomRate = preferences.defaultCountryCode != "BD"
                            ),
                            "$titlePrefix ($vat%)"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.calculate_now)) }
            }

            (errorMsg ?: activeCalculation.errorMessage)?.let { TexErrorBanner(it) }

            val out = activeCalculation.output
            if (out != null && out.calculationType == TaxType.VAT) {
                QuickTaxResultCard(
                    output = out,
                    preferences = preferences,
                    isSaved = activeCalculation.isSaved,
                    onToggleSave = onToggleSave,
                    onExportPdf = { onExportPdf(out) },
                    onShare = { onShare(out) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndirectCustomTaxScreen(
    taxType: TaxType,
    screenTitle: String,
    noticeText: String?,
    showLocalSurtax: Boolean,
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeCalculation: ActiveCalculationState,
    onCalculate: (IndirectTaxRequest, String) -> Unit,
    onToggleSave: () -> Unit,
    onExportPdf: (TaxCalculationOutput) -> Unit,
    onShare: (TaxCalculationOutput) -> Unit,
    onBack: () -> Unit
) {
    var mode by remember { mutableStateOf(CalculationMode.EXCLUSIVE_TO_INCLUSIVE) }
    var amountText by remember { mutableStateOf("25000") }
    var rateText by remember { mutableStateOf(if (taxType == TaxType.GST) "10" else "7.5") }
    var surtaxText by remember { mutableStateOf("0") }
    var currencyCode by remember { mutableStateOf(activeJurisdiction?.currencyCode ?: "BDT") }
    var currencySymbol by remember { mutableStateOf(activeJurisdiction?.currencySymbol ?: "৳") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val invalidNum = stringResource(R.string.invalid_number_error)
    val invalidRate = stringResource(R.string.invalid_rate_error)

    Scaffold(topBar = { TexTopBar(title = screenTitle, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (noticeText != null) {
                TexInfoBanner(noticeText)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                    SegmentedButton(
                        selected = mode == CalculationMode.EXCLUSIVE_TO_INCLUSIVE,
                        onClick = { mode = CalculationMode.EXCLUSIVE_TO_INCLUSIVE },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(stringResource(R.string.mode_add_tax)) }
                    SegmentedButton(
                        selected = mode == CalculationMode.INCLUSIVE_TO_EXCLUSIVE,
                        onClick = { mode = CalculationMode.INCLUSIVE_TO_EXCLUSIVE },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(stringResource(R.string.mode_remove_tax)) }
                }
                IconButton(onClick = {
                    mode = if (mode == CalculationMode.EXCLUSIVE_TO_INCLUSIVE) {
                        CalculationMode.INCLUSIVE_TO_EXCLUSIVE
                    } else {
                        CalculationMode.EXCLUSIVE_TO_INCLUSIVE
                    }
                }) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap")
                }
            }

            TexCard {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BDT" to "৳", "USD" to "$", "GBP" to "£", "INR" to "₹").forEach { (code, sym) ->
                        FilterChip(
                            selected = currencyCode == code,
                            onClick = { currencyCode = code; currencySymbol = sym },
                            label = { Text("$code ($sym)") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.base_amount), amountText, { amountText = it }, prefixText = currencySymbol)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("5", "7.5", "10", "15", "18", "20").forEach { preset ->
                        FilterChip(selected = rateText == preset, onClick = { rateText = preset }, label = { Text("$preset%") })
                    }
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.custom_rate_percent), rateText, { rateText = it }, suffixText = "%")
                if (showLocalSurtax) {
                    Spacer(Modifier.height(8.dp))
                    TexNumericField(stringResource(R.string.local_surtax_percent), surtaxText, { surtaxText = it }, suffixText = "%")
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val amt = amountText.toBigDecimalOrNull()
                        val rate = rateText.toBigDecimalOrNull()
                        val sur = (if (surtaxText.isBlank()) "0" else surtaxText).toBigDecimalOrNull()
                        if (amt == null || amt < BigDecimal.ZERO) {
                            errorMsg = invalidNum; return@Button
                        }
                        if (rate == null || sur == null || rate < BigDecimal.ZERO || sur < BigDecimal.ZERO || rate.add(sur) > BigDecimal("100")) {
                            errorMsg = invalidRate; return@Button
                        }
                        errorMsg = null
                        onCalculate(
                            IndirectTaxRequest(
                                taxType = taxType,
                                jurisdictionCode = preferences.defaultCountryCode,
                                currencyCode = currencyCode,
                                currencySymbol = currencySymbol,
                                mode = mode,
                                amount = amt,
                                primaryRatePercent = rate,
                                localSurtaxPercent = sur
                            ),
                            "$screenTitle (${rate.add(sur)}%)"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.calculate_now)) }
            }

            (errorMsg ?: activeCalculation.errorMessage)?.let { TexErrorBanner(it) }

            val out = activeCalculation.output
            if (out != null && out.calculationType == taxType) {
                QuickTaxResultCard(
                    output = out,
                    preferences = preferences,
                    isSaved = activeCalculation.isSaved,
                    onToggleSave = onToggleSave,
                    onExportPdf = { onExportPdf(out) },
                    onShare = { onShare(out) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BusinessTaxScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeCalculation: ActiveCalculationState,
    onCalculateBusiness: (BusinessTaxRequest, String) -> Unit,
    onToggleSave: () -> Unit,
    onExportPdf: (TaxCalculationOutput) -> Unit,
    onShare: (TaxCalculationOutput) -> Unit,
    onBack: () -> Unit
) {
    var entityType by remember { mutableStateOf(CorporateEntityType.NON_PUBLIC_PRIVATE) }
    var bankCompliant by remember { mutableStateOf(true) }
    var turnoverText by remember { mutableStateOf("50000000") }
    var expensesText by remember { mutableStateOf("42000000") }
    var advanceText by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val symbol = activeJurisdiction?.currencySymbol ?: "৳"
    val invalidNum = stringResource(R.string.invalid_number_error)
    val titlePrefix = stringResource(R.string.calc_business)

    Scaffold(topBar = { TexTopBar(title = titlePrefix, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexCard {
                Text(stringResource(R.string.entity_type), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CorporateEntityType.entries.forEach { type ->
                        FilterChip(
                            selected = entityType == type,
                            onClick = { entityType = type },
                            label = { Text(type.name.replace('_', ' ')) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.bank_channel_toggle), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = bankCompliant, onCheckedChange = { bankCompliant = it })
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.annual_turnover), turnoverText, { turnoverText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.allowable_expenses), expensesText, { expensesText = it }, prefixText = symbol)
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.advance_corporate_tax), advanceText, { advanceText = it }, prefixText = symbol)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val t = turnoverText.toBigDecimalOrNull()
                        val e = (if (expensesText.isBlank()) "0" else expensesText).toBigDecimalOrNull()
                        val a = (if (advanceText.isBlank()) "0" else advanceText).toBigDecimalOrNull()
                        if (t == null || e == null || a == null || t < BigDecimal.ZERO || e < BigDecimal.ZERO || a < BigDecimal.ZERO) {
                            errorMsg = invalidNum; return@Button
                        }
                        errorMsg = null
                        onCalculateBusiness(
                            BusinessTaxRequest(
                                jurisdictionCode = preferences.defaultCountryCode,
                                taxYear = preferences.defaultTaxYear,
                                entityType = entityType,
                                allTransactionsViaBank = bankCompliant,
                                annualGrossTurnover = t,
                                allowableBusinessExpenses = e,
                                advanceCorporateTaxPaid = a
                            ),
                            "$titlePrefix (${entityType.name})"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.calculate_now)) }
            }

            (errorMsg ?: activeCalculation.errorMessage)?.let { TexErrorBanner(it) }

            val out = activeCalculation.output
            if (out != null && out.calculationType == TaxType.BUSINESS_CORPORATE) {
                fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, out.currencySymbol, preferences.numberFormatStyle, preferences.language)
                TexHeroCard {
                    Text(stringResource(R.string.estimated_annual_tax), style = MaterialTheme.typography.labelLarge, color = Color(0xFF99F6E4))
                    Text(fmt(out.finalPayableAmount), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    TexLedgerRow(stringResource(R.string.taxable_income), fmt(out.taxableBase), valueColor = Color.White)
                    TexLedgerRow(stringResource(R.string.gross_slab_tax), fmt(out.grossTaxAmount), valueColor = Color.White)
                    if (out.minimumTaxApplied) {
                        TexLedgerRow(stringResource(R.string.min_tax_applied), fmt(out.minimumTaxAmount), valueColor = DarkTealPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onToggleSave, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text(stringResource(if (activeCalculation.isSaved) R.string.saved_label else R.string.save_calculation))
                    }
                    OutlinedButton(onClick = { onExportPdf(out) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.export_pdf))
                    }
                    OutlinedButton(onClick = { onShare(out) }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WithholdingTaxScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeCalculation: ActiveCalculationState,
    onCalculateWithholding: (WithholdingTaxRequest, String) -> Unit,
    onToggleSave: () -> Unit,
    onExportPdf: (TaxCalculationOutput) -> Unit,
    onShare: (TaxCalculationOutput) -> Unit,
    onBack: () -> Unit
) {
    var category by remember { mutableStateOf(WithholdingCategory.CONSULTANCY_ENTITY) }
    var invoiceText by remember { mutableStateOf("100000") }
    var tdsText by remember { mutableStateOf("7.5") }
    var vdsText by remember { mutableStateOf("15") }
    var applyTds by remember { mutableStateOf(true) }
    var applyVds by remember { mutableStateOf(true) }
    var hasValidTin by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val symbol = activeJurisdiction?.currencySymbol ?: "৳"
    val invalidNum = stringResource(R.string.invalid_number_error)
    val invalidRate = stringResource(R.string.invalid_rate_error)
    val titlePrefix = stringResource(R.string.calc_withholding)

    fun defaultRatesFor(cat: WithholdingCategory): Pair<String, String> = when (cat) {
        WithholdingCategory.CONSULTANCY_INDIVIDUAL -> "15" to "15"
        WithholdingCategory.CONSULTANCY_ENTITY -> "7.5" to "15"
        WithholdingCategory.CONTRACTOR_SUPPLY -> "5" to "7.5"
        WithholdingCategory.OFFICE_PROPERTY_RENT -> "5" to "15"
        WithholdingCategory.ADVERTISING_MEDIA -> "4" to "15"
        WithholdingCategory.CUSTOM -> tdsText to vdsText
    }

    Scaffold(topBar = { TexTopBar(title = titlePrefix, onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexCard {
                Text(stringResource(R.string.withholding_category), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WithholdingCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = {
                                category = item
                                val (t, v) = defaultRatesFor(item)
                                tdsText = t
                                vdsText = v
                            },
                            label = { Text(item.name.replace('_', ' ')) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TexNumericField(stringResource(R.string.gross_invoice_amount), invoiceText, { invoiceText = it }, prefixText = symbol)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.apply_tds), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = applyTds, onCheckedChange = { applyTds = it })
                }
                if (applyTds) {
                    TexNumericField(stringResource(R.string.tds_rate_percent), tdsText, { tdsText = it }, suffixText = "%")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.apply_vds), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = applyVds, onCheckedChange = { applyVds = it })
                }
                if (applyVds) {
                    TexNumericField(stringResource(R.string.vds_rate_percent), vdsText, { vdsText = it }, suffixText = "%")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.valid_tin_psr), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = hasValidTin, onCheckedChange = { hasValidTin = it })
                }
                if (!hasValidTin) {
                    Spacer(Modifier.height(6.dp))
                    TexInfoBanner(stringResource(R.string.no_tin_warning))
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        val inv = invoiceText.toBigDecimalOrNull()
                        val tds = (if (tdsText.isBlank()) "0" else tdsText).toBigDecimalOrNull()
                        val vds = (if (vdsText.isBlank()) "0" else vdsText).toBigDecimalOrNull()
                        if (inv == null || inv < BigDecimal.ZERO) {
                            errorMsg = invalidNum; return@Button
                        }
                        if (tds == null || vds == null || tds < BigDecimal.ZERO || tds > BigDecimal("100") || vds < BigDecimal.ZERO || vds > BigDecimal("100")) {
                            errorMsg = invalidRate; return@Button
                        }
                        errorMsg = null
                        onCalculateWithholding(
                            WithholdingTaxRequest(
                                jurisdictionCode = preferences.defaultCountryCode,
                                taxYear = preferences.defaultTaxYear,
                                category = category,
                                grossInvoiceAmount = inv,
                                tdsRatePercent = tds,
                                vdsRatePercent = vds,
                                applyTds = applyTds,
                                applyVds = applyVds,
                                hasValidTinAndPsr = hasValidTin
                            ),
                            "$titlePrefix (${category.name})"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.calculate_now)) }
            }

            (errorMsg ?: activeCalculation.errorMessage)?.let { TexErrorBanner(it) }

            val out = activeCalculation.output
            if (out != null && out.calculationType == TaxType.WITHHOLDING) {
                fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, out.currencySymbol, preferences.numberFormatStyle, preferences.language)
                TexHeroCard {
                    Text(stringResource(R.string.treasury_deposit), style = MaterialTheme.typography.labelLarge, color = Color(0xFF99F6E4))
                    Text(fmt(out.finalPayableAmount), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    TexLedgerRow(stringResource(R.string.gross_invoice_amount), fmt(out.grossAmount), valueColor = Color.White)
                    TexLedgerRow(stringResource(R.string.net_payable_vendor), fmt(out.netProceedsOrTotalAmount), highlight = true, valueColor = DarkTealPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onToggleSave, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text(stringResource(if (activeCalculation.isSaved) R.string.saved_label else R.string.save_calculation))
                    }
                    OutlinedButton(onClick = { onExportPdf(out) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.export_pdf))
                    }
                    OutlinedButton(onClick = { onShare(out) }, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                    }
                }
            }
        }
    }
}

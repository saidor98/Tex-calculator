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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.texcalculator.app.BuildConfig
import com.texcalculator.app.R
import com.texcalculator.app.data.local.CalculationEntity
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.data.preferences.ThemeMode
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.domain.format.MoneyFormatter
import com.texcalculator.app.ui.components.*
import com.texcalculator.app.ui.theme.*
import com.texcalculator.engine.model.TaxCalculationOutput
import com.texcalculator.engine.model.TaxRulePack
import com.texcalculator.engine.model.TaxType
import java.math.BigDecimal

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalculationHistoryScreen(
    records: List<CalculationEntity>,
    preferences: UserPreferences,
    onOpenDetails: (Long) -> Unit,
    onToggleSave: (Long, Boolean) -> Unit,
    onDuplicate: (Long) -> Unit,
    onRecalculate: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    onExportCsv: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<String?>(null) }
    var selectedCountry by remember { mutableStateOf<String?>(null) }
    var selectedWindowDays by remember { mutableStateOf<Int?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val now = remember(records) { System.currentTimeMillis() }
    val filtered = remember(records, search, selectedType, selectedCountry, selectedWindowDays) {
        records.filter { item ->
            val qOk = search.isBlank() ||
                item.title.contains(search, ignoreCase = true) ||
                item.taxType.contains(search, ignoreCase = true) ||
                item.ruleVersion.contains(search, ignoreCase = true)
            val tOk = selectedType == null || item.taxType == selectedType
            val cOk = selectedCountry == null || item.jurisdictionCode == selectedCountry
            val dOk = selectedWindowDays == null || (now - item.updatedAtEpochMillis) <= selectedWindowDays!! * 86_400_000L
            qOk && tOk && cOk && dOk
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.clear_history_confirm_title)) },
            text = { Text(stringResource(R.string.clear_history_confirm_msg)) },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false; onClearAll() }) {
                    Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TexSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.nav_history), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onExportCsv) {
                    Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.export_csv))
                }
                if (records.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Text(stringResource(R.string.clear_history), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text(stringResource(R.string.search_history_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(selected = selectedType == null && selectedCountry == null && selectedWindowDays == null, onClick = {
                selectedType = null; selectedCountry = null; selectedWindowDays = null
            }, label = { Text(stringResource(R.string.filter_all)) })
            FilterChip(selected = selectedCountry == "BD", onClick = {
                selectedCountry = if (selectedCountry == "BD") null else "BD"
            }, label = { Text("BD") })
            FilterChip(selected = selectedWindowDays == 30, onClick = {
                selectedWindowDays = if (selectedWindowDays == 30) null else 30
            }, label = { Text("30d") })
            TaxType.entries.forEach { t ->
                FilterChip(
                    selected = selectedType == t.name,
                    onClick = { selectedType = if (selectedType == t.name) null else t.name },
                    label = { Text(t.name.take(6)) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            TexEmptyState(
                title = stringResource(R.string.nav_history),
                subtitle = stringResource(R.string.no_recent_calculations)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    TexCard(onClick = { onOpenDetails(item.id) }) {
                        CalculationSummaryCardContent(
                            entity = item,
                            preferences = preferences,
                            onToggleSave = { onToggleSave(item.id, item.isSaved) },
                            onDuplicate = { onDuplicate(item.id) },
                            onRecalculate = { onRecalculate(item.id) },
                            onDelete = { onDelete(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalculationSummaryCardContent(
    entity: CalculationEntity,
    preferences: UserPreferences,
    onToggleSave: () -> Unit,
    onDuplicate: () -> Unit,
    onRecalculate: () -> Unit,
    onDelete: () -> Unit
) {
    val payable = entity.finalPayableAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(entity.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "${entity.jurisdictionCode} • ${entity.assessmentYear} • ${entity.ruleVersion}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                MoneyFormatter.formatTimestamp(entity.updatedAtEpochMillis, preferences.language),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = MoneyFormatter.formatAmount(payable, entity.currencySymbol, preferences.numberFormatStyle, preferences.language),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.secondary
        )
    }
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = onToggleSave) {
            Icon(
                if (entity.isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                contentDescription = stringResource(R.string.save_calculation)
            )
        }
        IconButton(onClick = onDuplicate) {
            Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.duplicate))
        }
        IconButton(onClick = onRecalculate) {
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.recalculate))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun SavedCalculationsScreen(
    records: List<CalculationEntity>,
    preferences: UserPreferences,
    onOpenDetails: (Long) -> Unit,
    onRename: (Long, String) -> Unit,
    onDuplicate: (Long) -> Unit,
    onRecalculate: (Long) -> Unit,
    onRemoveSave: (Long, Boolean) -> Unit,
    onExportCsv: () -> Unit,
    onBack: () -> Unit
) {
    var renameTarget by remember { mutableStateOf<CalculationEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.rename)) },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(target.id, renameText)
                    renameTarget = null
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    Scaffold(
        topBar = {
            TexTopBar(
                title = "${stringResource(R.string.saved_calculations)} (${records.size})",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onExportCsv) {
                        Icon(Icons.Filled.Download, contentDescription = stringResource(R.string.export_csv))
                    }
                }
            )
        }
    ) { padding ->
        if (records.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(TexSpacing.md)) {
                TexEmptyState(
                    title = stringResource(R.string.saved_calculations),
                    subtitle = stringResource(R.string.no_recent_calculations)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = TexSpacing.md),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                items(records, key = { it.id }) { item ->
                    TexCard(onClick = { onOpenDetails(item.id) }) {
                        CalculationSummaryCardContent(
                            entity = item,
                            preferences = preferences,
                            onToggleSave = { onRemoveSave(item.id, item.isSaved) },
                            onDuplicate = { onDuplicate(item.id) },
                            onRecalculate = { onRecalculate(item.id) },
                            onDelete = { onRemoveSave(item.id, item.isSaved) }
                        )
                        TextButton(onClick = {
                            renameTarget = item
                            renameText = item.title
                        }, contentPadding = PaddingValues(0.dp)) {
                            Text(stringResource(R.string.rename))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculationDetailsScreen(
    entity: CalculationEntity?,
    decodedOutput: TaxCalculationOutput?,
    preferences: UserPreferences,
    onRename: (Long, String) -> Unit,
    onDuplicate: (Long) -> Unit,
    onRecalculate: (Long) -> Unit,
    onOpenRuleDetails: (String) -> Unit,
    onExportPdf: (String, TaxCalculationOutput, Long) -> Unit,
    onPrintPdf: (String, TaxCalculationOutput, Long) -> Unit,
    onShareText: (String, TaxCalculationOutput) -> Unit,
    onBack: () -> Unit
) {
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(entity) { mutableStateOf(entity?.title ?: "") }

    if (showRename && entity != null) {
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text(stringResource(R.string.rename)) },
            text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { onRename(entity.id, renameText); showRename = false }) {
                    Text(stringResource(R.string.confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    Scaffold(
        topBar = {
            TexTopBar(
                title = stringResource(R.string.calculation_details),
                onBack = onBack,
                actions = {
                    if (entity != null && decodedOutput != null) {
                        IconButton(onClick = { showRename = true }) { Icon(Icons.Filled.Edit, contentDescription = null) }
                        IconButton(onClick = { onShareText(entity.title, decodedOutput) }) { Icon(Icons.Filled.Share, contentDescription = null) }
                    }
                }
            )
        }
    ) { padding ->
        if (entity == null || decodedOutput == null) {
            Box(Modifier.fillMaxSize().padding(padding).padding(TexSpacing.md)) {
                TexEmptyState(stringResource(R.string.calculation_details), "Calculation record not found.")
            }
            return@Scaffold
        }

        fun fmt(bd: BigDecimal) = MoneyFormatter.formatAmount(bd, decodedOutput.currencySymbol, preferences.numberFormatStyle, preferences.language)

        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexHeroCard {
                Text(entity.title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "${decodedOutput.jurisdictionCode} • ${decodedOutput.assessmentYear} • ${decodedOutput.ruleVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF99F6E4)
                )
                Spacer(Modifier.height(8.dp))
                Text(fmt(decodedOutput.finalPayableAmount), style = MaterialTheme.typography.displaySmall, color = Color.White, fontWeight = FontWeight.Bold)
            }

            TexCard {
                decodedOutput.inputSummary.forEach { item ->
                    val label = if (preferences.language == AppLanguage.BENGALI) item.labelBn else item.labelEn
                    TexLedgerRow(label, item.displayValue)
                }
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                TexLedgerRow(stringResource(R.string.taxable_income), fmt(decodedOutput.taxableBase))
                TexLedgerRow(stringResource(R.string.gross_slab_tax), fmt(decodedOutput.grossTaxAmount))
                TexLedgerRow(stringResource(R.string.investment_rebate), "-${fmt(decodedOutput.taxCreditsAndRebates)}")
                TexLedgerRow(stringResource(R.string.estimated_annual_tax), fmt(decodedOutput.finalPayableAmount), highlight = true)
            }

            if (decodedOutput.appliedBrackets.isNotEmpty()) {
                TexCard {
                    Text(stringResource(R.string.tax_bracket_breakdown), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    decodedOutput.appliedBrackets.forEach { b ->
                        val label = if (preferences.language == AppLanguage.BENGALI) b.labelBn else b.labelEn
                        TexLedgerRow(label, "${fmt(b.taxableInBracket)} -> ${fmt(b.taxAmount)}")
                    }
                }
            }

            TexCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text(decodedOutput.sourceTitle, style = MaterialTheme.typography.titleMedium)
                Text("${decodedOutput.ruleVersion} • ${decodedOutput.lastVerifiedAt}", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (preferences.language == AppLanguage.BENGALI) decodedOutput.disclaimerBn else decodedOutput.disclaimerEn,
                    style = MaterialTheme.typography.bodyMedium
                )
                TextButton(onClick = { onOpenRuleDetails(decodedOutput.rulePackId) }, contentPadding = PaddingValues(0.dp)) {
                    Text(stringResource(R.string.view_rule_details))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { onRecalculate(entity.id) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.recalculate))
                }
                OutlinedButton(onClick = { onDuplicate(entity.id) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.duplicate))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onExportPdf(entity.title, decodedOutput, entity.updatedAtEpochMillis) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.export_pdf)) }
                OutlinedButton(
                    onClick = { onPrintPdf(entity.title, decodedOutput, entity.updatedAtEpochMillis) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.print_summary)) }
            }
        }
    }
}

@Composable
fun TaxRuleDetailsScreen(
    activeRulePacks: List<TaxRulePack>,
    selectedVersions: List<TaxRulePack>,
    isSyncing: Boolean,
    lastSyncStatus: String,
    onSelectRulePack: (String) -> Unit,
    onSyncRules: () -> Unit,
    onRollbackVersion: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val currentPack = selectedVersions.firstOrNull() ?: activeRulePacks.firstOrNull()

    Scaffold(
        topBar = {
            TexTopBar(
                title = stringResource(R.string.tax_rule_details),
                onBack = onBack,
                actions = {
                    IconButton(onClick = onSyncRules, enabled = !isSyncing) {
                        Icon(Icons.Filled.Sync, contentDescription = stringResource(R.string.check_rule_updates))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                TexCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(lastSyncStatus, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Button(onClick = onSyncRules, enabled = !isSyncing, shape = RoundedCornerShape(12.dp)) {
                        Text(if (isSyncing) "Syncing…" else stringResource(R.string.check_rule_updates))
                    }
                }
            }
            if (currentPack != null) {
                item {
                    TexHeroCard {
                        Text(currentPack.sourceTitle, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("ID: ${currentPack.id} • ${currentPack.version} • AY ${currentPack.assessmentYear}", color = Color(0xFF99F6E4))
                        Text("Effective: ${currentPack.effectiveFrom} -> ${currentPack.effectiveUntil ?: "Ongoing"}", color = Color.White.copy(alpha = 0.85f))
                        Text("SHA-256: ${currentPack.sha256Checksum.take(24)}…", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                        TextButton(onClick = { uriHandler.openUri(currentPack.sourceUrl) }, contentPadding = PaddingValues(0.dp)) {
                            Text(currentPack.sourceUrl, color = DarkTealPrimary)
                        }
                    }
                }
            }
            if (selectedVersions.size > 1) {
                item {
                    Text("Version History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(selectedVersions, key = { "${it.id}-${it.version}" }) { ver ->
                    TexCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ver.version} (${ver.verificationStatus})", style = MaterialTheme.typography.titleMedium)
                                Text("Verified: ${ver.lastVerifiedAt}", style = MaterialTheme.typography.bodyMedium)
                            }
                            OutlinedButton(onClick = { onRollbackVersion(ver.id, ver.version) }) {
                                Text(stringResource(R.string.rollback_version))
                            }
                        }
                    }
                }
            }
            item {
                Text("All Active Rule Packs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(activeRulePacks, key = { "${it.id}-${it.version}" }) { pack ->
                TexCard(onClick = { onSelectRulePack(pack.id) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pack.countryCode} • ${pack.taxType} (${pack.assessmentYear})", style = MaterialTheme.typography.titleMedium)
                            Text("${pack.version} • ${pack.sourceTitle}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TexStatusBadge(
                            status = pack.verificationStatus,
                            verifiedLabel = stringResource(R.string.verified_badge),
                            pendingLabel = stringResource(R.string.pending_badge),
                            unverifiedLabel = stringResource(R.string.unverified_badge),
                            archivedLabel = stringResource(R.string.archived_badge)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetNumberFormat: (NumberFormatStyle) -> Unit,
    onSetDefaultCurrency: (String) -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenCountry: () -> Unit,
    onOpenTaxYear: () -> Unit,
    onOpenRuleDetails: () -> Unit,
    onExportCsv: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.clear_history_confirm_title)) },
            text = { Text(stringResource(R.string.clear_history_confirm_msg)) },
            confirmButton = {
                TextButton(onClick = { showClearDialog = false; onClearHistory() }) {
                    Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = TexSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        item {
            TexCard(onClick = onOpenLanguage) {
                TexLedgerRow(stringResource(R.string.language_setting), preferences.language.displayName, highlight = true)
            }
        }
        item {
            TexCard {
                Text(stringResource(R.string.theme_setting), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        val labelRes = when (mode) {
                            ThemeMode.SYSTEM -> R.string.theme_system
                            ThemeMode.LIGHT -> R.string.theme_light
                            ThemeMode.DARK -> R.string.theme_dark
                        }
                        SegmentedButton(
                            selected = preferences.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(stringResource(labelRes)) }
                    }
                }
            }
        }
        item {
            TexCard {
                Text(stringResource(R.string.number_format_setting), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = preferences.numberFormatStyle == NumberFormatStyle.SOUTH_ASIAN,
                        onClick = { onSetNumberFormat(NumberFormatStyle.SOUTH_ASIAN) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text(stringResource(R.string.format_south_asian)) }
                    SegmentedButton(
                        selected = preferences.numberFormatStyle == NumberFormatStyle.INTERNATIONAL,
                        onClick = { onSetNumberFormat(NumberFormatStyle.INTERNATIONAL) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text(stringResource(R.string.format_international)) }
                }
            }
        }
        item {
            TexCard(onClick = onOpenCountry) {
                TexLedgerRow(stringResource(R.string.default_country_setting), preferences.defaultCountryCode, highlight = true)
            }
        }
        item {
            TexCard(onClick = onOpenTaxYear) {
                TexLedgerRow(stringResource(R.string.default_tax_year_setting), preferences.defaultTaxYear, highlight = true)
            }
        }
        item {
            TexCard {
                Text(stringResource(R.string.default_currency_setting), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BDT", "USD", "GBP", "EUR").forEach { code ->
                        FilterChip(
                            selected = preferences.defaultCurrencyCode == code,
                            onClick = { onSetDefaultCurrency(code) },
                            label = { Text(code) }
                        )
                    }
                }
            }
        }
        item {
            TexCard(onClick = onOpenRuleDetails) {
                TexLedgerRow(stringResource(R.string.tax_rule_details), preferences.lastRuleSyncStatus)
            }
        }
        item {
            TexCard(onClick = onExportCsv) {
                TexLedgerRow(stringResource(R.string.export_csv), "UTF-8 CSV")
            }
        }
        item {
            TexCard(onClick = { showClearDialog = true }) {
                TexLedgerRow(stringResource(R.string.clear_history), "Room DB", valueColor = MaterialTheme.colorScheme.error)
            }
        }
        item {
            TexCard(onClick = onOpenPrivacy) {
                TexLedgerRow(stringResource(R.string.privacy_disclaimer_title), "Local-First")
            }
        }
        item {
            TexCard(onClick = onOpenAbout) {
                TexLedgerRow(stringResource(R.string.about_title), "v${BuildConfig.VERSION_NAME}")
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Scaffold(topBar = { TexTopBar(title = stringResource(R.string.about_title), onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexHeroCard {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                Text("Version ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF99F6E4))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Global Tax Calculator with verified Bangladesh NBR statutory rules, BigDecimal financial precision, Room offline storage, and bilingual English / বাংলা localization.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
            TexCard {
                Text("Architecture & Precision", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("• Independent Kotlin :tax-engine using BigDecimal (HALF_UP).\n• Versioned JSON rule packs with SHA-256 integrity checks.\n• Primary verified jurisdiction: Bangladesh (BD).\n• International jurisdictions remain disabled for statutory computation until verified.", style = MaterialTheme.typography.bodyMedium)
            }
            TexCard(onClick = { uriHandler.openUri("https://github.com/saidor98/Tex-calculator") }) {
                TexLedgerRow("GitHub Repository", "saidor98/Tex-calculator", highlight = true)
            }
        }
    }
}

@Composable
fun PrivacyDisclaimerScreen(onBack: () -> Unit) {
    Scaffold(topBar = { TexTopBar(title = stringResource(R.string.privacy_disclaimer_title), onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TexCard {
                Text("Privacy Policy — Local-First Financial Data", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "• No account or registration is required.\n• Your salary, business income, net wealth, and tax history stay strictly in your device's Room database.\n• Zero telemetry or uploading of personal financial inputs.\n• Network access (HTTPS only) is used solely for optional rule-pack manifest updates.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            TexInfoBanner(
                message = "Disclaimer: TEX Calculator estimates tax liabilities based on enacted statutory rules (such as NBR Bangladesh Income Tax Act, 2023 and VAT & Supplementary Duty Act, 2012). It is an educational and planning tool, not formal legal or chartered accountant filing advice."
            )
            Button(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.acknowledge_return))
            }
        }
    }
}

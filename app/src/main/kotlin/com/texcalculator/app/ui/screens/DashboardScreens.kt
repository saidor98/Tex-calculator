package com.texcalculator.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.texcalculator.app.R
import com.texcalculator.app.data.local.CalculationEntity
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.domain.format.MoneyFormatter
import com.texcalculator.app.ui.components.*
import com.texcalculator.app.ui.navigation.TexRoutes
import com.texcalculator.app.ui.theme.*
import com.texcalculator.engine.model.TaxJurisdiction
import com.texcalculator.engine.model.TaxRulePack
import com.texcalculator.engine.model.VerificationStatus
import java.math.BigDecimal

data class CalculatorCatalogItem(
    val route: String,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val categoryGroup: String
)

val allCalculatorCatalog = listOf(
    CalculatorCatalogItem(TexRoutes.INCOME_TAX_INPUT, R.string.calc_personal_income, R.string.calc_personal_income_desc, Icons.Filled.Person, "Direct"),
    CalculatorCatalogItem(TexRoutes.VAT, R.string.calc_vat, R.string.calc_vat_desc, Icons.AutoMirrored.Filled.ReceiptLong, "Indirect"),
    CalculatorCatalogItem(TexRoutes.BUSINESS_TAX, R.string.calc_business, R.string.calc_business_desc, Icons.Filled.Business, "Direct"),
    CalculatorCatalogItem(TexRoutes.WITHHOLDING_TAX, R.string.calc_withholding, R.string.calc_withholding_desc, Icons.Filled.AccountBalance, "Withholding"),
    CalculatorCatalogItem(TexRoutes.GST, R.string.calc_gst, R.string.calc_gst_desc, Icons.Filled.Percent, "Indirect"),
    CalculatorCatalogItem(TexRoutes.SALES_TAX, R.string.calc_sales_tax, R.string.calc_sales_tax_desc, Icons.Filled.Storefront, "Indirect"),
    CalculatorCatalogItem(TexRoutes.INCLUSIVE_EXCLUSIVE, R.string.calc_inclusive_exclusive, R.string.calc_inclusive_exclusive_desc, Icons.Filled.SwapHoriz, "Indirect")
)

@Composable
fun HomeDashboardScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    activeRulePacks: List<TaxRulePack>,
    recentCalculations: List<CalculationEntity>,
    savedCalculations: List<CalculationEntity>,
    onToggleLanguage: () -> Unit,
    onOpenCountry: () -> Unit,
    onOpenTaxYear: () -> Unit,
    onOpenRuleDetails: (String) -> Unit,
    onOpenSaved: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCalculationDetails: (Long) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val activeIncomePack = activeRulePacks.firstOrNull {
        it.countryCode == preferences.defaultCountryCode && it.taxYear == preferences.defaultTaxYear
    } ?: activeRulePacks.firstOrNull { it.countryCode == "BD" }

    val matchingCalculators = remember(searchQuery) {
        if (searchQuery.isBlank()) allCalculatorCatalog.take(6) else allCalculatorCatalog
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TexSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.app_tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedButton(
                    onClick = onToggleLanguage,
                    shape = RoundedCornerShape(999.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(if (preferences.language == AppLanguage.ENGLISH) "EN | বাংলা" else "বাংলা | EN")
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AssistChip(
                    onClick = onOpenCountry,
                    label = {
                        val name = if (preferences.language == AppLanguage.BENGALI) {
                            activeJurisdiction?.countryNameBn ?: "বাংলাদেশ"
                        } else {
                            activeJurisdiction?.countryName ?: "Bangladesh"
                        }
                        Text("${activeJurisdiction?.flagEmoji ?: "🇧🇩"} $name")
                    }
                )
                AssistChip(
                    onClick = onOpenTaxYear,
                    label = {
                        Text(MoneyFormatter.localizeDigits("AY ${activeIncomePack?.assessmentYear ?: preferences.defaultTaxYear}", preferences.language))
                    }
                )
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_calculators_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeJurisdiction != null && !activeJurisdiction.isEnabled) {
            item {
                TexInfoBanner(
                    message = stringResource(R.string.unsupported_country_msg),
                    actionLabel = stringResource(R.string.switch_to_verified),
                    onAction = onOpenCountry
                )
            }
        }

        item {
            TexHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = EmeraldVerified.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = stringResource(R.string.verified_rules_active),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFA7F3D0),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    TextButton(
                        onClick = { onOpenRuleDetails(activeIncomePack?.id ?: "bd-income-tax-2026-27") },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Text(stringResource(R.string.view_rule_details), color = Color(0xFF99F6E4))
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.offline_ready_status, activeIncomePack?.version ?: "v2026.1"),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = preferences.lastRuleSyncStatus,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { onNavigateRoute(TexRoutes.INCOME_TAX_INPUT) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkTealPrimary,
                        contentColor = DarkBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.new_income_tax_cta), fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.tax_calculators_section),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { onNavigateRoute(TexRoutes.CATEGORIES) }) {
                    Text(stringResource(R.string.view_all))
                }
            }
        }

        val visibleItems = matchingCalculators.filter {
            searchQuery.isBlank() ||
                it.categoryGroup.contains(searchQuery, ignoreCase = true) ||
                it.route.contains(searchQuery, ignoreCase = true)
        }
        items(visibleItems.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { calc ->
                    TexCard(
                        onClick = { onNavigateRoute(calc.route) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = calc.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(calc.titleRes),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(calc.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.saved_calculations) + " (${savedCalculations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenSaved) {
                    Text(stringResource(R.string.view_all))
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.recent_calculations),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenHistory) {
                    Text(stringResource(R.string.view_history))
                }
            }
        }

        if (recentCalculations.isEmpty()) {
            item {
                TexEmptyState(
                    title = stringResource(R.string.recent_calculations),
                    subtitle = stringResource(R.string.no_recent_calculations)
                )
            }
        } else {
            items(recentCalculations, key = { it.id }) { item ->
                CalculationSummaryCard(
                    entity = item,
                    preferences = preferences,
                    onClick = { onOpenCalculationDetails(item.id) }
                )
            }
        }
    }
}

@Composable
fun CalculationSummaryCard(
    entity: CalculationEntity,
    preferences: UserPreferences,
    onClick: () -> Unit
) {
    TexCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = entity.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${entity.jurisdictionCode} • ${entity.assessmentYear} • ${entity.ruleVersion}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = MoneyFormatter.formatTimestamp(entity.updatedAtEpochMillis, preferences.language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                val payable = entity.finalPayableAmount.toBigDecimalOrNull() ?: BigDecimal.ZERO
                Text(
                    text = MoneyFormatter.formatAmount(
                        payable,
                        entity.currencySymbol,
                        preferences.numberFormatStyle,
                        preferences.language
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (entity.isSaved) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorCategoriesScreen(
    preferences: UserPreferences,
    activeJurisdiction: TaxJurisdiction?,
    onNavigateRoute: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = TexSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.all_categories_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${activeJurisdiction?.flagEmoji ?: "🇧🇩"} ${
                    if (preferences.language == AppLanguage.BENGALI) activeJurisdiction?.countryNameBn else activeJurisdiction?.countryName
                } • ${preferences.defaultTaxYear}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_calculators_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        val groups = allCalculatorCatalog.groupBy { it.categoryGroup }
        groups.forEach { (group, itemsInGroup) ->
            val filtered = itemsInGroup.filter {
                search.isBlank() || group.contains(search, ignoreCase = true) || it.route.contains(search, ignoreCase = true)
            }
            if (filtered.isNotEmpty()) {
                item {
                    Text(
                        text = group,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                items(filtered) { calc ->
                    TexCard(onClick = { onNavigateRoute(calc.route) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(calc.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(calc.titleRes), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    stringResource(calc.descRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

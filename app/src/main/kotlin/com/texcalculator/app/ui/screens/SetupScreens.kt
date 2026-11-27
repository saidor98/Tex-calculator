package com.texcalculator.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.texcalculator.app.R
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.domain.format.MoneyFormatter
import com.texcalculator.app.ui.components.*
import com.texcalculator.app.ui.theme.*
import com.texcalculator.engine.model.TaxJurisdiction
import com.texcalculator.engine.model.TaxRulePack
import com.texcalculator.engine.model.TaxType
import com.texcalculator.engine.model.VerificationStatus
import kotlinx.coroutines.delay
import java.math.BigDecimal

@Composable
fun SplashScreen(
    hasCompletedOnboarding: Boolean,
    onNavigateNext: (Boolean) -> Unit
) {
    LaunchedEffect(hasCompletedOnboarding) {
        delay(900)
        onNavigateNext(hasCompletedOnboarding)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyPrimary, Color(0xFF0A1B30)))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(TexSpacing.md),
            modifier = Modifier.padding(TexSpacing.lg)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = TealAccent.copy(alpha = 0.18f),
                border = BorderStroke(1.5.dp, TealAccent),
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "T",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF99F6E4)
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = EmeraldVerified
            )
            Text(
                text = stringResource(R.string.initializing_rules),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onOpenLanguage: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val titles = listOf(
        stringResource(R.string.onboarding_title_1),
        stringResource(R.string.onboarding_title_2),
        stringResource(R.string.onboarding_title_3)
    )
    val bodies = listOf(
        stringResource(R.string.onboarding_body_1),
        stringResource(R.string.onboarding_body_2),
        stringResource(R.string.onboarding_body_3)
    )
    val icons = listOf(Icons.Filled.VerifiedUser, Icons.Filled.Calculate, Icons.Filled.Lock)

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(TexSpacing.md),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_step, step + 1, 3),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onOpenLanguage) {
                        Text("EN / বাংলা")
                    }
                    TextButton(onClick = onFinish) {
                        Text(stringResource(R.string.skip))
                    }
                }
            }

            TexHeroCard {
                Icon(
                    imageVector = icons[step],
                    contentDescription = null,
                    tint = DarkTealPrimary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = titles[step],
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = bodies[step],
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(8.dp)
                                .width(if (index == step) 28.dp else 8.dp)
                                .background(
                                    color = if (index == step) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(999.dp)
                                )
                        )
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step++ else onFinish()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        text = if (step < 2) stringResource(R.string.continue_label) else stringResource(R.string.get_started),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageSelectionScreen(
    currentLanguage: AppLanguage,
    numberFormatStyle: NumberFormatStyle,
    onSelectLanguage: (AppLanguage) -> Unit,
    onBack: (() -> Unit)?,
    onContinue: () -> Unit
) {
    Scaffold(
        topBar = {
            TexTopBar(title = stringResource(R.string.choose_language_title), onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(TexSpacing.md),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppLanguage.entries.forEach { lang ->
                    val selected = lang == currentLanguage
                    TexCard(
                        onClick = { onSelectLanguage(lang) },
                        borderColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lang.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = if (lang == AppLanguage.ENGLISH) {
                                        stringResource(R.string.language_en_desc)
                                    } else {
                                        stringResource(R.string.language_bn_desc)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(selected = selected, onClick = { onSelectLanguage(lang) })
                        }
                    }
                }

                TexCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = MoneyFormatter.formatAmount(
                            BigDecimal("1250000.00"),
                            "৳",
                            numberFormatStyle,
                            currentLanguage
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.continue_label))
            }
        }
    }
}

@Composable
fun CountrySelectionScreen(
    jurisdictions: List<TaxJurisdiction>,
    preferences: UserPreferences,
    onSelectJurisdiction: (TaxJurisdiction) -> Unit,
    onBack: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var verifiedOnly by remember { mutableStateOf(false) }

    val filtered = remember(jurisdictions, search, verifiedOnly) {
        jurisdictions.filter { j ->
            val matchesQuery = search.isBlank() ||
                j.countryName.contains(search, ignoreCase = true) ||
                j.countryNameBn.contains(search, ignoreCase = true) ||
                j.countryCode.contains(search, ignoreCase = true) ||
                j.currencyCode.contains(search, ignoreCase = true)
            val matchesFilter = !verifiedOnly || j.verificationStatus == VerificationStatus.VERIFIED
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = { TexTopBar(title = stringResource(R.string.select_jurisdiction), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = TexSpacing.md)
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(stringResource(R.string.search_country_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !verifiedOnly,
                    onClick = { verifiedOnly = false },
                    label = { Text(stringResource(R.string.filter_all)) }
                )
                FilterChip(
                    selected = verifiedOnly,
                    onClick = { verifiedOnly = true },
                    label = { Text(stringResource(R.string.filter_verified)) }
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filtered, key = { it.id }) { item ->
                    val selected = item.countryCode == preferences.defaultCountryCode
                    val displayName = if (preferences.language == AppLanguage.BENGALI) item.countryNameBn else item.countryName
                    TexCard(
                        onClick = {
                            onSelectJurisdiction(item)
                            if (item.isEnabled) onBack()
                        },
                        borderColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(item.flagEmoji, style = MaterialTheme.typography.headlineMedium)
                                Column {
                                    Text(displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${item.currencyCode} (${item.currencySymbol}) • ${item.authorityName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TexStatusBadge(
                                status = item.verificationStatus,
                                verifiedLabel = stringResource(R.string.verified_badge),
                                pendingLabel = stringResource(R.string.pending_badge),
                                unverifiedLabel = stringResource(R.string.unverified_badge),
                                archivedLabel = stringResource(R.string.archived_badge)
                            )
                        }
                        if (!item.isEnabled) {
                            Spacer(Modifier.height(8.dp))
                            TexInfoBanner(
                                message = stringResource(R.string.unsupported_country_msg)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaxYearSelectionScreen(
    rulePacks: List<TaxRulePack>,
    preferences: UserPreferences,
    onSelectTaxYear: (String) -> Unit,
    onBack: () -> Unit
) {
    val incomePacks = remember(rulePacks, preferences.defaultCountryCode) {
        rulePacks.filter {
            it.countryCode == preferences.defaultCountryCode && it.taxType == TaxType.PERSONAL_INCOME
        }.sortedByDescending { it.taxYear }
    }

    Scaffold(
        topBar = { TexTopBar(title = stringResource(R.string.select_tax_year), onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(TexSpacing.md),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (incomePacks.isEmpty()) {
                TexInfoBanner(
                    message = stringResource(R.string.unsupported_country_msg),
                    actionLabel = stringResource(R.string.switch_to_verified),
                    onAction = onBack
                )
            } else {
                incomePacks.forEach { pack ->
                    val selected = pack.taxYear == preferences.defaultTaxYear
                    TexCard(
                        onClick = {
                            onSelectTaxYear(pack.taxYear)
                            onBack()
                        },
                        borderColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.tax_year_ay_label, pack.assessmentYear, pack.taxYear),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${pack.version} • ${pack.sourceTitle}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

            TexCard(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                Text(
                    text = stringResource(R.string.tax_year_history_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

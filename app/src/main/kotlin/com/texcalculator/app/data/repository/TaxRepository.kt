package com.texcalculator.app.data.repository

import android.content.Context
import com.texcalculator.app.data.local.*
import com.texcalculator.app.data.preferences.UserPreferencesRepository
import com.texcalculator.app.data.remote.RuleManifestService
import com.texcalculator.engine.TaxCalculationEngine
import com.texcalculator.engine.model.*
import com.texcalculator.engine.rules.BundledRuleCatalog
import com.texcalculator.engine.rules.RuleBundleManifest
import com.texcalculator.engine.validation.RulePackValidator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class SerializableCalculationSnapshot(
    val calculationType: TaxType,
    val jurisdictionCode: String,
    val jurisdictionNameEn: String,
    val jurisdictionNameBn: String,
    val currencyCode: String,
    val currencySymbol: String,
    val taxYear: String,
    val assessmentYear: String,
    val rulePackId: String,
    val ruleVersion: String,
    val sourceTitle: String,
    val sourceUrl: String,
    val lastVerifiedAt: String,
    val verificationStatus: VerificationStatus,
    val inputSummary: List<InputSummaryItemDto>,
    val grossAmount: String,
    val exemptionsAmount: String,
    val deductionsAmount: String,
    val taxableBase: String,
    val appliedBrackets: List<AppliedBracketDto>,
    val grossTaxAmount: String,
    val taxCreditsAndRebates: String,
    val surchargeAmount: String,
    val minimumTaxApplied: Boolean,
    val minimumTaxAmount: String,
    val taxAlreadyPaid: String,
    val supplementaryDutyAmount: String,
    val finalPayableAmount: String,
    val refundableAmount: String,
    val netProceedsOrTotalAmount: String,
    val monthlyEstimate: String,
    val effectiveTaxRatePercent: String,
    val marginalTaxRatePercent: String?,
    val disclaimerEn: String,
    val disclaimerBn: String
)

@Serializable
data class InputSummaryItemDto(
    val key: String,
    val labelEn: String,
    val labelBn: String,
    val displayValue: String
)

@Serializable
data class AppliedBracketDto(
    val index: Int,
    val labelEn: String,
    val labelBn: String,
    val lowerBound: String,
    val upperBound: String?,
    val ratePercent: String,
    val taxableInBracket: String,
    val taxAmount: String
)

@Serializable
data class StoredRequestPayload(
    val taxType: TaxType,
    val jurisdictionCode: String,
    val taxYear: String,
    val taxpayerCategory: TaxpayerCategory? = null,
    val hasDisabledDependent: Boolean = false,
    val isNewTaxpayer: Boolean = false,
    val isMonthlyInput: Boolean = false,
    val salaryIncome: String? = null,
    val businessIncome: String? = null,
    val rentalIncome: String? = null,
    val otherIncome: String? = null,
    val applyStandardSalaryExemption: Boolean = true,
    val customExemptions: String? = null,
    val eligibleInvestments: String? = null,
    val tdsAndAdvanceTaxPaid: String? = null,
    val declaredNetWealth: String? = null,
    val hasMultipleVehiclesOrLargeProperty: Boolean = false,
    val entityType: CorporateEntityType? = null,
    val allTransactionsViaBank: Boolean = true,
    val annualGrossTurnover: String? = null,
    val allowableBusinessExpenses: String? = null,
    val netProfitOverride: String? = null,
    val advanceCorporateTaxPaid: String? = null,
    val mode: CalculationMode? = null,
    val amount: String? = null,
    val primaryRatePercent: String? = null,
    val secondaryRatePercent: String? = null,
    val isCustomRate: Boolean = false,
    val withholdingCategory: WithholdingCategory? = null,
    val applyTds: Boolean = true,
    val applyVds: Boolean = false,
    val hasValidTinAndPsr: Boolean = true,
    val currencyCode: String? = null,
    val currencySymbol: String? = null
)

@Singleton
class TaxRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val calculationDao: CalculationDao,
    private val ruleCatalogDao: RuleCatalogDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val ruleManifestService: RuleManifestService,
    private val engine: TaxCalculationEngine,
    private val json: Json
) {
    private val seedMutex = Mutex()
    private val remoteManifestUrl =
        "https://raw.githubusercontent.com/saidor98/Tex-calculator/main/app/src/main/assets/rules/bundled_rules.json"

    suspend fun ensureBundledRulesSeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (ruleCatalogDao.countRulePacks() > 0) return@withLock
            val manifest = loadBundledAssetManifest() ?: RuleBundleManifest(
                generatedAt = "2026-11-26",
                jurisdictions = BundledRuleCatalog.jurisdictions,
                rulePacks = BundledRuleCatalog.rulePacks
            )
            persistVerifiedManifest(manifest, isInitialSeed = true)
        }
    }

    private fun loadBundledAssetManifest(): RuleBundleManifest? = runCatching {
        context.assets.open("rules/bundled_rules.json").bufferedReader().use { reader ->
            json.decodeFromString<RuleBundleManifest>(reader.readText())
        }
    }.getOrNull()

    fun observeJurisdictions(): Flow<List<TaxJurisdiction>> =
        ruleCatalogDao.observeJurisdictions().map { list -> list.map { it.toModel() } }

    fun observeActiveRulePacks(): Flow<List<TaxRulePack>> =
        ruleCatalogDao.observeActiveRulePacks().map { list -> list.map { it.toModel() } }

    fun observeRuleVersions(rulePackId: String): Flow<List<TaxRulePack>> =
        ruleCatalogDao.observeRuleVersions(rulePackId).map { list -> list.map { it.toModel() } }

    fun observeAllCalculations(): Flow<List<CalculationEntity>> = calculationDao.observeAll()
    fun observeSavedCalculations(): Flow<List<CalculationEntity>> = calculationDao.observeSaved()
    fun observeRecentCalculations(limit: Int = 5): Flow<List<CalculationEntity>> = calculationDao.observeRecent(limit)
    fun observeCalculationById(id: Long): Flow<CalculationEntity?> = calculationDao.observeById(id)

    suspend fun getJurisdiction(countryCode: String): TaxJurisdiction? {
        ensureBundledRulesSeeded()
        return ruleCatalogDao.getJurisdictionByCode(countryCode)?.toModel()
    }

    suspend fun getActiveRulePack(countryCode: String, taxType: TaxType, taxYear: String): TaxRulePack? {
        ensureBundledRulesSeeded()
        return ruleCatalogDao.getActiveRulePack(countryCode, taxType.name, taxYear)?.toModel()
            ?: ruleCatalogDao.getLatestActiveRulePack(countryCode, taxType.name)?.toModel()
    }

    suspend fun calculateAndRecordPersonalIncomeTax(
        request: PersonalIncomeTaxRequest,
        title: String,
        saveToBookmarks: Boolean = false
    ): Result<Pair<Long, TaxCalculationOutput>> = withContext(Dispatchers.IO) {
        ensureBundledRulesSeeded()
        val jurisdiction = ruleCatalogDao.getJurisdictionByCode(request.jurisdictionCode)?.toModel()
            ?: return@withContext Result.failure(TaxEngineException.UnsupportedJurisdiction(request.jurisdictionCode))
        val rulePack = ruleCatalogDao.getActiveRulePack(request.jurisdictionCode, TaxType.PERSONAL_INCOME.name, request.taxYear)?.toModel()
        when (val outcome = engine.calculatePersonalIncomeTax(jurisdiction, rulePack, request)) {
            is CalculationOutcome.Failure -> Result.failure(outcome.error)
            is CalculationOutcome.Success -> {
                val payload = StoredRequestPayload(
                    taxType = TaxType.PERSONAL_INCOME,
                    jurisdictionCode = request.jurisdictionCode,
                    taxYear = request.taxYear,
                    taxpayerCategory = request.taxpayerCategory,
                    hasDisabledDependent = request.hasDisabledDependent,
                    isNewTaxpayer = request.isNewTaxpayer,
                    isMonthlyInput = request.isMonthlyInput,
                    salaryIncome = request.salaryIncome.toPlainString(),
                    businessIncome = request.businessIncome.toPlainString(),
                    rentalIncome = request.rentalIncome.toPlainString(),
                    otherIncome = request.otherIncome.toPlainString(),
                    applyStandardSalaryExemption = request.applyStandardSalaryExemption,
                    customExemptions = request.customExemptions.toPlainString(),
                    eligibleInvestments = request.eligibleInvestments.toPlainString(),
                    tdsAndAdvanceTaxPaid = request.tdsAndAdvanceTaxPaid.toPlainString(),
                    declaredNetWealth = request.declaredNetWealth.toPlainString(),
                    hasMultipleVehiclesOrLargeProperty = request.hasMultipleVehiclesOrLargeProperty
                )
                val id = saveRecord(title, saveToBookmarks, outcome.result, payload)
                Result.success(id to outcome.result)
            }
        }
    }

    suspend fun calculateAndRecordBusinessTax(
        request: BusinessTaxRequest,
        title: String,
        saveToBookmarks: Boolean = false
    ): Result<Pair<Long, TaxCalculationOutput>> = withContext(Dispatchers.IO) {
        ensureBundledRulesSeeded()
        val jurisdiction = ruleCatalogDao.getJurisdictionByCode(request.jurisdictionCode)?.toModel()
            ?: return@withContext Result.failure(TaxEngineException.UnsupportedJurisdiction(request.jurisdictionCode))
        val rulePack = ruleCatalogDao.getActiveRulePack(request.jurisdictionCode, TaxType.BUSINESS_CORPORATE.name, request.taxYear)?.toModel()
            ?: ruleCatalogDao.getLatestActiveRulePack(request.jurisdictionCode, TaxType.BUSINESS_CORPORATE.name)?.toModel()
        when (val outcome = engine.calculateBusinessTax(jurisdiction, rulePack, request)) {
            is CalculationOutcome.Failure -> Result.failure(outcome.error)
            is CalculationOutcome.Success -> {
                val payload = StoredRequestPayload(
                    taxType = TaxType.BUSINESS_CORPORATE,
                    jurisdictionCode = request.jurisdictionCode,
                    taxYear = request.taxYear,
                    entityType = request.entityType,
                    allTransactionsViaBank = request.allTransactionsViaBank,
                    annualGrossTurnover = request.annualGrossTurnover.toPlainString(),
                    allowableBusinessExpenses = request.allowableBusinessExpenses.toPlainString(),
                    netProfitOverride = request.netProfitOverride?.toPlainString(),
                    advanceCorporateTaxPaid = request.advanceCorporateTaxPaid.toPlainString()
                )
                val id = saveRecord(title, saveToBookmarks, outcome.result, payload)
                Result.success(id to outcome.result)
            }
        }
    }

    suspend fun calculateAndRecordVat(
        request: VatCalculationRequest,
        title: String,
        saveToBookmarks: Boolean = false
    ): Result<Pair<Long, TaxCalculationOutput>> = withContext(Dispatchers.IO) {
        ensureBundledRulesSeeded()
        val jurisdiction = ruleCatalogDao.getJurisdictionByCode(request.jurisdictionCode)?.toModel()
            ?: return@withContext Result.failure(TaxEngineException.UnsupportedJurisdiction(request.jurisdictionCode))
        val rulePack = ruleCatalogDao.getActiveRulePack(request.jurisdictionCode, TaxType.VAT.name, request.taxYear)?.toModel()
            ?: ruleCatalogDao.getLatestActiveRulePack(request.jurisdictionCode, TaxType.VAT.name)?.toModel()
            ?: ruleCatalogDao.getLatestActiveRulePack("BD", TaxType.VAT.name)?.toModel()
        when (val outcome = engine.calculateVat(jurisdiction, rulePack, request)) {
            is CalculationOutcome.Failure -> Result.failure(outcome.error)
            is CalculationOutcome.Success -> {
                val payload = StoredRequestPayload(
                    taxType = TaxType.VAT,
                    jurisdictionCode = request.jurisdictionCode,
                    taxYear = request.taxYear,
                    mode = request.mode,
                    amount = request.amount.toPlainString(),
                    primaryRatePercent = request.vatRatePercent.toPlainString(),
                    secondaryRatePercent = request.supplementaryDutyPercent.toPlainString(),
                    isCustomRate = request.isCustomRate
                )
                val id = saveRecord(title, saveToBookmarks, outcome.result, payload)
                Result.success(id to outcome.result)
            }
        }
    }

    suspend fun calculateAndRecordIndirect(
        request: IndirectTaxRequest,
        title: String,
        saveToBookmarks: Boolean = false
    ): Result<Pair<Long, TaxCalculationOutput>> = withContext(Dispatchers.IO) {
        when (val outcome = engine.calculateIndirectCustom(request)) {
            is CalculationOutcome.Failure -> Result.failure(outcome.error)
            is CalculationOutcome.Success -> {
                val payload = StoredRequestPayload(
                    taxType = request.taxType,
                    jurisdictionCode = request.jurisdictionCode,
                    taxYear = request.taxYear,
                    mode = request.mode,
                    amount = request.amount.toPlainString(),
                    primaryRatePercent = request.primaryRatePercent.toPlainString(),
                    secondaryRatePercent = request.localSurtaxPercent.toPlainString(),
                    isCustomRate = true,
                    currencyCode = request.currencyCode,
                    currencySymbol = request.currencySymbol
                )
                val id = saveRecord(title, saveToBookmarks, outcome.result, payload)
                Result.success(id to outcome.result)
            }
        }
    }

    suspend fun calculateAndRecordWithholding(
        request: WithholdingTaxRequest,
        title: String,
        saveToBookmarks: Boolean = false
    ): Result<Pair<Long, TaxCalculationOutput>> = withContext(Dispatchers.IO) {
        ensureBundledRulesSeeded()
        val jurisdiction = ruleCatalogDao.getJurisdictionByCode(request.jurisdictionCode)?.toModel()
            ?: return@withContext Result.failure(TaxEngineException.UnsupportedJurisdiction(request.jurisdictionCode))
        val rulePack = ruleCatalogDao.getActiveRulePack(request.jurisdictionCode, TaxType.WITHHOLDING.name, request.taxYear)?.toModel()
            ?: ruleCatalogDao.getLatestActiveRulePack(request.jurisdictionCode, TaxType.WITHHOLDING.name)?.toModel()
        when (val outcome = engine.calculateWithholding(jurisdiction, rulePack, request)) {
            is CalculationOutcome.Failure -> Result.failure(outcome.error)
            is CalculationOutcome.Success -> {
                val payload = StoredRequestPayload(
                    taxType = TaxType.WITHHOLDING,
                    jurisdictionCode = request.jurisdictionCode,
                    taxYear = request.taxYear,
                    withholdingCategory = request.category,
                    amount = request.grossInvoiceAmount.toPlainString(),
                    primaryRatePercent = request.tdsRatePercent.toPlainString(),
                    secondaryRatePercent = request.vdsRatePercent.toPlainString(),
                    applyTds = request.applyTds,
                    applyVds = request.applyVds,
                    hasValidTinAndPsr = request.hasValidTinAndPsr
                )
                val id = saveRecord(title, saveToBookmarks, outcome.result, payload)
                Result.success(id to outcome.result)
            }
        }
    }

    private suspend fun saveRecord(
        title: String,
        isSaved: Boolean,
        output: TaxCalculationOutput,
        payload: StoredRequestPayload
    ): Long {
        val now = System.currentTimeMillis()
        val entity = CalculationEntity(
            title = title,
            isSaved = isSaved,
            taxType = output.calculationType.name,
            jurisdictionCode = output.jurisdictionCode,
            currencyCode = output.currencyCode,
            currencySymbol = output.currencySymbol,
            taxYear = output.taxYear,
            assessmentYear = output.assessmentYear,
            rulePackId = output.rulePackId,
            ruleVersion = output.ruleVersion,
            sourceTitle = output.sourceTitle,
            sourceUrl = output.sourceUrl,
            grossAmount = output.grossAmount.toPlainString(),
            taxableBase = output.taxableBase.toPlainString(),
            finalPayableAmount = output.finalPayableAmount.toPlainString(),
            effectiveRatePercent = output.effectiveTaxRatePercent.toPlainString(),
            marginalRatePercent = output.marginalTaxRatePercent?.toPlainString(),
            monthlyEstimate = output.monthlyEstimate.toPlainString(),
            requestJson = json.encodeToString(payload),
            outputSnapshotJson = json.encodeToString(output.toSnapshot()),
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        return calculationDao.upsert(entity)
    }

    suspend fun toggleSaved(id: Long, saved: Boolean) = withContext(Dispatchers.IO) {
        calculationDao.updateSaved(id, saved, System.currentTimeMillis())
    }

    suspend fun renameCalculation(id: Long, newTitle: String) = withContext(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        if (trimmed.isNotEmpty()) {
            calculationDao.rename(id, trimmed, System.currentTimeMillis())
        }
    }

    suspend fun duplicateCalculation(id: Long): Long? = withContext(Dispatchers.IO) {
        val existing = calculationDao.getById(id) ?: return@withContext null
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = 0,
            title = "${existing.title} (Copy)",
            isSaved = false,
            createdAtEpochMillis = now,
            updatedAtEpochMillis = now
        )
        calculationDao.upsert(copy)
    }

    suspend fun recalculateWithCurrentRules(id: Long): Result<Long> = withContext(Dispatchers.IO) {
        val existing = calculationDao.getById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("Calculation not found"))
        val payload = json.decodeFromString<StoredRequestPayload>(existing.requestJson)
        val newTitle = "${existing.title} (Recalculated)"
        val res = when (payload.taxType) {
            TaxType.PERSONAL_INCOME -> calculateAndRecordPersonalIncomeTax(
                PersonalIncomeTaxRequest(
                    jurisdictionCode = payload.jurisdictionCode,
                    taxYear = payload.taxYear,
                    taxpayerCategory = payload.taxpayerCategory ?: TaxpayerCategory.GENERAL,
                    hasDisabledDependent = payload.hasDisabledDependent,
                    isNewTaxpayer = payload.isNewTaxpayer,
                    isMonthlyInput = payload.isMonthlyInput,
                    salaryIncome = BigDecimal(payload.salaryIncome ?: "0"),
                    businessIncome = BigDecimal(payload.businessIncome ?: "0"),
                    rentalIncome = BigDecimal(payload.rentalIncome ?: "0"),
                    otherIncome = BigDecimal(payload.otherIncome ?: "0"),
                    applyStandardSalaryExemption = payload.applyStandardSalaryExemption,
                    customExemptions = BigDecimal(payload.customExemptions ?: "0"),
                    eligibleInvestments = BigDecimal(payload.eligibleInvestments ?: "0"),
                    tdsAndAdvanceTaxPaid = BigDecimal(payload.tdsAndAdvanceTaxPaid ?: "0"),
                    declaredNetWealth = BigDecimal(payload.declaredNetWealth ?: "0"),
                    hasMultipleVehiclesOrLargeProperty = payload.hasMultipleVehiclesOrLargeProperty
                ),
                title = newTitle,
                saveToBookmarks = existing.isSaved
            )
            TaxType.BUSINESS_CORPORATE -> calculateAndRecordBusinessTax(
                BusinessTaxRequest(
                    jurisdictionCode = payload.jurisdictionCode,
                    taxYear = payload.taxYear,
                    entityType = payload.entityType ?: CorporateEntityType.NON_PUBLIC_PRIVATE,
                    allTransactionsViaBank = payload.allTransactionsViaBank,
                    annualGrossTurnover = BigDecimal(payload.annualGrossTurnover ?: "0"),
                    allowableBusinessExpenses = BigDecimal(payload.allowableBusinessExpenses ?: "0"),
                    netProfitOverride = payload.netProfitOverride?.let { BigDecimal(it) },
                    advanceCorporateTaxPaid = BigDecimal(payload.advanceCorporateTaxPaid ?: "0")
                ),
                title = newTitle,
                saveToBookmarks = existing.isSaved
            )
            TaxType.VAT -> calculateAndRecordVat(
                VatCalculationRequest(
                    jurisdictionCode = payload.jurisdictionCode,
                    taxYear = payload.taxYear,
                    mode = payload.mode ?: CalculationMode.EXCLUSIVE_TO_INCLUSIVE,
                    amount = BigDecimal(payload.amount ?: "0"),
                    vatRatePercent = BigDecimal(payload.primaryRatePercent ?: "15"),
                    supplementaryDutyPercent = BigDecimal(payload.secondaryRatePercent ?: "0"),
                    isCustomRate = payload.isCustomRate
                ),
                title = newTitle,
                saveToBookmarks = existing.isSaved
            )
            TaxType.WITHHOLDING -> calculateAndRecordWithholding(
                WithholdingTaxRequest(
                    jurisdictionCode = payload.jurisdictionCode,
                    taxYear = payload.taxYear,
                    category = payload.withholdingCategory ?: WithholdingCategory.CUSTOM,
                    grossInvoiceAmount = BigDecimal(payload.amount ?: "0"),
                    tdsRatePercent = BigDecimal(payload.primaryRatePercent ?: "0"),
                    vdsRatePercent = BigDecimal(payload.secondaryRatePercent ?: "0"),
                    applyTds = payload.applyTds,
                    applyVds = payload.applyVds,
                    hasValidTinAndPsr = payload.hasValidTinAndPsr
                ),
                title = newTitle,
                saveToBookmarks = existing.isSaved
            )
            TaxType.GST, TaxType.SALES_TAX, TaxType.INCLUSIVE_EXCLUSIVE -> calculateAndRecordIndirect(
                IndirectTaxRequest(
                    taxType = payload.taxType,
                    jurisdictionCode = payload.jurisdictionCode,
                    currencyCode = payload.currencyCode ?: existing.currencyCode,
                    currencySymbol = payload.currencySymbol ?: existing.currencySymbol,
                    mode = payload.mode ?: CalculationMode.EXCLUSIVE_TO_INCLUSIVE,
                    amount = BigDecimal(payload.amount ?: "0"),
                    primaryRatePercent = BigDecimal(payload.primaryRatePercent ?: "0"),
                    localSurtaxPercent = BigDecimal(payload.secondaryRatePercent ?: "0"),
                    taxYear = payload.taxYear
                ),
                title = newTitle,
                saveToBookmarks = existing.isSaved
            )
        }
        res.map { it.first }
    }

    suspend fun deleteCalculation(id: Long) = withContext(Dispatchers.IO) {
        calculationDao.deleteById(id)
    }

    suspend fun clearAllHistory() = withContext(Dispatchers.IO) {
        calculationDao.clearAllHistory()
    }

    suspend fun getAllCalculationsForExport(): List<CalculationEntity> = withContext(Dispatchers.IO) {
        calculationDao.getAllOnce()
    }

    suspend fun rollbackRulePackVersion(rulePackId: String, versionToActivate: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val targetIdWithVersion = "$rulePackId@$versionToActivate"
            val target = ruleCatalogDao.getByIdWithVersion(targetIdWithVersion)
                ?: return@withContext Result.failure(IllegalArgumentException("Version $versionToActivate not found"))
            val validation = RulePackValidator.validateForExecution(target.toModel(), requireVerified = true)
            if (validation.isFailure) return@withContext validation
            ruleCatalogDao.deactivateRulePackVersions(rulePackId)
            ruleCatalogDao.activateRulePackVersion(targetIdWithVersion)
            Result.success(Unit)
        }

    suspend fun syncRemoteRules(url: String = remoteManifestUrl): Result<String> = withContext(Dispatchers.IO) {
        ensureBundledRulesSeeded()
        if (!url.startsWith("https://")) {
            return@withContext Result.failure(SecurityException("Only HTTPS rule manifest URLs are allowed."))
        }
        runCatching {
            val manifest = ruleManifestService.fetchRuleManifest(url)
            persistVerifiedManifest(manifest, isInitialSeed = false)
            val msg = "Verified ${manifest.rulePacks.size} rule packs (${manifest.generatedAt})"
            preferencesRepository.updateRuleSyncStatus(System.currentTimeMillis(), msg)
            msg
        }.onFailure {
            preferencesRepository.updateRuleSyncStatus(
                System.currentTimeMillis(),
                "Offline Cached (${it.message?.take(40) ?: "Unavailable"})"
            )
        }
    }

    private suspend fun persistVerifiedManifest(manifest: RuleBundleManifest, isInitialSeed: Boolean) {
        val validatedPacks = manifest.rulePacks.filter { pack ->
            RulePackValidator.validateForExecution(pack, requireVerified = true).isSuccess
        }
        if (validatedPacks.isEmpty()) {
            throw TaxEngineException.InvalidRuleConfiguration("manifest", "No valid rule packs in manifest.")
        }
        ruleCatalogDao.upsertJurisdictions(manifest.jurisdictions.map { it.toEntity() })
        validatedPacks.forEach { pack ->
            val idWithVersion = "${pack.id}@${pack.version}"
            val existing = ruleCatalogDao.getByIdWithVersion(idWithVersion)
            if (existing == null || !isInitialSeed) {
                ruleCatalogDao.deactivateRulePackVersions(pack.id)
                ruleCatalogDao.upsertRulePacks(listOf(pack.toEntity(isActive = true)))
            }
        }
    }

    fun decodeOutputSnapshot(snapshotJson: String): TaxCalculationOutput {
        return json.decodeFromString<SerializableCalculationSnapshot>(snapshotJson).toOutput()
    }
}

private fun JurisdictionEntity.toModel() = TaxJurisdiction(
    id = id,
    countryCode = countryCode,
    countryName = countryName,
    countryNameBn = countryNameBn,
    flagEmoji = flagEmoji,
    currencyCode = currencyCode,
    currencySymbol = currencySymbol,
    locale = locale,
    authorityName = authorityName,
    authorityUrl = authorityUrl,
    isEnabled = isEnabled,
    verificationStatus = VerificationStatus.valueOf(verificationStatus),
    supportedTaxTypes = supportedTaxTypesCsv.split(",").filter { it.isNotBlank() }.map { TaxType.valueOf(it) }
)

private fun TaxJurisdiction.toEntity() = JurisdictionEntity(
    id = id,
    countryCode = countryCode,
    countryName = countryName,
    countryNameBn = countryNameBn,
    flagEmoji = flagEmoji,
    currencyCode = currencyCode,
    currencySymbol = currencySymbol,
    locale = locale,
    authorityName = authorityName,
    authorityUrl = authorityUrl,
    isEnabled = isEnabled,
    verificationStatus = verificationStatus.name,
    supportedTaxTypesCsv = supportedTaxTypes.joinToString(",") { it.name }
)

private fun RulePackEntity.toModel() = TaxRulePack(
    id = rulePackId,
    jurisdictionId = jurisdictionId,
    countryCode = countryCode,
    taxType = TaxType.valueOf(taxType),
    taxYear = taxYear,
    assessmentYear = assessmentYear,
    version = version,
    effectiveFrom = effectiveFrom,
    effectiveUntil = effectiveUntil,
    verificationStatus = VerificationStatus.valueOf(verificationStatus),
    sourceUrl = sourceUrl,
    sourceTitle = sourceTitle,
    lastVerifiedAt = lastVerifiedAt,
    sha256Checksum = sha256Checksum,
    configurationJson = configurationJson
)

private fun TaxRulePack.toEntity(isActive: Boolean) = RulePackEntity(
    idWithVersion = "$id@$version",
    rulePackId = id,
    jurisdictionId = jurisdictionId,
    countryCode = countryCode,
    taxType = taxType.name,
    taxYear = taxYear,
    assessmentYear = assessmentYear,
    version = version,
    effectiveFrom = effectiveFrom,
    effectiveUntil = effectiveUntil,
    verificationStatus = verificationStatus.name,
    sourceUrl = sourceUrl,
    sourceTitle = sourceTitle,
    lastVerifiedAt = lastVerifiedAt,
    sha256Checksum = sha256Checksum,
    configurationJson = configurationJson,
    isActive = isActive
)

private fun TaxCalculationOutput.toSnapshot() = SerializableCalculationSnapshot(
    calculationType = calculationType,
    jurisdictionCode = jurisdictionCode,
    jurisdictionNameEn = jurisdictionNameEn,
    jurisdictionNameBn = jurisdictionNameBn,
    currencyCode = currencyCode,
    currencySymbol = currencySymbol,
    taxYear = taxYear,
    assessmentYear = assessmentYear,
    rulePackId = rulePackId,
    ruleVersion = ruleVersion,
    sourceTitle = sourceTitle,
    sourceUrl = sourceUrl,
    lastVerifiedAt = lastVerifiedAt,
    verificationStatus = verificationStatus,
    inputSummary = inputSummary.map { InputSummaryItemDto(it.key, it.labelEn, it.labelBn, it.displayValue) },
    grossAmount = grossAmount.toPlainString(),
    exemptionsAmount = exemptionsAmount.toPlainString(),
    deductionsAmount = deductionsAmount.toPlainString(),
    taxableBase = taxableBase.toPlainString(),
    appliedBrackets = appliedBrackets.map {
        AppliedBracketDto(
            index = it.index,
            labelEn = it.labelEn,
            labelBn = it.labelBn,
            lowerBound = it.lowerBound.toPlainString(),
            upperBound = it.upperBound?.toPlainString(),
            ratePercent = it.ratePercent.toPlainString(),
            taxableInBracket = it.taxableInBracket.toPlainString(),
            taxAmount = it.taxAmount.toPlainString()
        )
    },
    grossTaxAmount = grossTaxAmount.toPlainString(),
    taxCreditsAndRebates = taxCreditsAndRebates.toPlainString(),
    surchargeAmount = surchargeAmount.toPlainString(),
    minimumTaxApplied = minimumTaxApplied,
    minimumTaxAmount = minimumTaxAmount.toPlainString(),
    taxAlreadyPaid = taxAlreadyPaid.toPlainString(),
    supplementaryDutyAmount = supplementaryDutyAmount.toPlainString(),
    finalPayableAmount = finalPayableAmount.toPlainString(),
    refundableAmount = refundableAmount.toPlainString(),
    netProceedsOrTotalAmount = netProceedsOrTotalAmount.toPlainString(),
    monthlyEstimate = monthlyEstimate.toPlainString(),
    effectiveTaxRatePercent = effectiveTaxRatePercent.toPlainString(),
    marginalTaxRatePercent = marginalTaxRatePercent?.toPlainString(),
    disclaimerEn = disclaimerEn,
    disclaimerBn = disclaimerBn
)

private fun SerializableCalculationSnapshot.toOutput() = TaxCalculationOutput(
    calculationType = calculationType,
    jurisdictionCode = jurisdictionCode,
    jurisdictionNameEn = jurisdictionNameEn,
    jurisdictionNameBn = jurisdictionNameBn,
    currencyCode = currencyCode,
    currencySymbol = currencySymbol,
    taxYear = taxYear,
    assessmentYear = assessmentYear,
    rulePackId = rulePackId,
    ruleVersion = ruleVersion,
    sourceTitle = sourceTitle,
    sourceUrl = sourceUrl,
    lastVerifiedAt = lastVerifiedAt,
    verificationStatus = verificationStatus,
    inputSummary = inputSummary.map { InputSummaryItem(it.key, it.labelEn, it.labelBn, it.displayValue) },
    grossAmount = BigDecimal(grossAmount),
    exemptionsAmount = BigDecimal(exemptionsAmount),
    deductionsAmount = BigDecimal(deductionsAmount),
    taxableBase = BigDecimal(taxableBase),
    appliedBrackets = appliedBrackets.map {
        AppliedBracket(
            index = it.index,
            labelEn = it.labelEn,
            labelBn = it.labelBn,
            lowerBound = BigDecimal(it.lowerBound),
            upperBound = it.upperBound?.let { u -> BigDecimal(u) },
            ratePercent = BigDecimal(it.ratePercent),
            taxableInBracket = BigDecimal(it.taxableInBracket),
            taxAmount = BigDecimal(it.taxAmount)
        )
    },
    grossTaxAmount = BigDecimal(grossTaxAmount),
    taxCreditsAndRebates = BigDecimal(taxCreditsAndRebates),
    surchargeAmount = BigDecimal(surchargeAmount),
    minimumTaxApplied = minimumTaxApplied,
    minimumTaxAmount = BigDecimal(minimumTaxAmount),
    taxAlreadyPaid = BigDecimal(taxAlreadyPaid),
    supplementaryDutyAmount = BigDecimal(supplementaryDutyAmount),
    finalPayableAmount = BigDecimal(finalPayableAmount),
    refundableAmount = BigDecimal(refundableAmount),
    netProceedsOrTotalAmount = BigDecimal(netProceedsOrTotalAmount),
    monthlyEstimate = BigDecimal(monthlyEstimate),
    effectiveTaxRatePercent = BigDecimal(effectiveTaxRatePercent),
    marginalTaxRatePercent = marginalTaxRatePercent?.let { BigDecimal(it) },
    disclaimerEn = disclaimerEn,
    disclaimerBn = disclaimerBn
)

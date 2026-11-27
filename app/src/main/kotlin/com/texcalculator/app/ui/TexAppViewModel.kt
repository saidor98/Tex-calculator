package com.texcalculator.app.ui

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.texcalculator.app.data.local.CalculationEntity
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.data.preferences.ThemeMode
import com.texcalculator.app.data.preferences.UserPreferences
import com.texcalculator.app.data.preferences.UserPreferencesRepository
import com.texcalculator.app.data.repository.TaxRepository
import com.texcalculator.app.domain.export.TaxDocumentExporter
import com.texcalculator.engine.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

data class ActiveCalculationState(
    val recordId: Long? = null,
    val title: String = "",
    val isSaved: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis(),
    val output: TaxCalculationOutput? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class TexAppViewModel @Inject constructor(
    private val repository: TaxRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val exporter: TaxDocumentExporter
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val jurisdictions: StateFlow<List<TaxJurisdiction>> = repository.observeJurisdictions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeRulePacks: StateFlow<List<TaxRulePack>> = repository.observeActiveRulePacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCalculations: StateFlow<List<CalculationEntity>> = repository.observeAllCalculations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedCalculations: StateFlow<List<CalculationEntity>> = repository.observeSavedCalculations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentCalculations: StateFlow<List<CalculationEntity>> = repository.observeRecentCalculations(5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeCalculation = MutableStateFlow(ActiveCalculationState())
    val activeCalculation: StateFlow<ActiveCalculationState> = _activeCalculation.asStateFlow()

    private val _selectedRulePackId = MutableStateFlow("bd-income-tax-2026-27")
    val selectedRulePackId: StateFlow<String> = _selectedRulePackId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedRuleVersions: StateFlow<List<TaxRulePack>> = _selectedRulePackId
        .flatMapLatest { repository.observeRuleVersions(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val uiMessage: SharedFlow<String> = _uiMessage.asSharedFlow()

    private val _isSyncingRules = MutableStateFlow(false)
    val isSyncingRules: StateFlow<Boolean> = _isSyncingRules.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureBundledRulesSeeded()
        }
    }

    fun activeJurisdiction(): TaxJurisdiction? {
        val code = preferences.value.defaultCountryCode
        return jurisdictions.value.firstOrNull { it.countryCode == code }
            ?: jurisdictions.value.firstOrNull { it.countryCode == "BD" }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.code))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setNumberFormatStyle(style: NumberFormatStyle) {
        viewModelScope.launch { preferencesRepository.setNumberFormatStyle(style) }
    }

    fun selectJurisdiction(countryCode: String, currencyCode: String) {
        viewModelScope.launch {
            preferencesRepository.setDefaultJurisdiction(countryCode, currencyCode)
        }
    }

    fun selectTaxYear(taxYear: String) {
        viewModelScope.launch {
            preferencesRepository.setDefaultTaxYear(taxYear)
        }
    }

    fun setDefaultCurrency(currencyCode: String) {
        viewModelScope.launch {
            preferencesRepository.setDefaultCurrency(currencyCode)
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun clearActiveError() {
        _activeCalculation.update { it.copy(errorMessage = null) }
    }

    fun inspectRulePack(rulePackId: String) {
        _selectedRulePackId.value = rulePackId
    }

    fun calculatePersonalIncomeTax(
        request: PersonalIncomeTaxRequest,
        title: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _activeCalculation.update { it.copy(isLoading = true, errorMessage = null) }
            repository.calculateAndRecordPersonalIncomeTax(request, title)
                .onSuccess { (id, output) ->
                    _activeCalculation.value = ActiveCalculationState(
                        recordId = id,
                        title = title,
                        isSaved = false,
                        timestampMillis = System.currentTimeMillis(),
                        output = output,
                        isLoading = false
                    )
                    onSuccess()
                }
                .onFailure { err ->
                    _activeCalculation.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Calculation failed")
                    }
                }
        }
    }

    fun calculateBusinessTax(
        request: BusinessTaxRequest,
        title: String,
        onSuccess: (TaxCalculationOutput) -> Unit = {}
    ) {
        viewModelScope.launch {
            _activeCalculation.update { it.copy(isLoading = true, errorMessage = null) }
            repository.calculateAndRecordBusinessTax(request, title)
                .onSuccess { (id, output) ->
                    _activeCalculation.value = ActiveCalculationState(
                        recordId = id,
                        title = title,
                        isSaved = false,
                        timestampMillis = System.currentTimeMillis(),
                        output = output,
                        isLoading = false
                    )
                    onSuccess(output)
                }
                .onFailure { err ->
                    _activeCalculation.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Calculation failed")
                    }
                }
        }
    }

    fun calculateVat(
        request: VatCalculationRequest,
        title: String,
        onSuccess: (TaxCalculationOutput) -> Unit = {}
    ) {
        viewModelScope.launch {
            _activeCalculation.update { it.copy(isLoading = true, errorMessage = null) }
            repository.calculateAndRecordVat(request, title)
                .onSuccess { (id, output) ->
                    _activeCalculation.value = ActiveCalculationState(
                        recordId = id,
                        title = title,
                        isSaved = false,
                        timestampMillis = System.currentTimeMillis(),
                        output = output,
                        isLoading = false
                    )
                    onSuccess(output)
                }
                .onFailure { err ->
                    _activeCalculation.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Calculation failed")
                    }
                }
        }
    }

    fun calculateIndirect(
        request: IndirectTaxRequest,
        title: String,
        onSuccess: (TaxCalculationOutput) -> Unit = {}
    ) {
        viewModelScope.launch {
            _activeCalculation.update { it.copy(isLoading = true, errorMessage = null) }
            repository.calculateAndRecordIndirect(request, title)
                .onSuccess { (id, output) ->
                    _activeCalculation.value = ActiveCalculationState(
                        recordId = id,
                        title = title,
                        isSaved = false,
                        timestampMillis = System.currentTimeMillis(),
                        output = output,
                        isLoading = false
                    )
                    onSuccess(output)
                }
                .onFailure { err ->
                    _activeCalculation.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Calculation failed")
                    }
                }
        }
    }

    fun calculateWithholding(
        request: WithholdingTaxRequest,
        title: String,
        onSuccess: (TaxCalculationOutput) -> Unit = {}
    ) {
        viewModelScope.launch {
            _activeCalculation.update { it.copy(isLoading = true, errorMessage = null) }
            repository.calculateAndRecordWithholding(request, title)
                .onSuccess { (id, output) ->
                    _activeCalculation.value = ActiveCalculationState(
                        recordId = id,
                        title = title,
                        isSaved = false,
                        timestampMillis = System.currentTimeMillis(),
                        output = output,
                        isLoading = false
                    )
                    onSuccess(output)
                }
                .onFailure { err ->
                    _activeCalculation.update {
                        it.copy(isLoading = false, errorMessage = err.message ?: "Calculation failed")
                    }
                }
        }
    }

    fun toggleSavedActive() {
        val state = _activeCalculation.value
        val id = state.recordId ?: return
        val newSaved = !state.isSaved
        viewModelScope.launch {
            repository.toggleSaved(id, newSaved)
            _activeCalculation.update { it.copy(isSaved = newSaved) }
            _uiMessage.tryEmit(if (newSaved) "Saved to bookmarks" else "Removed from saved")
        }
    }

    fun toggleSavedById(id: Long, currentSaved: Boolean) {
        viewModelScope.launch {
            repository.toggleSaved(id, !currentSaved)
            if (_activeCalculation.value.recordId == id) {
                _activeCalculation.update { it.copy(isSaved = !currentSaved) }
            }
        }
    }

    fun renameCalculation(id: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameCalculation(id, newTitle)
            if (_activeCalculation.value.recordId == id) {
                _activeCalculation.update { it.copy(title = newTitle) }
            }
        }
    }

    fun duplicateCalculation(id: Long) {
        viewModelScope.launch {
            repository.duplicateCalculation(id)
            _uiMessage.tryEmit("Calculation duplicated")
        }
    }

    fun recalculateCalculation(id: Long, onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            repository.recalculateWithCurrentRules(id)
                .onSuccess { newId ->
                    _uiMessage.tryEmit("Recalculated with latest rules")
                    onDone(newId)
                }
                .onFailure { err ->
                    _uiMessage.tryEmit(err.message ?: "Recalculation failed")
                }
        }
    }

    fun deleteCalculation(id: Long) {
        viewModelScope.launch {
            repository.deleteCalculation(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAllHistory()
            _uiMessage.tryEmit("Calculation history cleared")
        }
    }

    fun observeCalculationEntity(id: Long): Flow<CalculationEntity?> =
        repository.observeCalculationById(id)

    fun decodeOutput(entity: CalculationEntity): TaxCalculationOutput =
        repository.decodeOutputSnapshot(entity.outputSnapshotJson)

    fun loadEntityIntoActive(entity: CalculationEntity) {
        val decoded = repository.decodeOutputSnapshot(entity.outputSnapshotJson)
        _activeCalculation.value = ActiveCalculationState(
            recordId = entity.id,
            title = entity.title,
            isSaved = entity.isSaved,
            timestampMillis = entity.updatedAtEpochMillis,
            output = decoded
        )
    }

    fun syncRulesNow() {
        viewModelScope.launch {
            _isSyncingRules.value = true
            repository.syncRemoteRules()
                .onSuccess { _uiMessage.tryEmit(it) }
                .onFailure { _uiMessage.tryEmit("Offline mode active: using verified bundled rules") }
            _isSyncingRules.value = false
        }
    }

    fun rollbackRuleVersion(rulePackId: String, version: String) {
        viewModelScope.launch {
            repository.rollbackRulePackVersion(rulePackId, version)
                .onSuccess { _uiMessage.tryEmit("Activated rule version $version") }
                .onFailure { _uiMessage.tryEmit(it.message ?: "Rollback failed") }
        }
    }

    fun exportPdfAndShare(context: Context, title: String, output: TaxCalculationOutput, timestampMillis: Long) {
        viewModelScope.launch {
            val prefs = preferences.value
            val file = exporter.generatePdfSummary(title, output, timestampMillis, prefs.language, prefs.numberFormatStyle)
            exporter.shareFile(context, file, "application/pdf", "Share Tax Summary PDF")
        }
    }

    fun printSummaryPdf(context: Context, title: String, output: TaxCalculationOutput, timestampMillis: Long) {
        viewModelScope.launch {
            val prefs = preferences.value
            val file = exporter.generatePdfSummary(title, output, timestampMillis, prefs.language, prefs.numberFormatStyle)
            exporter.printPdfFile(context, file, "TEX_$title")
        }
    }

    fun shareSummaryText(context: Context, title: String, output: TaxCalculationOutput) {
        val prefs = preferences.value
        val text = exporter.buildTextSummary(title, output, prefs.language, prefs.numberFormatStyle)
        exporter.sharePlainText(context, text, "Share Tax Summary")
    }

    fun exportAllHistoryCsv(context: Context) {
        viewModelScope.launch {
            val records = repository.getAllCalculationsForExport()
            if (records.isEmpty()) {
                _uiMessage.tryEmit("No history records to export")
                return@launch
            }
            val file = exporter.generateCsvHistory(records)
            exporter.shareFile(context, file, "text/csv", "Export History CSV")
        }
    }

    fun parseBigDecimalOrNull(raw: String): BigDecimal? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return BigDecimal.ZERO
        return cleaned.toBigDecimalOrNull()
    }
}

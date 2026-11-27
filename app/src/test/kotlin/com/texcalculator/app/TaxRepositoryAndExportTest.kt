package com.texcalculator.app

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.texcalculator.app.data.local.TexDatabase
import com.texcalculator.app.data.preferences.AppLanguage
import com.texcalculator.app.data.preferences.NumberFormatStyle
import com.texcalculator.app.data.preferences.UserPreferencesRepository
import com.texcalculator.app.data.remote.RuleManifestService
import com.texcalculator.app.data.repository.TaxRepository
import com.texcalculator.app.domain.export.TaxDocumentExporter
import com.texcalculator.engine.TaxCalculationEngine
import com.texcalculator.engine.model.PersonalIncomeTaxRequest
import com.texcalculator.engine.model.TaxpayerCategory
import com.texcalculator.engine.rules.BundledRuleCatalog
import com.texcalculator.engine.rules.RuleBundleManifest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.math.BigDecimal

@RunWith(AndroidJUnit4::class)
class TaxRepositoryAndExportTest {
    private lateinit var context: Context
    private lateinit var db: TexDatabase
    private lateinit var repository: TaxRepository
    private lateinit var exporter: TaxDocumentExporter
    private lateinit var prefsFile: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, TexDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefsFile = File(context.cacheDir, "test_prefs_${System.nanoTime()}.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create { prefsFile }
        val prefsRepo = UserPreferencesRepository(dataStore)
        val fakeService = object : RuleManifestService {
            override suspend fun fetchRuleManifest(url: String): RuleBundleManifest =
                RuleBundleManifest(
                    generatedAt = "2026-11-26",
                    jurisdictions = BundledRuleCatalog.jurisdictions,
                    rulePacks = BundledRuleCatalog.rulePacks
                )
        }
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        repository = TaxRepository(
            context = context,
            calculationDao = db.calculationDao(),
            ruleCatalogDao = db.ruleCatalogDao(),
            preferencesRepository = prefsRepo,
            ruleManifestService = fakeService,
            engine = TaxCalculationEngine(),
            json = json
        )
        exporter = TaxDocumentExporter(context)
    }

    @After
    fun tearDown() {
        db.close()
        prefsFile.delete()
    }

    @Test
    fun `offline calculation persists snapshot, supports duplicate recalculate and PDF CSV export`() = runTest {
        repository.ensureBundledRulesSeeded()
        val res = repository.calculateAndRecordPersonalIncomeTax(
            request = PersonalIncomeTaxRequest(
                jurisdictionCode = "BD",
                taxYear = "2025-2026",
                taxpayerCategory = TaxpayerCategory.GENERAL,
                salaryIncome = BigDecimal("1200000"),
                eligibleInvestments = BigDecimal("240000")
            ),
            title = "FY 2025-26 Salary",
            saveToBookmarks = true
        )
        assertTrue(res.isSuccess)
        val (id, output) = res.getOrThrow()
        assertEquals(BigDecimal("21000.00"), output.finalPayableAmount)

        val all = repository.observeAllCalculations().first()
        assertEquals(1, all.size)
        assertEquals("v2026.1", all.first().ruleVersion)

        val dupId = repository.duplicateCalculation(id)
        assertNotNull(dupId)
        assertEquals(2, repository.observeAllCalculations().first().size)

        val recalcRes = repository.recalculateWithCurrentRules(id)
        assertTrue(recalcRes.isSuccess)
        assertEquals(3, repository.observeAllCalculations().first().size)

        val reportEn = exporter.buildReportData("FY 2025-26", output, System.currentTimeMillis(), AppLanguage.ENGLISH, NumberFormatStyle.SOUTH_ASIAN)
        assertTrue(reportEn.summaryRows.any { it.second.contains("21,000.00") })
        assertTrue(reportEn.bracketLines.isNotEmpty())

        val reportBn = exporter.buildReportData("বেতন কর", output, System.currentTimeMillis(), AppLanguage.BENGALI, NumberFormatStyle.SOUTH_ASIAN)
        assertTrue(reportBn.summaryHeader.contains("কর"))
        assertTrue(reportBn.summaryRows.any { it.second.contains("২১,০০০.০০") })

        val summaryText = exporter.buildTextSummary("FY 2025-26", output, AppLanguage.ENGLISH, NumberFormatStyle.SOUTH_ASIAN)
        assertTrue(summaryText.contains("v2026.1"))

        val csv = exporter.generateCsvHistory(repository.getAllCalculationsForExport())
        assertTrue(csv.exists() && csv.readText().contains("v2026.1"))
    }

    @Test
    fun `syncRemoteRules rejects non-https URLs`() = runTest {
        val result = repository.syncRemoteRules("http://insecure.example.com/rules.json")
        assertTrue(result.isFailure)
    }
}

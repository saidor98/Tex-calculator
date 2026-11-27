package com.texcalculator.engine.rules

import com.texcalculator.engine.model.*
import com.texcalculator.engine.validation.RulePackValidator
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RuleBundleManifest(
    val schemaVersion: Int = 1,
    val generatedAt: String,
    val jurisdictions: List<TaxJurisdiction>,
    val rulePacks: List<TaxRulePack>
)

object BundledRuleCatalog {
    private val json = Json {
        prettyPrint = false
        encodeDefaults = true
    }

    val jurisdictions: List<TaxJurisdiction> = listOf(
        TaxJurisdiction(
            id = "jur-bd",
            countryCode = "BD",
            countryName = "Bangladesh",
            countryNameBn = "বাংলাদেশ",
            flagEmoji = "🇧🇩",
            currencyCode = "BDT",
            currencySymbol = "৳",
            locale = "bn-BD",
            authorityName = "National Board of Revenue (NBR)",
            authorityUrl = "https://nbr.gov.bd/",
            isEnabled = true,
            verificationStatus = VerificationStatus.VERIFIED,
            supportedTaxTypes = listOf(
                TaxType.PERSONAL_INCOME,
                TaxType.BUSINESS_CORPORATE,
                TaxType.VAT,
                TaxType.WITHHOLDING,
                TaxType.INCLUSIVE_EXCLUSIVE
            )
        ),
        TaxJurisdiction(
            id = "jur-us",
            countryCode = "US",
            countryName = "United States",
            countryNameBn = "যুক্তরাষ্ট্র",
            flagEmoji = "🇺🇸",
            currencyCode = "USD",
            currencySymbol = "$",
            locale = "en-US",
            authorityName = "Internal Revenue Service (IRS)",
            authorityUrl = "https://www.irs.gov/",
            isEnabled = false,
            verificationStatus = VerificationStatus.PENDING_VERIFICATION,
            supportedTaxTypes = listOf(TaxType.SALES_TAX, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-gb",
            countryCode = "GB",
            countryName = "United Kingdom",
            countryNameBn = "যুক্তরাজ্য",
            flagEmoji = "🇬🇧",
            currencyCode = "GBP",
            currencySymbol = "£",
            locale = "en-GB",
            authorityName = "HM Revenue & Customs (HMRC)",
            authorityUrl = "https://www.gov.uk/government/organisations/hm-revenue-customs",
            isEnabled = false,
            verificationStatus = VerificationStatus.PENDING_VERIFICATION,
            supportedTaxTypes = listOf(TaxType.VAT, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-ca",
            countryCode = "CA",
            countryName = "Canada",
            countryNameBn = "কানাডা",
            flagEmoji = "🇨🇦",
            currencyCode = "CAD",
            currencySymbol = "CA$",
            locale = "en-CA",
            authorityName = "Canada Revenue Agency (CRA)",
            authorityUrl = "https://www.canada.ca/en/revenue-agency.html",
            isEnabled = false,
            verificationStatus = VerificationStatus.UNVERIFIED,
            supportedTaxTypes = listOf(TaxType.GST, TaxType.SALES_TAX, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-au",
            countryCode = "AU",
            countryName = "Australia",
            countryNameBn = "অস্ট্রেলিয়া",
            flagEmoji = "🇦🇺",
            currencyCode = "AUD",
            currencySymbol = "A$",
            locale = "en-AU",
            authorityName = "Australian Taxation Office (ATO)",
            authorityUrl = "https://www.ato.gov.au/",
            isEnabled = false,
            verificationStatus = VerificationStatus.UNVERIFIED,
            supportedTaxTypes = listOf(TaxType.GST, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-in",
            countryCode = "IN",
            countryName = "India",
            countryNameBn = "ভারত",
            flagEmoji = "🇮🇳",
            currencyCode = "INR",
            currencySymbol = "₹",
            locale = "en-IN",
            authorityName = "Income Tax Department / CBIC",
            authorityUrl = "https://www.incometax.gov.in/",
            isEnabled = false,
            verificationStatus = VerificationStatus.UNVERIFIED,
            supportedTaxTypes = listOf(TaxType.GST, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-ae",
            countryCode = "AE",
            countryName = "United Arab Emirates",
            countryNameBn = "সংযুক্ত আরব আমিরাত",
            flagEmoji = "🇦🇪",
            currencyCode = "AED",
            currencySymbol = "AED",
            locale = "en-AE",
            authorityName = "Federal Tax Authority (FTA)",
            authorityUrl = "https://tax.gov.ae/",
            isEnabled = false,
            verificationStatus = VerificationStatus.UNVERIFIED,
            supportedTaxTypes = listOf(TaxType.VAT, TaxType.INCLUSIVE_EXCLUSIVE)
        ),
        TaxJurisdiction(
            id = "jur-sa",
            countryCode = "SA",
            countryName = "Saudi Arabia",
            countryNameBn = "সৌদি আরব",
            flagEmoji = "🇸🇦",
            currencyCode = "SAR",
            currencySymbol = "SAR",
            locale = "en-SA",
            authorityName = "ZATCA",
            authorityUrl = "https://zatca.gov.sa/",
            isEnabled = false,
            verificationStatus = VerificationStatus.UNVERIFIED,
            supportedTaxTypes = listOf(TaxType.VAT, TaxType.INCLUSIVE_EXCLUSIVE)
        )
    )

    private val defaultSurchargeSlabs = listOf(
        SurchargeSlabConfig("0", "40000000", "0"),
        SurchargeSlabConfig("40000000", "100000000", "10"),
        SurchargeSlabConfig("100000000", "200000000", "20"),
        SurchargeSlabConfig("200000000", "500000000", "30"),
        SurchargeSlabConfig("500000000", null, "35")
    )

    private fun packWithChecksum(
        id: String,
        jurisdictionId: String,
        countryCode: String,
        taxType: TaxType,
        taxYear: String,
        assessmentYear: String,
        version: String,
        effectiveFrom: String,
        effectiveUntil: String?,
        verificationStatus: VerificationStatus,
        sourceUrl: String,
        sourceTitle: String,
        lastVerifiedAt: String,
        configJson: String
    ): TaxRulePack = TaxRulePack(
        id = id,
        jurisdictionId = jurisdictionId,
        countryCode = countryCode,
        taxType = taxType,
        taxYear = taxYear,
        assessmentYear = assessmentYear,
        version = version,
        effectiveFrom = effectiveFrom,
        effectiveUntil = effectiveUntil,
        verificationStatus = verificationStatus,
        sourceUrl = sourceUrl,
        sourceTitle = sourceTitle,
        lastVerifiedAt = lastVerifiedAt,
        sha256Checksum = RulePackValidator.sha256Hex(configJson),
        configurationJson = configJson
    )

    val rulePacks: List<TaxRulePack> by lazy {
        val bd2026IncomeJson = json.encodeToString(
            BangladeshIncomeTaxConfig(
                thresholds = mapOf(
                    TaxpayerCategory.GENERAL to "400000",
                    TaxpayerCategory.WOMAN_OR_SENIOR_65 to "450000",
                    TaxpayerCategory.DISABLED_OR_THIRD_GENDER to "525000",
                    TaxpayerCategory.GAZETTED_FREEDOM_FIGHTER to "550000"
                ),
                progressiveBandsAboveThreshold = listOf(
                    SlabBandConfig("300000", "10", "Next BDT 3,00,000 (10%)", "পরবর্তী ৩,০০,০০০ টাকা (১০%)"),
                    SlabBandConfig("400000", "15", "Next BDT 4,00,000 (15%)", "পরবর্তী ৪,০০,০০০ টাকা (১৫%)"),
                    SlabBandConfig("500000", "20", "Next BDT 5,00,000 (20%)", "পরবর্তী ৫,০০,০০০ টাকা (২০%)"),
                    SlabBandConfig("2000000", "25", "Next BDT 20,00,000 (25%)", "পরবর্তী ২০,০০,০০০ টাকা (২৫%)"),
                    SlabBandConfig(null, "30", "Remaining Balance (30%)", "অবশিষ্ট আয়ের ওপর (৩০%)")
                ),
                salaryExemptionCap = "500000",
                investmentRebateTotalIncomeRatePercent = "3",
                investmentRebateEligibleRatePercent = "10",
                investmentRebateCap = "750000",
                minimumTaxStandard = "5000",
                minimumTaxNewTaxpayer = "1000",
                wealthSurchargeSlabs = defaultSurchargeSlabs
            )
        )

        val bd2025IncomeJson = json.encodeToString(
            BangladeshIncomeTaxConfig(
                thresholds = mapOf(
                    TaxpayerCategory.GENERAL to "375000",
                    TaxpayerCategory.WOMAN_OR_SENIOR_65 to "425000",
                    TaxpayerCategory.DISABLED_OR_THIRD_GENDER to "500000",
                    TaxpayerCategory.GAZETTED_FREEDOM_FIGHTER to "525000"
                ),
                progressiveBandsAboveThreshold = listOf(
                    SlabBandConfig("300000", "10", "Next BDT 3,00,000 (10%)", "পরবর্তী ৩,০০,০০০ টাকা (১০%)"),
                    SlabBandConfig("400000", "15", "Next BDT 4,00,000 (15%)", "পরবর্তী ৪,০০,০০০ টাকা (১৫%)"),
                    SlabBandConfig("500000", "20", "Next BDT 5,00,000 (20%)", "পরবর্তী ৫,০০,০০০ টাকা (২০%)"),
                    SlabBandConfig("2000000", "25", "Next BDT 20,00,000 (25%)", "পরবর্তী ২০,০০,০০০ টাকা (২৫%)"),
                    SlabBandConfig(null, "30", "Remaining Balance (30%)", "অবশিষ্ট আয়ের ওপর (৩০%)")
                ),
                salaryExemptionCap = "450000",
                investmentRebateTotalIncomeRatePercent = "3",
                investmentRebateEligibleRatePercent = "15",
                investmentRebateCap = "1000000",
                minimumTaxStandard = "5000",
                minimumTaxNewTaxpayer = "1000",
                wealthSurchargeSlabs = defaultSurchargeSlabs
            )
        )

        val bd2024IncomeJson = json.encodeToString(
            BangladeshIncomeTaxConfig(
                thresholds = mapOf(
                    TaxpayerCategory.GENERAL to "350000",
                    TaxpayerCategory.WOMAN_OR_SENIOR_65 to "400000",
                    TaxpayerCategory.DISABLED_OR_THIRD_GENDER to "475000",
                    TaxpayerCategory.GAZETTED_FREEDOM_FIGHTER to "500000"
                ),
                progressiveBandsAboveThreshold = listOf(
                    SlabBandConfig("100000", "5", "Next BDT 1,00,000 (5%)", "পরবর্তী ১,০০,০০০ টাকা (৫%)"),
                    SlabBandConfig("400000", "10", "Next BDT 4,00,000 (10%)", "পরবর্তী ৪,০০,০০০ টাকা (১০%)"),
                    SlabBandConfig("500000", "15", "Next BDT 5,00,000 (15%)", "পরবর্তী ৫,০০,০০০ টাকা (১৫%)"),
                    SlabBandConfig("500000", "20", "Next BDT 5,00,000 (20%)", "পরবর্তী ৫,০০,০০০ টাকা (২০%)"),
                    SlabBandConfig("2000000", "25", "Next BDT 20,00,000 (25%)", "পরবর্তী ২০,০০,০০০ টাকা (২৫%)"),
                    SlabBandConfig(null, "30", "Remaining Balance (30%)", "অবশিষ্ট আয়ের ওপর (৩০%)")
                ),
                salaryExemptionCap = "450000",
                investmentRebateTotalIncomeRatePercent = "3",
                investmentRebateEligibleRatePercent = "15",
                investmentRebateCap = "1000000",
                minimumTaxStandard = "5000",
                minimumTaxNewTaxpayer = "1000",
                wealthSurchargeSlabs = defaultSurchargeSlabs
            )
        )

        val bdCorporateJson = json.encodeToString(
            BangladeshCorporateTaxConfig(
                minimumTurnoverTaxRatePercent = "0.60",
                rates = listOf(
                    CorporateRateEntry(
                        CorporateEntityType.PUBLIC_TRADED_GE_10_IPO,
                        "Publicly Traded (>=10% IPO)",
                        "পাবলিকলি ট্রেডেড (>=১০% আইপিও)",
                        "22.50",
                        "20.00",
                        true
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.PUBLIC_TRADED_LT_10_IPO,
                        "Publicly Traded (<10% IPO)",
                        "পাবলিকলি ট্রেডেড (<১০% আইপিও)",
                        "25.00",
                        "22.50",
                        true
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.NON_PUBLIC_PRIVATE,
                        "Non-Publicly Traded / Private Ltd",
                        "নন-পাবলিক / প্রাইভেট লিমিটেড",
                        "27.50",
                        "25.00",
                        true
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.BANK_INSURANCE_FI_PUBLIC,
                        "Bank / Insurance / FI (Public)",
                        "ব্যাংক / বীমা / আর্থিক প্রতিষ্ঠান (পাবলিক)",
                        "37.50",
                        "37.50",
                        false
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.BANK_INSURANCE_FI_NON_PUBLIC,
                        "Bank / Insurance / FI (Non-Public)",
                        "ব্যাংক / বীমা / আর্থিক প্রতিষ্ঠান (নন-পাবলিক)",
                        "40.00",
                        "40.00",
                        false
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.MOBILE_OPERATOR,
                        "Mobile Phone Operator",
                        "মোবাইল ফোন অপারেটর",
                        "45.00",
                        "45.00",
                        false
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.TOBACCO_MANUFACTURER,
                        "Tobacco Manufacturer",
                        "তামাকজাত পণ্য প্রস্তুতকারক",
                        "45.00",
                        "45.00",
                        false
                    ),
                    CorporateRateEntry(
                        CorporateEntityType.RMG_GENERAL,
                        "Export-Oriented RMG (General)",
                        "রপ্তানিমুখী তৈরি পোশাক (সাধারণ)",
                        "12.00",
                        "12.00",
                        false
                    )
                )
            )
        )

        val bdVatJson = json.encodeToString(
            BangladeshVatConfig(
                presets = listOf(
                    VatRatePreset("std-15", "Standard VAT (15%)", "আদর্শ ভ্যাট (১৫%)", "15.00"),
                    VatRatePreset("red-10", "Reduced Tier (10%)", "হ্রাসকৃত হার (১০%)", "10.00"),
                    VatRatePreset("red-7.5", "Reduced Tier (7.5%)", "হ্রাসকৃত হার (৭.৫%)", "7.50"),
                    VatRatePreset("red-5", "Reduced Tier (5%)", "হ্রাসকৃত হার (৫%)", "5.00"),
                    VatRatePreset("turn-4", "Turnover Tax (4%)", "টার্নওভার কর (৪%)", "4.00"),
                    VatRatePreset("exp-0", "Zero-Rated Export (0%)", "শূন্য-হার রপ্তানি (০%)", "0.00")
                )
            )
        )

        val bdWithholdingJson = json.encodeToString(
            BangladeshWithholdingConfig(
                presets = listOf(
                    WithholdingRatePreset(
                        WithholdingCategory.CONSULTANCY_INDIVIDUAL,
                        "Consultancy / Advisory (Individual)",
                        "পরামর্শ ও পেশাগত সেবা (ব্যক্তি)",
                        "15.00",
                        "15.00",
                        "150",
                        "Sec 90 / Income Tax Act 2023"
                    ),
                    WithholdingRatePreset(
                        WithholdingCategory.CONSULTANCY_ENTITY,
                        "Consultancy / Advisory (Company/Firm)",
                        "পরামর্শ ও পেশাগত সেবা (প্রতিষ্ঠান)",
                        "7.50",
                        "15.00",
                        "150",
                        "Sec 90 / Income Tax Act 2023"
                    ),
                    WithholdingRatePreset(
                        WithholdingCategory.CONTRACTOR_SUPPLY,
                        "Contractor / Supply of Goods",
                        "ঠিকাদার ও পণ্য সরবরাহ",
                        "5.00",
                        "7.50",
                        "150",
                        "Sec 89 / Income Tax Act 2023"
                    ),
                    WithholdingRatePreset(
                        WithholdingCategory.OFFICE_PROPERTY_RENT,
                        "Office / Commercial House Rent",
                        "অফিস বা বাণিজ্যিক ভাড়া",
                        "5.00",
                        "15.00",
                        "150",
                        "Sec 109 / Income Tax Act 2023"
                    ),
                    WithholdingRatePreset(
                        WithholdingCategory.ADVERTISING_MEDIA,
                        "Advertising / Media Services",
                        "বিজ্ঞাপন ও মিডিয়া সেবা",
                        "4.00",
                        "15.00",
                        "150",
                        "Sec 94 / Income Tax Act 2023"
                    )
                )
            )
        )

        listOf(
            packWithChecksum(
                id = "bd-income-tax-2026-27",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.PERSONAL_INCOME,
                taxYear = "2025-2026",
                assessmentYear = "2026-2027",
                version = "v2026.1",
                effectiveFrom = "2025-07-01",
                effectiveUntil = "2026-06-30",
                verificationStatus = VerificationStatus.VERIFIED,
                sourceUrl = "https://nbr.gov.bd/publications/income-tax/eng",
                sourceTitle = "NBR Income Tax Act, 2023 & Finance Ordinance/Act (AY 2026–2027)",
                lastVerifiedAt = "2026-11-26",
                configJson = bd2026IncomeJson
            ),
            packWithChecksum(
                id = "bd-income-tax-2025-26",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.PERSONAL_INCOME,
                taxYear = "2024-2025",
                assessmentYear = "2025-2026",
                version = "v2025.2",
                effectiveFrom = "2024-07-01",
                effectiveUntil = "2025-06-30",
                verificationStatus = VerificationStatus.VERIFIED,
                sourceUrl = "https://nbr.gov.bd/publications/income-tax/eng",
                sourceTitle = "NBR Income Tax Paripatra (AY 2025–2026)",
                lastVerifiedAt = "2026-11-26",
                configJson = bd2025IncomeJson
            ),
            packWithChecksum(
                id = "bd-income-tax-2024-25",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.PERSONAL_INCOME,
                taxYear = "2023-2024",
                assessmentYear = "2024-2025",
                version = "v2024.1",
                effectiveFrom = "2023-07-01",
                effectiveUntil = "2024-06-30",
                verificationStatus = VerificationStatus.ARCHIVED,
                sourceUrl = "https://nbr.gov.bd/regulations/acts/finance-acts/eng",
                sourceTitle = "NBR Finance Act 2024 / Income Tax Paripatra (AY 2024–2025)",
                lastVerifiedAt = "2026-11-26",
                configJson = bd2024IncomeJson
            ),
            packWithChecksum(
                id = "bd-corporate-tax-2026-27",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.BUSINESS_CORPORATE,
                taxYear = "2025-2026",
                assessmentYear = "2026-2027",
                version = "v2026.1",
                effectiveFrom = "2025-07-01",
                effectiveUntil = "2026-06-30",
                verificationStatus = VerificationStatus.VERIFIED,
                sourceUrl = "https://nbr.gov.bd/regulations/acts/finance-acts/eng",
                sourceTitle = "NBR Corporate Tax & Section 163 Minimum Tax (AY 2026–2027)",
                lastVerifiedAt = "2026-11-26",
                configJson = bdCorporateJson
            ),
            packWithChecksum(
                id = "bd-vat-2026-27",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.VAT,
                taxYear = "2025-2026",
                assessmentYear = "2026-2027",
                version = "v2026.1",
                effectiveFrom = "2025-07-01",
                effectiveUntil = null,
                verificationStatus = VerificationStatus.VERIFIED,
                sourceUrl = "https://nbr.gov.bd/faq/vat-faq/eng",
                sourceTitle = "NBR Value Added Tax and Supplementary Duty Act, 2012",
                lastVerifiedAt = "2026-11-26",
                configJson = bdVatJson
            ),
            packWithChecksum(
                id = "bd-withholding-2026-27",
                jurisdictionId = "jur-bd",
                countryCode = "BD",
                taxType = TaxType.WITHHOLDING,
                taxYear = "2025-2026",
                assessmentYear = "2026-2027",
                version = "v2026.1",
                effectiveFrom = "2025-07-01",
                effectiveUntil = null,
                verificationStatus = VerificationStatus.VERIFIED,
                sourceUrl = "https://nbr.gov.bd/publications/income-tax/eng",
                sourceTitle = "NBR Income Tax Act, 2023 (TDS) & VAT Act, 2012 (VDS)",
                lastVerifiedAt = "2026-11-26",
                configJson = bdWithholdingJson
            )
        )
    }

    fun manifestJson(): String = json.encodeToString(
        RuleBundleManifest(
            schemaVersion = 1,
            generatedAt = "2026-11-26",
            jurisdictions = jurisdictions,
            rulePacks = rulePacks
        )
    )
}

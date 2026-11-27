# TEX Calculator — Global Tax Calculator (Android)

**TEX Calculator** (`com.texcalculator.app`) is an offline-first, production-grade Android tax calculation application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Hilt**, **Room**, **DataStore**, and an independent `BigDecimal` calculation engine (`:tax-engine`).

The UI/UX system was designed directly in **Google Stitch** (25 connected mobile screens across Light, Dark, English, and বাংলা themes).

---

## Key Capabilities

- **Bangladesh Primary Launch Jurisdiction (`BD`)**:
  - **Personal Income Tax**: AY 2026–2027 (`v2026.1`), AY 2025–2026 (`v2025.2`), and AY 2024–2025 (`v2024.1` archived) progressive slabs, category thresholds (General, Woman/Senior 65+, Disabled/Third Gender, Gazetted Freedom Fighter, disabled-dependent extension), 1/3rd salary exemption cap, Section 78 investment rebate, wealth surcharge, minimum tax floor, and TDS/advance credits.
  - **Business / Corporate Tax**: Entity-tier rates (Publicly Traded, Private Ltd, Bank/FI, Mobile Operator, Tobacco, RMG), bank-channel compliance rate reduction, and Section 163 `0.60%` minimum turnover tax check.
  - **VAT Calculator**: Standard `15%`, reduced `10%`, `7.5%`, `5%`, `4%` turnover, `0%` export, custom rate, and Supplementary Duty (`SD%`) in both tax-exclusive and tax-inclusive modes.
  - **Withholding Tax (TDS & VDS)**: Consultancy, Contractor/Supply, Office Rent, Advertising/Media, and custom rates with TIN/PSR missing `+50%` TDS statutory warning.
- **International Extensible Architecture**:
  - US, UK, Canada, Australia, India, UAE, and Saudi Arabia are registered in the jurisdiction catalog with transparent `PENDING_VERIFICATION` / `UNVERIFIED` status.
  - Unverified country-specific statutory calculations are strictly blocked with: *"Tax rules are not yet verified for this country."*
  - **GST**, **Sales Tax**, and **Tax-Inclusive / Exclusive** calculators work everywhere in explicit Custom Rate mode.
- **Bilingual Localization**: Full **English** and **বাংলা (Bengali)** UI, South Asian Lakh/Crore (`12,50,000`) & International (`1,250,000`) number formatting, and Bengali numeral localization.
- **Offline Storage & Document Exports**: Room calculation history, bookmarks, rename, duplicate, recalculate with pinned rule versions, UTF-8 CSV export, Bengali-safe Android `PdfDocument` export, print, and share sheet.

---

## Project Architecture

- `:tax-engine` — Pure Kotlin/JVM module with zero Android dependencies (`BigDecimal` math, versioned JSON rule models, SHA-256 integrity validation, unit tests).
- `:app` — Jetpack Compose Material 3 UI, Hilt DI, Room database, DataStore preferences, Retrofit HTTPS rule-manifest sync, WorkManager periodic check, PDF/CSV exporters.
- `design/stitch/` — Google Stitch Design System documentation and reference screenshots.

---

## Supported Jurisdictions & Verification Status

| Country | Code | Currency | Statutory Status | Supported Calculators |
|---|---|---|---|---|
| Bangladesh | `BD` | `BDT (৳)` | **Verified** (`NBR`) | Personal Income, Business/Corporate, VAT (+SD), Withholding (TDS/VDS), Inclusive/Exclusive |
| United States | `US` | `USD ($)` | Pending Verification | Custom Rate Sales Tax / Inclusive-Exclusive only |
| United Kingdom | `GB` | `GBP (£)` | Pending Verification | Custom Rate VAT / Inclusive-Exclusive only |
| Canada | `CA` | `CAD (CA$)` | Not Yet Verified | Custom Rate GST/Sales Tax only |
| Australia | `AU` | `AUD (A$)` | Not Yet Verified | Custom Rate GST only |
| India | `IN` | `INR (₹)` | Not Yet Verified | Custom Rate GST only |
| UAE | `AE` | `AED` | Not Yet Verified | Custom Rate VAT only |
| Saudi Arabia | `SA` | `SAR` | Not Yet Verified | Custom Rate VAT only |

---

## Building & Installation

See [BUILD.md](./BUILD.md) for local build instructions, APK installation via `adb`, and GitHub Actions release-signing secret setup.

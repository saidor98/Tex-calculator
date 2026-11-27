# Changelog

## [1.0.0] - 2026-11-26
### Added
- Complete Google Stitch UI/UX design system and 25 connected mobile screens (`design/stitch/DESIGN_SYSTEM.md`).
- Pure Kotlin `:tax-engine` with `BigDecimal` arithmetic and SHA-256 rule-pack validation.
- Verified Bangladesh (`BD`) rule packs: Personal Income Tax (AY 2026–27, AY 2025–26, AY 2024–25), Business/Corporate Tax, VAT (+SD), and Withholding Tax (TDS/VDS).
- International jurisdiction catalog with explicit `UNVERIFIED` / `PENDING_VERIFICATION` safeguards and Custom Rate mode for GST, Sales Tax, and Tax-Inclusive/Exclusive calculators.
- Full bilingual localization (`English` & `বাংলা`), Light/Dark/System themes, South Asian & International number formatting.
- Room database offline persistence, history search/filters, duplicate, rename, recalculate, rule rollback, PDF/CSV export, print, and share sheet.
- GitHub Actions CI (`android-ci.yml`) and tagged Release (`android-release.yml`) workflows.

# Contributing to TEX Calculator

1. Fork and create a feature branch from `main`.
2. Keep all financial calculations in `:tax-engine` using `java.math.BigDecimal` (never `Float` or `Double`).
3. Any new jurisdiction or tax-year rule pack must include:
   - Official government legislation/authority URL (`https://...`)
   - Verification status and last verified date
   - Independent unit test fixtures in `:tax-engine:test`
4. Run all verification checks before opening a PR:
   ```bash
   ./gradlew :tax-engine:test :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
   ```
5. Never commit signing keystores, passwords, or API secrets.

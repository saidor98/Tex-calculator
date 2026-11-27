# Tax Rules Documentation — TEX Calculator

All statutory tax computations are driven by versioned, checksum-verified JSON rule packs (`TaxRulePack`) rather than hardcoded UI constants.

## Bangladesh (`BD`) — Primary Launch Jurisdiction

### 1. Personal Income Tax

#### `bd-income-tax-2026-27` (Version `v2026.1` — Verified)
- **Income Year**: `2025-2026` | **Assessment Year**: `2026-2027`
- **Tax-Free Thresholds**:
  - General Taxpayer: `BDT 4,00,000`
  - Women & Senior Citizens (65+): `BDT 4,50,000`
  - Persons with Disabilities & Third-Gender Taxpayers: `BDT 5,25,000`
  - Gazetted War-Wounded Freedom Fighters: `BDT 5,50,000`
  - Parent/Legal Guardian of a Person with Disability: `+BDT 50,000`
- **Progressive Slabs Above Threshold**:
  - Next `BDT 3,00,000`: `10%`
  - Next `BDT 4,00,000`: `15%`
  - Next `BDT 5,00,000`: `20%`
  - Next `BDT 20,00,000`: `25%`
  - Remaining balance: `30%`
- **Salary Exemption**: `min(1/3 of gross salary, BDT 5,00,000)`
- **Investment Tax Rebate (Section 78)**: `min(3% of taxable income, 10% of eligible investments, BDT 7,50,000)`
- **Minimum Tax**: `BDT 5,000` standard (`BDT 1,000` new taxpayer) when taxable income exceeds the tax-free threshold.
- **Wealth Surcharge**: `0%` up to `BDT 4 Cr`, `10%` (`4–10 Cr` or multiple vehicles / >8,000 sq ft property), `20%` (`10–20 Cr`), `30%` (`20–50 Cr`), `35%` (`>50 Cr`).

#### `bd-income-tax-2025-26` (Version `v2025.2` — Verified)
- **Income Year**: `2024-2025` | **Assessment Year**: `2025-2026`
- General threshold `BDT 3,75,000`; Salary exemption cap `BDT 4,50,000`; Rebate `min(3% taxable, 15% investment, BDT 10,00,000)`.

#### `bd-income-tax-2024-25` (Version `v2024.1` — Verified Archive)
- **Income Year**: `2023-2024` | **Assessment Year**: `2024-2025`
- General threshold `BDT 3,50,000`; includes `5%` slab on first `BDT 1,00,000` above threshold.

### 2. Business / Corporate Tax (`bd-corporate-tax-2026-27` — `v2026.1`)
- Publicly Traded (`>=10%` IPO): `22.5%` (`20.0%` if all receipts/expenses via banking channels)
- Publicly Traded (`<10%` IPO): `25.0%` (`22.5%` bank-compliant)
- Non-Public / Private Limited: `27.5%` (`25.0%` bank-compliant)
- Banks / Insurance / FI: `37.5%` (Public) / `40.0%` (Non-Public)
- Mobile Operators & Tobacco Manufacturers: `45.0%`
- Export-Oriented RMG (General): `12.0%`
- **Minimum Turnover Tax (Sec 163)**: `0.60%` of gross annual receipts when regular tax is lower.

### 3. VAT (`bd-vat-2026-27` — `v2026.1`)
- Standard rate `15%`, reduced tiers `10%`, `7.5%`, `5%`, turnover tax `4%`, export `0%`, plus optional Supplementary Duty (`SD%`).

### 4. Withholding Tax (`bd-withholding-2026-27` — `v2026.1`)
- TDS & VDS presets for Consultancy (Individual `15%`, Entity `7.5%`), Contractor/Supply (`5%` TDS / `7.5%` VDS), Office Rent (`5%`), Advertising (`4%`), with `+50%` TDS escalation if vendor lacks valid TIN/PSR.

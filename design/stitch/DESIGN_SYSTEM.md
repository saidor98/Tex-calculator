# TEX Calculator — Google Stitch Design System & Screen Inventory

- **Stitch Project ID**: `15304464521020305724`
- **Design System Asset**: `assets/5009510327196430290`
- **Primary Aesthetics**: Minimalist fintech, authoritative ledger precision, 8dp spacing grid, 48dp minimum touch targets, tabular numerals (`tnum`), Inter + Noto Sans Bengali.

## Color Tokens

### Light Theme
- `Primary (Deep Navy)`: `#0F2744`
- `OnPrimary`: `#FFFFFF`
- `PrimaryContainer`: `#D4E3FF`
- `Secondary (Teal Accent)`: `#0D9488`
- `Tertiary (Emerald Verified)`: `#10B981`
- `Background`: `#F8FAFC`
- `Surface`: `#FFFFFF`
- `SurfaceVariant`: `#F1F5F9`
- `Outline / Card Border`: `#E2E8F0`
- `TextPrimary`: `#0F172A`
- `TextSecondary`: `#475569`
- `Error`: `#DC2626`
- `Warning`: `#D97706`

### Dark Theme
- `Primary`: `#2DD4BF` (Teal Accent on Dark) / Deep Navy Cards `#131F33`
- `OnPrimary`: `#0B1320`
- `Secondary`: `#34D399`
- `Background`: `#0B1320`
- `Surface`: `#131F33`
- `SurfaceVariant`: `#1B2A45`
- `Outline / Card Border`: `#233554`
- `TextPrimary`: `#F8FAFC`
- `TextSecondary`: `#94A3B8`
- `Error`: `#F87171`
- `Warning`: `#FBBF24`

## Typography & Spacing
- **Fonts**: `Inter` (Latin & Tabular Numerals), `Noto Sans Bengali` (Bengali / বাংলা script).
- **Spacing Scale**: `4dp`, `8dp`, `16dp`, `24dp`, `32dp` (strict 8dp rhythm).
- **Corner Radii**: Cards `16dp`, Inputs & CTA Buttons `12dp`, Status Badges/Chips `999dp`.

## Connected Screen Inventory (25 Screens in Stitch)

| # | Screen | Stitch Screen ID | Theme / Locale |
|---|--------|-----------------|----------------|
| 01 | Splash Screen | `05009960e59343ada230560fe40b620b` | Navy Brand |
| 02 | Onboarding | `8d5cecb67710463e8a6d0f4006f28952` | Light EN |
| 03 | Language Selection | `1edbf03e481e4d33a434de4d213fb3e4` | Bilingual EN/BN |
| 04 | Country Selection | `b6e02bd8c4094e6a965082192ffbaf77` | Light EN |
| 05 | Tax Year Selection | `93340a2b0bbb441892b6cc2e3e772287` | Light EN |
| 06 | Home Dashboard | `aea52669692242adbbe99f0b2f12c302` | Light EN |
| 07 | Calculator Categories | `6338d2a3b2a74fbcb369253287f8657b` | Light EN |
| 08 | Personal Income Tax Input | `da3030b3304e4b55a860f7c56aeb051d` | Light EN |
| 09 | Income Tax Result | `2ecad777f4104db887c5d1f6f196c329` | Light EN |
| 10 | Tax Bracket Breakdown | `2bffdcbb66464a8e9c6c8232e7a1661d` | Light EN |
| 11 | VAT Calculator | `a32a13ffe99b440c8fec7039329876f0` | Light EN |
| 12 | GST Calculator | `0b2bfa2a435c411ca8b007b6b2cca02c` | Light EN |
| 13 | Tax-Inclusive / Exclusive Calculator | `ba10af24a3844e6d9afd5ac8c04544a5` | Light EN |
| 14 | Business / Corporate Tax Calculator | `3ad1bc08621d4da6b0fb54fb2038ffd7` | Light EN |
| 15 | Sales Tax Calculator | `17093142fa7c4f7e87bdbbf0e8c94374` | Light EN |
| 16 | Withholding Tax (TDS & VDS) | `6b915c7d299940499da93da539a78b3b` | Light EN |
| 17 | Calculation History | `44838c3a5a7048ad97b33deaa7c50cd4` | Light EN |
| 18 | Saved Calculations | `5f7437078d8e424c9ce208daa275b18d` | Light EN |
| 19 | Calculation Details | `289e17a9d2a14baf87e4e001d55333eb` | Light EN |
| 20 | Tax Rule Details | `1661becfc3a646339d56d3d50fe9e0a4` | Light EN |
| 21 | Settings | `7c75cc7222174cac88de67511881092f` | Light EN |
| 22 | About | `04cdf55ab3494939945cb005096d324d` | Light EN |
| 23 | Privacy & Disclaimer | `8ba5d19f74af439c8c2eb6b5d717cd60` | Light EN |
| 24 | Home Dashboard (Dark + Bengali, Corrected Mobile) | `5e909706dab441e1801dbe644bf092d7` | Dark BN |
| 25 | Income Tax Result (Dark) & Unsupported State | `c6975b6138d64825b358e686664d6ac5` | Dark EN |

## Post-Generation Inspection & Corrections Applied
1. Screen 24 originally generated in `DESKTOP` (2560x3040) with outdated `৳ ৩,৫০,০০০ / ২৫%` sample figures. Corrected via `edit_screens` to `MOBILE` portrait (`780x3052`), `৳ ৪,০০,০০০` general threshold, `৩০.০%` max slab, and matching 4-tab bottom navigation (`হোম`, `ক্যালকুলেটর`, `ইতিহাস`, `সেটিংস`).
2. All runtime numbers, tax slabs, rebates, and verification statuses in the Android app are driven exclusively by the deterministic `BigDecimal` tax engine and versioned JSON rule packs (`assets/rules/`).

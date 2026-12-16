# Anadolu Ticaret Simülasyonu: Decentralized Manager Automation, 100-Level Progression & Direct-Action Overhaul

A comprehensive game design and interface enhancement that **Distributes Human Resources (HR)** directly into the operational areas of the game, completely eliminating the isolated, redundant "Human Resources" menu. Managers—faithfully rendered with their authentic pre-loaded portraits (`e1`–`e10`, `k1`–`k10`)—appear directly within the interfaces of their respective domains (Facilities, Logistics, R&D, and Consortia). Players hire them with **Diamonds (💎 Elmas)** to execute autonomous background tasks (auto-production, auto-maintenance, auto-routing, and patent advancement), transforming the simulation into a streamlined, automated corporate empire.

The system restructures company progression across **100 Challenging Levels**, celebrated through the **Grand Level-Up Celebration Modal** with escalating **Anatolian Lira ([₳])** and **Diamond (💎)** prizes. It establishes **Universal Wait-Time Skippability** across all timers (calibrated at **1 Diamond = 1 Hour Speed-Up** or **Rewarded Video Ads 📺**), integrates **Logistical Distance-Based Waiting Times** for raw materials and manufacturing, and strictly confines all gameplay to the **Provinces Already Defined in the Game Code** (`CityData.kt` / `ActiveCityRegistry.kt` / `ProvinceRepository.kt`).

The overhaul modernizes the **Banking Section (Banka & Finans Masası)** into a streamlined executive financial suite, standardizes the **Anatolian Lira (₳ / Anadolu Lirası) Currency Symbol** across the entire application (eliminating duplicate or redundant displays), elevates the **Seized Facility Foreclosure Auction System (starting at 50% valuation)**, links the **Interactive Turkey Map** with real-time **Regional Production & Consumption Capacities** (60 FPS smooth, zero lag/freezing), incorporates the **Interconnected R&D-to-Product Pipeline**, a **Unified Production & Stock Management Interface**, an authentic **Contract Manufacturing Model (Fason Üretim)** with **Quality-Adjusted Pricing (1★ to 5★)**, a **Founder Administrative Panel** alongside a **Gamified Supplier Terminal**, and strictly preserves 100% of the game's underlying data structures, mechanics, and **all pre-loaded visual assets** (facilities, products, and HR managers `e1..e10`, `k1..k10`).

## User Review & Critical Decisions

> [!IMPORTANT]
> The following core design pillars incorporate your decentralized manager automation and HR menu integration requirements:

- **Elimination of the Standalone HR Menu**:
  - The isolated, redundant "Human Resources" (İ.K.) tab is completely removed from navigation, ending menu hopping and centralizing management where operations actually occur.
- **Contextual Manager Embedding Across Operational Interfaces**:
  - Authentic executive manager portraits (`e1`–`e10`, `k1`–`k10`) appear directly inside the relevant domain screens:
    1. **🏭 Facility / Factory Cards (Tesis Yöneticileri)**:
       - Hired with Diamonds (e.g., `[ 💎 25 Elmasla Fabrika Müdürü Ata ]`).
       - **Automated Tasks**: Auto-starts next production batch when raw materials are available, performs preventive maintenance to prevent wear degradation, and boosts output yield.
    2. **🚚 Logistics & Warehouse Depots (Lojistik Yöneticileri)**:
       - Hired with Diamonds.
       - **Automated Tasks**: Automatically transfers finished goods from factory buffers to central depots and dispatches freight to deficit markets.
    3. **🔬 R&D Innovation Laboratories (Ar-Ge Direktörleri)**:
       - Hired with Diamonds.
       - **Automated Tasks**: Automatically queues subsequent research tiers and applies technology efficiency bonuses.
    4. **🤝 Consortia & Borsa Procurement (Ticaret Direktörleri)**:
       - Hired with Diamonds.
       - **Automated Tasks**: Monitors signed supplier agreements, delivers matching warehouse stock automatically, and collects dividend payouts.
- **100-Level Company Progression with Escalating Difficulty**:
  - Exponential XP curve scaling from Level 1 up to Level 100, celebrated through the **Grand Level-Up Celebration Modal** with escalating currency ([₳]) grants, diamond hoards, facility unlocks, and previews of upcoming milestones to ignite ambition.
- **Executive Company & Growth Dossier Modal**:
  - Accessible from the player's avatar; unifies Company Profile Card, Financial Summary, and high-fidelity Vector Growth Chart drawing from actual state records.
- **Universal Wait-Time Skippability (1 Diamond = 1 Hour Speed-Up)**:
  - Every active timer is universally skippable at the rate of **1 💎 = 60 minutes of acceleration** or via **Rewarded Video Ads (📺)**.
- **Distance-Based Waiting Periods for Raw Materials & Production**:
  - Logistics durations scale dynamically based on real distance (km) between source city and facility (`calculateDistanceKm`), visualized via percentage-based progress bars.
- **Strict Geographic Scope: In-Code Defined Provinces Only**:
  - All progression, facility investments, supply chain routes, capacity calculations, and auctions strictly operate **exclusively within the provinces already defined in the game code** (`CityData.kt`, `ActiveCityRegistry.kt`, `ProvinceRepository.kt`).
- **Executive Banking Section Interface Modernization**:
  - Vault Liquidity, Time Deposit Desk with compound interest, Corporate Credit Line with transparent deadlines, and direct links to foreclosure auctions.
- **Consistent Anatolian Lira Symbol Standardization (Zero Duplication)**:
  - Unified currency rendering through `AnadoluLiraAmount` / `CurrencyText`, strictly eliminating redundant symbol prefixes (`₳ ₺`, `₺ ₺`, `₳ ₳`).
- **Seized Facility Foreclosure Auctions (50% Value Starting Bid)**:
  - Defaulted borrower facilities enter city auctions starting at **50% of real valuation**, accessible directly from the Gavel icon on city map cards.
- **Direct Map-to-Facility & Regional Capacity Linkage (60 FPS Performance)**:
  - Provinces hosting player facilities glow on the Turkey Map with active facility badges (`img_*`) and product icons (`iron`, `chip`, `uav`).
  - Real-time **Production & Consumption Capacity Lens** highlights local surplus or deficit states, with 1-click logistics routing between defined provinces. Zero lag or freezing via state memoization (`remember`, `derivedStateOf`).
- **Interconnected R&D -> Facility -> Raw Materials -> Final Product Pipeline**:
  - Full end-to-end visualization tracing how research unlocks facilities, how input raw materials feed active cycles, and how finished products are stocked and sold.
- **Unified Production & Stock Management Interface**:
  - Facility output is coupled with real-time warehouse storage on a single operational board with 1-click production and stock controls.
- **Contract Manufacturing & Quality-Adjusted Pricing**:
  - Consortia operate on real supplier contracts with **Quality Labels (1★ Standart to 5★ Kusursuz)** and dynamically adjusted pricing (up to 4.5x for 5★).
- **Founder Admin Panel & Gamified Supplier Terminal**:
  - **Founder Panel**: Post solicitations, specify minimum quality standards (1★ to 5★), and approve milestone dividends.
  - **Supplier Terminal**: Luminous progress bars, deadline countdowns, live earnings tickers, and timely alerts.
- **100% Fidelity to Pre-Loaded Visual Assets**:
  - Complete preservation of all genuine facility illustrations (`img_iron_mine_*`, `img_steel_mill_*`, etc.), product artwork (`iron`, `steel`, `chip`, `uav`), and executive manager portraits (`e1`–`e10`, `k1`–`k10`).
- **Zero Architecture Breakage**:
  - `GameViewModel`, `XpLevelEngine`, `CityData`, `BankScreen` logic, `ForeclosureManager`, `ItemQuality`, `TurkeyMapState`, database schemas, and intent pipelines remain fully intact and operational.

---

## 1. Overview & Core Concept

- **What It Does**: Puts executive talent directly to work on the factory floor and in the trade office. Rather than managing HR as a disconnected administrative chore, players hire managers on-site where their impact is felt immediately. A factory without a manager requires manual attention; a factory with an assigned Diamond-hired manager hums with automatic production, self-healing maintenance, and higher quality output.
- **Target Audience / Persona**: Tycoons who love automation, efficiency scaling, and the transition from hands-on micro-manager to executive holding chairman.
- **Key Value**: Streamlines the interface while significantly deepening gameplay. Eliminates an entire redundant menu tab and converts Diamond expenditure into valuable, continuous automation.

---

## 2. User Experience & Contextual Manager Automation

### 1. Embedded Facility Manager Card

```
┌────────────────────────────────────────────────────────────────────────────────────────┐
│  🏭 İSKENDERUN ÇELİK FABRİKASI (Seviye 4) • Hatay                                     │
│  [img_steel_mill_*.webp]                                                               │
│                                                                                        │
│  👤 FABRİKA YÖNETİMİ & OTOMASYON:                                                      │
│  ┌──────────────────────────────────────────────────────────────────────────────────┐  │
│  │ [ k2.webp ]  Zeynep K. • Metalurji & Fabrika Direktörü (Seviye 3)                │  │
│  │                                                                                  │  │
│  │ ✦ OTOMATİK GÖREVLER (Aktif Olarak Yürütülüyor):                                  │  │
│  │ • ⚡ Sürekli Üretim: Hammadde geldikçe yeni partiyi otomatik başlatır.           │  │
│  │ • 🔧 Önleyici Bakım: Tesis yıpranmasını %15'in altında tutar (Aşınma Önlenir).   │  │
│  │ • 🌟 Kalite Artışı: Üretimlerde 4★ ve 5★ çıkma şansını +%25 artırır.             │  │
│  │                                                                                  │  │
│  │ [ 💎 15 Elmasla Yöneticini Geliştir ]   [ 🔄 Yöneticini Değiştir ]               │  │
│  └──────────────────────────────────────────────────────────────────────────────────┘  │
│                                                                                        │
│  DEPO & MEVCUT STOK SEVİYESİ:                                                          │
│  [ ████████████████████████████████░░░░  380 / 500 Adet (%76 Dolu) ]                  │
│                                                                                        │
│  [ ⚡ Manuel Parti Başlat ]   [ 📦 Depoya Boşalt ]   [ 💰 Konsorsiyuma Sat ]           │
└────────────────────────────────────────────────────────────────────────────────────────┘
```

- **Interactive Manager Capabilities**:
  - **Unassigned State**: Shows an inviting empty slot: `[ 👤 20 💎 İle Yönetici Tut & Otomasyona Geç ]`.
  - **Assigned State**: Showcases genuine portrait (`e1..e10`, `k1..k10`), automation checklist, and output efficiency boosts.
  - **Sensory Gratification**: Autonomous actions display subtle green checkmarks with notifications (*"Yönetici Zeynep yeni çelik partisini başlattı"*).

---

## 3. Architecture & Non-Breaking System Layout

```
┌────────────────────────────────────────────────────────────────────────┐
│           EXECUTIVE INTERFACE LAYER (Decentralized HR & Map)           │
├────────────────────────────────────────────────────────────────────────┤
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ Executive Top Bar: [₳] Treasury, [💎] Diamonds, Level & XP Bar   │  │
│  │ (Standardized Anatolian Lira Symbol with Zero Duplication)       │  │
│  └──────────────────────────────────────────────────────────────────┘  │
│                                                                        │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ DECENTRALIZED MANAGER AUTOMATION ENGINE                          │  │
│  │  • Facilities: Auto-production & maintenance (e1..e10/k1..k10)   │  │
│  │  • Logistics: Auto-freight to deficit markets (Hired with 💎)    │  │
│  │  • R&D: Auto-patent queue advancement                            │  │
│  │  • Consortia: Auto-contract delivery                             │  │
│  │  (Zero standalone HR menu needed; embedded in operational views) │  │
│  └──────────────────────────────────────────────────────────────────┘  │
│                                                                        │
│  ┌──────────────────────────────────────────────────────────────────┐  │
│  │ GRAND LEVEL-UP CELEBRATION MODAL (1 to 100 Level System)         │  │
│  │ EXECUTIVE COMPANY & GROWTH DOSSIER MODAL                         │  │
│  │ UNIVERSAL TIMER & SKIP CONTROLLER (1 💎 = 1 Hour & Rewarded Ads) │  │
│  │ DISTANCE-AWARE LOGISTICS & PRODUCTION PROGRESS HUD               │  │
│  │ 60 FPS LIVING TURKEY MAP (In-Code Defined Provinces Only)        │  │
│  │ EXECUTIVE BANKING SUITE (Banka & Finans Masası)                  │  │
│  │ INTERCONNECTED PIPELINE (R&D -> Facility -> Stock -> Product)    │  │
│  │ CONTRACT MANUFACTURING & GAMIFIED SUPPLIER TERMINAL              │  │
│  │ SEIZED FACILITY FORECLOSURE AUCTIONS (50% Value Starting Bid)    │  │
│  └──────────────────────────────────────────────────────────────────┘  │
├────────────────────────────────────────────────────────────────────────┤
│           STREAMLINED CONTEXTUAL MODALS (Museum, Borsa, Bank)          │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
                                   ▼
┌────────────────────────────────────────────────────────────────────────┐
│             PRESERVED GAME ENGINE & ASSETS (100% UNCHANGED)            │
├────────────────────────────────────────────────────────────────────────┤
│  • Visual Assets: e1..e10, k1..k10, img_* facilities, product webps    │
│  • Business manager assignment & ProductionManager automation (Intact) │
│  • XpLevelEngine (MAX_LEVEL = 100, calculateLevel, reward formulas)    │
│  • GameViewModel._levelUpEvent & LevelUpData (100% Preserved)          │
│  • WeeklyGrowthDataStore & Player state records (Real Data Binding)    │
│  • AdMobManager & RewardedAdDialog (Connected for instant skip)        │
│  • calculateDistanceKm & calculateTransitTimeFormatted (Intact)        │
│  • CityData.kt & ActiveCityRegistry.kt (Strict Geographic Authority)   │
│  • Bank balance, interest accrual & loan repayment logic (Intact)      │
│  • ForeclosureManager & ForeclosureAuction (50% Valuation Intact)      │
│  • TurkishLiraIcon & AnadoluLiraIcon (Standardized Currency Pipeline)  │
│  • ProvinceRepository & TurkeyMapState (Smooth vector rendering)       │
│  • ItemQuality & QualityCraftingService (Quality Multipliers Intact)  │
│  • Persistence, Room, DataStore, and Telemetry (Intact)                │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 4. Implementation Stages & Verification Plan

### Stage 1: Decentralized Manager Embedding & HR Menu Removal
- Remove the standalone "Human Resources" (İ.K.) tab from `TycoonBottomNavBar` and `MainScreen`.
- Embed the contextual manager card into `UnifiedProductionStockCard`, logistics views, and R&D lab panels, displaying authentic manager portraits (`e1..e10`, `k1..k10`) with Diamond hire/upgrade actions.
- Connect manager assignment to automated background routines (auto-production, auto-maintenance, auto-delivery).

### Stage 2: Grand Level-Up Celebration Modal & 100-Level Progression
- Refactor the level-up presentation into the `GrandLevelUpCelebrationModal` connected to `GameViewModel.levelUpEvent`.
- Ensure escalating cash and diamond rewards are granted smoothly and upcoming milestones are previewed to fuel ambition.

### Stage 3: Executive Company & Growth Dossier Modal
- Build `ExecutiveCompanyDossierModal` incorporating the Company Profile Card, Financial Summary, and high-fidelity Vector Growth Chart drawing from live state records.

### Stage 4: Universal Skip Controller (1 💎 = 1 Hour & Rewarded Ads)
- Implement `UniversalTimerSkipController` calculating exact diamond requirements (`ceil(remainingTimeMs / 3,600,000.0)`) and wiring rewarded video ad time deductions (-1 hour).
- Embed standard dual acceleration buttons onto all progress bars across the application.

### Stage 5: Distance-Based Logistics Duration Calculation
- Connect `calculateDistanceKm` between marketplace/depot source cities and target facility cities within defined in-code provinces.
- Scale waiting durations based on calculated distance (km) and transport logistics parameters.

### Stage 6: Geographic Scope Lock & In-Code Province Guardrails
- Ensure all map views, facility placements, logistics routes, and auction queries strictly resolve against existing in-code provinces (`CityData.kt` and `ActiveCityRegistry.kt`).

### Stage 7: Anatolian Lira Symbol Standardization & Deduplication
- Audit `TurkishLiraIcon.kt`, `CurrencyText.kt`, and global formatting utilities to ensure the Anatolian Lira symbol is drawn cleanly without double prefixes (`₳ ₺`, `₺ ₺`, `₳ ₳`).

### Stage 8: Modernized Executive Banking Suite
- Refactor `BankScreen.kt` layout into clean, high-clarity M3 glassmorphic cards (Vault Liquidity, Time Deposits, Credit Lines, Foreclosure Collateral).
- Connect 1-click deposit/withdraw actions and loan repayment mechanisms.

### Stage 9: Seized Facility Auction Integration
- Connect `ForeclosureManager.auctionsState` to city cards in `CityPanelBottomSheet` and `TurkeyMapScreen`, displaying the 50% discount starting bid and active countdown timer.
- Add 1-click bid and buyout buttons calling `viewModel.placeForeclosureBid` and `viewModel.finalizeForeclosureAuction`.

### Stage 10: Living Map Facility Badges & Regional Capacity Lens
- Display glowing badges on player-owned facility provinces using pre-cached lookups.
- Integrate production vs. consumption calculations into province detail cards, highlighting regional surplus or deficit and enabling 1-click logistics transfer.

### Stage 11: Interconnected R&D-to-Product Pipeline
- Build `VisualSupplyChainPipeline` linking R&D tech keys, required facilities (`img_*`), necessary raw materials, and final output items.

### Stage 12: Unified Production & Stock Hub
- Implement `UnifiedProductionStockCard` connecting facility manufacturing runs with local depot capacity and quality breakdowns.

### Stage 13: Contract Manufacturing & Gamified Supplier Terminal
- Wire `ItemQuality` multiplier evaluation into the consortium delivery calculation.
- Implement `ConsortiumSupplierTerminal` displaying available warehouse stock categorized by quality stars with `QualityBadgeWidget`, countdown deadlines, and timely notifications.

### Stage 14: Asset Fidelity & Sensory Polish
- Verify 100% fidelity to pre-loaded visual assets (facilities `img_*`, product icons, and HR managers `e1`–`e10`, `k1`–`k10`).
- Ensure all interactive elements adhere to the 48dp touch target standard and respect Android system insets (`navigationBarsPadding()`).

### Verification Steps
- Run `compile_applet` to confirm clean compilation and asset binding.
- Run `./export_apk.sh` to generate the downloadable APK in the root directory.

package com.example.ui.localization

import androidx.compose.runtime.Immutable
import com.example.data.model.AppLanguage
import com.example.data.model.CashFlowHorizon
import com.example.data.model.SnapshotSource
import com.example.data.model.WhatIfScenarioType
import com.example.data.remote.ProviderAttemptDecision
import com.example.domain.ConcentrationRiskLevel

@Immutable
data class VeloraV140Copy(
    // Wealth Hub
    val wealthHubTitle: String,
    val wealthHubSubtitle: String,
    val wealthHubBadge: String,
    val wealthHubOpenBtn: String,
    // VELORA Intelligence
    val intelligenceTitle: String,
    val intelligenceSub: String,
    val intelligenceAskHint: String,
    val intelligenceAskBtn: String,
    val intelligenceQuickPrompts: List<String>,
    val intelligenceInsightsHeader: String,
    val intelligenceAnswerHeader: String,
    val intelligenceCalcBreakdown: String,
    val intelligenceOfflineBadge: String,
    val intelligenceGeminiBadge: String,
    val intelligenceGeminiSectionTitle: String,
    val intelligenceGeminiDisabledHint: String,
    val intelligenceGeminiPrivacyNotice: String,
    val intelligenceGeminiLoading: String,
    val intelligenceGeminiErrorPrefix: String,
    val intelligenceAskGeminiBtn: String,
    // Cash Flow Simulator
    val cashFlowTitle: String,
    val cashFlowSub: String,
    val projectedEstimateBadge: String,
    val cashFlowLowestPointLabel: String,
    val cashFlowEndingBalanceLabel: String,
    val cashFlowSafeBufferLabel: String,
    val cashFlowWarningDateLabel: String,
    val cashFlowNoWarningStatus: String,
    val cashFlowBaselineTitle: String,
    val cashFlowDailyIncomeRate: String,
    val cashFlowDailyExpenseRate: String,
    val cashFlowScheduledItemsHeader: String,
    val cashFlowNoScheduledItems: String,
    val cashFlowTrajectoryHeader: String,
    val cashFlowHonestyNote: String,
    // What-If Simulator
    val whatIfTitle: String,
    val whatIfSub: String,
    val whatIfScenarioTypeLabel: String,
    val whatIfScenarioNameLabel: String,
    val whatIfPrimaryAmountLabel: String,
    val whatIfSecondaryValueLabel: String,
    val whatIfMonthlyDeltaLabel: String,
    val whatIfGoalSelectLabel: String,
    val whatIfSaveScenarioBtn: String,
    val whatIfCompareTitle: String,
    val whatIfBaselineCol: String,
    val whatIfScenarioACol: String,
    val whatIfScenarioBCol: String,
    val whatIfSavedScenariosTitle: String,
    val whatIfNoSavedScenarios: String,
    val whatIfAssignA: String,
    val whatIfAssignB: String,
    val whatIfMetricNetWorthEnd: String,
    val whatIfMetricMonthlySurplus: String,
    val whatIfMetricLiquidCash: String,
    val whatIfMetricDebtRemaining: String,
    val whatIfMetricGoalEta: String,
    // Investment Intelligence
    val investmentIntelTitle: String,
    val investmentIntelSub: String,
    val xirrLabel: String,
    val xirrInsufficientLabel: String,
    val assetMixHeader: String,
    val concentrationRiskHeader: String,
    val hhiScoreLabel: String,
    val volatilityLabel: String,
    val maxDrawdownLabel: String,
    val snapshotGatedHint: (Int) -> String,
    val returnBreakdownHeader: String,
    val cashDividendsLabel: String,
    val reinvestedDividendsLabel: String,
    val sandboxHeader: String,
    val sandboxShockLabel: String,
    val sandboxMonthlyAddLabel: String,
    val sandboxHorizonMonthsLabel: String,
    val sandboxProjectedValue: String,
    val perAssetPerformanceHeader: String,
    // Mutual Fund Sync & Mapping
    val fundSyncTitle: String,
    val fundSyncCodeLabel: String,
    val fundSyncIsinLabel: String,
    val fundSyncProviderIdLabel: String,
    val fundSyncSearchDirectoryHint: String,
    val fundSyncMapAction: String,
    val fundSyncMappedToast: String,
    val fundSyncImportCsvBtn: String,
    val fundSyncCsvSuccessToast: (Int, Int) -> String,
    val fundSyncUnmappedHint: String,
    val fundSyncValuationDatePrefix: String,
    val fundSyncSyncedAtPrefix: String,
    val fundSyncSourcePrefix: String,
    val fundSyncAutoMapBtn: String,
    val fundSyncPickFromDirectoryBtn: String,
    val fundSyncLoadDirectoryBtn: String,
    val fundSyncDirectoryLoading: String,
    val fundSyncDirectoryEmpty: String,
    val fundSyncAdvancedIdsLabel: String,
    val fundSyncSuggestedMatchTitle: String,
    val fundSyncSelectedBadge: String,
    val fundSyncAllTypesFilter: String,
    val fundSyncShariaTag: String,
    val fundSyncSingleFundAction: String,
    // Settings v1.4.0
    val settingsGeminiTitle: String,
    val settingsGeminiSub: String,
    val settingsFundFeedUrlLabel: String,
    val settingsFundFeedUrlHint: String,
    val settingsCashFlowBufferLabel: String,
    val settingsSaveConfigBtn: String,
    val settingsConfigSavedToast: String,
    val themeModeWarmObsidian: String,
    val themeModeWarmPlatinum: String
)

private val IdV140Copy = VeloraV140Copy(
    wealthHubTitle = "Pusat Kekayaan Cerdas",
    wealthHubSubtitle = "Asisten finansial, simulasi arus kas & analisis portofolio",
    wealthHubBadge = "VELORA 1.4",
    wealthHubOpenBtn = "Buka Modul",
    intelligenceTitle = "VELORA Intelligence",
    intelligenceSub = "Analisis berbasis data riil Anda + kalkulasi transparan",
    intelligenceAskHint = "Tanya: Beli laptop 12jt? atau Pengeluaran terbesar?",
    intelligenceAskBtn = "Analisis",
    intelligenceQuickPrompts = listOf(
        "Ke mana pengeluaran terbesar bulan ini?",
        "Berapa pengeluaran makanan minggu ini?",
        "Bisakah saya beli laptop Rp12 juta?",
        "Jika menabung Rp500.000/bulan, kapan target tercapai?"
    ),
    intelligenceInsightsHeader = "Wawasan & Deteksi Anomali",
    intelligenceAnswerHeader = "Jawaban Terverifikasi",
    intelligenceCalcBreakdown = "Rincian Perhitungan",
    intelligenceOfflineBadge = "Mesin Deterministik Offline",
    intelligenceGeminiBadge = "Gemini AI Opsional",
    intelligenceGeminiSectionTitle = "Ringkasan Naratif Gemini AI",
    intelligenceGeminiDisabledHint = "Aktifkan 'Asisten Gemini AI Opsional' di Pengaturan jika ingin penjelasan naratif tambahan.",
    intelligenceGeminiPrivacyNotice = "Ringkasan agregat angka dikirim ke Gemini hanya saat Anda mengetuk tombol di bawah.",
    intelligenceGeminiLoading = "Menyusun analisis naratif dari angka terverifikasi...",
    intelligenceGeminiErrorPrefix = "Gemini tidak tersedia:",
    intelligenceAskGeminiBtn = "Buat Ringkasan Naratif AI",
    cashFlowTitle = "Simulator Arus Kas",
    cashFlowSub = "Proyeksi saldo likuid harian & peringatan dini",
    projectedEstimateBadge = "Estimasi Proyeksi",
    cashFlowLowestPointLabel = "Titik Saldo Terendah",
    cashFlowEndingBalanceLabel = "Proyeksi Saldo Akhir",
    cashFlowSafeBufferLabel = "Batas Aman Saldo",
    cashFlowWarningDateLabel = "Peringatan Penurunan Saldo",
    cashFlowNoWarningStatus = "Saldo tetap di atas batas aman",
    cashFlowBaselineTitle = "Baseline Harian Aktual (30–90 Hari)",
    cashFlowDailyIncomeRate = "Rata-rata Pemasukan/Hari",
    cashFlowDailyExpenseRate = "Rata-rata Pengeluaran/Hari",
    cashFlowScheduledItemsHeader = "Tagihan & Rencana Target Terjadwal",
    cashFlowNoScheduledItems = "Tidak ada tagihan atau target terjadwal pada horizon ini.",
    cashFlowTrajectoryHeader = "Kurva Proyeksi Saldo Likuid",
    cashFlowHonestyNote = "Proyeksi mengecualikan transfer internal, bayar hutang & beli/jual investasi agar tidak terhitung ganda.",
    whatIfTitle = "Simulator What-If",
    whatIfSub = "Bandingkan Skenario A vs B tanpa mengubah data asli",
    whatIfScenarioTypeLabel = "Jenis Skenario",
    whatIfScenarioNameLabel = "Nama Skenario",
    whatIfPrimaryAmountLabel = "Nominal Utama (Rp)",
    whatIfSecondaryValueLabel = "Persentase / Nilai Sekunder",
    whatIfMonthlyDeltaLabel = "Dampak Bulanan (Rp/bln)",
    whatIfGoalSelectLabel = "Target Tabungan Terkait",
    whatIfSaveScenarioBtn = "Simpan Skenario",
    whatIfCompareTitle = "Perbandingan Skenario (Non-Destruktif)",
    whatIfBaselineCol = "Baseline",
    whatIfScenarioACol = "Skenario A",
    whatIfScenarioBCol = "Skenario B",
    whatIfSavedScenariosTitle = "Skenario Tersimpan",
    whatIfNoSavedScenarios = "Belum ada skenario tersimpan. Buat skenario untuk membandingkan A vs B.",
    whatIfAssignA = "Set ke A",
    whatIfAssignB = "Set ke B",
    whatIfMetricNetWorthEnd = "Kekayaan Bersih (12 Bln)",
    whatIfMetricMonthlySurplus = "Surplus Bulanan",
    whatIfMetricLiquidCash = "Saldo Likuid",
    whatIfMetricDebtRemaining = "Sisa Liabilitas",
    whatIfMetricGoalEta = "Estimasi Target",
    investmentIntelTitle = "Intelijen Investasi",
    investmentIntelSub = "XIRR, risiko konsentrasi HHI & sandbox skenario",
    xirrLabel = "Imbal Hasil Tahunan (XIRR)",
    xirrInsufficientLabel = "Butuh >= 2 tanggal arus kas",
    assetMixHeader = "Komposisi Kelas Aset",
    concentrationRiskHeader = "Risiko Konsentrasi (HHI)",
    hhiScoreLabel = "Indeks HHI",
    volatilityLabel = "Volatilitas Tahunan",
    maxDrawdownLabel = "Penurunan Maksimum",
    snapshotGatedHint = { count -> "Menunggu data historis: $count/5 hari snapshot pasar tercatat" },
    returnBreakdownHeader = "Komposisi Imbal Hasil",
    cashDividendsLabel = "Dividen Kas Saham",
    reinvestedDividendsLabel = "Dividen Reinvestasi RD",
    sandboxHeader = "Sandbox Simulasi Portofolio",
    sandboxShockLabel = "Simulasi Perubahan Pasar (%)",
    sandboxMonthlyAddLabel = "Tambah Investasi Bulanan (Rp)",
    sandboxHorizonMonthsLabel = "Horizon (Bulan)",
    sandboxProjectedValue = "Nilai Proyeksi Portofolio",
    perAssetPerformanceHeader = "Performa per Aset",
    fundSyncTitle = "Pemetaan Kode & Sinkronisasi NAB",
    fundSyncCodeLabel = "Kode Produk Reksa Dana (mis. SUKOR-MM)",
    fundSyncIsinLabel = "Kode ISIN (Opsional)",
    fundSyncProviderIdLabel = "ID Provider Eksternal (Opsional)",
    fundSyncSearchDirectoryHint = "Cari direktori feed komunitas...",
    fundSyncMapAction = "Simpan Pemetaan & Sinkronkan",
    fundSyncMappedToast = "Pemetaan kode reksa dana berhasil disimpan",
    fundSyncImportCsvBtn = "Impor NAB via CSV",
    fundSyncCsvSuccessToast = { updated, unmatched -> "CSV diproses: $updated diperbarui, $unmatched belum terpetakan" },
    fundSyncUnmappedHint = "Ketuk kartu untuk memilih produk dari direktori agar NAB tersinkron otomatis.",
    fundSyncValuationDatePrefix = "Tanggal NAB",
    fundSyncSyncedAtPrefix = "Disinkronkan",
    fundSyncSourcePrefix = "Sumber",
    fundSyncAutoMapBtn = "Petakan Otomatis",
    fundSyncPickFromDirectoryBtn = "Cari Produk di Direktori",
    fundSyncLoadDirectoryBtn = "Muat Direktori",
    fundSyncDirectoryLoading = "Memuat direktori reksa dana...",
    fundSyncDirectoryEmpty = "Direktori belum dimuat. Ketuk Muat Direktori saat terhubung internet.",
    fundSyncAdvancedIdsLabel = "ID Teknis Opsional (ISIN / Kode / Provider ID)",
    fundSyncSuggestedMatchTitle = "Rekomendasi Produk Terdekat",
    fundSyncSelectedBadge = "Terpilih",
    fundSyncAllTypesFilter = "Semua",
    fundSyncShariaTag = "Syariah",
    fundSyncSingleFundAction = "Sinkronkan NAB",
    settingsGeminiTitle = "Asisten Gemini AI Opsional",
    settingsGeminiSub = "Dinonaktifkan secara default • Seluruh analisis inti tetap berjalan 100% offline",
    settingsFundFeedUrlLabel = "URL Endpoint Feed NAB Reksa Dana (Opsional)",
    settingsFundFeedUrlHint = "https://... (kosongkan untuk memakai feed komunitas default)",
    settingsCashFlowBufferLabel = "Batas Aman Saldo Arus Kas (Rp)",
    settingsSaveConfigBtn = "Simpan Konfigurasi",
    settingsConfigSavedToast = "Konfigurasi v1.4.0 disimpan",
    themeModeWarmObsidian = "Warm Obsidian (Gelap Mewah)",
    themeModeWarmPlatinum = "Warm Platinum (Terang Eksklusif)"
)

private val EnV140Copy = VeloraV140Copy(
    wealthHubTitle = "Intelligent Wealth Hub",
    wealthHubSubtitle = "Financial assistant, cash flow forecast & portfolio analytics",
    wealthHubBadge = "VELORA 1.4",
    wealthHubOpenBtn = "Open Module",
    intelligenceTitle = "VELORA Intelligence",
    intelligenceSub = "Grounded in your real ledger + transparent math",
    intelligenceAskHint = "Ask: Buy 12m laptop? or Top spending this month?",
    intelligenceAskBtn = "Analyze",
    intelligenceQuickPrompts = listOf(
        "Where did most of my money go this month?",
        "How much did I spend on food this week?",
        "Can I afford a Rp12 million laptop?",
        "If I save Rp500,000/month, when do I reach my goal?"
    ),
    intelligenceInsightsHeader = "Insights & Anomaly Radar",
    intelligenceAnswerHeader = "Verified Answer",
    intelligenceCalcBreakdown = "Calculation Breakdown",
    intelligenceOfflineBadge = "Deterministic Offline Engine",
    intelligenceGeminiBadge = "Optional Gemini AI",
    intelligenceGeminiSectionTitle = "Gemini AI Narrative Brief",
    intelligenceGeminiDisabledHint = "Enable 'Optional Gemini AI Assistant' in Settings if you want extra natural-language commentary.",
    intelligenceGeminiPrivacyNotice = "Only aggregated summary numbers are sent to Gemini when you tap the button below.",
    intelligenceGeminiLoading = "Synthesizing narrative brief from verified figures...",
    intelligenceGeminiErrorPrefix = "Gemini unavailable:",
    intelligenceAskGeminiBtn = "Generate AI Narrative Brief",
    cashFlowTitle = "Cash Flow Simulator",
    cashFlowSub = "Daily liquid cash trajectory & early low-balance radar",
    projectedEstimateBadge = "Projected Estimate",
    cashFlowLowestPointLabel = "Lowest Projected Point",
    cashFlowEndingBalanceLabel = "Ending Projected Balance",
    cashFlowSafeBufferLabel = "Safety Buffer Line",
    cashFlowWarningDateLabel = "Low-Balance Alert Date",
    cashFlowNoWarningStatus = "Balance stays above safety buffer",
    cashFlowBaselineTitle = "Actual Daily Baseline (30–90 Days)",
    cashFlowDailyIncomeRate = "Avg Daily Income",
    cashFlowDailyExpenseRate = "Avg Daily Expense",
    cashFlowScheduledItemsHeader = "Scheduled Bills & Goal Milestones",
    cashFlowNoScheduledItems = "No active bills or goal plans falling in this horizon.",
    cashFlowTrajectoryHeader = "Projected Liquid Balance Trajectory",
    cashFlowHonestyNote = "Forecast excludes internal transfers, debt payments, and investment trades to avoid double counting.",
    whatIfTitle = "What-If Simulator",
    whatIfSub = "Compare Scenario A vs B without mutating your real ledger",
    whatIfScenarioTypeLabel = "Scenario Type",
    whatIfScenarioNameLabel = "Scenario Name",
    whatIfPrimaryAmountLabel = "Primary Amount (Rp)",
    whatIfSecondaryValueLabel = "Percentage / Secondary Value",
    whatIfMonthlyDeltaLabel = "Monthly Cash Impact (Rp/mo)",
    whatIfGoalSelectLabel = "Linked Savings Goal",
    whatIfSaveScenarioBtn = "Save Scenario",
    whatIfCompareTitle = "Scenario Comparison (Non-Mutating)",
    whatIfBaselineCol = "Baseline",
    whatIfScenarioACol = "Scenario A",
    whatIfScenarioBCol = "Scenario B",
    whatIfSavedScenariosTitle = "Saved Scenarios",
    whatIfNoSavedScenarios = "No saved scenarios yet. Save one to compare Scenario A vs B.",
    whatIfAssignA = "Set A",
    whatIfAssignB = "Set B",
    whatIfMetricNetWorthEnd = "Net Worth (12 Mo)",
    whatIfMetricMonthlySurplus = "Monthly Surplus",
    whatIfMetricLiquidCash = "Liquid Cash",
    whatIfMetricDebtRemaining = "Remaining Debt",
    whatIfMetricGoalEta = "Goal ETA",
    investmentIntelTitle = "Investment Intelligence",
    investmentIntelSub = "XIRR annualized return, HHI concentration & sandbox",
    xirrLabel = "Annualized Return (XIRR)",
    xirrInsufficientLabel = "Requires >= 2 cashflow dates",
    assetMixHeader = "Asset Class Allocation",
    concentrationRiskHeader = "Concentration Risk (HHI)",
    hhiScoreLabel = "HHI Index",
    volatilityLabel = "Annualized Volatility",
    maxDrawdownLabel = "Maximum Drawdown",
    snapshotGatedHint = { count -> "Awaiting history: $count/5 distinct market snapshot days recorded" },
    returnBreakdownHeader = "Return Composition",
    cashDividendsLabel = "Cash Stock Dividends",
    reinvestedDividendsLabel = "Reinvested Fund Units",
    sandboxHeader = "Portfolio Simulation Sandbox",
    sandboxShockLabel = "Market Return Shock (%)",
    sandboxMonthlyAddLabel = "Extra Monthly Investment (Rp)",
    sandboxHorizonMonthsLabel = "Horizon (Months)",
    sandboxProjectedValue = "Projected Portfolio Value",
    perAssetPerformanceHeader = "Per-Asset Performance",
    fundSyncTitle = "Fund Code Mapping & NAV Sync",
    fundSyncCodeLabel = "Product Code (e.g. SUKOR-MM)",
    fundSyncIsinLabel = "ISIN Code (Optional)",
    fundSyncProviderIdLabel = "External Provider ID (Optional)",
    fundSyncSearchDirectoryHint = "Search community NAV directory...",
    fundSyncMapAction = "Save Mapping & Sync",
    fundSyncMappedToast = "Mutual fund identifier mapping saved",
    fundSyncImportCsvBtn = "Import NAVs via CSV",
    fundSyncCsvSuccessToast = { updated, unmatched -> "CSV processed: $updated updated, $unmatched unmapped" },
    fundSyncUnmappedHint = "Tap card to pick this fund from directory for automatic daily NAV sync.",
    fundSyncValuationDatePrefix = "NAV Date",
    fundSyncSyncedAtPrefix = "Synced",
    fundSyncSourcePrefix = "Source",
    fundSyncAutoMapBtn = "Auto-Map",
    fundSyncPickFromDirectoryBtn = "Search Fund Directory",
    fundSyncLoadDirectoryBtn = "Load Directory",
    fundSyncDirectoryLoading = "Loading mutual fund directory...",
    fundSyncDirectoryEmpty = "Directory not loaded yet. Tap Load Directory while online.",
    fundSyncAdvancedIdsLabel = "Advanced Identifiers (Optional ISIN / Code / Provider ID)",
    fundSyncSuggestedMatchTitle = "Closest Directory Matches",
    fundSyncSelectedBadge = "Selected",
    fundSyncAllTypesFilter = "All",
    fundSyncShariaTag = "Sharia",
    fundSyncSingleFundAction = "Sync NAV",
    settingsGeminiTitle = "Optional Gemini AI Assistant",
    settingsGeminiSub = "Disabled by default • All core financial intelligence remains 100% offline",
    settingsFundFeedUrlLabel = "Custom Mutual Fund NAV Feed URL (Optional)",
    settingsFundFeedUrlHint = "https://... (leave blank to use community JSON fallback)",
    settingsCashFlowBufferLabel = "Cash Flow Safety Buffer (Rp)",
    settingsSaveConfigBtn = "Save Configuration",
    settingsConfigSavedToast = "v1.4.0 settings saved",
    themeModeWarmObsidian = "Warm Obsidian (Dark Luxury)",
    themeModeWarmPlatinum = "Warm Platinum (Light Luxury)"
)

fun v140Copy(language: AppLanguage): VeloraV140Copy =
    if (language == AppLanguage.ID) IdV140Copy else EnV140Copy

fun CashFlowHorizon.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) "${days}H" else "${days}D"

fun WhatIfScenarioType.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            WhatIfScenarioType.PURCHASE -> "Pembelian Besar"
            WhatIfScenarioType.EXPENSE_CUT -> "Hemat Pengeluaran"
            WhatIfScenarioType.SAVINGS_BOOST -> "Tambah Tabungan"
            WhatIfScenarioType.DEBT_PAYOFF -> "Pelunasan Hutang"
            WhatIfScenarioType.ALLOCATION_SHIFT -> "Geser Alokasi"
            WhatIfScenarioType.MARKET_SHOCK -> "Koreksi / Reli Pasar"
            WhatIfScenarioType.INCOME_SHIFT -> "Perubahan Pendapatan"
        }
    } else {
        when (this) {
            WhatIfScenarioType.PURCHASE -> "Major Purchase"
            WhatIfScenarioType.EXPENSE_CUT -> "Expense Cut"
            WhatIfScenarioType.SAVINGS_BOOST -> "Savings Boost"
            WhatIfScenarioType.DEBT_PAYOFF -> "Debt Payoff"
            WhatIfScenarioType.ALLOCATION_SHIFT -> "Allocation Shift"
            WhatIfScenarioType.MARKET_SHOCK -> "Market Shock"
            WhatIfScenarioType.INCOME_SHIFT -> "Income Change"
        }
    }

fun ConcentrationRiskLevel.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            ConcentrationRiskLevel.LOW -> "Terdiversifikasi"
            ConcentrationRiskLevel.MODERATE -> "Konsentrasi Moderat"
            ConcentrationRiskLevel.HIGH -> "Konsentrasi Tinggi"
            ConcentrationRiskLevel.NONE -> "Belum Ada Aset"
        }
    } else {
        when (this) {
            ConcentrationRiskLevel.LOW -> "Diversified"
            ConcentrationRiskLevel.MODERATE -> "Moderate Concentration"
            ConcentrationRiskLevel.HIGH -> "High Concentration"
            ConcentrationRiskLevel.NONE -> "No Holdings"
        }
    }

fun localizedSeverityLabel(severity: String, language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (severity.uppercase()) {
            "SUCCESS" -> "Positif"
            "WARNING" -> "Perhatian"
            else -> "Info"
        }
    } else {
        when (severity.uppercase()) {
            "SUCCESS" -> "Positive"
            "WARNING" -> "Watch"
            else -> "Insight"
        }
    }

fun SnapshotSource.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            SnapshotSource.YAHOO_FINANCE -> "Yahoo Finance"
            SnapshotSource.MANUAL -> "Input Manual"
            SnapshotSource.TRANSACTION -> "Transaksi"
            SnapshotSource.COMMUNITY_FEED -> "Feed Komunitas"
            SnapshotSource.CUSTOM_URL -> "Endpoint Kustom"
            SnapshotSource.CSV_IMPORT -> "Impor CSV"
        }
    } else {
        when (this) {
            SnapshotSource.YAHOO_FINANCE -> "Yahoo Finance"
            SnapshotSource.MANUAL -> "Manual Entry"
            SnapshotSource.TRANSACTION -> "Transaction"
            SnapshotSource.COMMUNITY_FEED -> "Community Feed"
            SnapshotSource.CUSTOM_URL -> "Custom URL"
            SnapshotSource.CSV_IMPORT -> "CSV Import"
        }
    }

data class VeloraV145Copy(
    val stockDirectoryTitle: String,
    val stockSearchPlaceholder: String,
    val stockRefreshDirectoryBtn: String,
    val stockDirectoryEmpty: String,
    val stockDirectoryLoading: String,
    val stockDirectoryUpdatedPrefix: String,
    val stockDirectoryBaselineHint: String,
    val stockSelectedChipPrefix: String,
    val stockClearSelectionDesc: String,
    val stockFetchingLivePrice: String,
    val stockCachedPricePrefix: String,
    val stockPriceUnavailableHint: String,
    val exchangeIdxBadge: String,
    val unavailableLabel: String,
    val officialProductCodeLabel: String,
    val isinLabel: String,
    val providerIdLabel: String,
    val ojkNameLabel: String,
    val currencyLabel: String,
    val valuationDateLabel: String,
    val directoryUpdatedPrefix: String,
    val refreshDirectoryBtn: String,
    val selectedFundSummaryTitle: String,
    val pollutedCodeWarningTitle: String,
    val pollutedCodeWarningDesc: String,
    val pollutedCodeConfirmBtn: String,
    val pollutedCodeSuggestedTitle: String,
    val pollutedCodeNoMatchHint: String,
    val pollutedCodeCardBadge: String,
    val codeNotSuppliedHelper: String
)

val IdV145Copy = VeloraV145Copy(
    stockDirectoryTitle = "Direktori Emiten BEI / IDX",
    stockSearchPlaceholder = "Cari kode atau nama emiten (mis. BBCA, Telkom)...",
    stockRefreshDirectoryBtn = "Segarkan Emiten",
    stockDirectoryEmpty = "Emiten tidak ditemukan di direktori lokal. Ketik kode saham secara manual jika perlu.",
    stockDirectoryLoading = "Memuat daftar emiten BEI terbaru...",
    stockDirectoryUpdatedPrefix = "Cache direktori",
    stockDirectoryBaselineHint = "Daftar dasar IDX siap offline",
    stockSelectedChipPrefix = "Emiten terpilih",
    stockClearSelectionDesc = "Hapus pilihan",
    stockFetchingLivePrice = "Mengambil harga pasar .JK...",
    stockCachedPricePrefix = "Harga cache",
    stockPriceUnavailableHint = "Harga live belum tersedia — isi manual",
    exchangeIdxBadge = "IDX",
    unavailableLabel = "Tidak tersedia",
    officialProductCodeLabel = "Kode Produk Resmi",
    isinLabel = "Kode ISIN",
    providerIdLabel = "ID Provider Eksternal",
    ojkNameLabel = "Nama Registrasi OJK",
    currencyLabel = "Mata Uang",
    valuationDateLabel = "Tanggal NAB",
    directoryUpdatedPrefix = "Cache diperbarui",
    refreshDirectoryBtn = "Segarkan Direktori",
    selectedFundSummaryTitle = "Produk Terpilih & Identifikasi Terverifikasi",
    pollutedCodeWarningTitle = "Perbaikan Kode Produk Diperlukan",
    pollutedCodeWarningDesc = "Nama produk terdeteksi tersimpan di kolom Kode Produk. Konfirmasi kecocokan direktori terverifikasi agar sinkronisasi NAB berjalan benar.",
    pollutedCodeConfirmBtn = "Konfirmasi & Terapkan",
    pollutedCodeSuggestedTitle = "Kandidat Terverifikasi Direktori",
    pollutedCodeNoMatchHint = "Belum ada kandidat otomatis. Ketuk 'Petakan' untuk mencari produk di direktori.",
    pollutedCodeCardBadge = "PERLU KONFIRMASI KODE",
    codeNotSuppliedHelper = "Biarkan kosong jika tidak tersedia — ID provider terverifikasi sudah cukup untuk sinkronisasi."
)

val EnV145Copy = VeloraV145Copy(
    stockDirectoryTitle = "IDX Stock / Emiten Directory",
    stockSearchPlaceholder = "Search ticker or company (e.g. BBCA, Telkom)...",
    stockRefreshDirectoryBtn = "Refresh Issuers",
    stockDirectoryEmpty = "No matching IDX issuer found. You can still enter the ticker manually below.",
    stockDirectoryLoading = "Loading latest IDX issuer directory...",
    stockDirectoryUpdatedPrefix = "Cache updated",
    stockDirectoryBaselineHint = "Offline IDX baseline ready",
    stockSelectedChipPrefix = "Selected stock",
    stockClearSelectionDesc = "Clear selection",
    stockFetchingLivePrice = "Fetching live .JK price...",
    stockCachedPricePrefix = "Cached price",
    stockPriceUnavailableHint = "Live price unavailable — enter manually",
    exchangeIdxBadge = "IDX",
    unavailableLabel = "Unavailable",
    officialProductCodeLabel = "Official Product Code",
    isinLabel = "ISIN Code",
    providerIdLabel = "External Provider ID",
    ojkNameLabel = "OJK Registration Name",
    currencyLabel = "Currency",
    valuationDateLabel = "NAV Valuation Date",
    directoryUpdatedPrefix = "Cache updated",
    refreshDirectoryBtn = "Refresh Directory",
    selectedFundSummaryTitle = "Selected Product & Verified Identifiers",
    pollutedCodeWarningTitle = "Product Code Remediation Needed",
    pollutedCodeWarningDesc = "A fund name was stored inside the Product Code field. Confirm the verified directory match to restore automatic NAV sync.",
    pollutedCodeConfirmBtn = "Confirm Verified Match",
    pollutedCodeSuggestedTitle = "Verified Directory Match",
    pollutedCodeNoMatchHint = "No automatic candidate found yet. Tap 'Map Fund' to pick from the directory.",
    pollutedCodeCardBadge = "CONFIRM MAPPING",
    codeNotSuppliedHelper = "Leave blank if unavailable — a verified provider ID is sufficient for NAV sync."
)

fun v145Copy(language: AppLanguage): VeloraV145Copy =
    if (language == AppLanguage.ID) IdV145Copy else EnV145Copy

@Immutable
data class VeloraV146Copy(
    val switchActionButton: String,
    val switchSheetTitle: String,
    val switchSourceLabel: String,
    val availableUnitsLabel: String,
    val reservedUnitsLabel: String,
    val destinationStepTitle: String,
    val searchDestinationHint: String,
    val filterSameManager: String,
    val filterAllDirectory: String,
    val inPortfolioBadge: String,
    val navAvailableBadge: String,
    val navManualRequiredBadge: String,
    val sameManagerEmptyHint: String,
    val directoryEmptyHint: String,
    val modeUnitsLabel: String,
    val modeAmountLabel: String,
    val unitsToSwitchLabel: String,
    val nominalToSwitchLabel: String,
    val estimatedSourceNavLabel: String,
    val estimatedDestNavLabel: String,
    val switchingFeeLabel: String,
    val estimatePreviewTitle: String,
    val estRedemptionValueLabel: String,
    val estNetSwitchedLabel: String,
    val estAcquiredUnitsLabel: String,
    val estRealizedPnlLabel: String,
    val estimateDisclaimer: String,
    val summaryStepTitle: String,
    val confirmSubmitPendingBtn: String,
    val pendingSwitchesHeader: String,
    val confirmSettlementBtn: String,
    val cancelSwitchBtn: String,
    val reverseSwitchBtn: String,
    val confirmSettlementTitle: String,
    val confirmedSourceNavLabel: String,
    val confirmedDestNavLabel: String,
    val confirmedFeeLabel: String,
    val confirmedDestUnitsOverrideLabel: String,
    val sourceValuationDateBtn: String,
    val destValuationDateBtn: String,
    val settlementDateBtn: String,
    val estimatedVsConfirmedTitle: String,
    val confirmSettleActionBtn: String,
    val cancelPendingTitle: String,
    val cancelPendingMessage: String,
    val cancelPendingConfirmBtn: String,
    val reverseSwitchTitle: String,
    val reverseSwitchAllowedDesc: String,
    val reverseSwitchBlockedTitle: String,
    val reverseSwitchConfirmBtn: String,
    val checkingDependenciesMsg: String,
    val statusPendingBadge: String,
    val statusSettledBadge: String,
    val statusCancelledBadge: String,
    val statusReversedBadge: String,
    val statusReversalBadge: String,
    val linkedDestPrefix: String,
    val linkedSourcePrefix: String,
    val singleLegProtectedHint: String,
    val navMissingWarning: String,
    val exceedsAvailableError: String,
    val feeExceedsRedemptionError: String,
    val fullSwitchBadge: String
)

val IdV146Copy = VeloraV146Copy(
    switchActionButton = "Switching",
    switchSheetTitle = "Switching Reksa Dana",
    switchSourceLabel = "Reksa Dana Sumber",
    availableUnitsLabel = "Unit Tersedia",
    reservedUnitsLabel = "Tertunda (Pending)",
    destinationStepTitle = "1. Pilih Reksa Dana Tujuan",
    searchDestinationHint = "Cari produk di direktori atau portofolio...",
    filterSameManager = "Manajer Sama",
    filterAllDirectory = "Semua Direktori",
    inPortfolioBadge = "Di Portofolio",
    navAvailableBadge = "NAB Direktori",
    navManualRequiredBadge = "Isi NAB Manual",
    sameManagerEmptyHint = "Tidak ada produk lain di direktori untuk manajer ini. Ketuk 'Semua Direktori' untuk melihat produk lain.",
    directoryEmptyHint = "Produk tidak ditemukan di direktori lokal. Muat direktori saat online atau ubah kata kunci.",
    modeUnitsLabel = "Berdasarkan Unit",
    modeAmountLabel = "Berdasarkan Nominal",
    unitsToSwitchLabel = "Jumlah Unit Dialihkan",
    nominalToSwitchLabel = "Nominal Dialihkan (Rp)",
    estimatedSourceNavLabel = "Estimasi NAB Sumber (Rp)",
    estimatedDestNavLabel = "Estimasi NAB Tujuan (Rp)",
    switchingFeeLabel = "Biaya Switching (Rp)",
    estimatePreviewTitle = "Ringkasan Estimasi Switching",
    estRedemptionValueLabel = "Estimasi Pencairan Bruto",
    estNetSwitchedLabel = "Estimasi Modal Bersih Tujuan",
    estAcquiredUnitsLabel = "Estimasi Unit Tujuan Diterima",
    estRealizedPnlLabel = "Estimasi Realized P&L Sumber",
    estimateDisclaimer = "Nilai di atas bersifat ESTIMASI saat pengajuan. Posisi saldo unit dan modal resmi baru berubah setelah Anda mengonfirmasi NAB final penyelesaian.",
    summaryStepTitle = "Konfirmasi Pengajuan Switching",
    confirmSubmitPendingBtn = "Ajukan Switching (Pending)",
    pendingSwitchesHeader = "Switching Menunggu Penyelesaian (Pending)",
    confirmSettlementBtn = "Konfirmasi NAB Final",
    cancelSwitchBtn = "Batalkan",
    reverseSwitchBtn = "Balikkan Switching",
    confirmSettlementTitle = "Konfirmasi Penyelesaian Switching",
    confirmedSourceNavLabel = "NAB Final Sumber (Rp)",
    confirmedDestNavLabel = "NAB Final Tujuan (Rp)",
    confirmedFeeLabel = "Biaya Switching Final (Rp)",
    confirmedDestUnitsOverrideLabel = "Unit Tujuan Final (Opsional, kosong = hitung otomatis)",
    sourceValuationDateBtn = "Tgl Valuasi NAB Sumber",
    destValuationDateBtn = "Tgl Valuasi NAB Tujuan",
    settlementDateBtn = "Tanggal Penyelesaian",
    estimatedVsConfirmedTitle = "Perbandingan Estimasi vs Final",
    confirmSettleActionBtn = "Selesaikan & Bukukan",
    cancelPendingTitle = "Batalkan Switching Pending?",
    cancelPendingMessage = "Status kedua transaksi terhubung akan ditandai CANCELLED untuk menjaga jejak audit historis, dan unit yang tertahan pada reksa dana sumber akan dibebaskan.",
    cancelPendingConfirmBtn = "Ya, Batalkan",
    reverseSwitchTitle = "Balikkan Switching Terbukukan?",
    reverseSwitchAllowedDesc = "Pembalikan ini akan menandai kedua transaksi asli sebagai REVERSED, menambahkan catatan audit SWITCH_REVERSAL berpasangan, dan menghitung ulang saldo unit, average cost, serta realized P&L kedua reksa dana secara deterministik.",
    reverseSwitchBlockedTitle = "Pembalikan Diblokir Demi Keamanan Akuntansi",
    reverseSwitchConfirmBtn = "Balikkan Berpasangan",
    checkingDependenciesMsg = "Memeriksa ketergantungan transaksi & hak dividen...",
    statusPendingBadge = "PENDING",
    statusSettledBadge = "SETTLED",
    statusCancelledBadge = "CANCELLED",
    statusReversedBadge = "REVERSED",
    statusReversalBadge = "REVERSAL",
    linkedDestPrefix = "→ Ke",
    linkedSourcePrefix = "← Dari",
    singleLegProtectedHint = "Bagian dari switching terhubung • Kelola secara berpasangan",
    navMissingWarning = "NAB produk tujuan belum tersedia dari feed. Masukkan estimasi NAB tujuan secara manual.",
    exceedsAvailableError = "Jumlah unit melebihi unit tersedia (setelah dikurangi unit pending).",
    feeExceedsRedemptionError = "Biaya switching tidak boleh melebihi estimasi pencairan bruto.",
    fullSwitchBadge = "SWITCHING PENUH (100%)"
)

val EnV146Copy = VeloraV146Copy(
    switchActionButton = "Switch",
    switchSheetTitle = "Mutual Fund Switching",
    switchSourceLabel = "Source Mutual Fund",
    availableUnitsLabel = "Available Units",
    reservedUnitsLabel = "Pending Reserved",
    destinationStepTitle = "1. Select Destination Fund",
    searchDestinationHint = "Search directory or existing holdings...",
    filterSameManager = "Same Manager",
    filterAllDirectory = "All Directory Funds",
    inPortfolioBadge = "In Portfolio",
    navAvailableBadge = "Directory NAV",
    navManualRequiredBadge = "Enter NAV",
    sameManagerEmptyHint = "No other funds under this manager in the directory. Toggle 'All Directory Funds' to browse all eligible funds.",
    directoryEmptyHint = "No matching fund found in the local directory. Refresh directory online or refine your search.",
    modeUnitsLabel = "By Units",
    modeAmountLabel = "By Amount",
    unitsToSwitchLabel = "Units to Switch",
    nominalToSwitchLabel = "Amount to Switch (Rp)",
    estimatedSourceNavLabel = "Estimated Source NAV (Rp)",
    estimatedDestNavLabel = "Estimated Destination NAV (Rp)",
    switchingFeeLabel = "Switching Fee (Rp)",
    estimatePreviewTitle = "Estimated Switch Preview",
    estRedemptionValueLabel = "Est. Gross Redemption",
    estNetSwitchedLabel = "Est. Net Destination Basis",
    estAcquiredUnitsLabel = "Est. Destination Units",
    estRealizedPnlLabel = "Est. Source Realized P&L",
    estimateDisclaimer = "Figures shown are submission ESTIMATES only. Settled holdings, average NAV, and realized P&L update only after you confirm final settled NAVs.",
    summaryStepTitle = "Review & Submit Switch",
    confirmSubmitPendingBtn = "Submit Pending Switch",
    pendingSwitchesHeader = "Pending Mutual Fund Switches",
    confirmSettlementBtn = "Confirm Settled NAV",
    cancelSwitchBtn = "Cancel Switch",
    reverseSwitchBtn = "Reverse Switch",
    confirmSettlementTitle = "Confirm Switch Settlement",
    confirmedSourceNavLabel = "Confirmed Source NAV (Rp)",
    confirmedDestNavLabel = "Confirmed Destination NAV (Rp)",
    confirmedFeeLabel = "Confirmed Switching Fee (Rp)",
    confirmedDestUnitsOverrideLabel = "Final Destination Units (Optional, blank = auto)",
    sourceValuationDateBtn = "Source NAV Valuation Date",
    destValuationDateBtn = "Dest NAV Valuation Date",
    settlementDateBtn = "Settlement Date",
    estimatedVsConfirmedTitle = "Estimated vs Confirmed",
    confirmSettleActionBtn = "Confirm Settlement",
    cancelPendingTitle = "Cancel Pending Switch?",
    cancelPendingMessage = "Both linked switch legs will be preserved in audit history with CANCELLED status, and reserved source units will be released immediately.",
    cancelPendingConfirmBtn = "Cancel Switch",
    reverseSwitchTitle = "Reverse Settled Switch?",
    reverseSwitchAllowedDesc = "Reversing marks both original switch legs as REVERSED, creates paired SWITCH_REVERSAL audit entries, and deterministically recomputes units, average NAV, and realized P&L on both funds.",
    reverseSwitchBlockedTitle = "Reversal Blocked for Accounting Integrity",
    reverseSwitchConfirmBtn = "Reverse Pair",
    checkingDependenciesMsg = "Inspecting downstream transactions & dividend record dates...",
    statusPendingBadge = "PENDING",
    statusSettledBadge = "SETTLED",
    statusCancelledBadge = "CANCELLED",
    statusReversedBadge = "REVERSED",
    statusReversalBadge = "REVERSAL",
    linkedDestPrefix = "→ To",
    linkedSourcePrefix = "← From",
    singleLegProtectedHint = "Linked switch leg • Managed as an atomic pair",
    navMissingWarning = "Latest NAV unavailable for this destination fund. Please enter estimated destination NAV manually.",
    exceedsAvailableError = "Units exceed available units after pending reservations.",
    feeExceedsRedemptionError = "Switching fee cannot exceed gross redemption proceeds.",
    fullSwitchBadge = "FULL SWITCH (100%)"
)

fun v146Copy(language: AppLanguage): VeloraV146Copy =
    if (language == AppLanguage.ID) IdV146Copy else EnV146Copy

@Immutable
data class VeloraSyncDiagnosticsCopy(
    val expandableTitle: String,
    val emptyHint: String,
    val httpLabel: String,
    val navLabel: String,
    val valuationDateLabel: String,
    val originLabel: String
)

private val IdSyncDiagnosticsCopy = VeloraSyncDiagnosticsCopy(
    expandableTitle = "Detail Provider Sinkronisasi",
    emptyHint = "Belum ada log pemeriksaan provider. Ketuk Sinkronkan NAB untuk memeriksa seluruh sumber terverifikasi.",
    httpLabel = "HTTP",
    navLabel = "NAB",
    valuationDateLabel = "Tgl Valuasi",
    originLabel = "Sumber"
)

private val EnSyncDiagnosticsCopy = VeloraSyncDiagnosticsCopy(
    expandableTitle = "Provider Sync Breakdown",
    emptyHint = "No provider probe log recorded yet. Tap Sync NAV to inspect all verified sources.",
    httpLabel = "HTTP",
    navLabel = "NAV",
    valuationDateLabel = "Valuation Date",
    originLabel = "Origin"
)

fun veloraSyncDiagnosticsCopy(language: AppLanguage): VeloraSyncDiagnosticsCopy =
    if (language == AppLanguage.ID) IdSyncDiagnosticsCopy else EnSyncDiagnosticsCopy

fun localizedAttemptDecision(decision: ProviderAttemptDecision, language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (decision) {
            ProviderAttemptDecision.APPLIED -> "DITERAPKAN"
            ProviderAttemptDecision.SKIPPED_OUTRANKED -> "DILEWATI"
            ProviderAttemptDecision.REJECTED_STALE -> "DATA LAMA"
            ProviderAttemptDecision.REJECTED_CONFLICT -> "KONFLIK"
            ProviderAttemptDecision.REJECTED_INVALID -> "TIDAK VALID"
            ProviderAttemptDecision.UNAVAILABLE -> "TIDAK TERSEDIA"
            ProviderAttemptDecision.UNVERIFIED -> "UNVERIFIED"
        }
    } else {
        when (decision) {
            ProviderAttemptDecision.APPLIED -> "APPLIED"
            ProviderAttemptDecision.SKIPPED_OUTRANKED -> "OUTRANKED"
            ProviderAttemptDecision.REJECTED_STALE -> "STALE"
            ProviderAttemptDecision.REJECTED_CONFLICT -> "CONFLICT"
            ProviderAttemptDecision.REJECTED_INVALID -> "INVALID"
            ProviderAttemptDecision.UNAVAILABLE -> "UNAVAILABLE"
            ProviderAttemptDecision.UNVERIFIED -> "UNVERIFIED"
        }
    }



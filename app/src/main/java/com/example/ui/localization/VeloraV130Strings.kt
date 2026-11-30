package com.example.ui.localization

import androidx.compose.runtime.Immutable
import com.example.data.model.AppLanguage
import com.example.data.model.BillCategory
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
import com.example.data.model.GoalStatus
import com.example.domain.HealthGrade

@Immutable
data class VeloraV130Copy(
    // Smart Transaction Input
    val smartInputTitle: String,
    val smartInputSubtitle: String,
    val smartInputHint: String,
    val smartInputExamplesLabel: String,
    val smartInputExamples: List<String>,
    val smartInputParsedPreview: String,
    val smartInputAmbiguityTitle: String,
    val smartInputDuplicateWarning: String,
    val smartInputConfirmSave: String,
    val smartInputQuickPill: String,
    val smartInputConfidence: (Int) -> String,
    // Wealth Pulse Navigation Cards
    val wealthPulseTitle: String,
    val netWorthDashboardTitle: String,
    val netWorthDashboardSub: String,
    val weeklyRecapTitle: String,
    val weeklyRecapSub: String,
    val healthScoreTitle: String,
    val healthScoreSub: String,
    val billsTrackerTitle: String,
    val billsTrackerSub: String,
    val savingsGoalsTitle: String,
    val savingsGoalsSub: String,
    // Net Worth Dashboard
    val netWorthFormulaCaption: String,
    val grossAssetsLabel: String,
    val liabilitiesLabel: String,
    val assetMixTitle: String,
    val accountsContributionTitle: String,
    val investmentsContributionTitle: String,
    val liabilitiesBreakdownTitle: String,
    val lastValuationPrefix: String,
    val noMarketUpdateYet: String,
    val cashBanksClass: String,
    val ewalletClass: String,
    val physicalCashClass: String,
    val stocksClass: String,
    val mutualFundsClass: String,
    // Weekly Recap
    val thisWeekLabel: String,
    val lastWeekLabel: String,
    val weeklyIncomeLabel: String,
    val weeklyExpenseLabel: String,
    val weeklySurplusLabel: String,
    val topCategorySpotlight: String,
    val dailySpendingTrend: String,
    val categoryDistributionTitle: String,
    val vsPriorWeekTitle: String,
    val weeklyEmptyStateTitle: String,
    val weeklyEmptyStateDesc: String,
    val notableChangesTitle: String,
    val noPriorWeekComparison: String,
    // Financial Health Score
    val healthScoreGaugeLabel: String,
    val scoreNotReadyLabel: String,
    val activeWeightsCaption: (Int) -> String,
    val pillarActualBadge: String,
    val pillarNotApplicableBadge: String,
    val weightLabel: (Int, Int) -> String,
    val recommendedNextStepsTitle: String,
    // Bill & Subscription Tracker
    val addBillTitle: String,
    val editBillTitle: String,
    val monthlyCommitmentEstimate: String,
    val overdueFilter: String,
    val dueSoonFilter: String,
    val activeFilter: String,
    val pausedFilter: String,
    val completedFilter: String,
    val markPaidBtn: String,
    val paymentHistoryTitle: String,
    val noBillsEmptyTitle: String,
    val noBillsEmptyDesc: String,
    val billNameLabel: String,
    val billCategoryLabel: String,
    val billAmountLabel: String,
    val billDueDateLabel: String,
    val billRecurrenceLabel: String,
    val billCustomDaysLabel: String,
    val billReminderDaysLabel: String,
    val billAccountLabel: String,
    val alsoRecordExpenseToggle: String,
    val pauseAction: String,
    val resumeAction: String,
    val dueOverdueLabel: (Int) -> String,
    val dueTodayLabel: String,
    val dueInDaysLabel: (Int) -> String,
    val billRemindersSettingTitle: String,
    val billRemindersSettingSub: String,
    val notificationDeniedBanner: String,
    val enableNotificationsBtn: String,
    // Savings Goals
    val addGoalTitle: String,
    val editGoalTitle: String,
    val totalVirtualAllocated: String,
    val virtualAllocatedNote: String,
    val addContributionBtn: String,
    val contributionHistoryTitle: String,
    val noGoalsEmptyTitle: String,
    val noGoalsEmptyDesc: String,
    val goalTitleLabel: String,
    val goalCategoryLabel: String,
    val goalTargetAmountLabel: String,
    val goalInitialSavedLabel: String,
    val goalPlannedAmountLabel: String,
    val goalPlannedCadenceLabel: String,
    val goalTargetDateToggle: String,
    val estimatedCompletionPrefix: String,
    val requiredPerMonthPrefix: String,
    val paceNotEstablished: String,
    val contributeVirtualMode: String,
    val contributeLinkedTransferMode: String,
    val contributeVirtualExplain: String,
    val contributeTransferExplain: String,
    val contributionAmountLabel: String,
    val markCompletedAction: String
)

private val IdCopy = VeloraV130Copy(
    smartInputTitle = "Input Transaksi Pintar",
    smartInputSubtitle = "Ketik transaksi secara alami — otomatis dikenali secara offline",
    smartInputHint = "Contoh: Beli kopi 45rb pakai GoPay kemarin",
    smartInputExamplesLabel = "Coba cepat:",
    smartInputExamples = listOf(
        "Makan siang 55rb pakai BCA",
        "Transfer 500rb dari BCA ke GoPay",
        "Gaji masuk 8,5jt ke SeaBank hari ini",
        "Bensin motor 35rb pakai Cash kemarin"
    ),
    smartInputParsedPreview = "Pratinjau Hasil Analisis",
    smartInputAmbiguityTitle = "Perlu konfirmasi sebelum menyimpan:",
    smartInputDuplicateWarning = "Transaksi serupa sudah tercatat dalam 24 jam terakhir. Tetap simpan?",
    smartInputConfirmSave = "Simpan Transaksi",
    smartInputQuickPill = "Input Pintar",
    smartInputConfidence = { pct -> "Keyakinan parser: $pct%" },
    wealthPulseTitle = "Ringkasan & Alat Kekayaan",
    netWorthDashboardTitle = "Dasbor Kekayaan Bersih",
    netWorthDashboardSub = "Komposisi aset, investasi & liabilitas",
    weeklyRecapTitle = "Rekap Mingguan",
    weeklyRecapSub = "Ringkasan arus kas Senin–Minggu",
    healthScoreTitle = "Skor Kesehatan Finansial",
    healthScoreSub = "Evaluasi 5 indikator disiplin keuangan",
    billsTrackerTitle = "Tagihan & Langganan",
    billsTrackerSub = "Pengingat jadwal & riwayat bayar",
    savingsGoalsTitle = "Target Tabungan",
    savingsGoalsSub = "Alokasi tujuan & estimasi tercapai",
    netWorthFormulaCaption = "Total Aset Likuid + Nilai Pasar Investasi − Liabilitas",
    grossAssetsLabel = "Total Aset Kotor",
    liabilitiesLabel = "Total Liabilitas",
    assetMixTitle = "Alokasi Kelas Aset",
    accountsContributionTitle = "Kontribusi Akun Likuid",
    investmentsContributionTitle = "Kontribusi Portofolio Investasi",
    liabilitiesBreakdownTitle = "Rincian Kewajiban & Hutang",
    lastValuationPrefix = "Valuasi terakhir",
    noMarketUpdateYet = "Belum ada pembaruan harga pasar",
    cashBanksClass = "Rekening Bank",
    ewalletClass = "E-Wallet",
    physicalCashClass = "Uang Tunai",
    stocksClass = "Saham IDX",
    mutualFundsClass = "Reksa Dana",
    thisWeekLabel = "Minggu Ini",
    lastWeekLabel = "Minggu Lalu",
    weeklyIncomeLabel = "Pemasukan Mingguan",
    weeklyExpenseLabel = "Pengeluaran Mingguan",
    weeklySurplusLabel = "Arus Kas Bersih",
    topCategorySpotlight = "Kategori Terbesar Minggu Ini",
    dailySpendingTrend = "Tren Pengeluaran Harian (Sen–Min)",
    categoryDistributionTitle = "Distribusi Kategori",
    vsPriorWeekTitle = "Perbandingan vs Minggu Sebelumnya",
    weeklyEmptyStateTitle = "Belum ada arus kas di minggu ini",
    weeklyEmptyStateDesc = "Catat pemasukan atau pengeluaran pada rentang minggu ini untuk melihat tren dan sorotan kategori.",
    notableChangesTitle = "Sorotan Perubahan",
    noPriorWeekComparison = "Belum ada data minggu sebelumnya sebagai pembanding.",
    healthScoreGaugeLabel = "Skor Kesehatan",
    scoreNotReadyLabel = "Belum Tersedia",
    activeWeightsCaption = { total -> "Bobot aktif terevaluasi: $total% (otomatis dinormalisasi ke 100%)" },
    pillarActualBadge = "Data Aktual",
    pillarNotApplicableBadge = "Belum Ada Data",
    weightLabel = { nominal, eff -> "Bobot nominal $nominal% • Efektif $eff%" },
    recommendedNextStepsTitle = "Langkah Peningkatan Prioritas",
    addBillTitle = "Tambah Tagihan / Langganan",
    editBillTitle = "Ubah Tagihan",
    monthlyCommitmentEstimate = "Estimasi Komitmen Bulanan",
    overdueFilter = "Terlambat",
    dueSoonFilter = "Segera",
    activeFilter = "Aktif",
    pausedFilter = "Dijeda",
    completedFilter = "Selesai",
    markPaidBtn = "Tandai Lunas",
    paymentHistoryTitle = "Riwayat Pembayaran",
    noBillsEmptyTitle = "Belum ada tagihan atau langganan",
    noBillsEmptyDesc = "Tambahkan listrik, internet, cicilan, atau langganan rutin agar tidak pernah terlewat.",
    billNameLabel = "Nama Tagihan (mis. Listrik PLN, WiFi)",
    billCategoryLabel = "Kategori Tagihan",
    billAmountLabel = "Nominal (Rp)",
    billDueDateLabel = "Jatuh Tempo",
    billRecurrenceLabel = "Frekuensi Berulang",
    billCustomDaysLabel = "Interval Hari",
    billReminderDaysLabel = "Ingatkan Sebelum (Hari)",
    billAccountLabel = "Akun Pembayaran Default",
    alsoRecordExpenseToggle = "Sekaligus catat sebagai transaksi pengeluaran & kurangi saldo akun",
    pauseAction = "Jeda",
    resumeAction = "Aktifkan",
    dueOverdueLabel = { days -> "Terlambat $days hari" },
    dueTodayLabel = "Jatuh tempo hari ini",
    dueInDaysLabel = { days -> "Dalam $days hari" },
    billRemindersSettingTitle = "Pengingat Tagihan Pagi (Harian)",
    billRemindersSettingSub = "Periksa tagihan jatuh tempo & terlambat setiap pagi secara lokal",
    notificationDeniedBanner = "Izin notifikasi dimatikan. Pengingat tetap tampil di dalam aplikasi.",
    enableNotificationsBtn = "Aktifkan Izin",
    addGoalTitle = "Buat Target Tabungan",
    editGoalTitle = "Ubah Target Tabungan",
    totalVirtualAllocated = "Total Alokasi Target (Virtual)",
    virtualAllocatedNote = "Alokasi virtual tidak menggandakan Total Kekayaan Bersih maupun saldo rekening.",
    addContributionBtn = "Tambah Setoran",
    contributionHistoryTitle = "Riwayat Setoran",
    noGoalsEmptyTitle = "Belum ada target tabungan",
    noGoalsEmptyDesc = "Mulai buat target Dana Darurat, Gadget, Liburan, atau Pendidikan dengan estimasi tercapai.",
    goalTitleLabel = "Nama Target (mis. Dana Darurat)",
    goalCategoryLabel = "Kategori Target",
    goalTargetAmountLabel = "Nominal Target (Rp)",
    goalInitialSavedLabel = "Saldo Awal Dialokasikan (Rp)",
    goalPlannedAmountLabel = "Rencana Setoran Berkala (Rp, opsional)",
    goalPlannedCadenceLabel = "Frekuensi Rencana Setoran",
    goalTargetDateToggle = "Tetapkan Tanggal Target (1 tahun / custom)",
    estimatedCompletionPrefix = "Estimasi tercapai",
    requiredPerMonthPrefix = "Butuh per bulan",
    paceNotEstablished = "Tambahkan setoran atau rencana berkala untuk menghitung estimasi",
    contributeVirtualMode = "Alokasi Virtual (Tanpa Mutasi Saldo)",
    contributeLinkedTransferMode = "Transfer Nyata Antar Akun",
    contributeVirtualExplain = "Hanya menandai alokasi progres target; saldo bank/e-wallet tidak berubah.",
    contributeTransferExplain = "Membuat transaksi Transfer Internal antar rekening likuid secara atomik.",
    contributionAmountLabel = "Nominal Setoran (Rp)",
    markCompletedAction = "Tandai Selesai"
)

private val EnCopy = VeloraV130Copy(
    smartInputTitle = "Smart Transaction Input",
    smartInputSubtitle = "Type naturally — parsed 100% offline on your device",
    smartInputHint = "Example: Bought coffee 45k via GoPay yesterday",
    smartInputExamplesLabel = "Quick try:",
    smartInputExamples = listOf(
        "Lunch 55k via BCA",
        "Transfer 500k from BCA to GoPay",
        "Salary 8.5m into SeaBank today",
        "Fuel 35k via Cash yesterday"
    ),
    smartInputParsedPreview = "Parsed Transaction Preview",
    smartInputAmbiguityTitle = "Confirm missing details before saving:",
    smartInputDuplicateWarning = "A similar transaction was recorded in the past 24h. Save anyway?",
    smartInputConfirmSave = "Save Transaction",
    smartInputQuickPill = "Smart Input",
    smartInputConfidence = { pct -> "Parser confidence: $pct%" },
    wealthPulseTitle = "Wealth Modules & Insights",
    netWorthDashboardTitle = "Net Worth Dashboard",
    netWorthDashboardSub = "Assets, investments & liabilities breakdown",
    weeklyRecapTitle = "Weekly Recap",
    weeklyRecapSub = "Monday–Sunday cash flow digest",
    healthScoreTitle = "Financial Health Score",
    healthScoreSub = "5-pillar transparent score & guidance",
    billsTrackerTitle = "Bills & Subscriptions",
    billsTrackerSub = "Due-date tracker & payment log",
    savingsGoalsTitle = "Savings Goals",
    savingsGoalsSub = "Milestone reserves & pace ETA",
    netWorthFormulaCaption = "Liquid Assets + Investment Market Value − Liabilities",
    grossAssetsLabel = "Gross Assets",
    liabilitiesLabel = "Total Liabilities",
    assetMixTitle = "Asset Class Allocation",
    accountsContributionTitle = "Liquid Account Contributions",
    investmentsContributionTitle = "Investment Portfolio Contributions",
    liabilitiesBreakdownTitle = "Liabilities & Credit Balances",
    lastValuationPrefix = "Last market valuation",
    noMarketUpdateYet = "No market updates recorded yet",
    cashBanksClass = "Bank Accounts",
    ewalletClass = "E-Wallets",
    physicalCashClass = "Physical Cash",
    stocksClass = "IDX Stocks",
    mutualFundsClass = "Mutual Funds",
    thisWeekLabel = "This Week",
    lastWeekLabel = "Last Week",
    weeklyIncomeLabel = "Weekly Income",
    weeklyExpenseLabel = "Weekly Expense",
    weeklySurplusLabel = "Net Cash Flow",
    topCategorySpotlight = "Top Category Spotlight",
    dailySpendingTrend = "Daily Spending Trend (Mon–Sun)",
    categoryDistributionTitle = "Category Breakdown",
    vsPriorWeekTitle = "Week-over-Week Comparison",
    weeklyEmptyStateTitle = "No cash flow recorded this week",
    weeklyEmptyStateDesc = "Record income or expense transactions within this week to unlock trends and category highlights.",
    notableChangesTitle = "Notable Changes",
    noPriorWeekComparison = "No prior week records available for comparison.",
    healthScoreGaugeLabel = "Health Score",
    scoreNotReadyLabel = "Pending Data",
    activeWeightsCaption = { total -> "Active evaluated weight: $total% (auto-normalized to 100%)" },
    pillarActualBadge = "Actual Data",
    pillarNotApplicableBadge = "Not Applicable",
    weightLabel = { nominal, eff -> "Base weight $nominal% • Effective $eff%" },
    recommendedNextStepsTitle = "Priority Next Steps",
    addBillTitle = "Add Bill / Subscription",
    editBillTitle = "Edit Bill",
    monthlyCommitmentEstimate = "Est. Monthly Commitment",
    overdueFilter = "Overdue",
    dueSoonFilter = "Due Soon",
    activeFilter = "Active",
    pausedFilter = "Paused",
    completedFilter = "Completed",
    markPaidBtn = "Mark Paid",
    paymentHistoryTitle = "Payment History",
    noBillsEmptyTitle = "No recurring bills or subscriptions yet",
    noBillsEmptyDesc = "Track electricity, internet, credit cards, or subscriptions so nothing catches you off guard.",
    billNameLabel = "Bill Name (e.g. Home WiFi, PLN)",
    billCategoryLabel = "Bill Category",
    billAmountLabel = "Amount (Rp)",
    billDueDateLabel = "Next Due Date",
    billRecurrenceLabel = "Recurrence",
    billCustomDaysLabel = "Interval (Days)",
    billReminderDaysLabel = "Remind Before (Days)",
    billAccountLabel = "Default Payment Account",
    alsoRecordExpenseToggle = "Also record as Expense transaction & update account balance",
    pauseAction = "Pause",
    resumeAction = "Resume",
    dueOverdueLabel = { days -> "$days day${if (days > 1) "s" else ""} overdue" },
    dueTodayLabel = "Due today",
    dueInDaysLabel = { days -> "Due in $days day${if (days > 1) "s" else ""}" },
    billRemindersSettingTitle = "Daily Morning Bill Reminders",
    billRemindersSettingSub = "Check upcoming & overdue bills locally every morning",
    notificationDeniedBanner = "Notification permission is off. Due alerts remain visible inside the app.",
    enableNotificationsBtn = "Allow Alerts",
    addGoalTitle = "Create Savings Goal",
    editGoalTitle = "Edit Savings Goal",
    totalVirtualAllocated = "Total Virtual Reserve",
    virtualAllocatedNote = "Virtual reserves never inflate your Total Net Worth or alter real account balances.",
    addContributionBtn = "Add Contribution",
    contributionHistoryTitle = "Contribution History",
    noGoalsEmptyTitle = "No savings goals yet",
    noGoalsEmptyDesc = "Set up Emergency Fund, Gadget, Vacation, or Education targets with pace-based ETA.",
    goalTitleLabel = "Goal Title (e.g. Emergency Fund)",
    goalCategoryLabel = "Goal Category",
    goalTargetAmountLabel = "Target Amount (Rp)",
    goalInitialSavedLabel = "Initial Virtual Allocation (Rp)",
    goalPlannedAmountLabel = "Planned Periodic Contribution (Rp, optional)",
    goalPlannedCadenceLabel = "Contribution Cadence",
    goalTargetDateToggle = "Set target deadline (+6 months / custom)",
    estimatedCompletionPrefix = "Estimated completion",
    requiredPerMonthPrefix = "Needed per month",
    paceNotEstablished = "Add a contribution or planned cadence to estimate completion",
    contributeVirtualMode = "Virtual Allocation (No Balance Change)",
    contributeLinkedTransferMode = "Real Internal Account Transfer",
    contributeVirtualExplain = "Tracks progress virtually without altering your liquid account balances.",
    contributeTransferExplain = "Creates a real Internal Transfer between two liquid accounts atomically.",
    contributionAmountLabel = "Contribution Amount (Rp)",
    markCompletedAction = "Mark Completed"
)

fun v130Copy(language: AppLanguage): VeloraV130Copy =
    if (language == AppLanguage.ID) IdCopy else EnCopy

fun BillCategory.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            BillCategory.ELECTRICITY -> "Listrik"
            BillCategory.INTERNET -> "Internet / WiFi"
            BillCategory.WATER -> "Air / PDAM"
            BillCategory.PHONE -> "Pulsa / Pascabayar"
            BillCategory.SUBSCRIPTION -> "Langganan Digital"
            BillCategory.CREDIT_CARD -> "Kartu Kredit"
            BillCategory.PAYLATER -> "PayLater"
            BillCategory.OTHER -> "Lainnya"
        }
    } else {
        when (this) {
            BillCategory.ELECTRICITY -> "Electricity"
            BillCategory.INTERNET -> "Internet / WiFi"
            BillCategory.WATER -> "Water Utility"
            BillCategory.PHONE -> "Mobile Plan"
            BillCategory.SUBSCRIPTION -> "Subscription"
            BillCategory.CREDIT_CARD -> "Credit Card"
            BillCategory.PAYLATER -> "PayLater"
            BillCategory.OTHER -> "Other"
        }
    }

fun BillRecurrence.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            BillRecurrence.DAILY -> "Harian"
            BillRecurrence.WEEKLY -> "Mingguan"
            BillRecurrence.MONTHLY -> "Bulanan"
            BillRecurrence.YEARLY -> "Tahunan"
            BillRecurrence.CUSTOM_DAYS -> "Kustom (Hari)"
        }
    } else {
        when (this) {
            BillRecurrence.DAILY -> "Daily"
            BillRecurrence.WEEKLY -> "Weekly"
            BillRecurrence.MONTHLY -> "Monthly"
            BillRecurrence.YEARLY -> "Yearly"
            BillRecurrence.CUSTOM_DAYS -> "Custom Days"
        }
    }

fun BillStatus.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            BillStatus.ACTIVE -> "Aktif"
            BillStatus.PAUSED -> "Dijeda"
            BillStatus.COMPLETED -> "Selesai"
        }
    } else {
        when (this) {
            BillStatus.ACTIVE -> "Active"
            BillStatus.PAUSED -> "Paused"
            BillStatus.COMPLETED -> "Completed"
        }
    }

fun GoalCategory.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            GoalCategory.EMERGENCY_FUND -> "Dana Darurat"
            GoalCategory.LAPTOP -> "Perangkat / Gadget"
            GoalCategory.VACATION -> "Liburan"
            GoalCategory.EDUCATION -> "Pendidikan"
            GoalCategory.PERSONAL -> "Pribadi"
            GoalCategory.CUSTOM -> "Kustom"
        }
    } else {
        when (this) {
            GoalCategory.EMERGENCY_FUND -> "Emergency Fund"
            GoalCategory.LAPTOP -> "Laptop / Gear"
            GoalCategory.VACATION -> "Vacation"
            GoalCategory.EDUCATION -> "Education"
            GoalCategory.PERSONAL -> "Personal"
            GoalCategory.CUSTOM -> "Custom"
        }
    }

fun GoalStatus.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            GoalStatus.ACTIVE -> "Aktif"
            GoalStatus.PAUSED -> "Dijeda"
            GoalStatus.COMPLETED -> "Tercapai"
        }
    } else {
        when (this) {
            GoalStatus.ACTIVE -> "Active"
            GoalStatus.PAUSED -> "Paused"
            GoalStatus.COMPLETED -> "Completed"
        }
    }

fun ContributionCadence.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            ContributionCadence.NONE -> "Fleksibel"
            ContributionCadence.WEEKLY -> "Mingguan"
            ContributionCadence.MONTHLY -> "Bulanan"
        }
    } else {
        when (this) {
            ContributionCadence.NONE -> "Flexible"
            ContributionCadence.WEEKLY -> "Weekly"
            ContributionCadence.MONTHLY -> "Monthly"
        }
    }

fun HealthGrade.localizedLabel(language: AppLanguage): String =
    if (language == AppLanguage.ID) {
        when (this) {
            HealthGrade.EXCELLENT -> "Sangat Sehat"
            HealthGrade.GOOD -> "Sehat"
            HealthGrade.FAIR -> "Cukup Baik"
            HealthGrade.NEEDS_ATTENTION -> "Perlu Perhatian"
            HealthGrade.INSUFFICIENT_DATA -> "Data Belum Cukup"
        }
    } else {
        when (this) {
            HealthGrade.EXCELLENT -> "Excellent"
            HealthGrade.GOOD -> "Good"
            HealthGrade.FAIR -> "Fair"
            HealthGrade.NEEDS_ATTENTION -> "Needs Attention"
            HealthGrade.INSUFFICIENT_DATA -> "Pending Data"
        }
    }

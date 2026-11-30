package com.example.ui.localization

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryGroup
import com.example.data.model.InvestmentAction
import com.example.data.model.MutualFundType
import com.example.data.model.TransactionType
import java.util.Locale

@Immutable
interface VeloraStrings {
    val tagline: String
    // Navigation
    val navHome: String
    val navTransactions: String
    val navInvestments: String
    val navAnalytics: String
    val navSettings: String
    // Accessibility / Common
    val back: String
    val close: String
    val save: String
    val cancel: String
    val delete: String
    val edit: String
    val saving: String
    val all: String
    val lockAppDesc: String
    val addTransactionDesc: String
    val investmentsDesc: String
    val goDesc: String
    val sortDesc: String
    val clearDesc: String
    val syncPricesDesc: String
    val deleteAccountDesc: String
    val lockIconDesc: String
    val biometricsDesc: String
    val backspaceDesc: String
    val veloraLogoDesc: String
    // Dashboard / Home
    val totalNetWorth: String
    val availableMoney: String
    val totalLiabilities: String
    val accounts: String
    val investmentPortfolio: String
    val totalInvestmentValue: String
    val profitLossLabel: String
    val stocksShort: String
    val mutualFundsShort: String
    val monthlyCashFlow: String
    val income: String
    val expense: String
    val surplusLabel: String
    val savingsRateLabel: String
    val recentTransactions: String
    val seeAll: String
    val hideBalance: String
    val showBalance: String
    val noTransactionsYet: String
    val debtLabel: String
    val balanceLabel: String
    val accountFallback: String
    // Speed Dial
    val financialActionsTitle: String
    val actionAddIncome: String
    val actionAddIncomeSub: String
    val actionAddExpense: String
    val actionAddExpenseSub: String
    val actionTransfer: String
    val actionTransferSub: String
    val actionPayDebt: String
    val actionPayDebtSub: String
    val actionBuyInvestment: String
    val actionBuyInvestmentSub: String
    val actionSellInvestment: String
    val actionSellInvestmentSub: String
    // Security / PIN
    val enterPin: String
    val createPin: String
    val createNewPinTitle: String
    val confirmPinTitle: String
    val pinMismatch: String
    val pinIncorrect: String
    val skipForNow: String
    // Transactions Screen & Detail
    val searchTransactions: String
    val filterTransfer: String
    val filterPayDebt: String
    val filterInvestments: String
    val noMatchingTransactions: String
    val deleteTransactionTitle: String
    val deleteTransactionConfirm: (String) -> String
    val nominalLabel: String
    val typeLabel: String
    val sourceAccountLabel: String
    val destinationAccountLabel: String
    val categoryLabel: String
    val dateLabel: String
    val notesLabel: String
    // Investments Screen
    val tabOverview: String
    val tabStocks: String
    val tabFunds: String
    val tabLedger: String
    val totalPortfolioHeader: String
    val syncActive: String
    val manualMode: String
    val cashInvestedCapital: String
    val totalReturn: String
    val unrealizedPl: String
    val realizedAndStockDividends: String
    val stockPortfolioSummary: String
    val investedCapital: String
    val currentMarketValue: String
    val stockDividends: String
    val realizedPl: String
    val totalPl: String
    val mutualFundPortfolioSummary: String
    val totalUnitsOwned: String
    val reinvestedDistributions: String
    val unitSuffix: String
    val exportStockPortfolio: String
    val exportFundPortfolio: String
    val emptyStocksHint: String
    val emptyFundsHint: String
    val filterAll: String
    val filterDividends: String
    val emptyLedgerHint: String
    val totalLotsLabel: String
    val sharesCount: (Int) -> String
    val marketValueLabel: String
    val avgBuyLabel: String
    val latestPriceLabel: String
    val cashDividendPrefix: String
    val tapForDetail: String
    val totalUnitsLabel: String
    val avgBuyNavLabel: String
    val latestNavLabel: String
    val dividendReinvestPrefix: String
    val tapForDividend: String
    val updatePriceTitle: (String) -> String
    val enterLatestSharePrice: String
    val latestPriceInputLabel: String
    val updateNavTitle: (String) -> String
    val enterLatestNav: String
    val navPerUnitLabel: String
    val exportSuccessToast: String
    val exportErrorToast: (String) -> String
    // Investment Detail & Dividend Dialogs
    val priceButtonLabel: String
    val navButtonLabel: String
    val cashCapitalLabel: String
    val ownershipLabel: String
    val avgBuyShort: String
    val dividendsReceived: String
    val dividendReinvestedUnits: String
    val totalReturnIncReinvest: String
    val buyShort: String
    val sellShort: String
    val recordDividend: String
    val stockHistoryTitle: (String) -> String
    val emptyStockHistory: String
    val latestPricePerShareLabel: String
    val fundDistributionHistoryTitle: String
    val emptyFundDistributionHistory: String
    val allFundHistoryTitle: (String) -> String
    val latestNavPerUnitLabel: String
    val invalidNavPositiveError: String
    val fundDividendDialogTitle: String
    val fundDividendInfoBanner: String
    val fundDividendAmountLabel: String
    val fundDividendNavLabel: String
    val distributionDateLabel: (String) -> String
    val estimatedAdditionalUnits: (String) -> String
    val notesOptional: String
    val dividendAmountPositiveError: String
    val distributionNavPositiveError: String
    val failedRecordDistributionError: String
    val saveDividend: String
    val stockDividendDialogTitle: (String) -> String
    val dividendPerShareLabel: String
    val eligibleSharesLabel: String
    val totalDividendOverrideLabel: String
    val selectReceivingAccount: String
    val intoCashBankAccount: String
    val paymentDateLabel: (String) -> String
    val selectDividendAccountError: String
    val eligibleSharesPositiveError: String
    val enterDividendPerShareOrTotalError: String
    val failedRecordStockDividendError: String
    val feePrefix: String
    val editTxDesc: String
    val deleteTxDesc: String
    val editInvestmentTxTitle: (String) -> String
    val distributionAmountLabel: String
    val navPerUnitIdrLabel: String
    val lotsCountLabel: String
    val unitsCountLabel: String
    val pricePerShareIdrLabel: String
    val transactionFeeIdrLabel: String
    val notesSimpleLabel: String
    val invalidAmountAndNavError: String
    val invalidLotsAndPriceError: String
    val invalidUnitsAndNavError: String
    val failedUpdateTxError: String
    val deleteInvestmentTxTitle: String
    val deleteInvestmentTxConfirm: (String, String) -> String
    // Transaction Dialogs
    val incomeDialogTitle: String
    val incomeSourceLabel: String
    val amountIdrLabel: String
    val selectDestinationAccount: String
    val depositToAccountLabel: String
    val selectCategory: String
    val expenseDialogTitle: String
    val expenseNameLabel: String
    val selectSourceAccount: String
    val paidUsingLabel: String
    val creditCardLiabilityType: String
    val transferDialogTitle: String
    val transferDefaultTitle: String
    val transferInfoNote: String
    val transferAmountLabel: String
    val selectSourcePlaceholder: String
    val fromAccountLabel: String
    val selectDestPlaceholder: String
    val toAccountLabel: String
    val sameAccountError: String
    val transferConfirm: String
    val payDebtDialogTitle: String
    val payDebtDefaultTitle: String
    val noLiabilityAccountWarning: String
    val payDebtInfoNote: String
    val paymentAmountLabel: String
    val selectBankCashPlaceholder: String
    val payFromLabel: String
    val selectDebtAccountPlaceholder: String
    val liabilityPaidLabel: String
    val debtAmountPrefix: String
    val payConfirm: String
    val buyInvestmentDialogTitle: String
    val tickerHintLabel: String
    val companyNameHintLabel: String
    val lotsHintLabel: String
    val brokerFeeLabel: String
    val totalCashRequired: String
    val fundNameLabel: String
    val fundManagerLabel: String
    val fundTypeLabel: String
    val unitsInputHintLabel: String
    val navInputHintLabel: String
    val fundBuyFeeLabel: String
    val noCashBankAccountError: String
    val fundingSourceLabel: String
    val selectFundingSourceError: String
    val tickerRequiredError: String
    val lotsPositiveError: String
    val sharePricePositiveError: String
    val failedBuyStockError: String
    val fundNameRequiredError: String
    val unitsPositiveError: String
    val navPositiveError: String
    val failedBuyFundError: String
    val sellInvestmentDialogTitle: String
    val noStockToSell: String
    val selectStockLabel: String
    val stockLabel: String
    val lotsToSellLabel: (Int) -> String
    val sellingPricePerShareLabel: String
    val sellingFeeLabel: String
    val estimatedCashReceived: String
    val estimatedRealizedPl: String
    val noFundToSell: String
    val selectFundLabel: String
    val mutualFundLabel: String
    val unitsToSellLabel: (String) -> String
    val sellingNavPerUnitLabel: String
    val fundSellFeeLabel: String
    val selectTargetCashPlaceholder: String
    val proceedsToAccountLabel: String
    val selectProceedsAccountError: String
    val selectStockFirstError: String
    val lotsSellPositiveError: String
    val lotsExceedHoldingError: (Int) -> String
    val sellingPricePositiveError: String
    val failedSellStockError: String
    val selectFundFirstError: String
    val unitsSellPositiveError: String
    val unitsExceedHoldingError: String
    val sellingNavPositiveError: String
    val failedSellFundError: String
    // Charts & Analytics
    val allocationEmptyText: String
    val totalLabel: String
    val perfEmptyText: String
    val perfLimitedHistoryNote: String
    val expenseChartEmpty: String
    val monthlyBarEmpty: String
    val netWorthChartEmpty: String
    val expenseBreakdown: String
    val incomeVsExpense: String
    val netWorthGrowth: String
    val budgetsTitle: String
    val setBudget: String
    val emptyBudgetsHint: String
    val spentLabel: String
    val limitLabel: String
    val budgetExceededMsg: (String) -> String
    val financialInsights: String
    val setMonthlyBudgetTitle: String
    val setMonthlyBudgetDesc: (String) -> String
    val budgetLimitInputLabel: String
    val budgetLimitPlaceholder: String
    // Settings Screen
    val appearanceAndLanguage: String
    val displayTheme: String
    val darkMode: String
    val lightMode: String
    val languageTitle: String
    val appSecurity: String
    val sixDigitPinLabel: String
    val pinActiveDesc: String
    val pinInactiveDesc: String
    val disablePinBtn: String
    val createPinBtn: String
    val backupRestoreTitle: String
    val backupRestoreDesc: String
    val createBackupBtn: String
    val restoreBackupBtn: String
    val marketSyncTitle: String
    val marketSyncActiveDesc: String
    val marketSyncManualDesc: String
    val neverSynced: String
    val statusPrefix: String
    val syncNowBtn: String
    val reportsExportTitle: String
    val exportPdfTitle: String
    val exportPdfSub: String
    val exportExcelTitle: String
    val exportExcelSub: String
    val exportCsvTitle: String
    val exportCsvSub: String
    val allTimePeriod: String
    val manageAccountsTitle: String
    val addAccountBtn: String
    val accountBalancePrefix: String
    val appVersionLabel: String
    val privacyGuarantee: String
    val createBackupPassphraseDesc: String
    val backupPassphraseLabel: String
    val confirmPassphraseLabel: String
    val passphraseMinLenError: String
    val passphraseMismatchError: String
    val exportBtn: String
    val restoreWarning: String
    val restoreBtn: String
    val backupSuccessToast: String
    val backupSaveErrorToast: (String) -> String
    val fileReadErrorToast: (String) -> String
    val addAccountTitle: String
    val quickPresetsLabel: String
    val accountNameInputLabel: String
    val initialDebtLabel: String
    val initialBalanceLabel: String
    val deleteAccountTitle: String
    val deleteAccountConfirm: (String) -> String
    val confirmDeleteBtn: String
    val creditCardPresetLabel: String
    // Custom Investment Logos (v1.1.2)
    val investmentLogoDesc: (String) -> String
    val investmentLogoManageTitle: (String) -> String
    val investmentLogoAdd: String
    val investmentLogoChange: String
    val investmentLogoRemove: String
    val investmentLogoChooseFromGallery: String
    val investmentLogoUploadDesc: String
    val investmentLogoSavedToast: String
    val investmentLogoRemovedToast: String
    val investmentLogoInvalidError: String
    val investmentLogoSaveError: String
    val investmentLogoRemoveError: String
}

object VeloraIdStrings : VeloraStrings {
    override val tagline = "Manajemen Keuangan Pribadi Eksklusif"
    override val navHome = "Beranda"
    override val navTransactions = "Riwayat"
    override val navInvestments = "Investasi"
    override val navAnalytics = "Analisis"
    override val navSettings = "Pengaturan"
    override val back = "Kembali"
    override val close = "Tutup"
    override val save = "Simpan"
    override val cancel = "Batal"
    override val delete = "Hapus"
    override val edit = "Ubah"
    override val saving = "Menyimpan..."
    override val all = "Semua"
    override val lockAppDesc = "Kunci Aplikasi"
    override val addTransactionDesc = "Tambah Transaksi"
    override val investmentsDesc = "Investasi"
    override val goDesc = "Buka"
    override val sortDesc = "Urutkan"
    override val clearDesc = "Hapus Pencarian"
    override val syncPricesDesc = "Sinkronkan Harga"
    override val deleteAccountDesc = "Hapus Akun"
    override val lockIconDesc = "Ikon Kunci"
    override val biometricsDesc = "Biometrik"
    override val backspaceDesc = "Hapus Digit"
    override val veloraLogoDesc = "Logo VELORA"
    override val totalNetWorth = "TOTAL KEKAYAAN BERSIH"
    override val availableMoney = "Uang Kas & Likuid"
    override val totalLiabilities = "Total Liabilitas & Hutang"
    override val accounts = "Daftar Akun"
    override val investmentPortfolio = "Portofolio Investasi"
    override val totalInvestmentValue = "Total Nilai Investasi"
    override val profitLossLabel = "Keuntungan / Kerugian"
    override val stocksShort = "Saham"
    override val mutualFundsShort = "Reksa Dana"
    override val monthlyCashFlow = "Arus Kas Bulan Ini"
    override val income = "Pemasukan"
    override val expense = "Pengeluaran"
    override val surplusLabel = "Surplus"
    override val savingsRateLabel = "Rasio Tabungan"
    override val recentTransactions = "Transaksi Terkini"
    override val seeAll = "Lihat Semua"
    override val hideBalance = "Sembunyikan Saldo"
    override val showBalance = "Tampilkan Saldo"
    override val noTransactionsYet = "Belum ada transaksi tercatat"
    override val debtLabel = "Hutang"
    override val balanceLabel = "Saldo"
    override val accountFallback = "Akun"
    override val financialActionsTitle = "Aksi Finansial"
    override val actionAddIncome = "Catat Pemasukan"
    override val actionAddIncomeSub = "Gaji, freelance, hasil usaha, hadiah"
    override val actionAddExpense = "Catat Pengeluaran"
    override val actionAddExpenseSub = "Makan, belanja, tagihan (Kas / Kartu Kredit)"
    override val actionTransfer = "Transfer Antar Akun"
    override val actionTransferSub = "Pindah saldo antar rekening & e-wallet"
    override val actionPayDebt = "Bayar Hutang / Tagihan"
    override val actionPayDebtSub = "Bayar tagihan kartu kredit atau PayLater"
    override val actionBuyInvestment = "Beli Investasi"
    override val actionBuyInvestmentSub = "Beli saham IDX atau reksa dana APERD"
    override val actionSellInvestment = "Jual Investasi"
    override val actionSellInvestmentSub = "Jual kepemilikan saham / reksa dana"
    override val enterPin = "Masukkan 6-Digit PIN Anda"
    override val createPin = "Buat 6-Digit PIN Keamanan"
    override val createNewPinTitle = "Buat 6-Digit PIN Baru"
    override val confirmPinTitle = "Konfirmasi PIN Anda"
    override val pinMismatch = "PIN tidak cocok. Silakan coba lagi."
    override val pinIncorrect = "PIN salah. Silakan coba lagi."
    override val skipForNow = "Lewati untuk sekarang"
    override val searchTransactions = "Cari transaksi..."
    override val filterTransfer = "Transfer"
    override val filterPayDebt = "Bayar Hutang"
    override val filterInvestments = "Investasi"
    override val noMatchingTransactions = "Tidak ada transaksi yang cocok"
    override val deleteTransactionTitle = "Hapus Transaksi?"
    override val deleteTransactionConfirm: (String) -> String = { title ->
        "Apakah Anda yakin ingin menghapus transaksi '$title'? Saldo akun akan dihitung ulang secara otomatis."
    }
    override val nominalLabel = "Nominal"
    override val typeLabel = "Tipe"
    override val sourceAccountLabel = "Akun Sumber"
    override val destinationAccountLabel = "Akun Tujuan"
    override val categoryLabel = "Kategori"
    override val dateLabel = "Tanggal"
    override val notesLabel = "Catatan"
    override val tabOverview = "Ringkasan"
    override val tabStocks = "Saham"
    override val tabFunds = "Reksa Dana"
    override val tabLedger = "Buku"
    override val totalPortfolioHeader = "TOTAL PORTOFOLIO INVESTASI"
    override val syncActive = "Sync Aktif"
    override val manualMode = "Mode Manual"
    override val cashInvestedCapital = "Modal Investasi Tunai"
    override val totalReturn = "Total Return"
    override val unrealizedPl = "Unrealized P&L"
    override val realizedAndStockDividends = "Realized + Dividen Saham"
    override val stockPortfolioSummary = "Ringkasan Portofolio Saham"
    override val investedCapital = "Modal Diinvestasikan"
    override val currentMarketValue = "Nilai Pasar Saat Ini"
    override val stockDividends = "Dividen Saham"
    override val realizedPl = "Realized P&L"
    override val totalPl = "Total P&L"
    override val mutualFundPortfolioSummary = "Ringkasan Portofolio Reksa Dana"
    override val totalUnitsOwned = "Total Unit Dimiliki"
    override val reinvestedDistributions = "Distribusi Reinvestasi"
    override val unitSuffix = "Unit"
    override val exportStockPortfolio = "Ekspor Portofolio Saham"
    override val exportFundPortfolio = "Ekspor Portofolio Reksa Dana"
    override val emptyStocksHint = "Belum ada kepemilikan saham. Ketuk '+' untuk membeli saham."
    override val emptyFundsHint = "Belum ada kepemilikan reksa dana. Ketuk '+' untuk membeli reksa dana."
    override val filterAll = "Semua"
    override val filterDividends = "Dividen"
    override val emptyLedgerHint = "Buku transaksi investasi masih kosong"
    override val totalLotsLabel = "Total Lot"
    override val sharesCount: (Int) -> String = { shares -> "$shares Lembar" }
    override val marketValueLabel = "Nilai Pasar"
    override val avgBuyLabel = "Rata-rata Beli (Avg)"
    override val latestPriceLabel = "Harga Terkini"
    override val cashDividendPrefix = "Dividen Kas"
    override val tapForDetail = "Unrealized P&L • Ketuk untuk detail"
    override val totalUnitsLabel = "Total Unit"
    override val avgBuyNavLabel = "Avg NAB Beli"
    override val latestNavLabel = "NAB Terkini"
    override val dividendReinvestPrefix = "Reinvestasi Dividen"
    override val tapForDividend = "Unrealized P&L • Ketuk untuk Dividen"
    override val updatePriceTitle: (String) -> String = { ticker -> "Perbarui Harga $ticker" }
    override val enterLatestSharePrice = "Masukkan harga pasar terkini per lembar:"
    override val latestPriceInputLabel = "Harga Terkini (Rp)"
    override val updateNavTitle: (String) -> String = { name -> "Perbarui NAB $name" }
    override val enterLatestNav = "Masukkan NAB per unit terkini:"
    override val navPerUnitLabel = "NAB per Unit (Rp)"
    override val exportSuccessToast = "Laporan portofolio berhasil diekspor"
    override val exportErrorToast: (String) -> String = { err -> "Gagal mengekspor laporan: $err" }
    override val priceButtonLabel = "Harga"
    override val navButtonLabel = "NAB"
    override val cashCapitalLabel = "Modal Tunai"
    override val ownershipLabel = "Kepemilikan"
    override val avgBuyShort = "Avg Beli"
    override val dividendsReceived = "Dividen Diterima"
    override val dividendReinvestedUnits = "Unit Reinvestasi Dividen"
    override val totalReturnIncReinvest = "Total Return (Termasuk Unit Reinvestasi)"
    override val buyShort = "Beli"
    override val sellShort = "Jual"
    override val recordDividend = "Catat Dividen"
    override val stockHistoryTitle: (String) -> String = { ticker -> "Riwayat Transaksi & Dividen $ticker" }
    override val emptyStockHistory = "Belum ada riwayat transaksi untuk saham ini."
    override val latestPricePerShareLabel = "Harga Terkini per Lembar (Rp)"
    override val fundDistributionHistoryTitle = "Riwayat Distribusi Dividen (Reinvestasi Unit)"
    override val emptyFundDistributionHistory = "Belum ada distribusi dividen yang dicatat. Gunakan tombol 'Catat Dividen' untuk merekam reinvestasi unit."
    override val allFundHistoryTitle: (String) -> String = { name -> "Seluruh Riwayat Transaksi $name" }
    override val latestNavPerUnitLabel = "NAB Terkini per Unit (Rp)"
    override val invalidNavPositiveError = "NAB harus berupa angka lebih dari 0."
    override val fundDividendDialogTitle = "Catat Dividen Reksa Dana"
    override val fundDividendInfoBanner = "Dividen otomatis direinvestasikan sebagai unit tambahan. Saldo bank/kas/e-wallet tidak berubah dan tidak dicatat sebagai pemasukan tunai."
    override val fundDividendAmountLabel = "Nominal Dividen (IDR, mis. 508,36)"
    override val fundDividendNavLabel = "NAB per Unit saat Distribusi (IDR, mis. 1997,73)"
    override val distributionDateLabel: (String) -> String = { date -> "Tanggal Distribusi: $date" }
    override val estimatedAdditionalUnits: (String) -> String = { units -> "Estimasi Unit Tambahan: +$units Unit" }
    override val notesOptional = "Catatan (Opsional)"
    override val dividendAmountPositiveError = "Nominal dividen harus lebih dari 0."
    override val distributionNavPositiveError = "NAB saat distribusi harus lebih dari 0."
    override val failedRecordDistributionError = "Gagal mencatat distribusi dividen."
    override val saveDividend = "Simpan Dividen"
    override val stockDividendDialogTitle: (String) -> String = { ticker -> "Catat Dividen Kas $ticker" }
    override val dividendPerShareLabel = "Dividen per Lembar (Rp)"
    override val eligibleSharesLabel = "Jumlah Lembar Berhak"
    override val totalDividendOverrideLabel = "Atau Total Dividen Diterima (Rp, opsional)"
    override val selectReceivingAccount = "Pilih Akun Penerima"
    override val intoCashBankAccount = "Masuk ke Akun Kas/Bank"
    override val paymentDateLabel: (String) -> String = { date -> "Tanggal Pembayaran: $date" }
    override val selectDividendAccountError = "Pilih akun kas/bank penerima dividen."
    override val eligibleSharesPositiveError = "Jumlah lembar berhak harus lebih dari 0."
    override val enterDividendPerShareOrTotalError = "Masukkan dividen per lembar atau total dividen diterima."
    override val failedRecordStockDividendError = "Gagal mencatat dividen saham."
    override val feePrefix = "Fee"
    override val editTxDesc = "Edit Transaksi"
    override val deleteTxDesc = "Hapus Transaksi"
    override val editInvestmentTxTitle: (String) -> String = { name -> "Ubah Transaksi $name" }
    override val distributionAmountLabel = "Nominal Distribusi (IDR)"
    override val navPerUnitIdrLabel = "NAB per Unit (IDR)"
    override val lotsCountLabel = "Jumlah Lot"
    override val unitsCountLabel = "Jumlah Unit"
    override val pricePerShareIdrLabel = "Harga per Lembar (IDR)"
    override val transactionFeeIdrLabel = "Biaya Transaksi / Fee (IDR)"
    override val notesSimpleLabel = "Catatan"
    override val invalidAmountAndNavError = "Nominal dan NAB harus lebih dari 0."
    override val invalidLotsAndPriceError = "Jumlah lot dan harga harus lebih dari 0."
    override val invalidUnitsAndNavError = "Jumlah unit dan NAB harus lebih dari 0."
    override val failedUpdateTxError = "Gagal memperbarui transaksi."
    override val deleteInvestmentTxTitle = "Hapus Transaksi Investasi?"
    override val deleteInvestmentTxConfirm: (String, String) -> String = { name, action ->
        "Menghapus '$name' ($action) akan menghitung ulang posisi unit/lot, average cost, P&L, dan saldo rekening terkait secara atomik."
    }
    override val incomeDialogTitle = "Catat Pemasukan"
    override val incomeSourceLabel = "Sumber Pemasukan (Gaji, Freelance, dll)"
    override val amountIdrLabel = "Nominal (Rp)"
    override val selectDestinationAccount = "Pilih Akun Tujuan"
    override val depositToAccountLabel = "Masuk ke Akun"
    override val selectCategory = "Pilih Kategori"
    override val expenseDialogTitle = "Catat Pengeluaran"
    override val expenseNameLabel = "Nama Pengeluaran (Makan, Belanja, dll)"
    override val selectSourceAccount = "Pilih Akun Sumber"
    override val paidUsingLabel = "Dibayar Menggunakan"
    override val creditCardLiabilityType = "Hutang / Kartu Kredit"
    override val transferDialogTitle = "Transfer Antar Akun"
    override val transferDefaultTitle = "Transfer Internal"
    override val transferInfoNote = "Transfer internal memindahkan saldo tanpa mengubah Total Net Worth dan tidak dihitung sebagai pengeluaran."
    override val transferAmountLabel = "Nominal Transfer (Rp)"
    override val selectSourcePlaceholder = "Pilih Sumber"
    override val fromAccountLabel = "Dari Akun (Sumber)"
    override val selectDestPlaceholder = "Pilih Tujuan"
    override val toAccountLabel = "Ke Akun (Tujuan)"
    override val sameAccountError = "Akun sumber dan tujuan tidak boleh sama!"
    override val transferConfirm = "Transfer"
    override val payDebtDialogTitle = "Bayar Hutang / Tagihan"
    override val payDebtDefaultTitle = "Bayar Tagihan / Hutang"
    override val noLiabilityAccountWarning = "Anda belum memiliki akun Liabilitas (Kartu Kredit / PayLater). Tambahkan terlebih dahulu di menu Pengaturan."
    override val payDebtInfoNote = "Pembayaran hutang mengurangi saldo kas dan mengurangi hutang. Tidak dihitung sebagai pengeluaran tambahan."
    override val paymentAmountLabel = "Nominal Pembayaran (Rp)"
    override val selectBankCashPlaceholder = "Pilih Rekening Bank / Kas"
    override val payFromLabel = "Bayar Dari (Sumber Kas)"
    override val selectDebtAccountPlaceholder = "Pilih Akun Hutang"
    override val liabilityPaidLabel = "Tagihan / Hutang yang Dibayar"
    override val debtAmountPrefix = "Hutang"
    override val payConfirm = "Bayar"
    override val buyInvestmentDialogTitle = "Beli Investasi"
    override val tickerHintLabel = "Kode Saham (Ticker mis. BBCA)"
    override val companyNameHintLabel = "Nama Perusahaan (mis. Bank Central Asia)"
    override val lotsHintLabel = "Jumlah Lot (1 lot = 100 lembar)"
    override val brokerFeeLabel = "Biaya Beli / Fee Broker (Rp)"
    override val totalCashRequired = "Total Kas Dibutuhkan"
    override val fundNameLabel = "Nama Reksa Dana"
    override val fundManagerLabel = "Manajer Investasi"
    override val fundTypeLabel = "Tipe Reksa Dana"
    override val unitsInputHintLabel = "Jumlah Unit (contoh: 100 atau 100,5)"
    override val navInputHintLabel = "NAB per Unit (Rp, contoh: 1997,73)"
    override val fundBuyFeeLabel = "Biaya Pembelian (Rp)"
    override val noCashBankAccountError = "Belum ada akun kas/bank"
    override val fundingSourceLabel = "Sumber Dana"
    override val selectFundingSourceError = "Pilih akun sumber dana kas/bank terlebih dahulu."
    override val tickerRequiredError = "Kode saham (ticker) wajib diisi."
    override val lotsPositiveError = "Jumlah lot harus lebih dari 0."
    override val sharePricePositiveError = "Harga per lembar harus lebih dari 0."
    override val failedBuyStockError = "Gagal menyimpan pembelian saham."
    override val fundNameRequiredError = "Nama reksa dana wajib diisi."
    override val unitsPositiveError = "Jumlah unit harus berupa angka lebih dari 0."
    override val navPositiveError = "NAB per unit harus lebih dari 0."
    override val failedBuyFundError = "Gagal menyimpan pembelian reksa dana."
    override val sellInvestmentDialogTitle = "Jual Investasi"
    override val noStockToSell = "Anda belum memiliki saham untuk dijual."
    override val selectStockLabel = "Pilih Saham"
    override val stockLabel = "Saham"
    override val lotsToSellLabel: (Int) -> String = { max -> "Jumlah Lot Dijual (Maks: $max)" }
    override val sellingPricePerShareLabel = "Harga Jual per Lembar (Rp)"
    override val sellingFeeLabel = "Biaya Jual / Fee (Rp)"
    override val estimatedCashReceived = "Estimasi Kas Diterima"
    override val estimatedRealizedPl = "Estimasi Realized P&L"
    override val noFundToSell = "Anda belum memiliki reksa dana untuk dijual."
    override val selectFundLabel = "Pilih Reksa Dana"
    override val mutualFundLabel = "Reksa Dana"
    override val unitsToSellLabel: (String) -> String = { max -> "Jumlah Unit Dijual (Maks: $max)" }
    override val sellingNavPerUnitLabel = "NAB Jual per Unit (Rp)"
    override val fundSellFeeLabel = "Biaya Penjualan (Rp)"
    override val selectTargetCashPlaceholder = "Pilih Akun Kas Tujuan"
    override val proceedsToAccountLabel = "Uang Masuk ke Akun"
    override val selectProceedsAccountError = "Pilih akun tujuan pencairan dana."
    override val selectStockFirstError = "Pilih saham terlebih dahulu."
    override val lotsSellPositiveError = "Jumlah lot dijual harus lebih dari 0."
    override val lotsExceedHoldingError: (Int) -> String = { max -> "Jumlah lot melebihi kepemilikan ($max lot)." }
    override val sellingPricePositiveError = "Harga jual per lembar harus lebih dari 0."
    override val failedSellStockError = "Gagal mencatat penjualan saham."
    override val selectFundFirstError = "Pilih reksa dana terlebih dahulu."
    override val unitsSellPositiveError = "Jumlah unit dijual harus lebih dari 0."
    override val unitsExceedHoldingError = "Jumlah unit melebihi kepemilikan."
    override val sellingNavPositiveError = "NAB jual per unit harus lebih dari 0."
    override val failedSellFundError = "Gagal mencatat penjualan reksa dana."
    override val allocationEmptyText = "Belum ada aset investasi aktif untuk ditampilkan dalam grafik alokasi."
    override val totalLabel = "Total"
    override val perfEmptyText = "Belum ada transaksi atau snapshot harga pada rentang waktu ini."
    override val perfLimitedHistoryNote = "Riwayat harga historis masih terbatas; grafik hanya menampilkan data transaksi & snapshot nyata."
    override val expenseChartEmpty = "Belum ada data pengeluaran"
    override val monthlyBarEmpty = "Belum ada riwayat bulanan"
    override val netWorthChartEmpty = "Data riwayat net worth belum mencukupi"
    override val expenseBreakdown = "Distribusi Pengeluaran"
    override val incomeVsExpense = "Pemasukan vs Pengeluaran"
    override val netWorthGrowth = "Pertumbuhan Kekayaan Bersih"
    override val budgetsTitle = "Anggaran Bulanan"
    override val setBudget = "Atur Anggaran"
    override val emptyBudgetsHint = "Belum ada anggaran untuk bulan ini. Ketuk 'Atur Anggaran' untuk membatasi pengeluaran kategori."
    override val spentLabel = "Terpakai"
    override val limitLabel = "Batas"
    override val budgetExceededMsg: (String) -> String = { excess -> "Melebihi anggaran sebesar $excess!" }
    override val financialInsights = "Wawasan Keuangan"
    override val setMonthlyBudgetTitle = "Atur Anggaran Bulanan"
    override val setMonthlyBudgetDesc: (String) -> String = { monthKey ->
        "Pilih kategori pengeluaran dan tentukan batas maksimum bulan ini ($monthKey):"
    }
    override val budgetLimitInputLabel = "Batas Anggaran (Rp)"
    override val budgetLimitPlaceholder = "Contoh: 1500000"
    override val appearanceAndLanguage = "Tampilan & Bahasa"
    override val displayTheme = "Tema Tampilan"
    override val darkMode = "Mode Gelap (Mewah & Eksklusif)"
    override val lightMode = "Mode Terang (Bersih & Terang)"
    override val languageTitle = "Bahasa / Language"
    override val appSecurity = "Keamanan Aplikasi"
    override val sixDigitPinLabel = "Kunci PIN 6-Digit (PBKDF2)"
    override val pinActiveDesc = "Aktif (Terenkripsi Keystore)"
    override val pinInactiveDesc = "Tidak Aktif"
    override val disablePinBtn = "Matikan"
    override val createPinBtn = "Buat PIN"
    override val backupRestoreTitle = "Cadangan & Pemulihan"
    override val backupRestoreDesc = "Cadangan dienkripsi dengan standar AES-256-GCM menggunakan kata sandi pilihan Anda. Data dipulihkan tanpa duplikasi."
    override val createBackupBtn = "Buat Cadangan Terenkripsi"
    override val restoreBackupBtn = "Pulihkan dari File Cadangan"
    override val marketSyncTitle = "Sinkronisasi Harga Pasar"
    override val marketSyncActiveDesc = "Aktif: Yahoo Finance (.JK) otomatis berkala"
    override val marketSyncManualDesc = "Manual (default): harga diperbarui sendiri"
    override val neverSynced = "Belum pernah disinkronkan"
    override val statusPrefix = "Status"
    override val syncNowBtn = "Sinkronkan Sekarang"
    override val reportsExportTitle = "Laporan & Ekspor"
    override val exportPdfTitle = "Ekspor Laporan PDF"
    override val exportPdfSub = "Laporan arus kas & akun rapi siap cetak"
    override val exportExcelTitle = "Ekspor Spreadsheet (.xlsx / Excel)"
    override val exportExcelSub = "Tabel arus kas terstruktur (.xls)"
    override val exportCsvTitle = "Ekspor File Data CSV"
    override val exportCsvSub = "Format CSV arus kas"
    override val allTimePeriod = "Semua Waktu"
    override val manageAccountsTitle = "Kelola Akun Keuangan"
    override val addAccountBtn = "Tambah Akun"
    override val accountBalancePrefix = "Saldo"
    override val appVersionLabel = "Versi 2.0.3 (Evolved Obsidian & Wealth Intelligence)"
    override val privacyGuarantee = "100% Offline & Terenkripsi Lokal"
    override val createBackupPassphraseDesc = "Tentukan kata sandi untuk mengenkripsi file cadangan portable Anda:"
    override val backupPassphraseLabel = "Kata Sandi Cadangan"
    override val confirmPassphraseLabel = "Konfirmasi Kata Sandi"
    override val passphraseMinLenError = "Kata sandi minimal 6 karakter"
    override val passphraseMismatchError = "Konfirmasi kata sandi tidak cocok"
    override val exportBtn = "Ekspor"
    override val restoreWarning = "Pemulihan data akan memvalidasi integritas file cadangan dan menggabungkan data Anda secara aman."
    override val restoreBtn = "Pulihkan"
    override val backupSuccessToast = "Cadangan terenkripsi berhasil dibuat."
    override val backupSaveErrorToast: (String) -> String = { err -> "Gagal menyimpan cadangan: $err" }
    override val fileReadErrorToast: (String) -> String = { err -> "Gagal membaca file: $err" }
    override val addAccountTitle = "Tambah Akun Keuangan"
    override val quickPresetsLabel = "Preset Cepat:"
    override val accountNameInputLabel = "Nama Akun (contoh: ShopeePay, BCA, GoPay)"
    override val initialDebtLabel = "Hutang Awal (Rp)"
    override val initialBalanceLabel = "Saldo Awal (Rp)"
    override val deleteAccountTitle = "Hapus / Arsipkan Akun?"
    override val deleteAccountConfirm: (String) -> String = { accName ->
        "Jika akun '$accName' memiliki riwayat transaksi, transaksi lama akan tetap dipertahankan dan nama akun akan diarsipkan secara aman sebagai 'Akun Dihapus ($accName)'."
    }
    override val confirmDeleteBtn = "Konfirmasi Hapus"
    override val creditCardPresetLabel = "Kartu Kredit"
    override val investmentLogoDesc: (String) -> String = { name -> "Logo $name" }
    override val investmentLogoManageTitle: (String) -> String = { name -> "Logo Aset $name" }
    override val investmentLogoAdd = "Unggah Logo"
    override val investmentLogoChange = "Ganti Logo"
    override val investmentLogoRemove = "Hapus Logo"
    override val investmentLogoChooseFromGallery = "Pilih dari Galeri"
    override val investmentLogoUploadDesc = "Pilih gambar PNG, JPG, atau WebP dari perangkat Anda. Logo disimpan secara lokal dan ikut dicadangkan dalam file cadangan terenkripsi."
    override val investmentLogoSavedToast = "Logo aset investasi berhasil disimpan"
    override val investmentLogoRemovedToast = "Logo aset investasi dihapus"
    override val investmentLogoInvalidError = "File gambar tidak valid atau melebihi batas ukuran."
    override val investmentLogoSaveError = "Gagal menyimpan logo aset investasi."
    override val investmentLogoRemoveError = "Gagal menghapus logo aset investasi."
}

object VeloraEnStrings : VeloraStrings {
    override val tagline = "Exclusive Personal Wealth Management"
    override val navHome = "Home"
    override val navTransactions = "Transactions"
    override val navInvestments = "Investments"
    override val navAnalytics = "Analytics"
    override val navSettings = "Settings"
    override val back = "Back"
    override val close = "Close"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val edit = "Edit"
    override val saving = "Saving..."
    override val all = "All"
    override val lockAppDesc = "Lock App"
    override val addTransactionDesc = "Add Transaction"
    override val investmentsDesc = "Investments"
    override val goDesc = "Open"
    override val sortDesc = "Sort"
    override val clearDesc = "Clear Search"
    override val syncPricesDesc = "Sync Market Prices"
    override val deleteAccountDesc = "Delete Account"
    override val lockIconDesc = "Security Lock"
    override val biometricsDesc = "Biometrics"
    override val backspaceDesc = "Backspace"
    override val veloraLogoDesc = "VELORA Logo"
    override val totalNetWorth = "TOTAL NET WORTH"
    override val availableMoney = "Available Liquid Money"
    override val totalLiabilities = "Total Liabilities & Debt"
    override val accounts = "Accounts List"
    override val investmentPortfolio = "Investment Portfolio"
    override val totalInvestmentValue = "Total Investment Value"
    override val profitLossLabel = "Unrealized Gain / Loss"
    override val stocksShort = "Stocks"
    override val mutualFundsShort = "Mutual Funds"
    override val monthlyCashFlow = "Monthly Cash Flow"
    override val income = "Income"
    override val expense = "Expense"
    override val surplusLabel = "Surplus"
    override val savingsRateLabel = "Savings Rate"
    override val recentTransactions = "Recent Transactions"
    override val seeAll = "See All"
    override val hideBalance = "Hide Balance"
    override val showBalance = "Show Balance"
    override val noTransactionsYet = "No transactions recorded yet"
    override val debtLabel = "Debt"
    override val balanceLabel = "Balance"
    override val accountFallback = "Account"
    override val financialActionsTitle = "Financial Actions"
    override val actionAddIncome = "Add Income"
    override val actionAddIncomeSub = "Salary, freelance, business income, gifts"
    override val actionAddExpense = "Add Expense"
    override val actionAddExpenseSub = "Food, shopping, bills (Cash / Credit Card)"
    override val actionTransfer = "Internal Transfer"
    override val actionTransferSub = "Move balances between bank accounts & e-wallets"
    override val actionPayDebt = "Pay Debt / Bill"
    override val actionPayDebtSub = "Pay credit card or PayLater statements"
    override val actionBuyInvestment = "Buy Investment"
    override val actionBuyInvestmentSub = "Buy IDX stocks or mutual funds"
    override val actionSellInvestment = "Sell Investment"
    override val actionSellInvestmentSub = "Sell existing stock or mutual fund holdings"
    override val enterPin = "Enter Your 6-Digit PIN"
    override val createPin = "Create 6-Digit Security PIN"
    override val createNewPinTitle = "Create New 6-Digit PIN"
    override val confirmPinTitle = "Confirm Your PIN"
    override val pinMismatch = "PINs do not match. Please try again."
    override val pinIncorrect = "Incorrect PIN. Please try again."
    override val skipForNow = "Skip for now"
    override val searchTransactions = "Search transactions..."
    override val filterTransfer = "Transfer"
    override val filterPayDebt = "Debt Payment"
    override val filterInvestments = "Investments"
    override val noMatchingTransactions = "No matching transactions found"
    override val deleteTransactionTitle = "Delete Transaction?"
    override val deleteTransactionConfirm: (String) -> String = { title ->
        "Are you sure you want to delete '$title'? Account balances will be recalculated automatically."
    }
    override val nominalLabel = "Amount"
    override val typeLabel = "Type"
    override val sourceAccountLabel = "Source Account"
    override val destinationAccountLabel = "Destination Account"
    override val categoryLabel = "Category"
    override val dateLabel = "Date"
    override val notesLabel = "Notes"
    override val tabOverview = "Overview"
    override val tabStocks = "Stocks"
    override val tabFunds = "Funds"
    override val tabLedger = "Ledger"
    override val totalPortfolioHeader = "TOTAL INVESTMENT PORTFOLIO"
    override val syncActive = "Sync Active"
    override val manualMode = "Manual Mode"
    override val cashInvestedCapital = "Cash Invested Capital"
    override val totalReturn = "Total Return"
    override val unrealizedPl = "Unrealized P&L"
    override val realizedAndStockDividends = "Realized + Stock Dividends"
    override val stockPortfolioSummary = "Stock Portfolio Summary"
    override val investedCapital = "Invested Capital"
    override val currentMarketValue = "Current Market Value"
    override val stockDividends = "Stock Dividends"
    override val realizedPl = "Realized P&L"
    override val totalPl = "Total P&L"
    override val mutualFundPortfolioSummary = "Mutual Fund Portfolio Summary"
    override val totalUnitsOwned = "Total Units Owned"
    override val reinvestedDistributions = "Reinvested Distributions"
    override val unitSuffix = "Units"
    override val exportStockPortfolio = "Export Stock Portfolio"
    override val exportFundPortfolio = "Export Mutual Fund Portfolio"
    override val emptyStocksHint = "No stock holdings yet. Tap '+' to buy IDX stocks."
    override val emptyFundsHint = "No mutual fund holdings yet. Tap '+' to buy mutual funds."
    override val filterAll = "All"
    override val filterDividends = "Dividends"
    override val emptyLedgerHint = "Investment transaction ledger is empty"
    override val totalLotsLabel = "Total Lots"
    override val sharesCount: (Int) -> String = { shares -> "$shares Shares" }
    override val marketValueLabel = "Market Value"
    override val avgBuyLabel = "Avg Buy Price"
    override val latestPriceLabel = "Latest Price"
    override val cashDividendPrefix = "Cash Dividends"
    override val tapForDetail = "Unrealized P&L • Tap for details"
    override val totalUnitsLabel = "Total Units"
    override val avgBuyNavLabel = "Avg Buy NAV"
    override val latestNavLabel = "Latest NAV"
    override val dividendReinvestPrefix = "Dividend Reinvestment"
    override val tapForDividend = "Unrealized P&L • Tap for Dividends"
    override val updatePriceTitle: (String) -> String = { ticker -> "Update Price for $ticker" }
    override val enterLatestSharePrice = "Enter the latest market price per share:"
    override val latestPriceInputLabel = "Latest Price (Rp)"
    override val updateNavTitle: (String) -> String = { name -> "Update NAV for $name" }
    override val enterLatestNav = "Enter the latest NAV per unit:"
    override val navPerUnitLabel = "NAV per Unit (Rp)"
    override val exportSuccessToast = "Portfolio report exported successfully"
    override val exportErrorToast: (String) -> String = { err -> "Failed to export report: $err" }
    override val priceButtonLabel = "Price"
    override val navButtonLabel = "NAV"
    override val cashCapitalLabel = "Cash Capital"
    override val ownershipLabel = "Holdings"
    override val avgBuyShort = "Avg Buy"
    override val dividendsReceived = "Dividends Received"
    override val dividendReinvestedUnits = "Reinvested Dividend Units"
    override val totalReturnIncReinvest = "Total Return (Incl. Reinvested Units)"
    override val buyShort = "Buy"
    override val sellShort = "Sell"
    override val recordDividend = "Record Dividend"
    override val stockHistoryTitle: (String) -> String = { ticker -> "$ticker Transactions & Dividend History" }
    override val emptyStockHistory = "No transaction history for this stock yet."
    override val latestPricePerShareLabel = "Latest Price per Share (Rp)"
    override val fundDistributionHistoryTitle = "Dividend Distribution History (Reinvested Units)"
    override val emptyFundDistributionHistory = "No dividend distributions recorded yet. Use 'Record Dividend' to log reinvested units."
    override val allFundHistoryTitle: (String) -> String = { name -> "All Transactions for $name" }
    override val latestNavPerUnitLabel = "Latest NAV per Unit (Rp)"
    override val invalidNavPositiveError = "NAV must be a number greater than 0."
    override val fundDividendDialogTitle = "Record Mutual Fund Dividend"
    override val fundDividendInfoBanner = "Dividends are automatically reinvested as additional units. Bank/cash/e-wallet balances do not change and it is not recorded as cash income."
    override val fundDividendAmountLabel = "Dividend Amount (IDR, e.g. 508.36)"
    override val fundDividendNavLabel = "NAV per Unit at Distribution (IDR, e.g. 1997.73)"
    override val distributionDateLabel: (String) -> String = { date -> "Distribution Date: $date" }
    override val estimatedAdditionalUnits: (String) -> String = { units -> "Estimated Additional Units: +$units Units" }
    override val notesOptional = "Notes (Optional)"
    override val dividendAmountPositiveError = "Dividend amount must be greater than 0."
    override val distributionNavPositiveError = "Distribution NAV must be greater than 0."
    override val failedRecordDistributionError = "Failed to record dividend distribution."
    override val saveDividend = "Save Dividend"
    override val stockDividendDialogTitle: (String) -> String = { ticker -> "Record Cash Dividend for $ticker" }
    override val dividendPerShareLabel = "Dividend per Share (Rp)"
    override val eligibleSharesLabel = "Eligible Shares"
    override val totalDividendOverrideLabel = "Or Total Dividend Received (Rp, optional)"
    override val selectReceivingAccount = "Select Receiving Account"
    override val intoCashBankAccount = "Deposit to Cash/Bank Account"
    override val paymentDateLabel: (String) -> String = { date -> "Payment Date: $date" }
    override val selectDividendAccountError = "Please select a receiving cash/bank account."
    override val eligibleSharesPositiveError = "Eligible shares must be greater than 0."
    override val enterDividendPerShareOrTotalError = "Enter dividend per share or total dividend received."
    override val failedRecordStockDividendError = "Failed to record stock dividend."
    override val feePrefix = "Fee"
    override val editTxDesc = "Edit Transaction"
    override val deleteTxDesc = "Delete Transaction"
    override val editInvestmentTxTitle: (String) -> String = { name -> "Edit Transaction: $name" }
    override val distributionAmountLabel = "Distribution Amount (IDR)"
    override val navPerUnitIdrLabel = "NAV per Unit (IDR)"
    override val lotsCountLabel = "Number of Lots"
    override val unitsCountLabel = "Number of Units"
    override val pricePerShareIdrLabel = "Price per Share (IDR)"
    override val transactionFeeIdrLabel = "Transaction Fee (IDR)"
    override val notesSimpleLabel = "Notes"
    override val invalidAmountAndNavError = "Amount and NAV must be greater than 0."
    override val invalidLotsAndPriceError = "Lots and price must be greater than 0."
    override val invalidUnitsAndNavError = "Units and NAV must be greater than 0."
    override val failedUpdateTxError = "Failed to update transaction."
    override val deleteInvestmentTxTitle = "Delete Investment Transaction?"
    override val deleteInvestmentTxConfirm: (String, String) -> String = { name, action ->
        "Deleting '$name' ($action) will atomically recalculate units/lots, average cost, P&L, and related account balances."
    }
    override val incomeDialogTitle = "Add Income"
    override val incomeSourceLabel = "Income Source (Salary, Freelance, etc.)"
    override val amountIdrLabel = "Amount (Rp)"
    override val selectDestinationAccount = "Select Destination Account"
    override val depositToAccountLabel = "Deposit to Account"
    override val selectCategory = "Select Category"
    override val expenseDialogTitle = "Add Expense"
    override val expenseNameLabel = "Expense Description (Food, Shopping, etc.)"
    override val selectSourceAccount = "Select Source Account"
    override val paidUsingLabel = "Paid With"
    override val creditCardLiabilityType = "Liability / Credit Card"
    override val transferDialogTitle = "Internal Transfer"
    override val transferDefaultTitle = "Internal Transfer"
    override val transferInfoNote = "Internal transfers move funds between accounts without changing Total Net Worth or counting as expenses."
    override val transferAmountLabel = "Transfer Amount (Rp)"
    override val selectSourcePlaceholder = "Select Source"
    override val fromAccountLabel = "From Account (Source)"
    override val selectDestPlaceholder = "Select Destination"
    override val toAccountLabel = "To Account (Destination)"
    override val sameAccountError = "Source and destination accounts must be different!"
    override val transferConfirm = "Transfer"
    override val payDebtDialogTitle = "Pay Debt / Bill"
    override val payDebtDefaultTitle = "Debt / Bill Payment"
    override val noLiabilityAccountWarning = "You have no Liability accounts (Credit Card / PayLater) yet. Add one first in Settings."
    override val payDebtInfoNote = "Debt payments reduce cash and reduce liabilities without counting as additional expenses."
    override val paymentAmountLabel = "Payment Amount (Rp)"
    override val selectBankCashPlaceholder = "Select Bank / Cash Account"
    override val payFromLabel = "Pay From (Cash Source)"
    override val selectDebtAccountPlaceholder = "Select Liability Account"
    override val liabilityPaidLabel = "Bill / Liability to Pay"
    override val debtAmountPrefix = "Debt"
    override val payConfirm = "Pay"
    override val buyInvestmentDialogTitle = "Buy Investment"
    override val tickerHintLabel = "Stock Ticker (e.g. BBCA)"
    override val companyNameHintLabel = "Company Name (e.g. Bank Central Asia)"
    override val lotsHintLabel = "Number of Lots (1 lot = 100 shares)"
    override val brokerFeeLabel = "Buy / Broker Fee (Rp)"
    override val totalCashRequired = "Total Cash Required"
    override val fundNameLabel = "Mutual Fund Name"
    override val fundManagerLabel = "Fund Manager"
    override val fundTypeLabel = "Mutual Fund Category"
    override val unitsInputHintLabel = "Number of Units (e.g. 100 or 100.5)"
    override val navInputHintLabel = "NAV per Unit (Rp, e.g. 1997.73)"
    override val fundBuyFeeLabel = "Subscription Fee (Rp)"
    override val noCashBankAccountError = "No cash/bank account available"
    override val fundingSourceLabel = "Funding Source"
    override val selectFundingSourceError = "Please select a cash/bank funding account first."
    override val tickerRequiredError = "Stock ticker is required."
    override val lotsPositiveError = "Number of lots must be greater than 0."
    override val sharePricePositiveError = "Price per share must be greater than 0."
    override val failedBuyStockError = "Failed to save stock purchase."
    override val fundNameRequiredError = "Mutual fund name is required."
    override val unitsPositiveError = "Number of units must be greater than 0."
    override val navPositiveError = "NAV per unit must be greater than 0."
    override val failedBuyFundError = "Failed to save mutual fund purchase."
    override val sellInvestmentDialogTitle = "Sell Investment"
    override val noStockToSell = "You do not own any stocks to sell yet."
    override val selectStockLabel = "Select Stock"
    override val stockLabel = "Stock"
    override val lotsToSellLabel: (Int) -> String = { max -> "Lots to Sell (Max: $max)" }
    override val sellingPricePerShareLabel = "Selling Price per Share (Rp)"
    override val sellingFeeLabel = "Selling / Broker Fee (Rp)"
    override val estimatedCashReceived = "Estimated Cash Proceeds"
    override val estimatedRealizedPl = "Estimated Realized P&L"
    override val noFundToSell = "You do not own any mutual funds to sell yet."
    override val selectFundLabel = "Select Mutual Fund"
    override val mutualFundLabel = "Mutual Fund"
    override val unitsToSellLabel: (String) -> String = { max -> "Units to Sell (Max: $max)" }
    override val sellingNavPerUnitLabel = "Redemption NAV per Unit (Rp)"
    override val fundSellFeeLabel = "Redemption Fee (Rp)"
    override val selectTargetCashPlaceholder = "Select Destination Cash Account"
    override val proceedsToAccountLabel = "Proceeds Deposit Account"
    override val selectProceedsAccountError = "Please select a cash account for sale proceeds."
    override val selectStockFirstError = "Please select a stock first."
    override val lotsSellPositiveError = "Lots to sell must be greater than 0."
    override val lotsExceedHoldingError: (Int) -> String = { max -> "Lots exceed current holding ($max lots)." }
    override val sellingPricePositiveError = "Selling price per share must be greater than 0."
    override val failedSellStockError = "Failed to record stock sale."
    override val selectFundFirstError = "Please select a mutual fund first."
    override val unitsSellPositiveError = "Units to sell must be greater than 0."
    override val unitsExceedHoldingError = "Units exceed current holding."
    override val sellingNavPositiveError = "Selling NAV per unit must be greater than 0."
    override val failedSellFundError = "Failed to record mutual fund sale."
    override val allocationEmptyText = "No active investment holdings to display in the allocation chart."
    override val totalLabel = "Total"
    override val perfEmptyText = "No transactions or price snapshots available in this timeframe."
    override val perfLimitedHistoryNote = "Historical price data is limited; chart reflects actual transactions and recorded snapshots only."
    override val expenseChartEmpty = "No expense data yet"
    override val monthlyBarEmpty = "No monthly history yet"
    override val netWorthChartEmpty = "Insufficient net worth history data"
    override val expenseBreakdown = "Expense Breakdown"
    override val incomeVsExpense = "Income vs Expense"
    override val netWorthGrowth = "Net Worth Growth"
    override val budgetsTitle = "Monthly Budgets"
    override val setBudget = "Set Budget"
    override val emptyBudgetsHint = "No budgets configured for this month. Tap 'Set Budget' to limit category spending."
    override val spentLabel = "Spent"
    override val limitLabel = "Limit"
    override val budgetExceededMsg: (String) -> String = { excess -> "Exceeded budget by $excess!" }
    override val financialInsights = "Financial Insights"
    override val setMonthlyBudgetTitle = "Set Monthly Budget"
    override val setMonthlyBudgetDesc: (String) -> String = { monthKey ->
        "Select an expense category and set the monthly limit ($monthKey):"
    }
    override val budgetLimitInputLabel = "Budget Limit (Rp)"
    override val budgetLimitPlaceholder = "Example: 1500000"
    override val appearanceAndLanguage = "Appearance & Language"
    override val displayTheme = "Display Theme"
    override val darkMode = "Dark Mode (Luxury & Exclusive)"
    override val lightMode = "Light Mode (Crisp & Clean)"
    override val languageTitle = "Language / Bahasa"
    override val appSecurity = "Application Security"
    override val sixDigitPinLabel = "6-Digit PIN Lock (PBKDF2)"
    override val pinActiveDesc = "Enabled (Keystore Encrypted)"
    override val pinInactiveDesc = "Disabled"
    override val disablePinBtn = "Disable"
    override val createPinBtn = "Set PIN"
    override val backupRestoreTitle = "Backup & Restore"
    override val backupRestoreDesc = "Backups are encrypted with AES-256-GCM using your chosen passphrase and restored without duplicates."
    override val createBackupBtn = "Create Encrypted Backup"
    override val restoreBackupBtn = "Restore from Backup File"
    override val marketSyncTitle = "Market Price Sync"
    override val marketSyncActiveDesc = "Enabled: periodic Yahoo Finance (.JK) sync"
    override val marketSyncManualDesc = "Manual (default): prices updated manually"
    override val neverSynced = "Never synced yet"
    override val statusPrefix = "Status"
    override val syncNowBtn = "Sync Now"
    override val reportsExportTitle = "Reports & Export"
    override val exportPdfTitle = "Export PDF Report"
    override val exportPdfSub = "Print-ready cash flow & accounts statement"
    override val exportExcelTitle = "Export Spreadsheet (.xlsx / Excel)"
    override val exportExcelSub = "Structured cash flow table (.xls)"
    override val exportCsvTitle = "Export CSV Data File"
    override val exportCsvSub = "Cash flow CSV dataset"
    override val allTimePeriod = "All Time"
    override val manageAccountsTitle = "Manage Financial Accounts"
    override val addAccountBtn = "Add Account"
    override val accountBalancePrefix = "Balance"
    override val appVersionLabel = "Version 2.0.3 (Evolved Obsidian & Wealth Intelligence)"
    override val privacyGuarantee = "100% Offline & Locally Encrypted"
    override val createBackupPassphraseDesc = "Choose a strong passphrase to encrypt your portable backup file:"
    override val backupPassphraseLabel = "Backup Passphrase"
    override val confirmPassphraseLabel = "Confirm Passphrase"
    override val passphraseMinLenError = "Passphrase must be at least 6 characters"
    override val passphraseMismatchError = "Passphrase confirmation does not match"
    override val exportBtn = "Export"
    override val restoreWarning = "Data restoration validates backup integrity and safely merges your records."
    override val restoreBtn = "Restore"
    override val backupSuccessToast = "Encrypted backup created successfully."
    override val backupSaveErrorToast: (String) -> String = { err -> "Failed to save backup: $err" }
    override val fileReadErrorToast: (String) -> String = { err -> "Failed to read file: $err" }
    override val addAccountTitle = "Add Financial Account"
    override val quickPresetsLabel = "Quick Presets:"
    override val accountNameInputLabel = "Account Name (e.g. ShopeePay, BCA, GoPay)"
    override val initialDebtLabel = "Opening Debt (Rp)"
    override val initialBalanceLabel = "Opening Balance (Rp)"
    override val deleteAccountTitle = "Delete / Archive Account?"
    override val deleteAccountConfirm: (String) -> String = { accName ->
        "If '$accName' has transaction history, existing transactions are preserved and the account will be safely archived as 'Deleted Account ($accName)'."
    }
    override val confirmDeleteBtn = "Confirm Delete"
    override val creditCardPresetLabel = "Credit Card"
    override val investmentLogoDesc: (String) -> String = { name -> "$name Logo" }
    override val investmentLogoManageTitle: (String) -> String = { name -> "$name Logo" }
    override val investmentLogoAdd = "Upload Logo"
    override val investmentLogoChange = "Change Logo"
    override val investmentLogoRemove = "Remove Logo"
    override val investmentLogoChooseFromGallery = "Choose from Gallery"
    override val investmentLogoUploadDesc = "Select a PNG, JPG, or WebP image from your device. Custom logos are stored locally and included in encrypted backups."
    override val investmentLogoSavedToast = "Investment asset logo saved"
    override val investmentLogoRemovedToast = "Investment asset logo removed"
    override val investmentLogoInvalidError = "Invalid image file or size limit exceeded."
    override val investmentLogoSaveError = "Failed to save investment asset logo."
    override val investmentLogoRemoveError = "Failed to remove investment asset logo."
}

val LocalAppStrings = staticCompositionLocalOf<VeloraStrings> { VeloraIdStrings }
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ID }

fun veloraStringsFor(language: AppLanguage): VeloraStrings =
    if (language == AppLanguage.ID) VeloraIdStrings else VeloraEnStrings

fun veloraStringsFor(isIndonesian: Boolean): VeloraStrings =
    if (isIndonesian) VeloraIdStrings else VeloraEnStrings

fun localeFor(language: AppLanguage): Locale =
    if (language == AppLanguage.ID) Locale("in", "ID") else Locale.US

fun localeFor(isIndonesian: Boolean): Locale =
    if (isIndonesian) Locale("in", "ID") else Locale.US

fun MutualFundType.localizedLabel(language: AppLanguage): String =
    localizedLabel(isIndonesian = language == AppLanguage.ID)

fun MutualFundType.localizedLabel(isIndonesian: Boolean): String = if (isIndonesian) {
    when (this) {
        MutualFundType.MONEY_MARKET -> "Pasar Uang"
        MutualFundType.FIXED_INCOME -> "Pendapatan Tetap"
        MutualFundType.BALANCED -> "Campuran"
        MutualFundType.EQUITY -> "Saham"
        MutualFundType.INDEX -> "Indeks"
        MutualFundType.SHARIA -> "Syariah"
    }
} else {
    when (this) {
        MutualFundType.MONEY_MARKET -> "Money Market"
        MutualFundType.FIXED_INCOME -> "Fixed Income"
        MutualFundType.BALANCED -> "Balanced"
        MutualFundType.EQUITY -> "Equity"
        MutualFundType.INDEX -> "Index"
        MutualFundType.SHARIA -> "Sharia"
    }
}

private val defaultCategoryTranslations: Map<String, Pair<String, String>> = mapOf(
    "food & dining" to ("Makanan & Minuman" to "Food & Dining"),
    "makanan & minuman" to ("Makanan & Minuman" to "Food & Dining"),
    "groceries" to ("Belanja Harian" to "Groceries"),
    "belanja harian" to ("Belanja Harian" to "Groceries"),
    "transportation" to ("Transportasi" to "Transportation"),
    "transportasi" to ("Transportasi" to "Transportation"),
    "bills & utilities" to ("Tagihan & Utilitas" to "Bills & Utilities"),
    "tagihan & utilitas" to ("Tagihan & Utilitas" to "Bills & Utilities"),
    "education" to ("Pendidikan" to "Education"),
    "pendidikan" to ("Pendidikan" to "Education"),
    "health & medical" to ("Kesehatan & Medis" to "Health & Medical"),
    "kesehatan & medis" to ("Kesehatan & Medis" to "Health & Medical"),
    "entertainment" to ("Hiburan" to "Entertainment"),
    "hiburan" to ("Hiburan" to "Entertainment"),
    "shopping" to ("Belanja" to "Shopping"),
    "belanja" to ("Belanja" to "Shopping"),
    "hobbies" to ("Hobi" to "Hobbies"),
    "hobi" to ("Hobi" to "Hobbies"),
    "travel & holiday" to ("Perjalanan & Liburan" to "Travel & Holiday"),
    "perjalanan & liburan" to ("Perjalanan & Liburan" to "Travel & Holiday"),
    "subscriptions" to ("Langganan" to "Subscriptions"),
    "langganan" to ("Langganan" to "Subscriptions"),
    "gifts & donations" to ("Hadiah & Donasi" to "Gifts & Donations"),
    "hadiah & donasi" to ("Hadiah & Donasi" to "Gifts & Donations"),
    "other expenses" to ("Pengeluaran Lainnya" to "Other Expenses"),
    "pengeluaran lainnya" to ("Pengeluaran Lainnya" to "Other Expenses"),
    "salary" to ("Gaji" to "Salary"),
    "gaji" to ("Gaji" to "Salary"),
    "monthly allowance" to ("Uang Bulanan" to "Monthly Allowance"),
    "uang bulanan" to ("Uang Bulanan" to "Monthly Allowance"),
    "freelance & consulting" to ("Freelance & Konsultasi" to "Freelance & Consulting"),
    "freelance & konsultasi" to ("Freelance & Konsultasi" to "Freelance & Consulting"),
    "business income" to ("Pendapatan Usaha" to "Business Income"),
    "pendapatan usaha" to ("Pendapatan Usaha" to "Business Income"),
    "gifts received" to ("Hadiah Diterima" to "Gifts Received"),
    "hadiah diterima" to ("Hadiah Diterima" to "Gifts Received"),
    "other income" to ("Pemasukan Lainnya" to "Other Income"),
    "pemasukan lainnya" to ("Pemasukan Lainnya" to "Other Income")
)

fun localizedCategoryName(rawName: String, language: AppLanguage): String =
    localizedCategoryName(rawName, isIndonesian = language == AppLanguage.ID)

fun localizedCategoryName(rawName: String, isIndonesian: Boolean): String {
    val pair = defaultCategoryTranslations[rawName.trim().lowercase(Locale.ROOT)] ?: return rawName
    return if (isIndonesian) pair.first else pair.second
}

fun CategoryGroup.localizedLabel(language: AppLanguage): String =
    localizedLabel(isIndonesian = language == AppLanguage.ID)

fun CategoryGroup.localizedLabel(isIndonesian: Boolean): String = if (isIndonesian) {
    when (this) {
        CategoryGroup.NEEDS -> "Kebutuhan"
        CategoryGroup.WANTS -> "Keinginan"
        CategoryGroup.OTHER -> "Lainnya"
        CategoryGroup.INCOME -> "Pemasukan"
    }
} else {
    when (this) {
        CategoryGroup.NEEDS -> "Needs"
        CategoryGroup.WANTS -> "Wants"
        CategoryGroup.OTHER -> "Other"
        CategoryGroup.INCOME -> "Income"
    }
}

fun AccountType.localizedLabel(language: AppLanguage): String =
    localizedLabel(isIndonesian = language == AppLanguage.ID)

fun AccountType.localizedLabel(isIndonesian: Boolean): String = if (isIndonesian) {
    when (this) {
        AccountType.BANK -> "Rekening Bank"
        AccountType.CASH -> "Uang Tunai"
        AccountType.EWALLET -> "E-Wallet"
        AccountType.LIABILITY -> "Liabilitas"
    }
} else {
    when (this) {
        AccountType.BANK -> "Bank Account"
        AccountType.CASH -> "Cash"
        AccountType.EWALLET -> "E-Wallet"
        AccountType.LIABILITY -> "Liability"
    }
}

fun TransactionType.localizedLabel(language: AppLanguage): String =
    localizedLabel(isIndonesian = language == AppLanguage.ID)

fun TransactionType.localizedLabel(isIndonesian: Boolean): String = if (isIndonesian) {
    when (this) {
        TransactionType.INCOME -> "Pemasukan"
        TransactionType.EXPENSE -> "Pengeluaran"
        TransactionType.TRANSFER -> "Transfer"
        TransactionType.DEBT_PAYMENT -> "Bayar Hutang"
        TransactionType.INVESTMENT_BUY -> "Beli Investasi"
        TransactionType.INVESTMENT_SELL -> "Jual Investasi"
    }
} else {
    when (this) {
        TransactionType.INCOME -> "Income"
        TransactionType.EXPENSE -> "Expense"
        TransactionType.TRANSFER -> "Transfer"
        TransactionType.DEBT_PAYMENT -> "Debt Payment"
        TransactionType.INVESTMENT_BUY -> "Investment Buy"
        TransactionType.INVESTMENT_SELL -> "Investment Sell"
    }
}

fun InvestmentAction.localizedLabel(language: AppLanguage): String =
    localizedLabel(isIndonesian = language == AppLanguage.ID)

fun InvestmentAction.localizedLabel(isIndonesian: Boolean): String = if (isIndonesian) {
    when (this) {
        InvestmentAction.BUY -> "BELI"
        InvestmentAction.SELL -> "JUAL"
        InvestmentAction.DIVIDEND_CASH -> "DIVIDEN KAS"
        InvestmentAction.DIVIDEND_REINVESTMENT -> "DIVIDEN REINVEST"
        InvestmentAction.SWITCH_OUT -> "SWITCHING KELUAR"
        InvestmentAction.SWITCH_IN -> "SWITCHING MASUK"
        InvestmentAction.SWITCH_REVERSAL -> "PEMBALIKAN SWITCHING"
    }
} else {
    when (this) {
        InvestmentAction.BUY -> "BUY"
        InvestmentAction.SELL -> "SELL"
        InvestmentAction.DIVIDEND_CASH -> "CASH DIVIDEND"
        InvestmentAction.DIVIDEND_REINVESTMENT -> "DIVIDEND REINVEST"
        InvestmentAction.SWITCH_OUT -> "SWITCH OUT"
        InvestmentAction.SWITCH_IN -> "SWITCH IN"
        InvestmentAction.SWITCH_REVERSAL -> "SWITCH REVERSAL"
    }
}

fun localizedSyncStatus(status: String, language: AppLanguage): String =
    localizedSyncStatus(status, isIndonesian = language == AppLanguage.ID)

fun localizedSyncStatus(status: String, isIndonesian: Boolean): String = if (isIndonesian) {
    when (status.uppercase(Locale.ROOT)) {
        "SUCCESS", "SYNCED" -> "TERSINKRON"
        "DELAYED_NAV" -> "NAB TERTUNDA"
        "SOURCE_CONFLICT" -> "KONFLIK SUMBER"
        "FUND_NOT_FOUND", "NOT_FOUND", "NAV_NOT_FOUND" -> "TIDAK DITEMUKAN"
        "FUND_NOT_SUPPORTED" -> "TIDAK DIDUKUNG"
        "INVALID_MAPPING", "UNMAPPED", "PRODUCT_NOT_MAPPED" -> "PERLU PEMETAAN"
        "PROVIDER_ID_MISSING" -> "ID PROVIDER KOSONG"
        "NETWORK_ERROR" -> "GANGGUAN JARINGAN"
        "PROVIDER_ERROR", "HTTP_ERROR" -> "GALAT PROVIDER"
        "PARSE_ERROR", "RESPONSE_PARSE_ERROR" -> "GALAT FORMAT DATA"
        "INVALID_NAV" -> "NAB TIDAK VALID"
        "STALE_DATA" -> "DATA LAMA"
        "FEED_UNAVAILABLE" -> "FEED TIDAK TERSEDIA"
        "MAPPED" -> "TERPETAKAN"
        "OFFLINE_CACHED" -> "OFFLINE (TERSMPN)"
        "PARTIAL" -> "SEBAGIAN"
        "OFFLINE" -> "OFFLINE"
        "NO_ASSETS" -> "TANPA ASET"
        "ERROR" -> "GALAT"
        "MANUAL" -> "MANUAL"
        else -> status
    }
} else {
    when (status.uppercase(Locale.ROOT)) {
        "SUCCESS", "SYNCED" -> "SUCCESS"
        "DELAYED_NAV" -> "DELAYED NAV"
        "SOURCE_CONFLICT" -> "SOURCE CONFLICT"
        "FUND_NOT_FOUND", "NOT_FOUND" -> "NOT FOUND"
        "NAV_NOT_FOUND" -> "NAV NOT FOUND"
        "FUND_NOT_SUPPORTED" -> "NOT SUPPORTED"
        "INVALID_MAPPING", "UNMAPPED" -> "INVALID MAPPING"
        "PRODUCT_NOT_MAPPED" -> "NOT MAPPED"
        "PROVIDER_ID_MISSING" -> "NO PROVIDER ID"
        "NETWORK_ERROR" -> "NETWORK ERROR"
        "PROVIDER_ERROR" -> "PROVIDER ERROR"
        "HTTP_ERROR" -> "HTTP ERROR"
        "PARSE_ERROR" -> "PARSE ERROR"
        "RESPONSE_PARSE_ERROR" -> "RESPONSE PARSE ERROR"
        "INVALID_NAV" -> "INVALID NAV"
        "STALE_DATA" -> "STALE DATA"
        "FEED_UNAVAILABLE" -> "FEED UNAVAILABLE"
        "MAPPED" -> "MAPPED"
        "OFFLINE_CACHED" -> "OFFLINE CACHED"
        "PARTIAL" -> "PARTIAL"
        "OFFLINE" -> "OFFLINE"
        "NO_ASSETS" -> "NO ASSETS"
        "ERROR" -> "ERROR"
        "MANUAL" -> "MANUAL"
        else -> status
    }
}

fun localizedSyncMessage(rawMessage: String, language: AppLanguage): String {
    if (rawMessage.isBlank()) return ""
    val isIndonesian = language == AppLanguage.ID
    return if (isIndonesian) {
        when {
            rawMessage.startsWith("No active investment assets to sync") ->
                "Belum ada aset investasi aktif untuk disinkronkan."
            rawMessage.startsWith("Offline: showing latest stored") ->
                "Offline: menampilkan harga & NAB terakhir yang tersimpan."
            rawMessage.startsWith("Failed to fetch market prices") ->
                "Gagal mengambil harga pasar. Harga terakhir tetap dipertahankan."
            else -> rawMessage
        }
    } else {
        when {
            rawMessage.startsWith("Belum ada aset investasi aktif") ->
                "No active investment assets to sync."
            rawMessage.startsWith("Offline: menampilkan harga") ->
                "Offline: showing latest stored market prices and NAVs."
            rawMessage.startsWith("Gagal mengambil harga pasar") ->
                "Failed to fetch market prices. Latest stored prices preserved."
            rawMessage.contains("saham IDX diperbarui dari Yahoo Finance") -> {
                val count = rawMessage.substringBefore(" ")
                "$count IDX stock(s) updated from Yahoo Finance."
            }
            rawMessage.contains("saham diperbarui") -> {
                val count = rawMessage.substringBefore(" ")
                val note = if (rawMessage.contains("NAB reksa dana")) " Mutual fund NAV uses manual updates when unavailable." else ""
                "$count stock(s) updated.$note"
            }
            rawMessage.startsWith("Sinkronisasi gagal:") ->
                rawMessage.replaceFirst("Sinkronisasi gagal:", "Sync failed:")
            else -> rawMessage
        }
    }
}

fun localizedTransactionTitle(rawTitle: String, language: AppLanguage): String {
    val isIndonesian = language == AppLanguage.ID
    return if (isIndonesian) {
        when {
            rawTitle == "Internal Transfer" -> "Transfer Internal"
            rawTitle == "Debt / Bill Payment" -> "Pembayaran Tagihan / Hutang"
            rawTitle.startsWith("Buy Stock ") ->
                rawTitle.replaceFirst("Buy Stock ", "Beli Saham ")
                    .replace(" Lots)", " Lot)")
                    .replace(" Lot)", " Lot)")
            rawTitle.startsWith("Sell Stock ") ->
                rawTitle.replaceFirst("Sell Stock ", "Jual Saham ")
                    .replace(" Lots)", " Lot)")
                    .replace(" Lot)", " Lot)")
            rawTitle.startsWith("Stock Dividend ") ->
                rawTitle.replaceFirst("Stock Dividend ", "Dividen Saham ")
            rawTitle.startsWith("Buy Mutual Fund ") ->
                rawTitle.replaceFirst("Buy Mutual Fund ", "Beli Reksa Dana ")
            rawTitle.startsWith("Sell Mutual Fund ") ->
                rawTitle.replaceFirst("Sell Mutual Fund ", "Jual Reksa Dana ")
            else -> rawTitle
        }
    } else {
        when {
            rawTitle == "Transfer Internal" -> "Internal Transfer"
            rawTitle == "Pembayaran Tagihan / Hutang" || rawTitle == "Bayar Tagihan / Hutang" -> "Debt / Bill Payment"
            rawTitle.startsWith("Beli Saham ") ->
                rawTitle.replaceFirst("Beli Saham ", "Buy Stock ")
            rawTitle.startsWith("Jual Saham ") ->
                rawTitle.replaceFirst("Jual Saham ", "Sell Stock ")
            rawTitle.startsWith("Dividen Saham ") ->
                rawTitle.replaceFirst("Dividen Saham ", "Stock Dividend ")
            rawTitle.startsWith("Beli Reksa Dana ") ->
                rawTitle.replaceFirst("Beli Reksa Dana ", "Buy Mutual Fund ")
            rawTitle.startsWith("Jual Reksa Dana ") ->
                rawTitle.replaceFirst("Jual Reksa Dana ", "Sell Mutual Fund ")
            else -> rawTitle
        }
    }
}

fun localizedAccountName(rawName: String, language: AppLanguage): String {
    val isIndonesian = language == AppLanguage.ID
    return if (isIndonesian) {
        when {
            rawName.startsWith("Deleted Account (") && rawName.endsWith(")") ->
                "Akun Dihapus (${rawName.removePrefix("Deleted Account (").removeSuffix(")")})"
            else -> rawName
        }
    } else {
        when {
            rawName.startsWith("Akun Dihapus (") && rawName.endsWith(")") ->
                "Deleted Account (${rawName.removePrefix("Akun Dihapus (").removeSuffix(")")})"
            else -> rawName
        }
    }
}

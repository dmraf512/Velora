package com.example

import android.app.Application
import android.app.DatePickerDialog
import android.content.Context
import android.content.DialogInterface
import android.graphics.Bitmap
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.BillCategory
import com.example.data.model.BillRecurrence
import com.example.data.model.BillStatus
import com.example.data.model.BudgetEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.ContributionCadence
import com.example.data.model.GoalCategory
import com.example.data.model.GoalContributionType
import com.example.data.model.GoalStatus
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.VeloraRepository
import com.example.domain.BillTrackerEngine
import com.example.domain.FinanceCalculator
import com.example.domain.FinancialHealthEngine
import com.example.domain.HealthGrade
import com.example.domain.IndicatorStatus
import com.example.domain.ParsedTransactionDraft
import com.example.domain.SavingsGoalEngine
import com.example.domain.SmartTransactionParser
import com.example.domain.WeeklyRecapEngine
import com.example.security.BackupCryptoEngine
import com.example.ui.components.AddOrEditBillDialog
import com.example.ui.components.SmartTransactionSheet
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.localization.VeloraIdStrings
import com.example.ui.screens.BillsTrackerScreen
import com.example.ui.screens.FinancialHealthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NetWorthDashboardScreen
import com.example.ui.screens.SavingsGoalsScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WeeklyRecapScreen
import com.example.ui.theme.VeloraTheme
import com.example.ui.viewmodel.VeloraViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Calendar
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VeloraV130UpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var logoStorage: InvestmentLogoStorage
    private lateinit var repository: VeloraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        File(context.filesDir, "investment_logos").deleteRecursively()
        File(context.filesDir, "investment_logos_staging").deleteRecursively()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        logoStorage = InvestmentLogoStorage(context)
        repository = VeloraRepository(db, logoStorage)
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "investment_logos").deleteRecursively()
        File(context.filesDir, "investment_logos_staging").deleteRecursively()
    }

    private fun createTestPngBytes(color: Int): ByteArray {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun smartTransactionParser_parsesIdAndEnPhrases_transfers_dates_ambiguities_andDuplicates() {
        val bca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 5_000_000L, currentBalance = 5_000_000L)
        val gopay = AccountEntity(id = 2L, name = "GoPay", type = AccountType.EWALLET, initialBalance = 500_000L, currentBalance = 500_000L)
        val seabank = AccountEntity(id = 3L, name = "SeaBank", type = AccountType.BANK, initialBalance = 2_000_000L, currentBalance = 2_000_000L)
        val creditCard = AccountEntity(id = 4L, name = "Kartu Kredit", type = AccountType.LIABILITY, initialBalance = 1_500_000L, currentBalance = 1_500_000L)
        val accounts = listOf(bca, gopay, seabank, creditCard)

        val foodCat = CategoryEntity(id = 10L, name = "Makanan & Minuman", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#FF0000")
        val salaryCat = CategoryEntity(id = 11L, name = "Gaji", group = CategoryGroup.INCOME, iconName = "work", colorHex = "#00FF00")
        val otherCat = CategoryEntity(id = 12L, name = "Lainnya", group = CategoryGroup.WANTS, iconName = "tag", colorHex = "#0000FF")
        val categories = listOf(foodCat, salaryCat, otherCat)

        val refNow = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 13, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 1. Indonesian expense with rb + kemarin
        val coffeeDraft = SmartTransactionParser.parse("Beli kopi 45rb pakai GoPay kemarin", accounts, categories, refNow, isIndonesian = true)
        assertEquals(TransactionType.EXPENSE, coffeeDraft.type)
        assertEquals(45_000L, coffeeDraft.amount)
        assertEquals(gopay.id, coffeeDraft.sourceAccountId)
        assertEquals(foodCat.id, coffeeDraft.categoryId)
        assertTrue(coffeeDraft.isReadyToSave)
        val diffHours = (refNow - coffeeDraft.dateMillis) / 3_600_000L
        assertTrue(diffHours in 23L..25L)

        // 2. Indonesian income with 8,5jt + hari ini
        val salaryDraft = SmartTransactionParser.parse("Gaji masuk 8,5jt ke SeaBank hari ini", accounts, categories, refNow, isIndonesian = true)
        assertEquals(TransactionType.INCOME, salaryDraft.type)
        assertEquals(8_500_000L, salaryDraft.amount)
        assertEquals(seabank.id, salaryDraft.sourceAccountId)
        assertEquals(salaryCat.id, salaryDraft.categoryId)
        assertTrue(salaryDraft.isReadyToSave)

        // 3. Directional transfer
        val transferDraft = SmartTransactionParser.parse("Transfer 500rb dari BCA ke GoPay", accounts, categories, refNow, isIndonesian = true)
        assertEquals(TransactionType.TRANSFER, transferDraft.type)
        assertEquals(500_000L, transferDraft.amount)
        assertEquals(bca.id, transferDraft.sourceAccountId)
        assertEquals(gopay.id, transferDraft.destinationAccountId)
        assertTrue(transferDraft.isReadyToSave)

        // 4. English expense with k + yesterday
        val enLunch = SmartTransactionParser.parse("Bought lunch 75k via BCA yesterday", accounts, categories, refNow, isIndonesian = false)
        assertEquals(TransactionType.EXPENSE, enLunch.type)
        assertEquals(75_000L, enLunch.amount)
        assertEquals(bca.id, enLunch.sourceAccountId)
        assertTrue(enLunch.isReadyToSave)

        // 5. Debt payment
        val debtDraft = SmartTransactionParser.parse("Bayar tagihan kartu kredit 1,2jt dari BCA ke Kartu Kredit", accounts, categories, refNow, isIndonesian = true)
        assertEquals(TransactionType.DEBT_PAYMENT, debtDraft.type)
        assertEquals(1_200_000L, debtDraft.amount)
        assertEquals(bca.id, debtDraft.sourceAccountId)
        assertEquals(creditCard.id, debtDraft.destinationAccountId)
        assertTrue(debtDraft.isReadyToSave)

        // 6. Ambiguity flags
        val missingAmtDraft = SmartTransactionParser.parse("Makan siang pakai BCA", accounts, categories, refNow, isIndonesian = true)
        assertTrue(missingAmtDraft.missingAmount)
        assertFalse(missingAmtDraft.isReadyToSave)

        val missingAccDraft = SmartTransactionParser.parse("Beli buku 50rb", accounts, categories, refNow, isIndonesian = true)
        assertTrue(missingAccDraft.missingSourceAccount)
        assertFalse(missingAccDraft.isReadyToSave)

        // 7. 24-hour duplicate detection
        val existingRecent = TransactionEntity(
            id = 100L,
            title = coffeeDraft.title,
            amount = 45_000L,
            dateMillis = coffeeDraft.dateMillis - 3_600_000L, // 1 hour earlier
            type = TransactionType.EXPENSE,
            accountId = gopay.id,
            categoryId = foodCat.id
        )
        val existingOld = existingRecent.copy(
            id = 101L,
            dateMillis = coffeeDraft.dateMillis - (30L * 3_600_000L) // 30 hours earlier
        )
        assertNotNull(SmartTransactionParser.findPotentialDuplicate(coffeeDraft, listOf(existingRecent)))
        assertNull(SmartTransactionParser.findPotentialDuplicate(coffeeDraft, listOf(existingOld)))
    }

    @Test
    fun weeklyRecapEngine_computesStrictMonSunBounds_excludesNonCashFlow_andComputesDeltas() {
        val foodCat = CategoryEntity(id = 1L, name = "Makanan & Minuman", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#FF0000")
        val salaryCat = CategoryEntity(id = 2L, name = "Gaji", group = CategoryGroup.INCOME, iconName = "work", colorHex = "#00FF00")

        // Reference Wednesday May 13, 2026 -> Mon May 11 .. Sun May 17
        val wedRef = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 13, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val (start, end) = WeeklyRecapEngine.getWeekBounds(0, wedRef)
        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        val endCal = Calendar.getInstance().apply { timeInMillis = end }
        assertEquals(Calendar.MONDAY, startCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(11, startCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.SUNDAY, endCal.get(Calendar.DAY_OF_WEEK))
        assertEquals(17, endCal.get(Calendar.DAY_OF_MONTH))

        val prevWed = wedRef - 7L * 86_400_000L

        val transactions = listOf(
            // Current week INCOME & EXPENSE (count)
            TransactionEntity(id = 1L, title = "Gaji", amount = 5_000_000L, dateMillis = start + 3_600_000L, type = TransactionType.INCOME, accountId = 1L, categoryId = salaryCat.id),
            TransactionEntity(id = 2L, title = "Makan", amount = 250_000L, dateMillis = wedRef, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id),
            // Current week TRANSFER, DEBT_PAYMENT, INVESTMENT_BUY, INVESTMENT_SELL (must be excluded)
            TransactionEntity(id = 3L, title = "Transfer", amount = 1_000_000L, dateMillis = wedRef, type = TransactionType.TRANSFER, accountId = 1L, toAccountId = 2L),
            TransactionEntity(id = 4L, title = "Bayar CC", amount = 600_000L, dateMillis = wedRef, type = TransactionType.DEBT_PAYMENT, accountId = 1L, toAccountId = 3L),
            TransactionEntity(id = 5L, title = "Beli BBCA", amount = 900_000L, dateMillis = wedRef, type = TransactionType.INVESTMENT_BUY, accountId = 1L),
            TransactionEntity(id = 6L, title = "Jual BBCA", amount = 950_000L, dateMillis = wedRef, type = TransactionType.INVESTMENT_SELL, accountId = 1L),
            // Prior week INCOME & EXPENSE
            TransactionEntity(id = 7L, title = "Gaji Lalu", amount = 4_000_000L, dateMillis = prevWed, type = TransactionType.INCOME, accountId = 1L, categoryId = salaryCat.id),
            TransactionEntity(id = 8L, title = "Belanja Lalu", amount = 500_000L, dateMillis = prevWed, type = TransactionType.EXPENSE, accountId = 1L, categoryId = foodCat.id)
        )

        val summary = WeeklyRecapEngine.calculate(transactions, listOf(foodCat, salaryCat), weekOffset = 0, referenceNowMillis = wedRef, isIndonesian = true)
        assertFalse(summary.isEmpty)
        assertEquals(5_000_000L, summary.weeklyIncome)
        assertEquals(250_000L, summary.weeklyExpense)
        assertEquals(4_750_000L, summary.netCashFlow)
        assertEquals(2, summary.transactionCount)
        assertEquals(7, summary.dailyTrend.size)
        assertEquals(foodCat.id, summary.largestCategory?.categoryId)
        assertEquals(25, summary.incomeDeltaPct) // (5M - 4M) / 4M = +25%
        assertEquals(-50, summary.expenseDeltaPct) // (250k - 500k) / 500k = -50%

        // Empty far-past week
        val emptySummary = WeeklyRecapEngine.calculate(transactions, listOf(foodCat, salaryCat), weekOffset = -10, referenceNowMillis = wedRef, isIndonesian = false)
        assertTrue(emptySummary.isEmpty)
        assertEquals(0L, emptySummary.weeklyIncome)
        assertEquals(0L, emptySummary.weeklyExpense)
    }

    @Test
    fun financialHealthEngine_evaluates5Pillars_renormalizesNotApplicable_andHandlesEmptyData() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 15, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        // 1. Empty state -> INSUFFICIENT_DATA
        val emptyReport = FinancialHealthEngine.evaluate(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), now, isIndonesian = false)
        assertNull(emptyReport.overallScore)
        assertEquals(HealthGrade.INSUFFICIENT_DATA, emptyReport.grade)
        assertEquals(0, emptyReport.activeWeightTotal)
        assertTrue(emptyReport.indicators.all { it.status == IndicatorStatus.NOT_APPLICABLE })

        // 2. Partial data (only liquid account + income/expense, no budgets or bills)
        val bca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 10_000_000L, currentBalance = 10_000_000L)
        val monthIncome = TransactionEntity(id = 1L, title = "Salary", amount = 10_000_000L, dateMillis = now, type = TransactionType.INCOME, accountId = 1L)
        val monthExpense = TransactionEntity(id = 2L, title = "Dining", amount = 2_000_000L, dateMillis = now, type = TransactionType.EXPENSE, accountId = 1L, categoryId = 1L)

        val partialReport = FinancialHealthEngine.evaluate(
            accounts = listOf(bca),
            transactions = listOf(monthIncome, monthExpense),
            budgets = emptyList(),
            bills = emptyList(),
            billPayments = emptyList(),
            referenceNowMillis = now,
            isIndonesian = false
        )
        assertNotNull(partialReport.overallScore)
        // Active weights: cash_flow(25) + savings_rate(20) + liquidity(15) = 60
        assertEquals(60, partialReport.activeWeightTotal)
        assertEquals(IndicatorStatus.NOT_APPLICABLE, partialReport.indicators.first { it.id == "budget_discipline" }.status)
        assertEquals(IndicatorStatus.NOT_APPLICABLE, partialReport.indicators.first { it.id == "bill_consistency" }.status)
        val effSum = partialReport.indicators.sumOf { it.effectiveWeightPct }
        assertTrue(effSum in 99..101)

        // 3. Full data with budget under limit -> all 5 ACTUAL_DATA, high score
        val budget = BudgetEntity(id = 1L, categoryId = 1L, monthYear = "2026-05", limitAmount = 4_000_000L)
        val bill = com.example.data.model.BillEntity(
            id = 1L,
            name = "WiFi",
            category = BillCategory.INTERNET,
            amount = 350_000L,
            dueDateMillis = now + 5L * 86_400_000L,
            recurrence = BillRecurrence.MONTHLY,
            status = BillStatus.ACTIVE
        )
        val fullReport = FinancialHealthEngine.evaluate(
            accounts = listOf(bca),
            transactions = listOf(monthIncome, monthExpense),
            budgets = listOf(budget),
            bills = listOf(bill),
            billPayments = emptyList(),
            referenceNowMillis = now,
            isIndonesian = true
        )
        assertEquals(100, fullReport.activeWeightTotal)
        assertTrue(fullReport.indicators.all { it.status == IndicatorStatus.ACTUAL_DATA })
        assertTrue((fullReport.overallScore ?: 0) >= 85)
        assertEquals(HealthGrade.EXCELLENT, fullReport.grade)
    }

    @Test
    fun billTrackerAndRepository_handlesMonthEndClamping_preventsDuplicateCycle_andUpdatesBalance() = runBlocking<Unit> {
        // 1. Month-end clamping: Jan 31, 2025 -> Feb 28, 2025; Jan 31, 2024 -> Feb 29, 2024
        val jan31_2025 = Calendar.getInstance().apply {
            set(2025, Calendar.JANUARY, 31, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val feb28_2025 = BillTrackerEngine.calculateNextDueDate(jan31_2025, BillRecurrence.MONTHLY)
        val cal2025 = Calendar.getInstance().apply { timeInMillis = feb28_2025 }
        assertEquals(Calendar.FEBRUARY, cal2025.get(Calendar.MONTH))
        assertEquals(28, cal2025.get(Calendar.DAY_OF_MONTH))

        val jan31_2024 = Calendar.getInstance().apply {
            set(2024, Calendar.JANUARY, 31, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val feb29_2024 = BillTrackerEngine.calculateNextDueDate(jan31_2024, BillRecurrence.MONTHLY)
        val cal2024 = Calendar.getInstance().apply { timeInMillis = feb29_2024 }
        assertEquals(Calendar.FEBRUARY, cal2024.get(Calendar.MONTH))
        assertEquals(29, cal2024.get(Calendar.DAY_OF_MONTH))

        // 2. Repository markBillPaid atomically records expense tx, updates balance, advances due date, prevents same-cycle dup
        val bcaId = repository.createAccount("BCA", AccountType.BANK, 2_000_000L, "#0060AF")
        val billId = repository.createBill(
            name = "IndiHome",
            category = BillCategory.INTERNET,
            amount = 350_000L,
            dueDateMillis = jan31_2025,
            recurrence = BillRecurrence.MONTHLY,
            linkedAccountId = bcaId
        )

        repository.markBillPaid(
            billId = billId,
            paidAmount = 350_000L,
            accountId = bcaId,
            alsoRecordTransaction = true,
            paidAtMillis = jan31_2025
        )

        val updatedAcc = db.accountDao().getAccountById(bcaId)!!
        assertEquals(1_650_000L, updatedAcc.currentBalance)

        val updatedBill = db.billDao().getBillById(billId)!!
        val nextDueCal = Calendar.getInstance().apply { timeInMillis = updatedBill.dueDateMillis }
        assertEquals(Calendar.FEBRUARY, nextDueCal.get(Calendar.MONTH))
        assertEquals(28, nextDueCal.get(Calendar.DAY_OF_MONTH))

        val payments = db.billPaymentDao().getAllPaymentsSync()
        assertEquals(1, payments.size)
        assertNotNull(payments.first().linkedTransactionId)

        // Direct DAO/repository duplicate guard on exact same cycleDueDateMillis
        db.billDao().update(updatedBill.copy(dueDateMillis = jan31_2025))
        val dupFailed = runCatching {
            repository.markBillPaid(billId, 350_000L, bcaId, alsoRecordTransaction = false, paidAtMillis = jan31_2025)
        }.isFailure
        assertTrue(dupFailed)
    }

    @Test
    fun savingsGoalsAndRepository_virtualVsRealTransfer_preserveNetWorthWithoutDoubleCounting() = runBlocking<Unit> {
        val bcaId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF")
        val seabankId = repository.createAccount("SeaBank", AccountType.BANK, 2_000_000L, "#EA5F00")

        fun currentNetWorth(): Long {
            val accs = runBlocking { db.accountDao().getAllAccountsSync() }
            return FinanceCalculator.calculateNetWorthBreakdown(accs, emptyList(), emptyList()).netWorth
        }

        assertEquals(12_000_000L, currentNetWorth())

        val goalId = repository.createSavingsGoal(
            title = "Dana Darurat",
            category = GoalCategory.EMERGENCY_FUND,
            targetAmount = 10_000_000L,
            initialSavedAmount = 1_000_000L,
            plannedContributionAmount = 1_500_000L,
            plannedCadence = ContributionCadence.MONTHLY
        )
        assertEquals(10_000_000L, db.accountDao().getAccountById(bcaId)!!.currentBalance)
        assertEquals(2_000_000L, db.accountDao().getAccountById(seabankId)!!.currentBalance)
        assertEquals(12_000_000L, currentNetWorth())

        // Virtual contribution -> changes goal progress, leaves real balances & net worth unchanged
        repository.addGoalContribution(
            goalId = goalId,
            amount = 1_000_000L,
            createRealTransfer = false
        )
        assertEquals(2_000_000L, db.savingsGoalDao().getGoalById(goalId)!!.currentSavedAmount)
        assertEquals(10_000_000L, db.accountDao().getAccountById(bcaId)!!.currentBalance)
        assertEquals(12_000_000L, currentNetWorth())

        // Real internal transfer contribution -> updates balances, creates TRANSFER tx, preserves net worth
        repository.addGoalContribution(
            goalId = goalId,
            amount = 2_000_000L,
            createRealTransfer = true,
            fromAccountId = bcaId,
            toAccountId = seabankId
        )
        assertEquals(4_000_000L, db.savingsGoalDao().getGoalById(goalId)!!.currentSavedAmount)
        assertEquals(8_000_000L, db.accountDao().getAccountById(bcaId)!!.currentBalance)
        assertEquals(4_000_000L, db.accountDao().getAccountById(seabankId)!!.currentBalance)
        assertEquals(12_000_000L, currentNetWorth())

        val projection = SavingsGoalEngine.project(
            goal = db.savingsGoalDao().getGoalById(goalId)!!,
            contributions = db.goalContributionDao().getAllContributionsSync()
        )
        assertEquals(40, projection.progressPercent)
        assertEquals(6_000_000L, projection.remainingAmount)
        assertNotNull(projection.estimatedCompletionMillis)
    }

    @Test
    fun roomMigration3To4_preservesAllExistingV3DataIncludingLogos_andEnablesV4Tables() {
        val dbName = "migration_test_v3_v4.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `initialBalance` INTEGER NOT NULL, `currentBalance` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `accountNumber` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_uuid` ON `accounts` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL, `dateMillis` INTEGER NOT NULL, `type` TEXT NOT NULL, `accountId` INTEGER NOT NULL, `toAccountId` INTEGER, `categoryId` INTEGER, `notes` TEXT, `linkedInvestmentTxId` INTEGER)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_uuid` ON `transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_dateMillis` ON `transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `investment_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetId` INTEGER NOT NULL, `tickerOrName` TEXT NOT NULL, `actionType` TEXT NOT NULL, `unitsOrLots` REAL NOT NULL, `pricePerUnit` INTEGER NOT NULL, `grossAmount` INTEGER NOT NULL, `feeAmount` INTEGER NOT NULL, `costBasisDeducted` INTEGER, `realizedProfitLoss` INTEGER, `dateMillis` INTEGER NOT NULL, `sourceAccountId` INTEGER NOT NULL, `notes` TEXT, `pricePerUnitDecimal` REAL NOT NULL, `grossAmountDecimal` REAL NOT NULL, `dividendPerShareDecimal` REAL NOT NULL, `eligibleShares` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_investment_transactions_uuid` ON `investment_transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_assetId` ON `investment_transactions` (`assetId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_dateMillis` ON `investment_transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `stock_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `ticker` TEXT NOT NULL, `companyName` TEXT NOT NULL, `totalLots` INTEGER NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgPricePerShare` INTEGER NOT NULL, `currentMarketPrice` INTEGER NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDividendsReceived` INTEGER NOT NULL, `logoFileName` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_uuid` ON `stock_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_ticker` ON `stock_holdings` (`ticker`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDistributionsReinvested` REAL NOT NULL, `totalReinvestedUnits` REAL NOT NULL, `logoFileName` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_uuid` ON `mutual_fund_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_fundName` ON `mutual_fund_holdings` (`fundName`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `market_price_snapshots` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetKey` TEXT NOT NULL, `priceOrNav` REAL NOT NULL, `recordedAtMillis` INTEGER NOT NULL, `source` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_market_price_snapshots_uuid` ON `market_price_snapshots` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_market_price_snapshots_assetType_assetKey_recordedAtMillis` ON `market_price_snapshots` (`assetType`, `assetKey`, `recordedAtMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `group` TEXT NOT NULL, `iconName` TEXT NOT NULL, `colorHex` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_uuid` ON `categories` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `budgets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `categoryId` INTEGER NOT NULL, `monthYear` TEXT NOT NULL, `limitAmount` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_uuid` ON `budgets` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId_monthYear` ON `budgets` (`categoryId`, `monthYear`)""")

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-v3-1', 'BCA', 'BANK', 15000000, 14500000, '#0060AF', '', 0, 0)""")
                db.execSQL("""INSERT INTO `categories` VALUES (1, 'cat-v3-1', 'Makanan & Minuman', 'NEEDS', 'restaurant', '#E11D48')""")
                db.execSQL("""INSERT INTO `transactions` VALUES (1, 'tx-v3-1', 'Kopi', 50000, 1700000000000, 'EXPENSE', 1, NULL, 1, 'Catatan v3', NULL)""")
                db.execSQL("""INSERT INTO `stock_holdings` VALUES (1, 'stk-v3-1', 'BBCA', 'Bank Central Asia', 10, 9000000, 9000, 9800, 1700000000000, 250000, 150000, 'stock_1_abc.png')""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-v3-1', 'Sucor Flexi', 'Sucor AM', 'BALANCED', 500.0, 1000000, 2000.0, 2150.0, 1700000000000, 0, 5000.0, 2.3, 'fund_1_xyz.png')""")
                db.execSQL("""INSERT INTO `budgets` VALUES (1, 'bdg-v3-1', 1, '2026-05', 2000000)""")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val acc = migratedDb.accountDao().getAccountById(1L)
            assertEquals(14_500_000L, acc?.currentBalance)

            val tx = migratedDb.transactionDao().getAllTransactionsSync().single()
            assertEquals("Kopi", tx.title)

            val stock = migratedDb.stockHoldingDao().getStockByTicker("BBCA")
            assertEquals("stock_1_abc.png", stock?.logoFileName)

            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucor Flexi")
            assertEquals("fund_1_xyz.png", fund?.logoFileName)

            // Verify newly migrated v4 tables work immediately
            val migratedRepo = VeloraRepository(migratedDb, logoStorage)
            val billId = migratedRepo.createBill("PLN", BillCategory.ELECTRICITY, 500_000L, 1_800_000_000_000L, BillRecurrence.MONTHLY, linkedAccountId = 1L)
            val goalId = migratedRepo.createSavingsGoal("Dana Darurat", GoalCategory.EMERGENCY_FUND, 20_000_000L, 5_000_000L)
            assertTrue(billId > 0L && goalId > 0L)
            assertEquals(1, migratedDb.billDao().getAllBillsSync().size)
            assertEquals(1, migratedDb.savingsGoalDao().getAllGoalsSync().size)
        }

        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun backupV4AndLegacyV3Restore_roundTripAllV130DataAndCustomLogos() = runBlocking<Unit> {
        val accId = repository.createAccount("SeaBank", AccountType.BANK, 8_000_000L, "#EA5F00")
        val due = 1_780_000_000_000L
        val billId = repository.createBill("Spotify", BillCategory.SUBSCRIPTION, 55_000L, due, BillRecurrence.MONTHLY, linkedAccountId = accId)
        repository.markBillPaid(billId, 55_000L, accId, alsoRecordTransaction = true, paidAtMillis = due - 86_400_000L)

        val goalId = repository.createSavingsGoal("Liburan Jepang", GoalCategory.VACATION, 25_000_000L, 3_000_000L)
        repository.addGoalContribution(goalId, 1_500_000L, createRealTransfer = false)

        repository.recordStockBuy("BBCA", "Bank Central Asia", 1, 9_000L, 0L, due, accId, null)
        val stock = db.stockHoldingDao().getStockByTicker("BBCA")!!
        val logoFile = repository.setStockLogoBytes(stock.id, createTestPngBytes(android.graphics.Color.BLUE))
        val originalLogoBytes = logoStorage.readLogoBytes(logoFile)!!

        // 1. Export encrypted backup (>= v4) & verify full round-trip
        val v4Json = repository.exportBackupJson()
        assertTrue(org.json.JSONObject(v4Json).getInt("version") >= 4)
        val encrypted = BackupCryptoEngine.encryptBackup(v4Json, "VeloraV130!")

        db.clearAllTables()
        File(context.filesDir, "investment_logos").deleteRecursively()

        val decrypted = BackupCryptoEngine.decryptBackup(encrypted, "VeloraV130!")
        repository.restoreBackupJson(decrypted)

        assertEquals(1, db.billDao().getAllBillsSync().size)
        assertEquals("Spotify", db.billDao().getAllBillsSync().first().name)
        assertEquals(1, db.billPaymentDao().getAllPaymentsSync().size)
        assertEquals(1, db.savingsGoalDao().getAllGoalsSync().size)
        assertEquals(4_500_000L, db.savingsGoalDao().getAllGoalsSync().first().currentSavedAmount)
        assertEquals(2, db.goalContributionDao().getAllContributionsSync().size)
        val restoredStock = db.stockHoldingDao().getStockByTicker("BBCA")!!
        assertNotNull(restoredStock.logoFileName)
        assertTrue(originalLogoBytes.contentEquals(logoStorage.readLogoBytes(restoredStock.logoFileName)))

        // 2. Restore a legacy v3 backup JSON (without bills/goals arrays) onto clean DB
        db.clearAllTables()
        File(context.filesDir, "investment_logos").deleteRecursively()
        val legacyV3Obj = org.json.JSONObject(v4Json).apply {
            put("version", 3)
            remove("bills")
            remove("bill_payments")
            remove("savings_goals")
            remove("goal_contributions")
        }
        repository.restoreBackupJson(legacyV3Obj.toString())
        assertEquals(1, db.accountDao().getAllAccountsSync().size)
        assertEquals(0, db.billDao().getAllBillsSync().size)
        assertEquals(0, db.savingsGoalDao().getAllGoalsSync().size)
    }

    @Test
    fun composeUi_smartInputAndWealthScreens_renderInBothThemesAndLanguages() {
        val bca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 5_000_000L, currentBalance = 5_000_000L)
        val gopay = AccountEntity(id = 2L, name = "GoPay", type = AccountType.EWALLET, initialBalance = 500_000L, currentBalance = 500_000L)
        val foodCat = CategoryEntity(id = 10L, name = "Makanan & Minuman", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#FF0000")
        val existingLunch = TransactionEntity(
            id = 55L,
            title = "Makan siang",
            amount = 55_000L,
            dateMillis = System.currentTimeMillis(),
            type = TransactionType.EXPENSE,
            accountId = bca.id,
            categoryId = foodCat.id
        )

        var savedDraft: ParsedTransactionDraft? = null
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraIdStrings,
                    LocalAppLanguage provides AppLanguage.ID
                ) {
                    SmartTransactionSheet(
                        accounts = listOf(bca, gopay),
                        categories = listOf(foodCat),
                        existingTransactions = listOf(existingLunch),
                        onDismiss = {},
                        onConfirmSave = { draft, cb ->
                            savedDraft = draft
                            cb(true, null)
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("smart_input_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("smart_example_0").performClick() // "Makan siang 55rb pakai BCA"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("smart_input_duplicate_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("smart_input_save_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertEquals(55_000L, savedDraft?.amount)
        assertEquals(bca.id, savedDraft?.sourceAccountId)
    }

    @Test
    fun composeUi_homeAndSubScreens_displayPulseTilesAndAllFiveDeepDives() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)
        val showScreen = androidx.compose.runtime.mutableStateOf("HOME")

        composeTestRule.setContent {
            VeloraTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    when (showScreen.value) {
                        "HOME" -> HomeScreen(
                            viewModel = vm,
                            onNavigateToTransactions = {},
                            onNavigateToInvestments = {},
                            onTransactionClick = {}
                        )
                        "TX" -> TransactionsScreen(viewModel = vm, onOpenSmartInput = {})
                        "NET_WORTH" -> NetWorthDashboardScreen(viewModel = vm, onBack = {})
                        "WEEKLY" -> WeeklyRecapScreen(viewModel = vm, onBack = {})
                        "HEALTH" -> FinancialHealthScreen(viewModel = vm, onBack = {})
                        "BILLS" -> BillsTrackerScreen(viewModel = vm, onBack = {})
                        "GOALS" -> SavingsGoalsScreen(viewModel = vm, onBack = {})
                    }
                }
            }
        }

        // HomeScreen Wealth Pulse tiles in Light Platinum + EN
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("pulse_health_score"))
        composeTestRule.onNodeWithTag("pulse_health_score").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pulse_bills").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("pulse_savings_goals"))
        composeTestRule.onNodeWithTag("pulse_weekly_recap").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pulse_savings_goals").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_list").performScrollToNode(hasTestTag("pulse_net_worth"))
        composeTestRule.onNodeWithTag("pulse_net_worth").assertIsDisplayed()

        // Transactions header smart input CTA
        showScreen.value = "TX"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("open_smart_input_header_button").assertIsDisplayed()

        // All 5 deep-dive sub-screens
        showScreen.value = "NET_WORTH"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("net_worth_dashboard_screen").assertIsDisplayed()

        showScreen.value = "WEEKLY"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("weekly_recap_screen").assertIsDisplayed()

        showScreen.value = "HEALTH"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("financial_health_screen").assertIsDisplayed()

        showScreen.value = "BILLS"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bills_tracker_screen").assertIsDisplayed()

        showScreen.value = "GOALS"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("savings_goals_screen").assertIsDisplayed()
    }

    @Test
    fun addOrEditBillDialog_allowsSelectingCustomDueDateAndSavesPickedDate() {
        val bca = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 5_000_000L, currentBalance = 5_000_000L)
        var savedDueMillis: Long? = null

        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraIdStrings,
                    LocalAppLanguage provides AppLanguage.ID
                ) {
                    AddOrEditBillDialog(
                        accounts = listOf(bca),
                        onDismiss = {},
                        onSave = { _, _, _, dueMillis, _, _, _, _, _ ->
                            savedDueMillis = dueMillis
                        }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bill_name_input").performTextInput("Spotify Family")
        composeTestRule.onNodeWithTag("bill_amount_input").performTextInput("86000")
        composeTestRule.onNodeWithTag("bill_due_date_field").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val dialog = org.robolectric.shadows.ShadowDialog.getLatestDialog() as? DatePickerDialog
        assertNotNull("Expected native DatePickerDialog to open when clicking bill due date field", dialog)
        dialog!!.updateDate(2026, Calendar.DECEMBER, 25)
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("save_bill_button").performClick()
        composeTestRule.waitForIdle()

        assertNotNull(savedDueMillis)
        val pickedCal = Calendar.getInstance().apply { timeInMillis = savedDueMillis!! }
        assertEquals(2026, pickedCal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, pickedCal.get(Calendar.MONTH))
        assertEquals(25, pickedCal.get(Calendar.DAY_OF_MONTH))
    }
}

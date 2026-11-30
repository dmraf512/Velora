package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AccountEntity
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.AccountType
import com.example.data.model.AssetType
import com.example.data.model.InvestmentAction
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.SnapshotSource
import com.example.data.remote.MarketSyncScheduler
import com.example.data.remote.MarketSyncService
import com.example.data.repository.VeloraRepository
import com.example.domain.InvestmentAccountingEngine
import com.example.domain.LocaleNumberParser
import com.example.domain.PerformanceTimeframe
import com.example.domain.PortfolioAnalyticsEngine
import com.example.domain.PortfolioReportExporter
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.AccountIconResolver
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.components.MutualFundDividendDialog
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.zip.ZipInputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VeloraV110UpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: VeloraRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = VeloraRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun localeNumberParser_parsesIndonesianAndUsDecimalsAccurately() {
        assertEquals(0.2545, LocaleNumberParser.parseDoubleAmount("0,2545")!!, 0.00001)
        assertEquals(1997.73, LocaleNumberParser.parseDoubleAmount("1997,73")!!, 0.001)
        assertEquals(1997.73, LocaleNumberParser.parseDoubleAmount("1.997,73")!!, 0.001)
        assertEquals(508.36, LocaleNumberParser.parseDoubleAmount("Rp 508,36")!!, 0.001)
        assertEquals(1500000L, LocaleNumberParser.parseLongAmount("1.500.000"))
    }

    @Test
    fun mutualFundBuyAndDividendReinvestment_updatesUnitsWithoutTouchingCashOrDoubleCounting() = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 2_000_000L, "#00569B")
        val day1 = 1_700_000_000_000L
        val day2 = day1 + 86_400_000L

        // Buy 500 units @ NAV 1997.73 with fee Rp 1.000 -> gross ~ 998.865 + 1.000 = 999.865
        repository.recordMutualFundBuy(
            fundName = "Sucorinvest Equity Fund",
            fundManager = "Sucor Asset Management",
            fundType = MutualFundType.EQUITY,
            unitsToBuy = 500.0,
            navPerUnit = 1997.73,
            fee = 1_000L,
            dateMillis = day1,
            sourceAccountId = accId,
            notes = "Initial subscription"
        )

        val accountAfterBuy = db.accountDao().getAccountById(accId)!!
        assertEquals(2_000_000L - 999_865L, accountAfterBuy.currentBalance)

        val fundAfterBuy = db.mutualFundHoldingDao().getFundByName("Sucorinvest Equity Fund")!!
        assertEquals(500.0, fundAfterBuy.totalUnits, 0.0001)
        assertEquals(999_865L, fundAfterBuy.totalCostBasis)

        // Record Dividend Distribution: Rp 508.36 @ NAV 1997.73 -> ~0.2544688 units
        repository.recordMutualFundDistribution(
            fundId = fundAfterBuy.id,
            distributionAmount = 508.36,
            navAtDistribution = 1997.73,
            dateMillis = day2,
            notes = "Dividen kuartalan"
        )

        // 1) Bank balance MUST NOT change
        val accountAfterDist = db.accountDao().getAccountById(accId)!!
        assertEquals(accountAfterBuy.currentBalance, accountAfterDist.currentBalance)

        // 2) No cash income transaction added
        val cashTxs = db.transactionDao().getAllTransactionsSync()
        assertEquals(1, cashTxs.size)

        // 3) Units increased, cost basis unchanged, avgNav lowered
        val fundAfterDist = db.mutualFundHoldingDao().getFundById(fundAfterBuy.id)!!
        val expectedAddUnits = 508.36 / 1997.73
        assertEquals(500.0 + expectedAddUnits, fundAfterDist.totalUnits, 0.0001)
        assertEquals(999_865L, fundAfterDist.totalCostBasis)
        assertEquals(999_865.0 / fundAfterDist.totalUnits, fundAfterDist.avgNav, 0.01)
        assertEquals(508.36, fundAfterDist.totalDistributionsReinvested, 0.01)

        // 4) Summary Total Return reflects extra units WITHOUT double-counting distribution cash
        val summary = InvestmentAccountingEngine.summarizeMutualFundPortfolio(listOf(fundAfterDist))
        assertEquals(summary.unrealizedPnl + summary.realizedPnl, summary.totalPnl)
        assertTrue(summary.currentMarketValue > 500L * 1998L - 100L)

        // 5) Ledger entry is recorded as DIVIDEND_REINVESTMENT
        val ledger = db.investmentLedgerDao().getLedgerByAssetSync(fundAfterBuy.id, AssetType.MUTUAL_FUND)
        assertEquals(2, ledger.size)
        assertTrue(ledger.any { it.actionType == InvestmentAction.DIVIDEND_REINVESTMENT })
    }

    @Test(expected = IllegalArgumentException::class)
    fun duplicateMutualFundDistributionSameDaySameAmount_isRejected(): Unit = runBlocking {
        val accId = repository.createAccount("SeaBank", AccountType.BANK, 1_000_000L, "#FF5722")
        val day = 1_700_000_000_000L
        repository.recordMutualFundBuy(
            fundName = "RDPU Test",
            fundManager = "MI Test",
            fundType = MutualFundType.MONEY_MARKET,
            unitsToBuy = 100.0,
            navPerUnit = 1000.0,
            fee = 0L,
            dateMillis = day,
            sourceAccountId = accId,
            notes = null
        )
        val fund = db.mutualFundHoldingDao().getFundByName("RDPU Test")!!
        repository.recordMutualFundDistribution(fund.id, 508.36, 1997.73, day + 1000L, "Pertama")
        // Second identical entry on the same day must throw
        repository.recordMutualFundDistribution(fund.id, 508.36, 1997.73, day + 5000L, "Duplikat")
    }

    @Test
    fun stockCashDividendAndLedgerEditDeleteReplay_remainConsistent() = runBlocking {
        val accId = repository.createAccount("BCA", AccountType.BANK, 5_000_000L, "#00569B")
        val day1 = 1_700_000_000_000L

        repository.recordStockBuy("BBCA", "Bank Central Asia", 10, 1_000L, 1_000L, day1, accId, "Buy 1")
        // Total cash spent = 1,001,000 -> bank = 3,999,000
        assertEquals(3_999_000L, db.accountDao().getAccountById(accId)!!.currentBalance)

        val stock = db.stockHoldingDao().getStockByTicker("BBCA")!!
        repository.recordStockDividend(
            stockId = stock.id,
            dividendPerShare = 50.0,
            eligibleShares = 1000L,
            totalDividendOverride = null,
            dateMillis = day1 + 86_400_000L,
            destinationAccountId = accId,
            notes = "Dividen interim"
        )
        // +50,000 dividend -> bank = 4,049,000
        assertEquals(4_049_000L, db.accountDao().getAccountById(accId)!!.currentBalance)
        val stockAfterDiv = db.stockHoldingDao().getStockById(stock.id)!!
        assertEquals(50_000L, stockAfterDiv.totalDividendsReceived)

        // Edit the buy transaction lots from 10 to 5
        val buyLedger = db.investmentLedgerDao().getLedgerByAssetSync(stock.id, AssetType.STOCK)
            .first { it.actionType == InvestmentAction.BUY }
        repository.editInvestmentTransaction(
            buyLedger.copy(unitsOrLots = 5.0, grossAmount = 500_000L, grossAmountDecimal = 500_000.0)
        )

        val replayedStock = db.stockHoldingDao().getStockById(stock.id)!!
        assertEquals(5, replayedStock.totalLots)
        assertEquals(501_000L, replayedStock.totalCostBasis)
        // Account balance: 5,000,000 - 501,000 + 50,000 = 4,549,000
        assertEquals(4_549_000L, db.accountDao().getAccountById(accId)!!.currentBalance)

        // Delete dividend ledger entry
        val divLedger = db.investmentLedgerDao().getLedgerByAssetSync(stock.id, AssetType.STOCK)
            .first { it.actionType == InvestmentAction.DIVIDEND_CASH }
        repository.deleteInvestmentTransaction(divLedger.id)
        assertEquals(0L, db.stockHoldingDao().getStockById(stock.id)!!.totalDividendsReceived)
        assertEquals(4_499_000L, db.accountDao().getAccountById(accId)!!.currentBalance)
    }

    @Test
    fun roomMigration1To2_preservesExistingV1DataAndAddsV2Schema() {
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create a real v1 SQLite DB directly
        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS `accounts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `initialBalance` INTEGER NOT NULL, `currentBalance` INTEGER NOT NULL, `colorHex` TEXT NOT NULL, `accountNumber` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `isDeleted` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_accounts_uuid` ON `accounts` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `title` TEXT NOT NULL, `amount` INTEGER NOT NULL, `dateMillis` INTEGER NOT NULL, `type` TEXT NOT NULL, `accountId` INTEGER NOT NULL, `toAccountId` INTEGER, `categoryId` INTEGER, `notes` TEXT, `linkedInvestmentTxId` INTEGER)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_uuid` ON `transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_transactions_dateMillis` ON `transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `investment_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `assetType` TEXT NOT NULL, `assetId` INTEGER NOT NULL, `tickerOrName` TEXT NOT NULL, `actionType` TEXT NOT NULL, `unitsOrLots` REAL NOT NULL, `pricePerUnit` INTEGER NOT NULL, `grossAmount` INTEGER NOT NULL, `feeAmount` INTEGER NOT NULL, `costBasisDeducted` INTEGER, `realizedProfitLoss` INTEGER, `dateMillis` INTEGER NOT NULL, `sourceAccountId` INTEGER NOT NULL, `notes` TEXT)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_investment_transactions_uuid` ON `investment_transactions` (`uuid`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_assetId` ON `investment_transactions` (`assetId`)""")
                db.execSQL("""CREATE INDEX IF NOT EXISTS `index_investment_transactions_dateMillis` ON `investment_transactions` (`dateMillis`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `stock_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `ticker` TEXT NOT NULL, `companyName` TEXT NOT NULL, `totalLots` INTEGER NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgPricePerShare` INTEGER NOT NULL, `currentMarketPrice` INTEGER NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_uuid` ON `stock_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_ticker` ON `stock_holdings` (`ticker`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_uuid` ON `mutual_fund_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_mutual_fund_holdings_fundName` ON `mutual_fund_holdings` (`fundName`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `name` TEXT NOT NULL, `group` TEXT NOT NULL, `iconName` TEXT NOT NULL, `colorHex` TEXT NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_uuid` ON `categories` (`uuid`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `budgets` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `categoryId` INTEGER NOT NULL, `monthYear` TEXT NOT NULL, `limitAmount` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_uuid` ON `budgets` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId_monthYear` ON `budgets` (`categoryId`, `monthYear`)""")

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-uuid-1', 'SeaBank', 'BANK', 5000000, 4500000, '#FF5722', '', 0, 0)""")
                db.execSQL("""INSERT INTO `stock_holdings` VALUES (1, 'stk-uuid-1', 'BBCA', 'Bank Central Asia', 2, 1800000, 9000, 9500, 1700000000000)""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-uuid-1', 'Sucor Flexi', 'Sucor AM', 'BALANCED', 100.5, 200000, 1990.05, 2050.0, 1700000000000)""")
                db.execSQL("""INSERT INTO `investment_transactions` VALUES (1, 'led-uuid-1', 'MUTUAL_FUND', 1, 'Sucor Flexi', 'BUY', 100.5, 1990, 200000, 0, NULL, NULL, 1700000000000, 1, 'v1 note')""")
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
        }

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val rawDb = helper.writableDatabase
        rawDb.close()

        // Open with Room v3 via MIGRATION_1_2 -> MIGRATION_2_3
        val migratedDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()

        runBlocking {
            val acc = migratedDb.accountDao().getAccountById(1L)
            assertNotNull(acc)
            assertEquals("SeaBank", acc!!.name)
            assertEquals(4_500_000L, acc.currentBalance)

            val stock = migratedDb.stockHoldingDao().getStockByTicker("BBCA")
            assertNotNull(stock)
            assertEquals(2, stock!!.totalLots)
            assertEquals(9500L, stock.currentMarketPrice)

            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucor Flexi")
            assertNotNull(fund)
            assertEquals(100.5, fund!!.totalUnits, 0.001)
            assertEquals(2050.0, fund.currentNav, 0.001)

            val ledger = migratedDb.investmentLedgerDao().getLedgerById(1L)
            assertNotNull(ledger)
            assertEquals(1990.0, ledger!!.pricePerUnitDecimal, 0.01)

            val snapshots = migratedDb.marketPriceSnapshotDao().getAllSnapshotsSync()
            assertTrue(snapshots.size >= 2)
        }
        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun marketSyncParserAndIdxScheduleWindow_workCorrectly() {
        val sampleJson = """
            {
              "chart": {
                "result": [
                  {
                    "meta": { "symbol": "BBCA.JK", "regularMarketPrice": 10250.0 }
                  }
                ]
              }
            }
        """.trimIndent()
        assertEquals(10250.0, MarketSyncService.parseYahooFinancePrice(sampleJson)!!, 0.01)
        assertEquals("BBCA.JK", MarketSyncService.toYahooIdxSymbol("bbca"))
        assertEquals(null, MarketSyncService.parseYahooFinancePrice("{invalid"))

        val wib = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta")).apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.WEDNESDAY)
            set(Calendar.DAY_OF_WEEK, Calendar.WEDNESDAY)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 30)
        }
        assertTrue(MarketSyncScheduler.isIdxTradingSyncWindow(wib.timeInMillis))

        wib.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        assertFalse(MarketSyncScheduler.isIdxTradingSyncWindow(wib.timeInMillis))
    }

    @Test
    fun analyticsAndExports_generateAccurateAllocationSeriesCsvAndValidXlsx() = runBlocking {
        val accId = repository.createAccount("SeaBank", AccountType.BANK, 10_000_000L, "#FF5722")
        val day1 = 1_700_000_000_000L
        repository.recordStockBuy("BBRI", "Bank Rakyat", 5, 5_000L, 0L, day1, accId, null) // 2,500,000
        repository.recordMutualFundBuy("RDPT Stabil", "Manulife", MutualFundType.FIXED_INCOME, 1000.0, 2500.0, 0L, day1 + 1000L, accId, null) // 2,500,000

        val stocks = repository.getAllStocksSync()
        val funds = repository.getAllFundsSync()
        val ledger = db.investmentLedgerDao().getAllLedgerSync()
        val snapshots = db.marketPriceSnapshotDao().getAllSnapshotsSync()

        val allocation = PortfolioAnalyticsEngine.calculateAllocation(stocks, funds)
        assertEquals(5_000_000L, allocation.totalMarketValue)
        assertEquals(50.0, allocation.stockPercentage, 0.1)
        assertEquals(50.0, allocation.mutualFundPercentage, 0.1)

        val series = PortfolioAnalyticsEngine.buildPerformanceSeries(
            timeframe = PerformanceTimeframe.ALL,
            stocks = stocks,
            funds = funds,
            ledger = ledger,
            snapshots = snapshots,
            nowMillis = day1 + 172_800_000L
        )
        assertTrue(series.points.isNotEmpty())
        assertEquals(5_000_000L, series.endValue)

        // CSV checks
        val stockCsv = PortfolioReportExporter.generateStockCsv(stocks, ledger)
        assertTrue(stockCsv.contains("BBRI"))
        val fundCsv = PortfolioReportExporter.generateMutualFundCsv(funds, ledger)
        assertTrue(fundCsv.contains("RDPT Stabil"))

        // XLSX ZIP verification
        val xlsxOut = ByteArrayOutputStream()
        PortfolioReportExporter.generateMutualFundXlsx(xlsxOut, funds, ledger)
        val zipEntries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(xlsxOut.toByteArray())).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                zipEntries.add(entry.name)
                entry = zis.nextEntry
            }
        }
        assertTrue(zipEntries.contains("[Content_Types].xml"))
        assertTrue(zipEntries.contains("xl/workbook.xml"))
        assertTrue(zipEntries.contains("xl/worksheets/sheet1.xml"))
        assertTrue(zipEntries.contains("xl/worksheets/sheet3.xml"))
    }

    @Test
    fun buyMutualFundDialog_validatesAndSubmitsIndonesianCommaDecimals() {
        var submittedName = ""
        var submittedUnits = 0.0
        var submittedNav = 0.0
        var submittedFee = -1L
        var submittedAccId = -1L

        val sampleAccount = AccountEntity(
            id = 42L,
            name = "SeaBank",
            type = AccountType.BANK,
            initialBalance = 5_000_000L,
            currentBalance = 5_000_000L
        )

        composeTestRule.setContent {
            VeloraTheme {
                BuyInvestmentDialog(
                    accounts = listOf(sampleAccount),
                    onDismiss = {},
                    onConfirmStock = { _, _, _, _, _, _, cb -> cb(true, null) },
                    onConfirmFund = { name, _, _, units, nav, fee, accId, cb ->
                        submittedName = name
                        submittedUnits = units
                        submittedNav = nav
                        submittedFee = fee
                        submittedAccId = accId
                        cb(true, null)
                    }
                )
            }
        }

        // Switch to Reksa Dana tab
        composeTestRule.onNodeWithTag("buy_investment_tab_fund").performClick()

        // Tap Beli while fields are empty -> inline Indonesian error message must appear
        composeTestRule.onNodeWithTag("buy_investment_confirm_button").performClick()
        composeTestRule.onNodeWithTag("buy_investment_error_text").assertIsDisplayed()

        // Fill valid mutual fund data using Indonesian comma decimals
        composeTestRule.onNodeWithTag("buy_fund_name_input").performScrollTo().performTextInput("Sucorinvest Equity Fund")
        composeTestRule.onNodeWithTag("buy_fund_manager_input").performScrollTo().performTextInput("Sucor AM")
        composeTestRule.onNodeWithTag("buy_fund_units_input").performScrollTo().performTextInput("100,5")
        composeTestRule.onNodeWithTag("buy_fund_nav_input").performScrollTo().performTextInput("1997,73")
        composeTestRule.onNodeWithTag("buy_fund_fee_input").performScrollTo().performTextReplacement("500")

        composeTestRule.onNodeWithTag("buy_investment_confirm_button").performClick()

        assertEquals("Sucorinvest Equity Fund", submittedName)
        assertEquals(100.5, submittedUnits, 0.0001)
        assertEquals(1997.73, submittedNav, 0.001)
        assertEquals(500L, submittedFee)
        assertEquals(42L, submittedAccId)
    }

    @Test
    fun mutualFundDividendDialog_calculatesPreviewAndSubmitsReinvestment() {
        var submittedAmount = 0.0
        var submittedNav = 0.0
        var submittedNotes: String? = null

        val sampleFund = MutualFundHoldingEntity(
            id = 7L,
            fundName = "RDPU Prima",
            fundManager = "Manajer Prima",
            fundType = MutualFundType.MONEY_MARKET,
            totalUnits = 1000.0,
            totalCostBasis = 1_500_000L,
            avgNav = 1500.0,
            currentNav = 1997.73,
            lastUpdatedMillis = 1_700_000_000_000L
        )

        composeTestRule.setContent {
            VeloraTheme {
                MutualFundDividendDialog(
                    fund = sampleFund,
                    onDismiss = {},
                    onConfirm = { amount, nav, _, notes, cb ->
                        submittedAmount = amount
                        submittedNav = nav
                        submittedNotes = notes
                        cb(true, null)
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("fund_dividend_amount_input").performScrollTo().performTextInput("508,36")
        composeTestRule.onNodeWithTag("fund_dividend_nav_input").performScrollTo().performTextReplacement("1997,73")
        composeTestRule.onNodeWithTag("fund_dividend_notes_input").performScrollTo().performTextInput("Dividen Mei")

        composeTestRule.onNodeWithTag("fund_dividend_preview_units").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_dividend_confirm_button").performClick()

        assertEquals(508.36, submittedAmount, 0.001)
        assertEquals(1997.73, submittedNav, 0.001)
        assertEquals("Dividen Mei", submittedNotes)
    }

    @Test
    fun accountBrandLogos_renderVisualAssetsInsteadOfInitials() {
        assertEquals(R.drawable.ic_brand_seabank, AccountIconResolver.resolve("SeaBank", AccountType.BANK).drawableRes)
        assertEquals(R.drawable.ic_brand_gopay, AccountIconResolver.resolve("GoPay", AccountType.EWALLET).drawableRes)
        assertEquals(R.drawable.ic_brand_dana, AccountIconResolver.resolve("DANA", AccountType.EWALLET).drawableRes)
        assertEquals(R.drawable.ic_brand_bca, AccountIconResolver.resolve("BCA", AccountType.BANK).drawableRes)
        assertEquals(R.drawable.ic_brand_shopeepay, AccountIconResolver.resolve("ShopeePay", AccountType.EWALLET).drawableRes)
        assertEquals(R.drawable.ic_brand_cash, AccountIconResolver.resolve("Cash", AccountType.CASH).drawableRes)
        assertEquals(R.drawable.ic_brand_credit_card, AccountIconResolver.resolve("PayLater", AccountType.LIABILITY).drawableRes)
        assertEquals(null, AccountIconResolver.resolve("Tabungan Khusus", AccountType.BANK).drawableRes)
        assertEquals(null, AccountIconResolver.resolve("Dompet Lain", AccountType.EWALLET).drawableRes)

        @OptIn(ExperimentalLayoutApi::class)
        composeTestRule.setContent {
            VeloraTheme {
                FlowRow {
                    AccountIconBadge(accountName = "SeaBank", accountType = AccountType.BANK)
                    AccountIconBadge(accountName = "GoPay", accountType = AccountType.EWALLET)
                    AccountIconBadge(accountName = "DANA", accountType = AccountType.EWALLET)
                    AccountIconBadge(accountName = "BCA", accountType = AccountType.BANK)
                    AccountIconBadge(accountName = "ShopeePay", accountType = AccountType.EWALLET)
                    AccountIconBadge(accountName = "Cash", accountType = AccountType.CASH)
                    AccountIconBadge(accountName = "Kartu Kredit", accountType = AccountType.LIABILITY)
                    AccountIconBadge(accountName = "Bank Custom", accountType = AccountType.BANK)
                    AccountIconBadge(accountName = "Wallet Custom", accountType = AccountType.EWALLET)
                }
            }
        }

        // Visual brand logos and illustrations must be displayed
        composeTestRule.onNodeWithContentDescription("SeaBank Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("GoPay Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("DANA Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("BCA Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("ShopeePay Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Cash Wallet Illustration").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Credit Card Illustration").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Bank Account Icon").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("E-Wallet Account Icon").assertIsDisplayed()

        // Text initials must never be rendered
        listOf("SB", "GP", "DN", "SP", "BCA").forEach { forbiddenInitial ->
            composeTestRule.onNodeWithText(forbiddenInitial).assertDoesNotExist()
        }
    }
}

package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.InvestmentLogoStorage
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import com.example.data.repository.VeloraRepository
import com.example.security.BackupCryptoEngine
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.AccountIconResolver
import com.example.ui.components.MutualFundDetailDialog
import com.example.ui.components.StockDetailDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.localization.VeloraIdStrings
import com.example.ui.screens.IntroScreen
import com.example.ui.screens.MutualFundHoldingCard
import com.example.ui.screens.StockHoldingCard
import com.example.ui.theme.VeloraTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VeloraV112UpgradeTest {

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

    private fun createTestImageBytes(width: Int, height: Int, color: Int, format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG): ByteArray {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        val out = ByteArrayOutputStream()
        bmp.compress(format, 95, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun roomMigration2To3_preservesExistingV2DataAndAddsNullableLogoColumns() {
        val dbName = "migration_test_v2_v3.db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(2) {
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
                db.execSQL("""CREATE TABLE IF NOT EXISTS `stock_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `ticker` TEXT NOT NULL, `companyName` TEXT NOT NULL, `totalLots` INTEGER NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgPricePerShare` INTEGER NOT NULL, `currentMarketPrice` INTEGER NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDividendsReceived` INTEGER NOT NULL)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_uuid` ON `stock_holdings` (`uuid`)""")
                db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_holdings_ticker` ON `stock_holdings` (`ticker`)""")
                db.execSQL("""CREATE TABLE IF NOT EXISTS `mutual_fund_holdings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `uuid` TEXT NOT NULL, `fundName` TEXT NOT NULL, `fundManager` TEXT NOT NULL, `fundType` TEXT NOT NULL, `totalUnits` REAL NOT NULL, `totalCostBasis` INTEGER NOT NULL, `avgNav` REAL NOT NULL, `currentNav` REAL NOT NULL, `lastUpdatedMillis` INTEGER NOT NULL, `realizedPnlTotal` INTEGER NOT NULL, `totalDistributionsReinvested` REAL NOT NULL, `totalReinvestedUnits` REAL NOT NULL)""")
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

                db.execSQL("""INSERT INTO `accounts` VALUES (1, 'acc-v2-1', 'SeaBank', 'BANK', 8000000, 7500000, '#EA5F00', '', 0, 0)""")
                db.execSQL("""INSERT INTO `stock_holdings` VALUES (1, 'stk-v2-1', 'BBCA', 'Bank Central Asia', 5, 4500000, 9000, 9600, 1700000000000, 120000, 50000)""")
                db.execSQL("""INSERT INTO `mutual_fund_holdings` VALUES (1, 'fnd-v2-1', 'Sucor Flexi', 'Sucor AM', 'BALANCED', 200.0, 400000, 2000.0, 2100.0, 1700000000000, 0, 1200.0, 0.6)""")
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
            assertNotNull(acc)
            assertEquals(7_500_000L, acc!!.currentBalance)

            val stock = migratedDb.stockHoldingDao().getStockByTicker("BBCA")
            assertNotNull(stock)
            assertEquals(5, stock!!.totalLots)
            assertEquals(120_000L, stock.realizedPnlTotal)
            assertNull(stock.logoFileName)

            val fund = migratedDb.mutualFundHoldingDao().getFundByName("Sucor Flexi")
            assertNotNull(fund)
            assertEquals(200.0, fund!!.totalUnits, 0.001)
            assertNull(fund.logoFileName)
        }
        migratedDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun customInvestmentLogos_atomicUploadReplaceRemoveAndStartupReconciliation_leaveZeroOrphans() = runBlocking<Unit> {
        val accId = repository.createAccount("BCA", AccountType.BANK, 10_000_000L, "#0060AF")
        repository.recordStockBuy("BBCA", "Bank Central Asia", 2, 9_000L, 0L, 1_700_000_000_000L, accId, null)
        repository.recordMutualFundBuy("RDPU Prima", "Manajer Prima", MutualFundType.MONEY_MARKET, 100.0, 1000.0, 0L, 1_700_000_000_000L, accId, null)

        val stock = db.stockHoldingDao().getStockByTicker("BBCA")!!
        val fund = db.mutualFundHoldingDao().getFundByName("RDPU Prima")!!

        // 1. Reject corrupt bytes without leaving staging or committed files
        val rejected = runCatching {
            repository.setStockLogoBytes(stock.id, "not-an-image".toByteArray())
        }.isFailure
        assertTrue(rejected)
        assertNull(db.stockHoldingDao().getStockById(stock.id)!!.logoFileName)
        assertEquals(0, logoStorage.listCommittedFileNames().size)
        assertEquals(0, File(context.filesDir, "investment_logos_staging").listFiles()?.size ?: 0)

        // 2. Upload oversized 600x400 JPEG -> normalized to PNG <= 256px and persisted
        val rawJpeg = createTestImageBytes(600, 400, android.graphics.Color.BLUE, Bitmap.CompressFormat.JPEG)
        val firstLogo = repository.setStockLogoBytes(stock.id, rawJpeg)
        assertNotNull(logoStorage.resolveExistingLogoFile(firstLogo))
        val decodedFirst = BitmapFactory.decodeFile(logoStorage.resolveExistingLogoFile(firstLogo)!!.absolutePath)
        assertTrue(decodedFirst.width <= 256 && decodedFirst.height <= 256)
        assertEquals(firstLogo, db.stockHoldingDao().getStockById(stock.id)!!.logoFileName)

        // 3. Replace stock logo -> old logo file deleted cleanly, only 1 committed file exists
        val rawPng2 = createTestImageBytes(120, 120, android.graphics.Color.GREEN)
        val secondLogo = repository.setStockLogoBytes(stock.id, rawPng2)
        assertNotEquals(firstLogo, secondLogo)
        assertNull(logoStorage.resolveExistingLogoFile(firstLogo))
        assertNotNull(logoStorage.resolveExistingLogoFile(secondLogo))
        assertEquals(setOf(secondLogo), logoStorage.listCommittedFileNames())

        // 4. Upload for non-existent stock cleans up promoted file (0 orphans)
        val missingStockErr = runCatching {
            repository.setStockLogoBytes(99999L, rawPng2)
        }.isFailure
        assertTrue(missingStockErr)
        assertEquals(setOf(secondLogo), logoStorage.listCommittedFileNames())

        // 5. Upload fund logo then test reconcileInvestmentLogos() clears orphan file + dangling DB ref
        val fundLogo = repository.setMutualFundLogoBytes(fund.id, rawPng2)
        assertEquals(setOf(secondLogo, fundLogo), logoStorage.listCommittedFileNames())

        // Simulate crash residue: orphan file on disk + dangling DB ref whose file vanished
        val orphanDisk = File(File(context.filesDir, "investment_logos"), "stock_orphan_dead.png")
        orphanDisk.writeBytes(rawPng2)
        File(File(context.filesDir, "investment_logos"), secondLogo).delete() // stock DB points to missing file

        repository.reconcileInvestmentLogos()

        // Stock's broken reference cleared; disk orphan deleted; healthy fund logo untouched
        assertNull(db.stockHoldingDao().getStockById(stock.id)!!.logoFileName)
        assertEquals(fundLogo, db.mutualFundHoldingDao().getFundById(fund.id)!!.logoFileName)
        assertEquals(setOf(fundLogo), logoStorage.listCommittedFileNames())

        // 6. Remove fund logo -> clears DB and deletes disk file
        repository.removeMutualFundLogo(fund.id)
        assertNull(db.mutualFundHoldingDao().getFundById(fund.id)!!.logoFileName)
        assertEquals(emptySet<String>(), logoStorage.listCommittedFileNames())
    }

    @Test
    fun encryptedBackupAndRestore_roundTripsCustomInvestmentLogos_andRejectsCorruptPayloadWithoutOrphans() = runBlocking<Unit> {
        val accId = repository.createAccount("SeaBank", AccountType.BANK, 5_000_000L, "#EA5F00")
        repository.recordStockBuy("TLKM", "Telkom Indonesia", 3, 3_000L, 0L, 1_700_000_000_000L, accId, null)
        repository.recordMutualFundBuy("Sucor Equity", "Sucor AM", MutualFundType.EQUITY, 50.0, 2000.0, 0L, 1_700_000_000_000L, accId, null)

        val stock = db.stockHoldingDao().getStockByTicker("TLKM")!!
        val fund = db.mutualFundHoldingDao().getFundByName("Sucor Equity")!!

        val stockLogoBytes = createTestImageBytes(96, 96, android.graphics.Color.YELLOW)
        val fundLogoBytes = createTestImageBytes(96, 96, android.graphics.Color.CYAN)
        val oldStockLogo = repository.setStockLogoBytes(stock.id, stockLogoBytes)
        val oldFundLogo = repository.setMutualFundLogoBytes(fund.id, fundLogoBytes)
        val savedStockBytes = logoStorage.readLogoBytes(oldStockLogo)!!
        val savedFundBytes = logoStorage.readLogoBytes(oldFundLogo)!!

        val plainJson = repository.exportBackupJson()
        val encrypted = BackupCryptoEngine.encryptBackup(plainJson, "VeloraPass123!")

        // Wipe local DB and local logo files (simulating reinstall / restore on new device)
        db.clearAllTables()
        File(context.filesDir, "investment_logos").deleteRecursively()
        assertEquals(emptySet<String>(), logoStorage.listCommittedFileNames())

        val decryptedJson = BackupCryptoEngine.decryptBackup(encrypted, "VeloraPass123!")
        repository.restoreBackupJson(decryptedJson)

        val restoredStock = db.stockHoldingDao().getStockByTicker("TLKM")!!
        val restoredFund = db.mutualFundHoldingDao().getFundByName("Sucor Equity")!!
        assertNotNull(restoredStock.logoFileName)
        assertNotNull(restoredFund.logoFileName)
        assertTrue(savedStockBytes.contentEquals(logoStorage.readLogoBytes(restoredStock.logoFileName)))
        assertTrue(savedFundBytes.contentEquals(logoStorage.readLogoBytes(restoredFund.logoFileName)))

        // Corrupted image payload inside backup must abort cleanly without leaving orphans or breaking current logos
        val corruptJson = plainJson.replace("\"TLKM\"", "\"TLKM\"").let { json ->
            val obj = org.json.JSONObject(json)
            obj.getJSONObject("investment_logos").put(oldStockLogo, "!!!CORRUPT_NOT_PNG!!!")
            obj.toString()
        }
        val beforeFiles = logoStorage.listCommittedFileNames()
        val failedCorrupt = runCatching { repository.restoreBackupJson(corruptJson) }.isFailure
        assertTrue(failedCorrupt)
        assertEquals(beforeFiles, logoStorage.listCommittedFileNames())
        assertTrue(savedStockBytes.contentEquals(logoStorage.readLogoBytes(restoredStock.logoFileName)))
    }

    @Test
    fun introScreen_showsGoldenRibbonMorphAndActiveLanguageTaglines() {
        var finishCountId = 0
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraIdStrings,
                    LocalAppLanguage provides AppLanguage.ID
                ) {
                    IntroScreen(onFinished = { finishCountId++ })
                }
            }
        }

        composeTestRule.onNodeWithTag("velora_intro_ribbon_canvas").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(800L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intro_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithText("Manajemen Keuangan Pribadi Eksklusif").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.waitForIdle()
        assertEquals(1, finishCountId)
    }

    @Test
    fun originalFiveBankAndEwalletLogos_renderWithoutInitials() {
        assertTrue(AccountIconResolver.resolve("SeaBank", AccountType.BANK).isOfficialBrandLockup)
        assertTrue(AccountIconResolver.resolve("BCA", AccountType.BANK).isOfficialBrandLockup)
        assertTrue(AccountIconResolver.resolve("GoPay", AccountType.EWALLET).isOfficialBrandLockup)
        assertTrue(AccountIconResolver.resolve("DANA", AccountType.EWALLET).isOfficialBrandLockup)
        assertTrue(AccountIconResolver.resolve("ShopeePay", AccountType.EWALLET).isOfficialBrandLockup)
        assertFalse(AccountIconResolver.resolve("Cash", AccountType.CASH).isOfficialBrandLockup)
        assertFalse(AccountIconResolver.resolve("Other Bank", AccountType.BANK).isOfficialBrandLockup)

        composeTestRule.setContent {
            VeloraTheme {
                Row {
                    AccountIconBadge(accountName = "SeaBank", accountType = AccountType.BANK)
                    AccountIconBadge(accountName = "BCA", accountType = AccountType.BANK)
                    AccountIconBadge(accountName = "GoPay", accountType = AccountType.EWALLET)
                    AccountIconBadge(accountName = "DANA", accountType = AccountType.EWALLET)
                    AccountIconBadge(accountName = "ShopeePay", accountType = AccountType.EWALLET)
                }
            }
        }

        composeTestRule.onNodeWithContentDescription("SeaBank Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("BCA Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("GoPay Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("DANA Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("ShopeePay Logo").assertIsDisplayed()
    }

    @Test
    fun investmentCardsAndDetailSheets_displayCustomLogosAndManageLogoDialog() {
        val (stockWithLogo, fundWithLogo) = runBlocking {
            val accId = repository.createAccount("BCA", AccountType.BANK, 5_000_000L, "#0060AF")
            repository.recordStockBuy("BBRI", "Bank Rakyat Indonesia", 2, 5_000L, 0L, 1_700_000_000_000L, accId, null)
            repository.recordMutualFundBuy("RDPT Stabil", "Manulife", MutualFundType.FIXED_INCOME, 100.0, 2000.0, 0L, 1_700_000_000_000L, accId, null)

            val stock = db.stockHoldingDao().getStockByTicker("BBRI")!!.let {
                val file = repository.setStockLogoBytes(it.id, createTestImageBytes(64, 64, android.graphics.Color.RED))
                it.copy(logoFileName = file)
            }
            val fund = db.mutualFundHoldingDao().getFundByName("RDPT Stabil")!!.let {
                val file = repository.setMutualFundLogoBytes(it.id, createTestImageBytes(64, 64, android.graphics.Color.MAGENTA))
                it.copy(logoFileName = file)
            }
            stock to fund
        }

        val showDetail = androidx.compose.runtime.mutableStateOf("NONE")
        composeTestRule.setContent {
            VeloraTheme {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    Column {
                        StockHoldingCard(stock = stockWithLogo, hideBalance = false, onUpdatePriceClick = {})
                        MutualFundHoldingCard(fund = fundWithLogo, hideBalance = false, onUpdateNavClick = {})
                    }
                    if (showDetail.value == "STOCK") {
                        StockDetailDialog(
                            stock = stockWithLogo,
                            ledgerEntries = emptyList(),
                            accounts = emptyList(),
                            hideBalance = false,
                            onDismiss = {},
                            onUpdatePrice = {},
                            onBuyMore = {},
                            onSell = {},
                            onRecordDividend = { _, _, _, _, _, _, cb -> cb(true, null) },
                            onEditLedger = { _, cb -> cb(true, null) },
                            onDeleteLedger = { _, cb -> cb(true, null) }
                        )
                    } else if (showDetail.value == "FUND") {
                        MutualFundDetailDialog(
                            fund = fundWithLogo,
                            ledgerEntries = emptyList(),
                            hideBalance = false,
                            onDismiss = {},
                            onUpdateNav = {},
                            onBuyMore = {},
                            onSell = {},
                            onRecordDistribution = { _, _, _, _, cb -> cb(true, null) },
                            onEditLedger = { _, cb -> cb(true, null) },
                            onDeleteLedger = { _, cb -> cb(true, null) }
                        )
                    }
                }
            }
        }

        val stockFile = logoStorage.resolveExistingLogoFile(stockWithLogo.logoFileName)
        val fundFile = logoStorage.resolveExistingLogoFile(fundWithLogo.logoFileName)
        assertNotNull(stockFile)
        assertNotNull(fundFile)
        assertNotNull(BitmapFactory.decodeByteArray(stockFile!!.readBytes(), 0, stockFile.length().toInt()))
        assertNotNull(BitmapFactory.decodeByteArray(fundFile!!.readBytes(), 0, fundFile.length().toInt()))

        composeTestRule.waitUntil(timeoutMillis = 5_000L) {
            org.robolectric.shadows.ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeTestRule.mainClock.advanceTimeBy(16L)
            composeTestRule.onAllNodesWithTag("stock_card_logo_BBRI", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithTag("fund_card_logo_${fundWithLogo.id}", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("stock_card_logo_BBRI", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_card_logo_${fundWithLogo.id}", useUnmergedTree = true).assertIsDisplayed()

        // Open StockDetailDialog & Manage Logo Dialog
        showDetail.value = "STOCK"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stock_detail_logo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manage_logo_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("choose_logo_gallery_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("remove_logo_button").assertIsDisplayed()

        // Switch to MutualFundDetailDialog & Manage Logo Dialog
        showDetail.value = "FUND"
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fund_detail_logo_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manage_logo_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("choose_logo_gallery_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("remove_logo_button").assertIsDisplayed()
    }
}

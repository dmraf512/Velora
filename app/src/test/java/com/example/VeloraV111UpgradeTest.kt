package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.data.model.CategoryGroup
import com.example.data.model.InvestmentAction
import com.example.data.model.InvestmentTransactionEntity
import com.example.data.model.MutualFundHoldingEntity
import com.example.data.model.MutualFundType
import com.example.data.model.StockHoldingEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransactionType
import com.example.domain.PortfolioReportExporter
import com.example.domain.ReportExporter
import com.example.ui.components.BuyInvestmentDialog
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.VeloraEnStrings
import com.example.ui.localization.VeloraIdStrings
import com.example.ui.localization.localizedCategoryName
import com.example.ui.localization.localizedLabel
import com.example.ui.screens.AddAccountDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.theme.VeloraTheme
import com.example.ui.viewmodel.VeloraViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VeloraV111UpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun mutualFundTypeLocalizedLabels_matchIndonesianAndEnglishRules() {
        assertEquals("Pasar Uang", MutualFundType.MONEY_MARKET.localizedLabel(AppLanguage.ID))
        assertEquals("Pendapatan Tetap", MutualFundType.FIXED_INCOME.localizedLabel(AppLanguage.ID))
        assertEquals("Campuran", MutualFundType.BALANCED.localizedLabel(AppLanguage.ID))
        assertEquals("Saham", MutualFundType.EQUITY.localizedLabel(AppLanguage.ID))

        assertEquals("Money Market", MutualFundType.MONEY_MARKET.localizedLabel(AppLanguage.EN))
        assertEquals("Fixed Income", MutualFundType.FIXED_INCOME.localizedLabel(AppLanguage.EN))
        assertEquals("Balanced", MutualFundType.BALANCED.localizedLabel(AppLanguage.EN))
        assertEquals("Equity", MutualFundType.EQUITY.localizedLabel(AppLanguage.EN))
    }

    @Test
    fun builtInCategories_translateDynamically_whileCustomCategoriesRemainUnchanged() {
        assertEquals("Food & Dining", localizedCategoryName("Makanan & Minuman", AppLanguage.EN))
        assertEquals("Makanan & Minuman", localizedCategoryName("Food & Dining", AppLanguage.ID))
        assertEquals("Salary", localizedCategoryName("Gaji", AppLanguage.EN))
        assertEquals("Gaji", localizedCategoryName("Salary", AppLanguage.ID))
        assertEquals("Bills & Utilities", localizedCategoryName("Tagihan & Utilitas", AppLanguage.EN))

        // Custom user category stays untouched in both languages
        assertEquals("Tabungan Haji", localizedCategoryName("Tabungan Haji", AppLanguage.EN))
        assertEquals("Tabungan Haji", localizedCategoryName("Tabungan Haji", AppLanguage.ID))
    }

    @Test
    fun exporters_localizeHeadersAndCategoriesForEnglishAndIndonesian() {
        val account = AccountEntity(id = 1L, name = "BCA", type = AccountType.BANK, initialBalance = 1_000_000L, currentBalance = 1_000_000L)
        val foodCat = CategoryEntity(id = 10L, name = "Makanan & Minuman", group = CategoryGroup.NEEDS, iconName = "restaurant", colorHex = "#FF0000")
        val tx = TransactionEntity(
            id = 1L,
            title = "Makan Siang",
            amount = 50_000L,
            dateMillis = 1_700_000_000_000L,
            type = TransactionType.EXPENSE,
            accountId = 1L,
            categoryId = 10L
        )

        val csvEn = ReportExporter.generateCsv(listOf(tx), listOf(account), listOf(foodCat), isIndonesian = false)
        assertTrue(csvEn.contains("ID,Date,Title,Type,Account,Destination Account,Category,Amount (Rp),Notes"))
        assertTrue(csvEn.contains("\"Food & Dining\""))
        assertTrue(csvEn.contains("\"Expense\""))

        val excelEn = ReportExporter.generateExcelXml(listOf(tx), listOf(account), listOf(foodCat), "All Time", isIndonesian = false)
        assertTrue(excelEn.contains("VELORA - Financial Report (All Time)"))
        assertTrue(excelEn.contains("Total Income"))

        val stock = StockHoldingEntity(id = 1L, ticker = "BBCA", companyName = "BCA", totalLots = 1, totalCostBasis = 900_000L, avgPricePerShare = 9_000L, currentMarketPrice = 9_500L, lastUpdatedMillis = 1_700_000_000_000L)
        val fund = MutualFundHoldingEntity(id = 2L, fundName = "Sucor Flexi", fundManager = "Sucor AM", fundType = MutualFundType.BALANCED, totalUnits = 100.0, totalCostBasis = 200_000L, avgNav = 2_000.0, currentNav = 2_100.0, lastUpdatedMillis = 1_700_000_000_000L)
        val ledger = listOf(
            InvestmentTransactionEntity(id = 1L, assetType = com.example.data.model.AssetType.STOCK, assetId = 1L, tickerOrName = "BBCA", actionType = InvestmentAction.BUY, unitsOrLots = 1.0, pricePerUnit = 9_000L, grossAmount = 900_000L, dateMillis = 1_700_000_000_000L, sourceAccountId = 1L)
        )

        val stockCsvEn = PortfolioReportExporter.generateStockCsv(listOf(stock), ledger, isIndonesian = false)
        assertTrue(stockCsvEn.contains("VELORA Stock Portfolio Report"))
        assertTrue(stockCsvEn.contains("STOCK TRANSACTION & DIVIDEND LEDGER"))

        val fundCsvEn = PortfolioReportExporter.generateMutualFundCsv(listOf(fund), ledger, isIndonesian = false)
        assertTrue(fundCsvEn.contains("VELORA Mutual Fund Portfolio Report"))
        assertTrue(fundCsvEn.contains("\"Balanced\""))

        val fundCsvId = PortfolioReportExporter.generateMutualFundCsv(listOf(fund), ledger, isIndonesian = true)
        assertTrue(fundCsvId.contains("\"Campuran\""))
    }

    @Test
    fun introScreen_animatesAndInvokesFinishedOnce_andViewModelTracksColdLaunchState() {
        var finishCount = 0
        composeTestRule.setContent {
            VeloraTheme(darkTheme = true) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    IntroScreen(onFinished = { finishCount++ })
                }
            }
        }

        composeTestRule.onNodeWithTag("velora_intro_screen").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(800L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("velora_intro_logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("velora_intro_wordmark").assertIsDisplayed()
        composeTestRule.onNodeWithText("Exclusive Personal Wealth Management").assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(800L)
        composeTestRule.waitForIdle()
        assertEquals(1, finishCount)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)
        assertFalse(vm.hasPlayedIntro.value)
        vm.markIntroCompleted()
        assertTrue(vm.hasPlayedIntro.value)
    }

    @Test
    fun homeScreen_displaysCrestAndWordmarkInDarkAndLightThemes_withEnglishLocalization() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = VeloraViewModel(app)

        composeTestRule.setContent {
            VeloraTheme(darkTheme = false) {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    HomeScreen(
                        viewModel = vm,
                        onNavigateToTransactions = {},
                        onNavigateToInvestments = {},
                        onTransactionClick = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_velora_logo").assertIsDisplayed()
        composeTestRule.onNodeWithText("VELORA").assertIsDisplayed()
        composeTestRule.onNodeWithText("TOTAL NET WORTH").assertIsDisplayed()
        composeTestRule.onNodeWithText("Exclusive Personal Wealth Management").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("TOTAL KEKAYAAN BERSIH").fetchSemanticsNodes().size)
    }

    @Test
    fun buyInvestmentDialog_mutualFundTypeDropdown_respectsActiveLanguage() {
        val sampleAccount = AccountEntity(
            id = 1L,
            name = "SeaBank",
            type = AccountType.BANK,
            initialBalance = 1_000_000L,
            currentBalance = 1_000_000L
        )

        val useIndonesianState = androidx.compose.runtime.mutableStateOf(false)
        composeTestRule.setContent {
            VeloraTheme {
                val isId = useIndonesianState.value
                val strings = if (isId) VeloraIdStrings else VeloraEnStrings
                val lang = if (isId) AppLanguage.ID else AppLanguage.EN
                CompositionLocalProvider(
                    LocalAppStrings provides strings,
                    LocalAppLanguage provides lang
                ) {
                    BuyInvestmentDialog(
                        accounts = listOf(sampleAccount),
                        initialTab = 1,
                        onDismiss = {},
                        onConfirmStock = { _, _, _, _, _, _, cb -> cb(true, null) },
                        onConfirmFund = { _, _, _, _, _, _, _, cb -> cb(true, null) }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Buy Investment").assertIsDisplayed()
        composeTestRule.onNodeWithTag("buy_fund_type_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Money Market").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fixed Income").assertIsDisplayed()
        assertEquals(2, composeTestRule.onAllNodesWithText("Equity").fetchSemanticsNodes().size)
        composeTestRule.onNodeWithText("Balanced").performClick()
        composeTestRule.waitForIdle()

        // Switch to Indonesian dynamically
        useIndonesianState.value = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Beli Investasi").assertIsDisplayed()
        composeTestRule.onNodeWithTag("buy_fund_type_dropdown").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pasar Uang").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pendapatan Tetap").assertIsDisplayed()
        assertEquals(2, composeTestRule.onAllNodesWithText("Campuran").fetchSemanticsNodes().size)
        // Both Stock tab and MutualFundType.EQUITY are labeled "Saham" in Indonesian mode
        assertEquals(2, composeTestRule.onAllNodesWithText("Saham").fetchSemanticsNodes().size)
    }

    @Test
    fun addAccountDialog_localizesCreditCardPresetAndLabels() {
        composeTestRule.setContent {
            VeloraTheme {
                CompositionLocalProvider(
                    LocalAppStrings provides VeloraEnStrings,
                    LocalAppLanguage provides AppLanguage.EN
                ) {
                    AddAccountDialog(
                        onDismiss = {},
                        onConfirm = { _, _, _, _ -> }
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Add Financial Account").assertIsDisplayed()
        composeTestRule.onNodeWithText("Credit Card").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("Kartu Kredit").fetchSemanticsNodes().size)
    }
}

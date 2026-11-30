package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.AppTheme
import com.example.data.model.SecurityEventType
import com.example.domain.BackupPreviewSummary
import com.example.domain.FinanceCalculator
import com.example.domain.PortfolioReportExporter
import com.example.domain.ReportExporter
import com.example.security.SecurityManager
import com.example.ui.components.AccountIconBadge
import com.example.ui.components.AccountIconResolver
import com.example.ui.components.BackupPreviewConfirmDialog
import com.example.ui.components.CsvImportExportDialog
import com.example.ui.components.MultiCurrencyFxDialog
import com.example.ui.components.SecurityActivityLogDialog
import com.example.ui.components.VeloraCard
import com.example.ui.components.VeloraFilterPill
import com.example.ui.components.VeloraLuxuryDialog
import com.example.ui.components.VeloraPillScrollRow
import com.example.ui.components.VeloraSubScreenTopBar
import com.example.ui.components.veloraContentWidth
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.localeFor
import com.example.ui.localization.localizedAccountName
import com.example.ui.localization.localizedLabel
import com.example.ui.localization.localizedSyncMessage
import com.example.ui.localization.localizedSyncStatus
import com.example.ui.localization.v130Copy
import com.example.ui.localization.v140Copy
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraDisplayFontFamily
import com.example.ui.theme.VeloraGold
import com.example.ui.viewmodel.VeloraViewModel
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    viewModel: VeloraViewModel,
    onSetupPinClick: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    val theme by viewModel.theme.collectAsState()
    val language by viewModel.language.collectAsState()
    val isPinConfigured by viewModel.isPinConfigured.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val allStocks by viewModel.allStocks.collectAsState()
    val allFunds by viewModel.allFunds.collectAsState()
    val ledger by viewModel.ledger.collectAsState()
    val marketSyncEnabled by viewModel.marketSyncEnabled.collectAsState()
    val lastMarketSyncMillis by viewModel.lastMarketSyncMillis.collectAsState()
    val lastMarketSyncStatus by viewModel.lastMarketSyncStatus.collectAsState()
    val lastMarketSyncMessage by viewModel.lastMarketSyncMessage.collectAsState()
    val lastFundSyncMillis by viewModel.lastFundSyncMillis.collectAsState()
    val lastFundSyncStatus by viewModel.lastFundSyncStatus.collectAsState()
    val lastFundSyncMessage by viewModel.lastFundSyncMessage.collectAsState()
    val isSyncingMarket by viewModel.isSyncingMarket.collectAsState()
    val billRemindersEnabled by viewModel.billRemindersEnabled.collectAsState()
    val aiAssistantEnabled by viewModel.aiAssistantEnabled.collectAsState()
    val customNavFeedUrl by viewModel.customNavFeedUrl.collectAsState()
    val cashFlowSafetyBuffer by viewModel.cashFlowSafetyBuffer.collectAsState()

    // VELORA 2.0 State
    val baseDisplayCurrency by viewModel.v2.baseDisplayCurrency.collectAsState()
    val fxRates by viewModel.v2.fxRates.collectAsState()
    val isBiometricEnabled by viewModel.v2.isBiometricEnabled.collectAsState()
    val lockTimeoutMinutes by viewModel.v2.lockTimeoutMinutes.collectAsState()
    val securityEvents by viewModel.v2.securityEvents.collectAsState()

    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val activeLanguage = LocalAppLanguage.current
    val copy = v130Copy(activeLanguage)
    val copy140 = v140Copy(activeLanguage)
    val copy200 = remember(activeLanguage) { v200Copy(activeLanguage) }
    val isIndonesian = activeLanguage == AppLanguage.ID
    val locale = remember(activeLanguage) { localeFor(activeLanguage) }
    val biometricHardwareReady = remember { SecurityManager.isBiometricHardwareAvailable(context) }

    if (onBack != null) {
        BackHandler { onBack() }
    }

    var feedUrlDraft by remember { mutableStateOf(customNavFeedUrl) }
    var bufferDraft by remember { mutableStateOf(if (cashFlowSafetyBuffer > 0L) cashFlowSafetyBuffer.toString() else "") }
    LaunchedEffect(customNavFeedUrl) { feedUrlDraft = customNavFeedUrl }
    LaunchedEffect(cashFlowSafetyBuffer) {
        bufferDraft = if (cashFlowSafetyBuffer > 0L) cashFlowSafetyBuffer.toString() else ""
    }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    var showAddAccountDialog by remember { mutableStateOf(false) }
    var accountToDelete by remember { mutableStateOf<AccountEntity?>(null) }
    var showCreateBackupDialog by remember { mutableStateOf(false) }
    var showRestoreBackupDialog by remember { mutableStateOf(false) }
    var pendingRestoreBytes by remember { mutableStateOf<ByteArray?>(null) }
    var pendingRestorePreview by remember { mutableStateOf<Pair<BackupPreviewSummary, String>?>(null) }
    var showMultiCurrencyDialog by remember { mutableStateOf(false) }
    var showCsvImportExportDialog by remember { mutableStateOf(false) }
    var showSecurityLogDialog by remember { mutableStateOf(false) }

    val importFundCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val csv = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                if (csv.isNotBlank()) {
                    viewModel.importMutualFundNavCsv(csv)
                }
            } catch (e: Exception) {
                viewModel.showToast(strings.fileReadErrorToast(e.message ?: "-"))
            }
        }
    }

    // SAF Launchers for Backup Export & Restore
    var backupBytesToSave by remember { mutableStateOf<ByteArray?>(null) }
    val createBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null && backupBytesToSave != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(backupBytesToSave!!)
                    os.flush()
                }
                viewModel.showToast(strings.backupSuccessToast)
            } catch (e: Exception) {
                viewModel.showToast(strings.backupSaveErrorToast(e.message ?: "-"))
            } finally {
                backupBytesToSave = null
            }
        }
    }

    val openBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { isStream ->
                    val bytes = isStream.readBytes()
                    pendingRestoreBytes = bytes
                    showRestoreBackupDialog = true
                }
            } catch (e: Exception) {
                viewModel.showToast(strings.fileReadErrorToast(e.message ?: "-"))
            }
        }
    }

    // SAF Launchers for Reports Export
    var exportTypeToRun by remember { mutableStateOf<String?>(null) }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null && exportTypeToRun != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    when (exportTypeToRun) {
                        "PDF" -> ReportExporter.generatePdf(os, transactions, accounts, categories, strings.allTimePeriod, isIndonesian)
                        "CSV" -> os.write(ReportExporter.generateCsv(transactions, accounts, categories, isIndonesian).toByteArray())
                        "EXCEL" -> os.write(ReportExporter.generateExcelXml(transactions, accounts, categories, strings.allTimePeriod, isIndonesian).toByteArray())
                        "STOCK_PDF" -> PortfolioReportExporter.generateStockPdf(os, allStocks, ledger, isIndonesian = isIndonesian)
                        "STOCK_XLSX" -> PortfolioReportExporter.generateStockXlsx(os, allStocks, ledger, isIndonesian = isIndonesian)
                        "STOCK_CSV" -> os.write(PortfolioReportExporter.generateStockCsv(allStocks, ledger, isIndonesian = isIndonesian).toByteArray())
                        "FUND_PDF" -> PortfolioReportExporter.generateMutualFundPdf(os, allFunds, ledger, isIndonesian = isIndonesian)
                        "FUND_XLSX" -> PortfolioReportExporter.generateMutualFundXlsx(os, allFunds, ledger, isIndonesian = isIndonesian)
                        "FUND_CSV" -> os.write(PortfolioReportExporter.generateMutualFundCsv(allFunds, ledger, isIndonesian = isIndonesian).toByteArray())
                    }
                    os.flush()
                }
                viewModel.showToast(strings.exportSuccessToast)
            } catch (e: Exception) {
                viewModel.showToast(strings.exportErrorToast(e.message ?: "-"))
            } finally {
                exportTypeToRun = null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .veloraContentWidth()
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                if (onBack != null) {
                    VeloraSubScreenTopBar(
                        title = strings.navSettings,
                        subtitle = copy200.multiCurrencyTitle,
                        onBack = onBack
                    )
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.navSettings,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Appearance & Language Section
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = strings.appearanceAndLanguage,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Theme Toggle (Warm Obsidian <-> Warm Platinum)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Brightness4, contentDescription = null, tint = VeloraGold)
                                Column {
                                    Text(text = strings.displayTheme, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (theme == AppTheme.DARK) copy140.themeModeWarmObsidian else copy140.themeModeWarmPlatinum,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = theme == AppTheme.DARK,
                                onCheckedChange = { isDark ->
                                    viewModel.setTheme(if (isDark) AppTheme.DARK else AppTheme.LIGHT)
                                },
                                modifier = Modifier.testTag("settings_theme_toggle"),
                                colors = SwitchDefaults.colors(checkedThumbColor = VeloraGold, checkedTrackColor = VeloraGold.copy(alpha = 0.3f))
                            )
                        }

                        // Language Selector
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Language, contentDescription = null, tint = ElectricCyan)
                                Column {
                                    Text(text = strings.languageTitle, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (language == AppLanguage.ID) "Bahasa Indonesia" else "English",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                VeloraFilterPill(
                                    label = "ID",
                                    selected = language == AppLanguage.ID,
                                    onClick = { viewModel.setLanguage(AppLanguage.ID) },
                                    modifier = Modifier.testTag("language_button_id")
                                )
                                VeloraFilterPill(
                                    label = "EN",
                                    selected = language == AppLanguage.EN,
                                    onClick = { viewModel.setLanguage(AppLanguage.EN) },
                                    modifier = Modifier.testTag("language_button_en")
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // #19 Multi-Currency & Manual FX Pair Rates
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = VeloraGold)
                                Column {
                                    Text(
                                        text = copy200.multiCurrencyTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "${copy200.baseCurrencyLabel}: $baseDisplayCurrency • ${fxRates.size} ${if (isIndonesian) "kurs manual" else "manual pairs"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showMultiCurrencyDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("settings_fx_currency_button")
                            ) {
                                Text(copy200.missingFxConfigure, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // v1.4.0 Intelligent Wealth & Optional Gemini AI Section
            item {
                VeloraCard(borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VeloraGold)
                                Column {
                                    Text(
                                        text = copy140.settingsGeminiTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = copy140.settingsGeminiSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = aiAssistantEnabled,
                                onCheckedChange = { viewModel.setAiAssistantEnabled(it) },
                                modifier = Modifier.testTag("settings_gemini_toggle"),
                                colors = SwitchDefaults.colors(checkedThumbColor = VeloraGold, checkedTrackColor = VeloraGold.copy(alpha = 0.3f))
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        OutlinedTextField(
                            value = feedUrlDraft,
                            onValueChange = { feedUrlDraft = it },
                            label = { Text(copy140.settingsFundFeedUrlLabel) },
                            placeholder = { Text(copy140.settingsFundFeedUrlHint) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan),
                            modifier = Modifier.fillMaxWidth().testTag("settings_fund_feed_url_input")
                        )

                        OutlinedTextField(
                            value = bufferDraft,
                            onValueChange = { bufferDraft = it.filter { ch -> ch.isDigit() } },
                            label = { Text(copy140.settingsCashFlowBufferLabel) },
                            placeholder = { Text("1000000") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                            modifier = Modifier.fillMaxWidth().testTag("settings_cash_flow_buffer_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.setCustomNavFeedUrl(feedUrlDraft.trim())
                                    viewModel.setCashFlowSafetyBuffer(bufferDraft.toLongOrNull() ?: 0L)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("settings_save_config_button")
                            ) {
                                Text(copy140.settingsSaveConfigBtn, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { importFundCsvLauncher.launch(arrayOf("text/*", "application/*")) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("settings_import_fund_csv_button")
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(copy140.fundSyncImportCsvBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Security & PIN Section (#25 Biometric, #27 Auto Lock, #28 Activity Log)
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = strings.appSecurity,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = VeloraGold)
                                Column {
                                    Text(strings.sixDigitPinLabel, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                    Text(
                                        text = if (isPinConfigured) strings.pinActiveDesc else strings.pinInactiveDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isPinConfigured) EmeraldIncome else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (isPinConfigured) {
                                TextButton(onClick = { viewModel.disablePin() }) {
                                    Text(strings.disablePinBtn, color = MaterialTheme.colorScheme.error)
                                }
                            } else {
                                Button(
                                    onClick = onSetupPinClick,
                                    colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text(strings.createPinBtn, color = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        // #25 Biometric Authentication Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null, tint = ElectricCyan)
                                Column {
                                    Text(
                                        text = copy200.biometricUnlockTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    val helperText = when {
                                        !biometricHardwareReady -> if (isIndonesian) "Perangkat tidak memiliki sensor biometrik siap pakai" else "Biometric hardware unavailable on this device"
                                        !isPinConfigured -> if (isIndonesian) "Aktifkan PIN 6 digit terlebih dahulu" else "Enable 6-digit PIN first"
                                        else -> if (isIndonesian) "Buka kunci cepat via BiometricPrompt" else "Quick unlock with BiometricPrompt"
                                    }
                                    Text(
                                        text = helperText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isBiometricEnabled && isPinConfigured,
                                enabled = isPinConfigured && biometricHardwareReady,
                                onCheckedChange = { enabled -> viewModel.v2.setBiometricEnabled(enabled) },
                                modifier = Modifier.testTag("settings_biometric_toggle"),
                                colors = SwitchDefaults.colors(checkedThumbColor = ElectricCyan, checkedTrackColor = ElectricCyan.copy(alpha = 0.3f))
                            )
                        }

                        // #27 Auto Lock Timeout Selector
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.LockClock, contentDescription = null, tint = VeloraGold)
                            Text(
                                text = copy200.autoLockTimeoutLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                        val timeoutOptions = listOf(
                            0 to (if (isIndonesian) "Langsung" else "Immediate"),
                            1 to (if (isIndonesian) "1 Menit" else "1 Min"),
                            5 to (if (isIndonesian) "5 Menit" else "5 Min"),
                            15 to (if (isIndonesian) "15 Menit" else "15 Min"),
                            -1 to (if (isIndonesian) "Nonaktif" else "Never")
                        )
                        VeloraPillScrollRow {
                            timeoutOptions.forEach { (mins, label) ->
                                VeloraFilterPill(
                                    label = label,
                                    selected = lockTimeoutMinutes == mins,
                                    onClick = { viewModel.v2.setLockTimeoutMinutes(mins) },
                                    modifier = Modifier.testTag("autolock_timeout_$mins")
                                )
                            }
                        }

                        // #28 Security Activity Log Button
                        OutlinedButton(
                            onClick = { showSecurityLogDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("settings_security_log_button")
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("${copy200.securityActivityLogTitle} (${securityEvents.size})")
                        }
                    }
                }
            }

            // Encrypted Backup & Restore Section
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = strings.backupRestoreTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = strings.backupRestoreDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { showCreateBackupDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = VeloraGold),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.createBackupBtn, color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp)
                            }

                            Button(
                                onClick = { openBackupFileLauncher.launch(arrayOf("*/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.restoreBackupBtn, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Market Price & Mutual Fund NAV Sync Section
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = ElectricCyan)
                                Column {
                                    Text(
                                        text = strings.marketSyncTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = if (marketSyncEnabled) strings.marketSyncActiveDesc else strings.marketSyncManualDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = marketSyncEnabled,
                                onCheckedChange = { viewModel.setMarketSyncEnabled(it) },
                                modifier = Modifier.testTag("market_sync_toggle"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VeloraGold,
                                    checkedTrackColor = VeloraGold.copy(alpha = 0.3f)
                                )
                            )
                        }

                        val syncTimeLabel = if (lastMarketSyncMillis > 0L) {
                            SimpleDateFormat("dd MMM yyyy, HH:mm", locale).format(Date(lastMarketSyncMillis))
                        } else {
                            strings.neverSynced
                        }
                        Text(
                            text = "${strings.statusPrefix}: ${localizedSyncStatus(lastMarketSyncStatus, activeLanguage)} • $syncTimeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val localizedMsg = localizedSyncMessage(lastMarketSyncMessage, activeLanguage)
                        if (localizedMsg.isNotBlank()) {
                            Text(
                                text = localizedMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (lastFundSyncMillis > 0L || lastFundSyncMessage.isNotBlank()) {
                            val fundTime = if (lastFundSyncMillis > 0L) {
                                SimpleDateFormat("dd MMM yyyy, HH:mm", locale).format(Date(lastFundSyncMillis))
                            } else {
                                strings.neverSynced
                            }
                            Text(
                                text = "${strings.mutualFundsShort}: ${localizedSyncStatus(lastFundSyncStatus, activeLanguage)} • $fundTime (${lastFundSyncMessage})",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }

                        Button(
                            onClick = { viewModel.syncMarketPricesNow() },
                            enabled = !isSyncingMarket,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth().testTag("sync_market_now_button")
                        ) {
                            if (isSyncingMarket) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = VeloraGold)
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = strings.syncNowBtn,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Daily Bill Reminders Section
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = VeloraGold)
                                Column {
                                    Text(
                                        text = copy.billRemindersSettingTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = copy.billRemindersSettingSub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = billRemindersEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                    viewModel.setBillRemindersEnabled(enabled)
                                },
                                modifier = Modifier.testTag("bill_reminders_toggle"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VeloraGold,
                                    checkedTrackColor = VeloraGold.copy(alpha = 0.3f)
                                )
                            )
                        }

                        if (billRemindersEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = copy.notificationDeniedBanner,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberLiability,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                TextButton(
                                    onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                ) {
                                    Text(copy.enableNotificationsBtn, color = VeloraGold)
                                }
                            }
                        }
                    }
                }
            }

            // Reports & Data Export Section
            item {
                VeloraCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.reportsExportTitle,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = { showCsvImportExportDialog = true },
                                modifier = Modifier.testTag("settings_csv_import_export_button")
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(copy200.csvBankImportTitle, color = ElectricCyan)
                            }
                        }

                        SettingsExportRow(
                            icon = Icons.Default.PictureAsPdf,
                            title = strings.exportPdfTitle,
                            subtitle = strings.exportPdfSub,
                            onClick = {
                                exportTypeToRun = "PDF"
                                exportDocumentLauncher.launch("VELORA_CashFlow_${System.currentTimeMillis()}.pdf")
                            }
                        )

                        SettingsExportRow(
                            icon = Icons.Default.TableChart,
                            title = strings.exportExcelTitle,
                            subtitle = strings.exportExcelSub,
                            onClick = {
                                exportTypeToRun = "EXCEL"
                                exportDocumentLauncher.launch("VELORA_CashFlow_${System.currentTimeMillis()}.xls")
                            }
                        )

                        SettingsExportRow(
                            icon = Icons.Default.Description,
                            title = strings.exportCsvTitle,
                            subtitle = strings.exportCsvSub,
                            onClick = {
                                exportTypeToRun = "CSV"
                                exportDocumentLauncher.launch("VELORA_CashFlow_${System.currentTimeMillis()}.csv")
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                        Text(
                            text = strings.exportStockPortfolio,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = VeloraGold
                        )
                        VeloraPillScrollRow {
                            VeloraFilterPill(
                                label = "PDF",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "STOCK_PDF"
                                    exportDocumentLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.pdf")
                                },
                                modifier = Modifier.testTag("settings_export_stock_pdf")
                            )
                            VeloraFilterPill(
                                label = "Excel (.xlsx)",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "STOCK_XLSX"
                                    exportDocumentLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.xlsx")
                                },
                                modifier = Modifier.testTag("settings_export_stock_xlsx")
                            )
                            VeloraFilterPill(
                                label = "CSV",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "STOCK_CSV"
                                    exportDocumentLauncher.launch("VELORA_StockPortfolio_${System.currentTimeMillis()}.csv")
                                },
                                modifier = Modifier.testTag("settings_export_stock_csv")
                            )
                        }

                        Text(
                            text = strings.exportFundPortfolio,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                        VeloraPillScrollRow {
                            VeloraFilterPill(
                                label = "PDF",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "FUND_PDF"
                                    exportDocumentLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.pdf")
                                },
                                accentColor = ElectricCyan,
                                modifier = Modifier.testTag("settings_export_fund_pdf")
                            )
                            VeloraFilterPill(
                                label = "Excel (.xlsx)",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "FUND_XLSX"
                                    exportDocumentLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.xlsx")
                                },
                                accentColor = ElectricCyan,
                                modifier = Modifier.testTag("settings_export_fund_xlsx")
                            )
                            VeloraFilterPill(
                                label = "CSV",
                                selected = false,
                                onClick = {
                                    exportTypeToRun = "FUND_CSV"
                                    exportDocumentLauncher.launch("VELORA_MutualFundPortfolio_${System.currentTimeMillis()}.csv")
                                },
                                accentColor = ElectricCyan,
                                modifier = Modifier.testTag("settings_export_fund_csv")
                            )
                        }
                    }
                }
            }

            // Accounts Management Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.manageAccountsTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    TextButton(onClick = { showAddAccountDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = VeloraGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addAccountBtn, color = VeloraGold)
                    }
                }
            }

            items(accounts) { account ->
                VeloraCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AccountIconBadge(account = account, size = 40.dp)
                            Column {
                                Text(
                                    text = localizedAccountName(account.name, activeLanguage),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${account.type.localizedLabel(activeLanguage)} • ${strings.accountBalancePrefix}: ${FinanceCalculator.formatRupiah(account.currentBalance)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { accountToDelete = account },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = strings.deleteAccountDesc, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // About & Version
            item {
                VeloraCard(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "VELORA",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = VeloraDisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.appVersionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = strings.privacyGuarantee,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldIncome
                        )
                    }
                }
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Dialog: Create Backup
    if (showCreateBackupDialog) {
        var passphrase by remember { mutableStateOf("") }
        var confirmPassphrase by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        VeloraLuxuryDialog(
            onDismissRequest = { showCreateBackupDialog = false },
            title = strings.createBackupBtn,
            subtitle = strings.createBackupPassphraseDesc,
            headerIcon = Icons.Default.Backup,
            confirmText = strings.exportBtn,
            onConfirm = {
                if (passphrase.length < 6) {
                    errorMsg = strings.passphraseMinLenError
                } else if (passphrase != confirmPassphrase) {
                    errorMsg = strings.passphraseMismatchError
                } else {
                    viewModel.createEncryptedBackup(passphrase) { bytes ->
                        if (bytes != null) {
                            viewModel.v2.logSecurityEvent(SecurityEventType.BACKUP_EXPORT, "Encrypted backup v6 exported")
                            backupBytesToSave = bytes
                            showCreateBackupDialog = false
                            createBackupFileLauncher.launch("VELORA_Backup_${System.currentTimeMillis()}.velora")
                        }
                    }
                }
            },
            dismissText = strings.cancel,
            onDismissAction = { showCreateBackupDialog = false }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text(strings.backupPassphraseLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPassphrase,
                    onValueChange = { confirmPassphrase = it },
                    label = { Text(strings.confirmPassphraseLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    // Dialog: Restore Backup Passphrase -> Inspect & Confirm (#21)
    if (showRestoreBackupDialog && pendingRestoreBytes != null) {
        var restorePassphrase by remember { mutableStateOf("") }
        var restoreError by remember { mutableStateOf<String?>(null) }

        VeloraLuxuryDialog(
            onDismissRequest = {
                showRestoreBackupDialog = false
                pendingRestoreBytes = null
            },
            title = strings.restoreBackupBtn,
            subtitle = strings.restoreWarning,
            headerIcon = Icons.Default.Restore,
            confirmText = copy200.backupPreviewTitle,
            onConfirm = {
                viewModel.v2.previewEncryptedBackup(pendingRestoreBytes!!, restorePassphrase) { summary, payloadOrErr ->
                    if (summary != null && payloadOrErr != null) {
                        restoreError = null
                        pendingRestorePreview = summary to payloadOrErr
                        showRestoreBackupDialog = false
                        pendingRestoreBytes = null
                    } else {
                        restoreError = payloadOrErr ?: (if (isIndonesian) "Kata sandi salah atau file rusak" else "Invalid passphrase or backup file")
                    }
                }
            },
            dismissText = strings.cancel,
            onDismissAction = {
                showRestoreBackupDialog = false
                pendingRestoreBytes = null
            }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = restorePassphrase,
                    onValueChange = { restorePassphrase = it },
                    label = { Text(strings.backupPassphraseLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold),
                    modifier = Modifier.fillMaxWidth()
                )
                if (restoreError != null) {
                    Text(restoreError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    pendingRestorePreview?.let { (summary, plainJson) ->
        BackupPreviewConfirmDialog(
            summary = summary,
            onConfirmRestore = {
                viewModel.v2.restoreValidatedBackupJson(plainJson) { ok ->
                    if (ok) pendingRestorePreview = null
                }
            },
            onDismiss = { pendingRestorePreview = null }
        )
    }

    if (showMultiCurrencyDialog) {
        MultiCurrencyFxDialog(
            baseCurrency = baseDisplayCurrency,
            fxRates = fxRates,
            onChangeBaseCurrency = { viewModel.v2.setBaseDisplayCurrency(it) },
            onSaveManualRate = { src, dst, rate -> viewModel.v2.upsertFxRate(src, dst, rate) },
            onDeleteRate = { rate -> viewModel.v2.deleteFxRate(rate.id) },
            onDismiss = { showMultiCurrencyDialog = false }
        )
    }

    if (showCsvImportExportDialog) {
        CsvImportExportDialog(
            accounts = accounts,
            onParseCsv = { viewModel.v2.parseCsvImport(it) },
            onCommitImport = { rows, accId, skipDup -> viewModel.v2.commitCsvImport(rows, accId, skipDup) },
            onExportCsv = { ReportExporter.generateCsv(transactions, accounts, categories, isIndonesian) },
            onDismiss = { showCsvImportExportDialog = false }
        )
    }

    if (showSecurityLogDialog) {
        SecurityActivityLogDialog(
            logs = securityEvents,
            onDismiss = { showSecurityLogDialog = false }
        )
    }

    // Dialog: Add Account
    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onConfirm = { name, type, initialBalance, colorHex ->
                viewModel.createAccount(name, type, initialBalance, colorHex)
                showAddAccountDialog = false
            }
        )
    }

    // Dialog: Delete Account Confirmation
    accountToDelete?.let { acc ->
        VeloraLuxuryDialog(
            onDismissRequest = { accountToDelete = null },
            title = strings.deleteAccountTitle,
            headerIcon = Icons.Default.Delete,
            headerTint = CrimsonExpense,
            confirmText = strings.confirmDeleteBtn,
            confirmDestructive = true,
            onConfirm = {
                viewModel.deleteAccount(acc)
                accountToDelete = null
            },
            dismissText = strings.cancel,
            onDismissAction = { accountToDelete = null }
        ) {
            Text(
                text = strings.deleteAccountConfirm(localizedAccountName(acc.name, activeLanguage)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SettingsExportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = VeloraGold)
            Column {
                Text(text = title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddAccountDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, type: AccountType, initialBalance: Long, colorHex: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.BANK) }
    var selectedColorHex by remember { mutableStateOf("#00569B") }
    var initialBalanceStr by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = strings.addAccountTitle,
        headerIcon = Icons.Default.AccountBalance,
        confirmText = strings.save,
        confirmEnabled = name.isNotBlank(),
        confirmTag = "save_account_button",
        onConfirm = {
            val initBal = initialBalanceStr.toLongOrNull() ?: 0L
            if (name.isNotBlank()) {
                val colorHex = selectedColorHex.ifBlank {
                    when (selectedType) {
                        AccountType.BANK -> "#00569B"
                        AccountType.CASH -> "#10B981"
                        AccountType.EWALLET -> "#00AED6"
                        AccountType.LIABILITY -> "#F59E0B"
                    }
                }
                onConfirm(name.trim(), selectedType, initBal, colorHex)
            }
        },
        dismissText = strings.cancel,
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = strings.quickPresetsLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (preset in AccountIconResolver.quickAddPresets) {
                    val presetDisplayName = if (preset.name == "Kartu Kredit") strings.creditCardPresetLabel else preset.name
                    VeloraFilterPill(
                        label = presetDisplayName,
                        selected = name == presetDisplayName,
                        onClick = {
                            name = presetDisplayName
                            selectedType = preset.type
                            selectedColorHex = preset.colorHex
                        },
                        modifier = Modifier.testTag("preset_${preset.name.lowercase().replace(" ", "_")}")
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.accountNameInputLabel) },
                modifier = Modifier.fillMaxWidth().testTag("account_name_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = if (selectedType == AccountType.LIABILITY) strings.creditCardLiabilityType else selectedType.localizedLabel(language),
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = {
                        AccountIconBadge(
                            accountName = name.ifBlank { selectedType.name },
                            accountType = selectedType,
                            size = 24.dp
                        )
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(AccountType.BANK.localizedLabel(language)) },
                        leadingIcon = { AccountIconBadge(accountName = "Bank", accountType = AccountType.BANK, size = 22.dp) },
                        onClick = { selectedType = AccountType.BANK; expanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(AccountType.CASH.localizedLabel(language)) },
                        leadingIcon = { AccountIconBadge(accountName = "Cash", accountType = AccountType.CASH, size = 22.dp) },
                        onClick = { selectedType = AccountType.CASH; expanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(AccountType.EWALLET.localizedLabel(language)) },
                        leadingIcon = { AccountIconBadge(accountName = "E-Wallet", accountType = AccountType.EWALLET, size = 22.dp) },
                        onClick = { selectedType = AccountType.EWALLET; expanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text(strings.creditCardLiabilityType) },
                        leadingIcon = { AccountIconBadge(accountName = "Kartu Kredit", accountType = AccountType.LIABILITY, size = 22.dp) },
                        onClick = { selectedType = AccountType.LIABILITY; expanded = false }
                    )
                }
            }

            OutlinedTextField(
                value = initialBalanceStr,
                onValueChange = { initialBalanceStr = it.filter { ch -> ch.isDigit() } },
                label = { Text(if (selectedType == AccountType.LIABILITY) strings.initialDebtLabel else strings.initialBalanceLabel) },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("account_initial_balance_input"),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = VeloraGold)
            )
        }
    }
}

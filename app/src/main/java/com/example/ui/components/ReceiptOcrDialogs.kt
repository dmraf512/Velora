package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.AccountEntity
import com.example.data.model.AccountType
import com.example.data.model.AppLanguage
import com.example.data.model.CategoryEntity
import com.example.domain.FinanceCalculator
import com.example.domain.ReceiptOcrDraft
import com.example.domain.ReceiptOcrParser
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.v200Copy
import com.example.ui.theme.AmberLiability
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldIncome
import com.example.ui.theme.VeloraGoldChampagne
import com.example.ui.theme.VeloraNumericSmallStyle
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScannerOcrDialog(
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onConfirmSave: (
        draft: ReceiptOcrDraft,
        accountId: Long,
        categoryId: Long?,
        finalTitle: String,
        finalTotalAmount: Long,
        finalDateMillis: Long,
        notes: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val language = LocalAppLanguage.current
    val copy = remember(language) { v200Copy(language) }
    val scope = rememberCoroutineScope()

    val spendAccounts = remember(accounts) {
        accounts.filter { !it.isDeleted && it.type != AccountType.LIABILITY }
    }
    var selectedAccountId by remember(spendAccounts) {
        mutableStateOf(spendAccounts.firstOrNull()?.id ?: accounts.firstOrNull()?.id ?: 0L)
    }
    var selectedCategoryId by remember(categories) { mutableStateOf(categories.firstOrNull()?.id) }

    var isScanning by remember { mutableStateOf(false) }
    var ocrError by remember { mutableStateOf<String?>(null) }
    var currentDraft by remember { mutableStateOf<ReceiptOcrDraft?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var merchantField by remember { mutableStateOf("") }
    var subtotalField by remember { mutableStateOf("") }
    var taxField by remember { mutableStateOf("") }
    var totalField by remember { mutableStateOf("") }

    var accExpanded by remember { mutableStateOf(false) }
    var catExpanded by remember { mutableStateOf(false) }

    fun processImageUri(uri: Uri) {
        scope.launch {
            isScanning = true
            ocrError = null
            runCatching { ReceiptOcrParser.recognizeAndParseUri(context, uri) }
                .onSuccess { parsed ->
                    currentDraft = parsed
                    merchantField = parsed.merchantNormalized
                    subtotalField = parsed.subtotal.takeIf { it > 0L }?.toString().orEmpty()
                    taxField = parsed.taxAmount.takeIf { it > 0L }?.toString().orEmpty()
                    totalField = parsed.totalAmount.takeIf { it > 0L }?.toString().orEmpty()
                }
                .onFailure { err ->
                    ocrError = err.message ?: "OCR recognition error"
                }
            isScanning = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) processImageUri(uri)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) processImageUri(uri)
    }

    val editedTotal = totalField.toLongOrNull() ?: 0L
    val editedSub = subtotalField.toLongOrNull() ?: 0L
    val editedTax = taxField.toLongOrNull() ?: 0L
    val hasLiveMismatch = editedSub > 0L && editedTotal > 0L && abs((editedSub + editedTax) - editedTotal) > 100L

    VeloraLuxuryDialog(
        onDismissRequest = onDismiss,
        title = copy.scanReceiptTitle,
        subtitle = copy.ocrDraftWarning,
        headerIcon = Icons.Default.DocumentScanner,
        headerTint = ElectricCyan,
        confirmText = if (currentDraft != null) copy.ocrReviewSave else null,
        confirmEnabled = currentDraft != null && merchantField.isNotBlank() && editedTotal > 0L && selectedAccountId > 0L,
        confirmTag = "ocr_save_button",
        onConfirm = {
            val baseDraft = currentDraft ?: return@VeloraLuxuryDialog
            val updatedDraft = baseDraft.copy(
                merchantNormalized = merchantField.trim(),
                subtotal = editedSub,
                taxAmount = editedTax,
                totalAmount = editedTotal,
                hasSubtotalTaxMismatch = hasLiveMismatch
            )
            onConfirmSave(
                updatedDraft,
                selectedAccountId,
                selectedCategoryId,
                merchantField.trim(),
                editedTotal,
                updatedDraft.receiptDateMillis,
                null
            )
        },
        dismissText = if (language == AppLanguage.ID) "Tutup" else "Close",
        onDismissAction = onDismiss
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = MaterialTheme.colorScheme.onSecondary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("ocr_pick_photo_button")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" ${copy.scanFromGallery}", maxLines = 1)
                }

                OutlinedButton(
                    onClick = {
                        val file = File(File(context.cacheDir, "receipts").apply { mkdirs() }, "ocr_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        pendingCameraUri = uri
                        takePictureLauncher.launch(uri)
                    },
                    border = BorderStroke(1.dp, VeloraGoldChampagne.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("ocr_camera_button")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" ${copy.scanFromCamera}", maxLines = 1)
                }
            }

            if (isScanning) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = ElectricCyan)
                    Text(
                        text = if (language == AppLanguage.ID) "  Membaca struk offline..." else "  Scanning receipt offline...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            ocrError?.let { err ->
                VeloraErrorBanner(message = err)
            }

            currentDraft?.let { draft ->
                if (hasLiveMismatch || draft.hasSubtotalTaxMismatch) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(AmberLiability.copy(alpha = 0.14f))
                            .border(1.dp, AmberLiability.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = AmberLiability, modifier = Modifier.size(18.dp))
                        Text(copy.ocrMismatchBadge, style = MaterialTheme.typography.labelSmall, color = AmberLiability)
                    }
                }

                OutlinedTextField(
                    value = merchantField,
                    onValueChange = { merchantField = it },
                    label = { Text(copy.ocrMerchantLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ocr_merchant_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = subtotalField,
                        onValueChange = { subtotalField = it.filter(Char::isDigit) },
                        label = { Text(copy.ocrSubtotalLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = taxField,
                        onValueChange = { taxField = it.filter(Char::isDigit) },
                        label = { Text(copy.ocrTaxLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = totalField,
                    onValueChange = { totalField = it.filter(Char::isDigit) },
                    label = { Text(copy.ocrTotalLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("ocr_total_input")
                )

                ExposedDropdownMenuBox(
                    expanded = accExpanded,
                    onExpandedChange = { accExpanded = it }
                ) {
                    val accName = spendAccounts.find { it.id == selectedAccountId }?.name ?: "-"
                    OutlinedTextField(
                        value = accName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (language == AppLanguage.ID) "Rekening" else "Account") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) {
                        spendAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.name} (${acc.currencyCode})") },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    val catName = categories.find { it.id == selectedCategoryId }?.name ?: "-"
                    OutlinedTextField(
                        value = catName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (language == AppLanguage.ID) "Kategori" else "Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    selectedCategoryId = cat.id
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                if (draft.lineItems.isNotEmpty()) {
                    Text(
                        text = "${copy.ocrLineItemsLabel} (${draft.lineItems.size})",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = VeloraGoldChampagne
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        draft.lineItems.take(6).forEach { line ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${line.qty}x ${line.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = FinanceCalculator.formatRupiah(line.amount),
                                    style = VeloraNumericSmallStyle,
                                    color = EmeraldIncome
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.InvestmentLogoStorage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.CrimsonExpense
import com.example.ui.theme.VeloraGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object InvestmentLogoBitmapCache {
    private val cache = LruCache<String, ImageBitmap>(48)

    fun get(fileName: String): ImageBitmap? = cache.get(fileName)

    fun put(fileName: String, bitmap: ImageBitmap) {
        cache.put(fileName, bitmap)
    }
}

@Composable
fun InvestmentAssetBadge(
    logoFileName: String?,
    fallbackText: String?,
    fallbackIcon: ImageVector?,
    accentColor: Color,
    contentDescription: String,
    size: Dp = 36.dp,
    imageTestTag: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val storage = remember(context) { InvestmentLogoStorage(context) }

    val decodedBitmap by produceState<ImageBitmap?>(
        initialValue = logoFileName?.let { InvestmentLogoBitmapCache.get(it) },
        key1 = logoFileName
    ) {
        if (logoFileName.isNullOrBlank()) {
            value = null
            return@produceState
        }
        val cached = InvestmentLogoBitmapCache.get(logoFileName)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            val file = storage.resolveExistingLogoFile(logoFileName) ?: return@withContext null
            val bytes = runCatching { file.readBytes() }.getOrNull() ?: return@withContext null
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
            bmp.asImageBitmap()
        }
        if (loaded != null) {
            InvestmentLogoBitmapCache.put(logoFileName, loaded)
        }
        value = loaded
    }

    val badgeShape = if (decodedBitmap != null) RoundedCornerShape(size * 0.28f) else CircleShape
    val containerColor = if (decodedBitmap != null) Color(0xFFF8F7F4) else accentColor.copy(alpha = 0.15f)
    val borderColor = if (decodedBitmap != null) accentColor.copy(alpha = 0.45f) else Color.Transparent

    Box(
        modifier = modifier
            .size(size)
            .clip(badgeShape)
            .background(containerColor)
            .then(
                if (borderColor != Color.Transparent) {
                    Modifier.border(1.dp, borderColor, badgeShape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = decodedBitmap
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .let { if (imageTestTag != null) it.testTag(imageTestTag) else it }
            )
        } else if (!fallbackText.isNullOrBlank()) {
            Text(
                text = fallbackText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor
            )
        } else if (fallbackIcon != null) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = contentDescription,
                tint = accentColor,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun ManageAssetLogoDialog(
    assetTitle: String,
    currentLogoFileName: String?,
    accentColor: Color,
    fallbackText: String?,
    fallbackIcon: ImageVector?,
    isProcessing: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onChooseFromGallery: () -> Unit,
    onRemoveLogo: () -> Unit
) {
    val strings = LocalAppStrings.current
    val hasCustomLogo = !currentLogoFileName.isNullOrBlank()

    VeloraLuxuryDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = strings.investmentLogoManageTitle(assetTitle),
        headerIcon = Icons.Default.PhotoLibrary,
        headerTint = accentColor,
        dismissText = strings.close,
        onDismissAction = { if (!isProcessing) onDismiss() }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("manage_logo_dialog")
        ) {
            InvestmentAssetBadge(
                logoFileName = currentLogoFileName,
                fallbackText = fallbackText,
                fallbackIcon = fallbackIcon,
                accentColor = accentColor,
                contentDescription = strings.investmentLogoDesc(assetTitle),
                size = 76.dp,
                imageTestTag = "manage_logo_preview_image"
            )

            Text(
                text = strings.investmentLogoUploadDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_logo_error_text")
                )
            }

            Button(
                onClick = onChooseFromGallery,
                enabled = !isProcessing,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("choose_logo_gallery_button")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                } else {
                    Icon(
                        imageVector = if (hasCustomLogo) Icons.Default.PhotoLibrary else Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (accentColor == VeloraGold) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = strings.investmentLogoChooseFromGallery,
                    color = if (accentColor == VeloraGold) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondary
                )
            }

            if (hasCustomLogo) {
                OutlinedButton(
                    onClick = onRemoveLogo,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonExpense),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("remove_logo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = CrimsonExpense
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.investmentLogoRemove, color = CrimsonExpense)
                }
            }
        }
    }
}

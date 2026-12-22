package com.zelton.feature.tool

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContactPage
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.zelton.core.io.SafFileHelper
import com.zelton.core.smart.SmartPayloadParser
import com.zelton.core.smart.SmartPayloadParser.ParsedPayload
import com.zelton.designsystem.color.DeepEspresso
import com.zelton.designsystem.color.HoneyYellow
import com.zelton.designsystem.components.BeeMascot
import com.zelton.designsystem.components.BeeState
import com.zelton.designsystem.components.PixelBadge
import com.zelton.designsystem.components.ZeltonCard
import com.zelton.designsystem.components.ZeltonCategoryChip
import com.zelton.designsystem.components.ZeltonErrorBanner
import com.zelton.designsystem.components.ZeltonFileItem
import com.zelton.designsystem.components.ZeltonFilePicker
import com.zelton.designsystem.components.ZeltonLoadingIndicator
import com.zelton.designsystem.components.ZeltonLoadingState
import com.zelton.designsystem.components.ZeltonOutlinedButton
import com.zelton.designsystem.components.ZeltonPrimaryButton
import com.zelton.designsystem.components.ZeltonSecondaryButton
import com.zelton.designsystem.components.ZeltonSlider
import com.zelton.designsystem.components.ZeltonTextButton
import com.zelton.designsystem.dimensions.ZeltonSpacing
import com.zelton.designsystem.theme.ZeltonTheme
import com.zelton.designsystem.typography.ZeltonMonoStyle
import com.zelton.domain.model.GeneratedFile
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.roundToInt

private data class RecentQrScan(
    val rawText: String,
    val formatLabel: String?,
    val sourceLabel: String
)

private data class BatchQrDecodedItem(
    val index: Int,
    val uri: String,
    val displayName: String,
    val success: Boolean,
    val format: String,
    val text: String,
    val rotationDeg: Int,
    val error: String
)

private enum class QrBuilderTab(val label: String) {
    URL("URL"),
    WIFI("Wi-Fi"),
    TEXT("Text"),
    EMAIL("Email"),
    PHONE("Phone"),
    UPI("UPI")
}

// ---------------------------------------------------------------------------
// 1. SmartPayloadActionCard
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmartPayloadActionCard(
    rawText: String,
    formatLabel: String? = null,
    onOpenTool: (String) -> Unit = {},
    onShowMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    val colors = ZeltonTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current

    val parsed = remember(rawText) { SmartPayloadParser.parse(rawText) }
    val extractedUrls = remember(parsed, rawText) {
        if (parsed is ParsedPayload.PlainText) SmartPayloadParser.extractUrls(rawText) else emptyList()
    }

    var pendingUrlToOpen by remember { mutableStateOf<ParsedPayload.Url?>(null) }
    var wifiPasswordVisible by remember(rawText) { mutableStateOf(false) }

    val copyText: (String, String) -> Unit = { textToCopy, label ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        clipboard.setText(AnnotatedString(textToCopy))
        onShowMessage("$label copied", false)
    }

    val shareText: (String, String) -> Unit = { textToShare, title ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, textToShare)
            }
            context.startActivity(Intent.createChooser(intent, title))
        }.onFailure {
            onShowMessage("No app available to share", true)
        }
    }

    val launchIntentSafely: (Intent, String) -> Unit = { intent, fallbackError ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            onShowMessage(fallbackError, true)
        }
    }

    val typeBadgeLabel = when (parsed) {
        is ParsedPayload.Url -> if (parsed.isHttps) "URL · HTTPS" else "URL · HTTP"
        is ParsedPayload.Wifi -> "WI-FI NETWORK"
        is ParsedPayload.Email -> "EMAIL"
        is ParsedPayload.Phone -> "PHONE"
        is ParsedPayload.Sms -> "SMS"
        is ParsedPayload.Geo -> "LOCATION"
        is ParsedPayload.Upi -> "UPI PAYMENT"
        is ParsedPayload.VCard -> "CONTACT"
        is ParsedPayload.JsonPayload -> "JSON"
        is ParsedPayload.PlainText -> if (extractedUrls.isNotEmpty()) "TEXT · LINK DETECTED" else "TEXT"
    }

    val typeBadgeBg = when (parsed) {
        is ParsedPayload.Url -> if (parsed.isHttps) colors.successContainer else colors.warningContainer
        is ParsedPayload.Wifi,
        is ParsedPayload.Upi -> HoneyYellow.copy(alpha = 0.28f)
        else -> colors.surfaceElevated
    }
    val typeBadgeFg = when (parsed) {
        is ParsedPayload.Url -> if (parsed.isHttps) colors.success else colors.warning
        is ParsedPayload.Wifi,
        is ParsedPayload.Upi -> if (colors.isDark) HoneyYellow else DeepEspresso
        else -> colors.primaryAccent
    }

    ZeltonCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = true
    ) {
        // Header badges row
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
        ) {
            PixelBadge(
                text = typeBadgeLabel,
                container = typeBadgeBg,
                contentColor = typeBadgeFg
            )
            if (!formatLabel.isNullOrBlank()) {
                PixelBadge(
                    text = formatLabel,
                    container = colors.surfaceElevated,
                    contentColor = colors.textSecondary
                )
            }
        }

        Spacer(Modifier.height(ZeltonSpacing.md))

        when (parsed) {
            is ParsedPayload.Url -> {
                UrlPayloadSection(
                    url = parsed,
                    onOpenWebsiteClick = { pendingUrlToOpen = parsed },
                    onCopyUrl = { copyText(parsed.normalizedUrl, "URL") },
                    onShareLink = { shareText(parsed.normalizedUrl, "Share Link") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.Wifi -> {
                KeyValueRow(label = "Network (SSID)", value = parsed.ssid.ifBlank { "(Hidden / Unnamed)" })
                Spacer(Modifier.height(ZeltonSpacing.xs))
                KeyValueRow(label = "Security", value = parsed.security + if (parsed.hidden) " · Hidden" else "")
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Password",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        val pwdDisplay = when {
                            parsed.password.isEmpty() -> "None (Open network)"
                            wifiPasswordVisible -> parsed.password
                            else -> "•".repeat(parsed.password.length.coerceIn(6, 16))
                        }
                        Text(
                            text = pwdDisplay,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary)
                        )
                    }
                    if (parsed.password.isNotEmpty()) {
                        IconButton(onClick = { wifiPasswordVisible = !wifiPasswordVisible }) {
                            Icon(
                                imageVector = if (wifiPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (wifiPasswordVisible) "Hide password" else "Show password",
                                tint = colors.primaryAccent
                            )
                        }
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        if (parsed.password.isNotEmpty()) {
                            ZeltonPrimaryButton(
                                text = "Copy Password",
                                onClick = { copyText(parsed.password, "Wi-Fi password") },
                                leadingIcon = Icons.Rounded.ContentCopy,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ZeltonSecondaryButton(
                            text = "Copy SSID",
                            onClick = { copyText(parsed.ssid, "Wi-Fi SSID") },
                            leadingIcon = Icons.Rounded.Wifi,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                    ) {
                        ZeltonOutlinedButton(
                            text = "Open Wi-Fi Settings",
                            onClick = {
                                launchIntentSafely(
                                    Intent(Settings.ACTION_WIFI_SETTINGS),
                                    "Unable to open Wi-Fi settings"
                                )
                            },
                            leadingIcon = Icons.Rounded.Settings,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { shareText(parsed.raw, "Share Wi-Fi Config") }) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share",
                                tint = colors.primaryAccent
                            )
                        }
                    }
                }
            }

            is ParsedPayload.Email -> {
                KeyValueRow(label = "To", value = parsed.address)
                if (parsed.subject.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Subject", value = parsed.subject)
                }
                if (parsed.body.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Message", value = parsed.body)
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Compose Email",
                        onClick = {
                            val mailUri = buildMailtoUri(parsed)
                            launchIntentSafely(
                                Intent(Intent.ACTION_SENDTO, Uri.parse(mailUri)),
                                "No email app available"
                            )
                        },
                        leadingIcon = Icons.Rounded.Email,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy Email",
                        onClick = { copyText(parsed.address, "Email") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(rawText, "Share Email") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.Phone -> {
                KeyValueRow(label = "Phone Number", value = parsed.number, monospace = true)
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Dial Number",
                        onClick = {
                            launchIntentSafely(
                                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(parsed.number)}")),
                                "No dialer app available"
                            )
                        },
                        leadingIcon = Icons.Rounded.Phone,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy Number",
                        onClick = { copyText(parsed.number, "Phone number") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(parsed.number, "Share Number") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.Sms -> {
                KeyValueRow(label = "To", value = parsed.number, monospace = true)
                if (parsed.message.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Message", value = parsed.message)
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Send SMS",
                        onClick = {
                            val smsIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse("smsto:${Uri.encode(parsed.number)}")
                            ).apply {
                                if (parsed.message.isNotBlank()) {
                                    putExtra("sms_body", parsed.message)
                                }
                            }
                            launchIntentSafely(smsIntent, "No SMS app available")
                        },
                        leadingIcon = Icons.Rounded.Sms,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy Number",
                        onClick = { copyText(parsed.number, "Phone number") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(rawText, "Share SMS") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.Geo -> {
                KeyValueRow(
                    label = "Coordinates",
                    value = "${parsed.latitude}, ${parsed.longitude}",
                    monospace = true
                )
                if (parsed.label.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Place Label", value = parsed.label)
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Open in Maps",
                        onClick = {
                            val q = if (parsed.label.isNotBlank()) {
                                "${parsed.latitude},${parsed.longitude}(${Uri.encode(parsed.label)})"
                            } else {
                                "${parsed.latitude},${parsed.longitude}"
                            }
                            val geoUri = Uri.parse("geo:${parsed.latitude},${parsed.longitude}?q=$q")
                            launchIntentSafely(Intent(Intent.ACTION_VIEW, geoUri), "No maps app available")
                        },
                        leadingIcon = Icons.Rounded.Map,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy Coords",
                        onClick = { copyText("${parsed.latitude}, ${parsed.longitude}", "Coordinates") },
                        leadingIcon = Icons.Rounded.LocationOn,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(parsed.raw, "Share Location") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.Upi -> {
                KeyValueRow(label = "UPI ID (VPA)", value = parsed.vpa.ifBlank { "—" }, monospace = true)
                if (parsed.payeeName.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Payee", value = parsed.payeeName)
                }
                if (parsed.amount.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    val cur = parsed.currency.ifBlank { "INR" }
                    KeyValueRow(label = "Amount", value = "${parsed.amount} $cur")
                }
                if (parsed.note.isNotBlank()) {
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    KeyValueRow(label = "Note", value = parsed.note)
                }
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Open UPI App",
                        onClick = {
                            launchIntentSafely(
                                Intent(Intent.ACTION_VIEW, Uri.parse(parsed.raw)),
                                "No UPI app installed on this device"
                            )
                        },
                        leadingIcon = Icons.Rounded.AccountBalanceWallet,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy UPI ID",
                        onClick = { copyText(parsed.vpa.ifBlank { parsed.raw }, "UPI ID") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(parsed.raw, "Share UPI Link") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.VCard -> {
                if (parsed.fullName.isNotBlank()) {
                    KeyValueRow(label = "Name", value = parsed.fullName)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                }
                if (parsed.org.isNotBlank()) {
                    KeyValueRow(label = "Organization", value = parsed.org)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                }
                if (parsed.phone.isNotBlank()) {
                    KeyValueRow(label = "Phone", value = parsed.phone, monospace = true)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                }
                if (parsed.email.isNotBlank()) {
                    KeyValueRow(label = "Email", value = parsed.email)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                }
                if (parsed.url.isNotBlank()) {
                    KeyValueRow(label = "Website", value = parsed.url, monospace = true)
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                }
                val contactUrl = remember(parsed.url) {
                    if (parsed.url.isNotBlank()) SmartPayloadParser.extractUrls(parsed.url).firstOrNull() else null
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Save Contact",
                        onClick = {
                            val insertIntent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
                                type = ContactsContract.RawContacts.CONTENT_TYPE
                                if (parsed.fullName.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.NAME, parsed.fullName)
                                }
                                if (parsed.org.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.COMPANY, parsed.org)
                                }
                                if (parsed.phone.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.PHONE, parsed.phone)
                                }
                                if (parsed.email.isNotBlank()) {
                                    putExtra(ContactsContract.Intents.Insert.EMAIL, parsed.email)
                                }
                            }
                            launchIntentSafely(insertIntent, "No contacts app available")
                        },
                        leadingIcon = Icons.Rounded.PersonAdd,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Copy vCard",
                        onClick = { copyText(parsed.raw, "Contact vCard") },
                        leadingIcon = Icons.Rounded.ContactPage,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (contactUrl != null) {
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    ZeltonSecondaryButton(
                        text = "Open Website (${contactUrl.host})",
                        onClick = { pendingUrlToOpen = contactUrl },
                        leadingIcon = Icons.Rounded.OpenInBrowser,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(parsed.raw, "Share Contact") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.JsonPayload -> {
                Text(
                    text = "Structured JSON · ${parsed.itemCountSummary}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(ZeltonSpacing.xs))
                MonospacePayloadBox(text = parsed.prettyPreview)
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Copy JSON",
                        onClick = { copyText(parsed.prettyPreview, "Formatted JSON") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonSecondaryButton(
                        text = "JSON Formatter",
                        onClick = { onOpenTool("dev_json_format") },
                        leadingIcon = Icons.Rounded.Code,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                PayloadSecondaryRow(
                    onShare = { shareText(parsed.prettyPreview, "Share JSON") },
                    onCreateQr = { onOpenTool("dev_qr_gen") }
                )
            }

            is ParsedPayload.PlainText -> {
                Text(
                    text = "${parsed.charCount} chars · ${parsed.lineCount} line(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(ZeltonSpacing.xs))
                MonospacePayloadBox(text = parsed.text)
                Spacer(Modifier.height(ZeltonSpacing.md))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                ) {
                    ZeltonPrimaryButton(
                        text = "Copy Text",
                        onClick = { copyText(parsed.text, "Text") },
                        leadingIcon = Icons.Rounded.ContentCopy,
                        modifier = Modifier.weight(1f)
                    )
                    ZeltonOutlinedButton(
                        text = "Share",
                        onClick = { shareText(parsed.text, "Share Decoded Text") },
                        leadingIcon = Icons.Rounded.Share,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.xs))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    ZeltonTextButton(
                        text = "Create QR",
                        onClick = { onOpenTool("dev_qr_gen") },
                        leadingIcon = Icons.Rounded.QrCode2
                    )
                }

                if (extractedUrls.isNotEmpty()) {
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Text(
                        text = if (extractedUrls.size == 1) "Detected Website Link" else "Detected Website Links (${extractedUrls.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        extractedUrls.forEach { url ->
                            Surface(
                                shape = ZeltonTheme.shapes.input,
                                color = colors.surfaceElevated,
                                border = BorderStroke(ZeltonSpacing.borderWidth, colors.borderSubtle)
                            ) {
                                Column(modifier = Modifier.padding(ZeltonSpacing.md)) {
                                    UrlPayloadSection(
                                        url = url,
                                        onOpenWebsiteClick = { pendingUrlToOpen = url },
                                        onCopyUrl = { copyText(url.normalizedUrl, "URL") },
                                        onShareLink = { shareText(url.normalizedUrl, "Share Link") },
                                        onCreateQr = { onOpenTool("dev_qr_gen") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // CRITICAL REQUIREMENT: Confirmation AlertDialog before opening ANY external URL
    pendingUrlToOpen?.let { targetUrl ->
        AlertDialog(
            onDismissRequest = { pendingUrlToOpen = null },
            shape = ZeltonTheme.shapes.dialog,
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            icon = {
                Icon(
                    imageVector = if (targetUrl.isHttps) Icons.Rounded.OpenInBrowser else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (targetUrl.isHttps) colors.primaryAccent else colors.warning,
                    modifier = Modifier.size(ZeltonSpacing.iconLg)
                )
            },
            title = {
                Text(
                    text = "Open external website?",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                    Text(
                        text = "Domain: ${targetUrl.host}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
                    ) {
                        Text(
                            text = targetUrl.normalizedUrl,
                            style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(ZeltonSpacing.sm)
                        )
                    }
                    if (!targetUrl.isHttps) {
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            color = colors.warningContainer,
                            border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(ZeltonSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Warning,
                                    contentDescription = null,
                                    tint = colors.warning,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Warning: This link uses unencrypted HTTP (not HTTPS). Only open it if you trust the source.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.warning
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingUrlToOpen = null
                        runCatching {
                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl.normalizedUrl))
                            context.startActivity(browserIntent)
                        }.onFailure {
                            onShowMessage("No browser found to open link", true)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.primaryAccent)
                ) {
                    Text("Open in Browser", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingUrlToOpen = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.textSecondary)
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@Composable
private fun UrlPayloadSection(
    url: ParsedPayload.Url,
    onOpenWebsiteClick: () -> Unit,
    onCopyUrl: () -> Unit,
    onShareLink: () -> Unit,
    onCreateQr: () -> Unit
) {
    val colors = ZeltonTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = url.host,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (url.isHttps) colors.successContainer else colors.warningContainer)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (url.isHttps) Icons.Rounded.Lock else Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = if (url.isHttps) colors.success else colors.warning,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (url.isHttps) "HTTPS · Safe" else "HTTP · Unencrypted",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (url.isHttps) colors.success else colors.warning,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        MonospacePayloadBox(text = url.normalizedUrl)

        ZeltonPrimaryButton(
            text = "Open Website",
            onClick = onOpenWebsiteClick,
            leadingIcon = Icons.Rounded.OpenInBrowser,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
        ) {
            ZeltonOutlinedButton(
                text = "Copy URL",
                onClick = onCopyUrl,
                leadingIcon = Icons.Rounded.ContentCopy,
                modifier = Modifier.weight(1f)
            )
            ZeltonOutlinedButton(
                text = "Share Link",
                onClick = onShareLink,
                leadingIcon = Icons.Rounded.Share,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            ZeltonTextButton(
                text = "Create QR",
                onClick = onCreateQr,
                leadingIcon = Icons.Rounded.QrCode2
            )
        }
    }
}

@Composable
private fun MonospacePayloadBox(text: String) {
    val colors = ZeltonTheme.colors
    Surface(
        shape = ZeltonTheme.shapes.input,
        color = colors.backgroundSecondary,
        border = BorderStroke(ZeltonSpacing.borderWidth, colors.border)
    ) {
        SelectionContainer {
            Text(
                text = text,
                style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(ZeltonSpacing.md)
            )
        }
    }
}

@Composable
private fun KeyValueRow(
    label: String,
    value: String,
    monospace: Boolean = false
) {
    val colors = ZeltonTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Text(
            text = value,
            style = if (monospace) {
                ZeltonMonoStyle.copy(color = colors.textPrimary)
            } else {
                MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary)
            }
        )
    }
}

@Composable
private fun PayloadSecondaryRow(
    onShare: () -> Unit,
    onCreateQr: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZeltonTextButton(
            text = "Share",
            onClick = onShare,
            leadingIcon = Icons.Rounded.Share
        )
        ZeltonTextButton(
            text = "Create QR",
            onClick = onCreateQr,
            leadingIcon = Icons.Rounded.QrCode2
        )
    }
}

private fun buildMailtoUri(email: ParsedPayload.Email): String {
    val params = buildList {
        if (email.subject.isNotBlank()) add("subject=${Uri.encode(email.subject)}")
        if (email.body.isNotBlank()) add("body=${Uri.encode(email.body)}")
    }
    return if (params.isEmpty()) {
        "mailto:${Uri.encode(email.address)}"
    } else {
        "mailto:${Uri.encode(email.address)}?${params.joinToString("&")}"
    }
}

// ---------------------------------------------------------------------------
// 2. QrScannerProStudioPanel
// ---------------------------------------------------------------------------

@Composable
internal fun QrScannerProStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImage: () -> Unit,
    onRunNow: () -> Unit,
    onOpenTool: (String) -> Unit,
    onShowMessage: (String, Boolean) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }

    var scannerMode by rememberSaveable(def.id) { mutableIntStateOf(0) } // 0 = Camera, 1 = Gallery
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPerm = granted }

    var liveScannedText by rememberSaveable(def.id) { mutableStateOf<String?>(null) }
    var liveScannedFormat by rememberSaveable(def.id) { mutableStateOf<String?>(null) }
    var isPaused by rememberSaveable(def.id) { mutableStateOf(false) }
    var torchEnabled by remember(def.id) { mutableStateOf(false) }
    var zoom2x by remember(def.id) { mutableStateOf(false) }
    var hasFlashUnit by remember(def.id) { mutableStateOf(false) }
    var maxZoomRatio by remember(def.id) { mutableFloatStateOf(2f) }

    val recentScans = remember(def.id) { mutableStateListOf<RecentQrScan>() }
    var lastGalleryDecodedSignature by rememberSaveable(def.id) { mutableStateOf<String?>(null) }
    var lastTriggeredGalleryUri by rememberSaveable(def.id) { mutableStateOf<String?>(null) }

    val recordRecentScan: (String, String?, String) -> Unit = { text, fmt, source ->
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            recentScans.removeAll { it.rawText == trimmed }
            recentScans.add(0, RecentQrScan(trimmed, fmt, source))
            if (recentScans.size > 15) {
                while (recentScans.size > 15) {
                    recentScans.removeAt(recentScans.lastIndex)
                }
            }
        }
    }

    // Auto-run Gallery scan when user picks a new image
    val selectedImage = state.selectedFiles.firstOrNull()
    LaunchedEffect(scannerMode, selectedImage?.uriString) {
        val uri = selectedImage?.uriString
        if (scannerMode == 1 && !uri.isNullOrBlank() && uri != lastTriggeredGalleryUri) {
            lastTriggeredGalleryUri = uri
            onRunNow()
        }
    }

    // Capture gallery decode into Recent Scans
    LaunchedEffect(state.result) {
        val res = state.result
        if (res is ToolExecutionResult.TextOutput && res.text.isNotBlank()) {
            val fmt = res.stats.firstOrNull { it.label == "Format" }?.value
                ?: res.secondaryPreview?.takeIf { it.isNotBlank() }
            val sig = "${res.text}|${fmt.orEmpty()}"
            if (sig != lastGalleryDecodedSignature) {
                lastGalleryDecodedSignature = sig
                recordRecentScan(res.text, fmt, "Gallery")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        // Mode Switcher: Live Camera vs Scan Image from Gallery
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                ZeltonCategoryChip(
                    label = "Live Camera",
                    selected = scannerMode == 0,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scannerMode = 0
                    },
                    leadingIcon = Icons.Rounded.CameraAlt,
                    modifier = Modifier.weight(1f)
                )
                ZeltonCategoryChip(
                    label = "From Gallery",
                    selected = scannerMode == 1,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scannerMode = 1
                    },
                    leadingIcon = Icons.Rounded.PhotoLibrary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (scannerMode == 0) {
            // LIVE CAMERA MODE
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                if (!hasCameraPerm) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)
                    ) {
                        Text(
                            text = "Camera permission is required to scan live QR codes and barcodes offline.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                        ZeltonPrimaryButton(
                            text = "Grant Camera Permission",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                permLauncher.launch(Manifest.permission.CAMERA)
                            },
                            leadingIcon = Icons.Rounded.QrCodeScanner,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    val executor = remember(lifecycleOwner) { Executors.newSingleThreadExecutor() }
                    val cameraState = remember(lifecycleOwner) {
                        object {
                            @Volatile var disposed = false
                            @Volatile var paused = false
                            var provider: ProcessCameraProvider? = null
                            var camera: Camera? = null
                        }
                    }
                    cameraState.paused = isPaused

                    var boundCamera by remember(lifecycleOwner) { mutableStateOf<Camera?>(null) }
                    var cameraError by remember(lifecycleOwner) { mutableStateOf<String?>(null) }

                    LaunchedEffect(torchEnabled, boundCamera) {
                        val cam = boundCamera ?: return@LaunchedEffect
                        if (cam.cameraInfo.hasFlashUnit()) {
                            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
                        }
                    }

                    LaunchedEffect(zoom2x, boundCamera) {
                        val cam = boundCamera ?: return@LaunchedEffect
                        val target = if (zoom2x) maxZoomRatio.coerceAtMost(2f).coerceAtLeast(1f) else 1f
                        runCatching { cam.cameraControl.setZoomRatio(target) }
                    }

                    DisposableEffect(lifecycleOwner) {
                        cameraState.disposed = false
                        onDispose {
                            cameraState.disposed = true
                            runCatching { cameraState.camera?.cameraControl?.enableTorch(false) }
                            runCatching { cameraState.provider?.unbindAll() }
                            cameraState.camera = null
                            boundCamera = null
                            executor.shutdown()
                        }
                    }

                    if (cameraError != null) {
                        ZeltonErrorBanner(message = cameraError.orEmpty())
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(276.dp)
                                .clip(ZeltonTheme.shapes.input)
                                .background(Color.Black)
                        ) {
                            key(lifecycleOwner) {
                                AndroidView(
                                    factory = { ctx ->
                                        val previewView = PreviewView(ctx)
                                        val cameraProviderFuture = runCatching {
                                            ProcessCameraProvider.getInstance(ctx)
                                        }.getOrElse { err ->
                                            val msg = err.message ?: "Unable to initialize camera"
                                            mainExecutor.execute {
                                                if (!cameraState.disposed) {
                                                    cameraError = msg
                                                    onShowMessage(msg, true)
                                                }
                                            }
                                            return@AndroidView previewView
                                        }
                                        cameraProviderFuture.addListener({
                                            val provider = runCatching { cameraProviderFuture.get() }.getOrElse { err ->
                                                if (!cameraState.disposed) {
                                                    val msg = err.message ?: "Unable to initialize camera"
                                                    cameraError = msg
                                                    onShowMessage(msg, true)
                                                }
                                                return@addListener
                                            }
                                            if (cameraState.disposed) {
                                                runCatching { provider.unbindAll() }
                                                return@addListener
                                            }
                                            cameraState.provider = provider
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val analysis = ImageAnalysis.Builder()
                                                .setResolutionSelector(
                                                    ResolutionSelector.Builder()
                                                        .setResolutionStrategy(
                                                            ResolutionStrategy(
                                                                Size(1280, 720),
                                                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                                            )
                                                        )
                                                        .build()
                                                )
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()

                                            val reader = MultiFormatReader()
                                            val hints = mapOf(
                                                DecodeHintType.TRY_HARDER to true,
                                                DecodeHintType.ALSO_INVERTED to true
                                            )
                                            analysis.setAnalyzer(executor) { imageProxy ->
                                                try {
                                                    if (cameraState.paused || cameraState.disposed) return@setAnalyzer
                                                    val yBytes = extractLuminanceBytes(imageProxy) ?: return@setAnalyzer
                                                    val decoded = decodeCameraLuminance(
                                                        reader = reader,
                                                        yBytes = yBytes,
                                                        width = imageProxy.width,
                                                        height = imageProxy.height,
                                                        sensorRotation = imageProxy.imageInfo.rotationDegrees,
                                                        hints = hints
                                                    )
                                                    if (decoded != null) {
                                                        val text = decoded.text
                                                        val fmt = decoded.barcodeFormat.name
                                                        mainExecutor.execute {
                                                            if (!cameraState.disposed && !cameraState.paused) {
                                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                liveScannedText = text
                                                                liveScannedFormat = fmt
                                                                isPaused = true
                                                                recordRecentScan(text, fmt, "Camera")
                                                            }
                                                        }
                                                    }
                                                } catch (_: Throwable) {
                                                } finally {
                                                    reader.reset()
                                                    imageProxy.close()
                                                }
                                            }

                                            runCatching {
                                                provider.unbindAll()
                                                val cam = provider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                                    preview,
                                                    analysis
                                                )
                                                cameraState.camera = cam
                                                boundCamera = cam
                                                hasFlashUnit = cam.cameraInfo.hasFlashUnit()
                                                maxZoomRatio = cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 2f
                                                if (torchEnabled && hasFlashUnit) {
                                                    cam.cameraControl.enableTorch(true)
                                                }
                                                if (zoom2x) {
                                                    cam.cameraControl.setZoomRatio(
                                                        maxZoomRatio.coerceAtMost(2f).coerceAtLeast(1f)
                                                    )
                                                }
                                            }.onFailure { err ->
                                                runCatching { provider.unbindAll() }
                                                if (!cameraState.disposed) {
                                                    val msg = err.message ?: "Unable to bind camera"
                                                    cameraError = msg
                                                    onShowMessage(msg, true)
                                                }
                                            }
                                        }, mainExecutor)
                                        previewView
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Pixel Honey Viewfinder Corner Overlay
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val boxSize = size.minDimension * 0.64f
                                val left = (size.width - boxSize) / 2f
                                val top = (size.height - boxSize) / 2f
                                val right = left + boxSize
                                val bottom = top + boxSize
                                val cornerLen = 28.dp.toPx()
                                val stroke = 3.5.dp.toPx()
                                val accent = if (isPaused) Color(0xFF7EC876) else HoneyYellow

                                // Top-left
                                drawLine(accent, Offset(left, top), Offset(left + cornerLen, top), stroke, StrokeCap.Round)
                                drawLine(accent, Offset(left, top), Offset(left, top + cornerLen), stroke, StrokeCap.Round)
                                // Top-right
                                drawLine(accent, Offset(right, top), Offset(right - cornerLen, top), stroke, StrokeCap.Round)
                                drawLine(accent, Offset(right, top), Offset(right, top + cornerLen), stroke, StrokeCap.Round)
                                // Bottom-left
                                drawLine(accent, Offset(left, bottom), Offset(left + cornerLen, bottom), stroke, StrokeCap.Round)
                                drawLine(accent, Offset(left, bottom), Offset(left, bottom - cornerLen), stroke, StrokeCap.Round)
                                // Bottom-right
                                drawLine(accent, Offset(right, bottom), Offset(right - cornerLen, bottom), stroke, StrokeCap.Round)
                                drawLine(accent, Offset(right, bottom), Offset(right, bottom - cornerLen), stroke, StrokeCap.Round)
                            }

                            // Status pill overlay
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = ZeltonSpacing.sm)
                            ) {
                                Text(
                                    text = if (isPaused) {
                                        "Paused · ${liveScannedFormat ?: "Ready"}"
                                    } else {
                                        "Scanning QR & Barcodes…"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPaused) HoneyYellow else Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(ZeltonSpacing.md))

                        // Camera Controls Row: Torch, 1x/2x Zoom, Pause/Resume
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ZeltonOutlinedButton(
                                text = if (torchEnabled) "Flash On" else "Flash",
                                onClick = {
                                    if (!hasFlashUnit) {
                                        onShowMessage("No flash unit available on this camera", false)
                                    } else {
                                        torchEnabled = !torchEnabled
                                    }
                                },
                                leadingIcon = if (torchEnabled) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                                modifier = Modifier.weight(1f)
                            )
                            ZeltonOutlinedButton(
                                text = if (zoom2x) "2x Zoom" else "1x Zoom",
                                onClick = { zoom2x = !zoom2x },
                                leadingIcon = Icons.Rounded.ZoomIn,
                                modifier = Modifier.weight(1f)
                            )
                            ZeltonPrimaryButton(
                                text = if (isPaused) "Scan Again" else "Pause",
                                onClick = { isPaused = !isPaused },
                                leadingIcon = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (liveScannedText != null) {
                SmartPayloadActionCard(
                    rawText = liveScannedText.orEmpty(),
                    formatLabel = liveScannedFormat,
                    onOpenTool = onOpenTool,
                    onShowMessage = onShowMessage
                )
            } else {
                ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Point the camera at a QR code, Wi-Fi tag, UPI code, contact vCard, or product barcode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            // GALLERY IMAGE SCAN MODE
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Scan Image from Gallery",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    if (selectedImage != null) {
                        ZeltonTextButton(
                            text = "Change",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPickImage()
                            }
                        )
                    }
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                if (selectedImage == null) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPickImage()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = ZeltonTheme.shapes.input,
                        color = colors.surfaceElevated,
                        border = BorderStroke(ZeltonSpacing.borderWidth, colors.primaryAccent.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = ZeltonSpacing.xl, horizontal = ZeltonSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Choose a screenshot or photo containing a QR code or barcode.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            ZeltonPrimaryButton(
                                text = "Choose Image",
                                onClick = onPickImage,
                                leadingIcon = Icons.Rounded.PhotoLibrary
                            )
                        }
                    }
                } else {
                    val sizeText = if (selectedImage.sizeBytes >= 0L) {
                        SafFileHelper.formatBytes(selectedImage.sizeBytes)
                    } else ""
                    Text(
                        text = listOfNotNull(
                            selectedImage.displayName,
                            sizeText.takeIf { it.isNotEmpty() }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(ZeltonSpacing.sm))
                    AsyncImage(
                        model = Uri.parse(selectedImage.uriString),
                        contentDescription = selectedImage.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.backgroundSecondary)
                    )
                    Spacer(Modifier.height(ZeltonSpacing.md))
                    ZeltonPrimaryButton(
                        text = "Scan Selected Image",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRunNow()
                        },
                        enabled = !state.isRunning,
                        isLoading = state.isRunning,
                        leadingIcon = Icons.Rounded.QrCodeScanner,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (state.isRunning) {
                ZeltonLoadingIndicator(
                    message = "Decoding QR & barcode…",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (val res = state.result) {
                is ToolExecutionResult.Error -> {
                    ZeltonErrorBanner(message = res.message)
                }
                is ToolExecutionResult.TextOutput -> {
                    val fmt = res.stats.firstOrNull { it.label == "Format" }?.value
                        ?: res.secondaryPreview?.takeIf { it.isNotBlank() }
                    SmartPayloadActionCard(
                        rawText = res.text,
                        formatLabel = fmt,
                        onOpenTool = onOpenTool,
                        onShowMessage = onShowMessage
                    )
                }
                else -> Unit
            }
        }

        // In-session Recent Scans
        if (recentScans.isNotEmpty()) {
            ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = colors.primaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Recent Scans (${recentScans.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                    }
                    ZeltonTextButton(
                        text = "Clear",
                        onClick = { recentScans.clear() }
                    )
                }
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                    recentScans.forEach { item ->
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                liveScannedText = item.rawText
                                liveScannedFormat = item.formatLabel
                                isPaused = true
                                scannerMode = 0
                            },
                            shape = ZeltonTheme.shapes.input,
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.borderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = ZeltonSpacing.md, vertical = ZeltonSpacing.sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.rawText,
                                        style = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            item.formatLabel,
                                            item.sourceLabel
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun decodeCameraLuminance(
    reader: MultiFormatReader,
    yBytes: ByteArray,
    width: Int,
    height: Int,
    sensorRotation: Int,
    hints: Map<DecodeHintType, Any>
): com.google.zxing.Result? {
    val firstTryRotated = sensorRotation == 90 || sensorRotation == 270
    val order = if (firstTryRotated) intArrayOf(90, 0) else intArrayOf(0, 90)
    for (deg in order) {
        val (buf, w, h) = if (deg == 90) {
            Triple(rotateLuminance90(yBytes, width, height), height, width)
        } else {
            Triple(yBytes, width, height)
        }
        val source = PlanarYUVLuminanceSource(buf, w, h, 0, 0, w, h, false)
        val hybrid = BinaryBitmap(HybridBinarizer(source))
        val hybridResult = try {
            reader.decode(hybrid, hints)
        } catch (_: ReaderException) {
            null
        } finally {
            reader.reset()
        }
        if (hybridResult != null) return hybridResult

        val global = BinaryBitmap(GlobalHistogramBinarizer(source))
        val globalResult = try {
            reader.decode(global, hints)
        } catch (_: ReaderException) {
            null
        } finally {
            reader.reset()
        }
        if (globalResult != null) return globalResult
    }
    return null
}

private fun rotateLuminance90(input: ByteArray, width: Int, height: Int): ByteArray {
    val out = ByteArray(input.size)
    for (y in 0 until height) {
        val rowOffset = y * width
        val destCol = height - 1 - y
        for (x in 0 until width) {
            out[x * height + destCol] = input[rowOffset + x]
        }
    }
    return out
}

private fun extractLuminanceBytes(imageProxy: ImageProxy): ByteArray? {
    val width = imageProxy.width
    val height = imageProxy.height
    if (width <= 0 || height <= 0) return null
    val plane = imageProxy.planes.firstOrNull() ?: return null
    val buffer = plane.buffer.duplicate()
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    if (rowStride <= 0 || pixelStride <= 0) return null

    val yBytes = ByteArray(width * height)
    if (pixelStride == 1 && rowStride == width && buffer.remaining() >= yBytes.size) {
        buffer.get(yBytes)
        return yBytes
    }
    val basePos = buffer.position()
    val limit = buffer.limit()
    if (pixelStride == 1) {
        for (row in 0 until height) {
            val rowStart = basePos + row * rowStride
            if (rowStart + width > limit) return null
            buffer.position(rowStart)
            buffer.get(yBytes, row * width, width)
        }
    } else {
        var outIdx = 0
        for (row in 0 until height) {
            val rowStart = basePos + row * rowStride
            for (col in 0 until width) {
                val idx = rowStart + col * pixelStride
                if (idx >= limit) return null
                yBytes[outIdx++] = buffer.get(idx)
            }
        }
    }
    return yBytes
}

// ---------------------------------------------------------------------------
// 3. QrGeneratorProStudioPanel
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QrGeneratorProStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    textFieldValue: TextFieldValue,
    onTextFieldValueChange: (TextFieldValue) -> Unit,
    onOptionChanged: (String, String) -> Unit,
    onRunNow: () -> Unit,
    onSaveFile: (GeneratedFile) -> Unit,
    onShareFile: (GeneratedFile) -> Unit,
    onViewFile: (GeneratedFile) -> Unit
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    var activeTab by rememberSaveable(def.id) { mutableStateOf(QrBuilderTab.URL) }

    // Structured builder states
    var urlInput by rememberSaveable(def.id) {
        mutableStateOf(
            textFieldValue.text.takeIf { it.startsWith("http", ignoreCase = true) }
                ?: def.sampleInput.orEmpty()
        )
    }
    var wifiSsid by rememberSaveable(def.id) { mutableStateOf("") }
    var wifiPassword by rememberSaveable(def.id) { mutableStateOf("") }
    var wifiSecurity by rememberSaveable(def.id) { mutableStateOf("WPA") }
    var wifiHidden by rememberSaveable(def.id) { mutableStateOf(false) }

    var emailTo by rememberSaveable(def.id) { mutableStateOf("") }
    var emailSubject by rememberSaveable(def.id) { mutableStateOf("") }
    var emailBody by rememberSaveable(def.id) { mutableStateOf("") }

    var phoneNumber by rememberSaveable(def.id) { mutableStateOf("") }

    var upiVpa by rememberSaveable(def.id) { mutableStateOf("") }
    var upiName by rememberSaveable(def.id) { mutableStateOf("") }
    var upiAmount by rememberSaveable(def.id) { mutableStateOf("") }
    var upiNote by rememberSaveable(def.id) { mutableStateOf("") }

    val emitPayload: (String) -> Unit = { payload ->
        onTextFieldValueChange(
            TextFieldValue(
                text = payload,
                selection = TextRange(payload.length)
            )
        )
    }

    val eccChoices = (def.options.firstOrNull { it.key == "eccLevel" } as? ToolOption.SelectOption)?.choices
        ?: listOf("L (7%)", "M (15%)", "Q (25%)", "H (30%)")
    val fgChoices = (def.options.firstOrNull { it.key == "fgColor" } as? ToolOption.SelectOption)?.choices
        ?: listOf("#000000", "#24170F", "#1E3A8A", "#7C2D12", "#065F46")
    val bgChoices = (def.options.firstOrNull { it.key == "bgColor" } as? ToolOption.SelectOption)?.choices
        ?: listOf("#FFFFFF", "#FFF5DF", "#F8FAFC", "#FEF3C7")
    val sizeOpt = def.options.firstOrNull { it.key == "sizePx" } as? ToolOption.SliderOption

    val currentEcc = state.options["eccLevel"] ?: "M (15%)"
    val currentFg = state.options["fgColor"] ?: "#000000"
    val currentBg = state.options["bgColor"] ?: "#FFFFFF"
    val currentSize = state.options["sizePx"]?.toFloatOrNull() ?: (sizeOpt?.defaultValue ?: 512f)

    // Instant in-UI ZXing preview bitmap
    val previewState by produceState<Pair<ImageBitmap?, String?>>(
        initialValue = null to null,
        key1 = textFieldValue.text,
        key2 = currentFg,
        key3 = currentBg + "|" + currentEcc
    ) {
        val content = textFieldValue.text.trim()
        if (content.isEmpty()) {
            value = null to null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            renderPreviewQrBitmap(
                content = content,
                fgHex = currentFg,
                bgHex = currentBg,
                eccLabel = currentEcc
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        // Structured Payload Builder Card
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Payload Builder",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(ZeltonSpacing.sm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                QrBuilderTab.entries.forEach { tab ->
                    ZeltonCategoryChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeTab = tab
                            when (tab) {
                                QrBuilderTab.URL -> if (urlInput.isNotBlank()) emitPayload(urlInput.trim())
                                QrBuilderTab.WIFI -> if (wifiSsid.isNotBlank()) {
                                    emitPayload(formatWifiPayload(wifiSsid, wifiPassword, wifiSecurity, wifiHidden))
                                }
                                QrBuilderTab.EMAIL -> if (emailTo.isNotBlank()) {
                                    emitPayload(formatEmailPayload(emailTo, emailSubject, emailBody))
                                }
                                QrBuilderTab.PHONE -> if (phoneNumber.isNotBlank()) {
                                    emitPayload(formatPhonePayload(phoneNumber))
                                }
                                QrBuilderTab.UPI -> if (upiVpa.isNotBlank()) {
                                    emitPayload(formatUpiPayload(upiVpa, upiName, upiAmount, upiNote))
                                }
                                QrBuilderTab.TEXT -> Unit
                            }
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))

            when (activeTab) {
                QrBuilderTab.URL -> {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { next ->
                            urlInput = next
                            emitPayload(next.trim())
                        },
                        label = { Text("Website URL") },
                        placeholder = { Text("https://example.com") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        shape = ZeltonTheme.shapes.input,
                        colors = qrTextFieldColors()
                    )
                    Spacer(Modifier.height(ZeltonSpacing.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                        ZeltonTextButton(
                            text = "Use Sample",
                            onClick = {
                                val sample = def.sampleInput ?: "https://github.com/void4alt/zelton-android"
                                urlInput = sample
                                emitPayload(sample)
                            }
                        )
                        if (urlInput.isNotBlank() && !urlInput.startsWith("http://", true) && !urlInput.startsWith("https://", true)) {
                            ZeltonTextButton(
                                text = "Add https://",
                                onClick = {
                                    val fixed = "https://${urlInput.trim()}"
                                    urlInput = fixed
                                    emitPayload(fixed)
                                }
                            )
                        }
                    }
                }

                QrBuilderTab.WIFI -> {
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        OutlinedTextField(
                            value = wifiSsid,
                            onValueChange = { next ->
                                wifiSsid = next
                                emitPayload(formatWifiPayload(next, wifiPassword, wifiSecurity, wifiHidden))
                            },
                            label = { Text("Network Name (SSID)") },
                            placeholder = { Text("MyWiFiNetwork") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                        ) {
                            listOf("WPA", "WEP", "nopass").forEach { sec ->
                                ZeltonCategoryChip(
                                    label = if (sec == "nopass") "Open (No Password)" else sec,
                                    selected = wifiSecurity == sec,
                                    onClick = {
                                        wifiSecurity = sec
                                        emitPayload(formatWifiPayload(wifiSsid, wifiPassword, sec, wifiHidden))
                                    }
                                )
                            }
                        }
                        if (wifiSecurity != "nopass") {
                            OutlinedTextField(
                                value = wifiPassword,
                                onValueChange = { next ->
                                    wifiPassword = next
                                    emitPayload(formatWifiPayload(wifiSsid, next, wifiSecurity, wifiHidden))
                                },
                                label = { Text("Wi-Fi Password") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                                shape = ZeltonTheme.shapes.input,
                                colors = qrTextFieldColors()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Hidden network",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary
                            )
                            Switch(
                                checked = wifiHidden,
                                onCheckedChange = { next ->
                                    wifiHidden = next
                                    emitPayload(formatWifiPayload(wifiSsid, wifiPassword, wifiSecurity, next))
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onPrimaryAccent,
                                    checkedTrackColor = colors.primaryAccent
                                )
                            )
                        }
                    }
                }

                QrBuilderTab.TEXT -> {
                    OutlinedTextField(
                        value = textFieldValue,
                        onValueChange = onTextFieldValueChange,
                        label = { Text("Plain Text or Custom Payload") },
                        placeholder = { Text("Enter any text, JSON, vCard, or URI…") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        shape = ZeltonTheme.shapes.input,
                        colors = qrTextFieldColors()
                    )
                }

                QrBuilderTab.EMAIL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        OutlinedTextField(
                            value = emailTo,
                            onValueChange = { next ->
                                emailTo = next
                                emitPayload(formatEmailPayload(next, emailSubject, emailBody))
                            },
                            label = { Text("Email Address") },
                            placeholder = { Text("hello@example.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                        OutlinedTextField(
                            value = emailSubject,
                            onValueChange = { next ->
                                emailSubject = next
                                emitPayload(formatEmailPayload(emailTo, next, emailBody))
                            },
                            label = { Text("Subject (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                        OutlinedTextField(
                            value = emailBody,
                            onValueChange = { next ->
                                emailBody = next
                                emitPayload(formatEmailPayload(emailTo, emailSubject, next))
                            },
                            label = { Text("Message (optional)") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                    }
                }

                QrBuilderTab.PHONE -> {
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { next ->
                            phoneNumber = next
                            emitPayload(formatPhonePayload(next))
                        },
                        label = { Text("Phone Number") },
                        placeholder = { Text("+1 555 010 9988") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                        shape = ZeltonTheme.shapes.input,
                        colors = qrTextFieldColors()
                    )
                }

                QrBuilderTab.UPI -> {
                    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)) {
                        OutlinedTextField(
                            value = upiVpa,
                            onValueChange = { next ->
                                upiVpa = next
                                emitPayload(formatUpiPayload(next, upiName, upiAmount, upiNote))
                            },
                            label = { Text("UPI ID (VPA)") },
                            placeholder = { Text("merchant@upi") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = ZeltonMonoStyle.copy(color = colors.textPrimary),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                        OutlinedTextField(
                            value = upiName,
                            onValueChange = { next ->
                                upiName = next
                                emitPayload(formatUpiPayload(upiVpa, next, upiAmount, upiNote))
                            },
                            label = { Text("Payee Name (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = ZeltonTheme.shapes.input,
                            colors = qrTextFieldColors()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
                        ) {
                            OutlinedTextField(
                                value = upiAmount,
                                onValueChange = { next ->
                                    upiAmount = next
                                    emitPayload(formatUpiPayload(upiVpa, upiName, next, upiNote))
                                },
                                label = { Text("Amount (INR)") },
                                placeholder = { Text("199.00") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                shape = ZeltonTheme.shapes.input,
                                colors = qrTextFieldColors()
                            )
                            OutlinedTextField(
                                value = upiNote,
                                onValueChange = { next ->
                                    upiNote = next
                                    emitPayload(formatUpiPayload(upiVpa, upiName, upiAmount, next))
                                },
                                label = { Text("Note") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = ZeltonTheme.shapes.input,
                                colors = qrTextFieldColors()
                            )
                        }
                    }
                }
            }

            if (activeTab != QrBuilderTab.TEXT && textFieldValue.text.isNotBlank()) {
                Spacer(Modifier.height(ZeltonSpacing.sm))
                Text(
                    text = "Encoded payload:",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = ZeltonTheme.shapes.input,
                    color = colors.backgroundSecondary,
                    border = BorderStroke(1.dp, colors.borderSubtle)
                ) {
                    Text(
                        text = textFieldValue.text,
                        style = ZeltonMonoStyle.copy(color = colors.textSecondary),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(ZeltonSpacing.sm)
                    )
                }
            }
        }

        // Instant Live ZXing QR Preview Card
        ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live QR Preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                PixelBadge(
                    text = "${currentSize.roundToInt()}×${currentSize.roundToInt()} · ECC ${currentEcc.substringBefore(" ")}"
                )
            }
            Spacer(Modifier.height(ZeltonSpacing.md))

            val (previewBmp, previewErr) = previewState
            when {
                previewErr != null -> {
                    ZeltonErrorBanner(message = previewErr)
                }
                previewBmp != null -> {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = ZeltonTheme.shapes.input,
                            border = BorderStroke(ZeltonSpacing.borderWidth, colors.border),
                            color = Color(parseComposeColorInt(currentBg, AndroidColor.WHITE))
                        ) {
                            Image(
                                bitmap = previewBmp,
                                contentDescription = "Live QR Code Preview",
                                modifier = Modifier
                                    .size(216.dp)
                                    .aspectRatio(1f)
                                    .padding(ZeltonSpacing.sm)
                            )
                        }
                    }
                }
                else -> {
                    Surface(
                        shape = ZeltonTheme.shapes.input,
                        color = colors.backgroundSecondary,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(ZeltonSpacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Enter content above to render live QR code",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Style & Size Controls Card
        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Appearance & Output",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(ZeltonSpacing.md))

            Text(
                text = "Error Correction",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(ZeltonSpacing.xs))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)
            ) {
                eccChoices.forEach { choice ->
                    ZeltonCategoryChip(
                        label = choice,
                        selected = currentEcc == choice,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOptionChanged("eccLevel", choice)
                        }
                    )
                }
            }

            Spacer(Modifier.height(ZeltonSpacing.md))
            Text(
                text = "Foreground Color",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(ZeltonSpacing.xs))
            ColorSwatchRow(
                choices = fgChoices,
                selectedHex = currentFg,
                onSelect = { hex ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOptionChanged("fgColor", hex)
                }
            )

            Spacer(Modifier.height(ZeltonSpacing.md))
            Text(
                text = "Background Color",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(ZeltonSpacing.xs))
            ColorSwatchRow(
                choices = bgChoices,
                selectedHex = currentBg,
                onSelect = { hex ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOptionChanged("bgColor", hex)
                }
            )

            Spacer(Modifier.height(ZeltonSpacing.md))
            ZeltonSlider(
                label = sizeOpt?.label ?: "Size (px)",
                value = currentSize,
                onValueChange = { next ->
                    onOptionChanged("sizePx", next.roundToInt().toString())
                },
                valueRange = (sizeOpt?.min ?: 256f)..(sizeOpt?.max ?: 1024f),
                step = sizeOpt?.step ?: 64f,
                unit = sizeOpt?.unit ?: " px"
            )
        }

        // Export PNG CTA
        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                focusManager.clearFocus()
                keyboard?.hide()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = textFieldValue.text.isNotBlank() && !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.QrCode2,
            modifier = Modifier.fillMaxWidth()
        )

        when (val res = state.result) {
            is ToolExecutionResult.Error -> {
                ZeltonErrorBanner(message = res.message)
            }
            is ToolExecutionResult.FileOutput -> {
                if (res.stats.isNotEmpty()) {
                    StatSummaryStrip(stats = res.stats)
                }
                val file = res.files.firstOrNull()
                if (file != null) {
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BeeMascot(state = BeeState.SUCCESS, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(ZeltonSpacing.xs))
                            Text(
                                text = res.message.ifBlank { "QR PNG ready" },
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(Modifier.height(ZeltonSpacing.md))
                        FileOutputActionRow(
                            file = file,
                            onSave = { onSaveFile(file) },
                            onShare = { onShareFile(file) },
                            onView = { onViewFile(file) }
                        )
                    }
                }
            }
            else -> Unit
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorSwatchRow(
    choices: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    val colors = ZeltonTheme.colors
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
    ) {
        choices.forEach { hex ->
            val selected = selectedHex.equals(hex, ignoreCase = true)
            val swatchColor = Color(parseComposeColorInt(hex, AndroidColor.BLACK))
            Surface(
                onClick = { onSelect(hex) },
                shape = RoundedCornerShape(50),
                color = if (selected) HoneyYellow else colors.surfaceElevated,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) DeepEspresso.copy(alpha = 0.45f) else colors.borderSubtle
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(1.dp, colors.border, CircleShape)
                    )
                    Text(
                        text = hex,
                        style = ZeltonMonoStyle.copy(
                            color = if (selected) DeepEspresso else colors.textPrimary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun qrTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ZeltonTheme.colors.primaryAccent,
    unfocusedBorderColor = ZeltonTheme.colors.border,
    cursorColor = ZeltonTheme.colors.primaryAccent
)

private fun renderPreviewQrBitmap(
    content: String,
    fgHex: String,
    bgHex: String,
    eccLabel: String
): Pair<ImageBitmap?, String?> {
    val eccLevel = when {
        eccLabel.startsWith("L", ignoreCase = true) -> ErrorCorrectionLevel.L
        eccLabel.startsWith("Q", ignoreCase = true) -> ErrorCorrectionLevel.Q
        eccLabel.startsWith("H", ignoreCase = true) -> ErrorCorrectionLevel.H
        else -> ErrorCorrectionLevel.M
    }
    val fgColor = parseComposeColorInt(fgHex, AndroidColor.BLACK)
    val bgColor = parseComposeColorInt(bgHex, AndroidColor.WHITE)
    val size = 320
    val hints = mapOf(
        EncodeHintType.MARGIN to 2,
        EncodeHintType.ERROR_CORRECTION to eccLevel
    )
    return try {
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix.get(x, y)) fgColor else bgColor
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        bmp.asImageBitmap() to null
    } catch (e: Exception) {
        null to (e.message ?: "Unable to encode QR preview")
    }
}

private fun parseComposeColorInt(raw: String, fallback: Int): Int {
    val clean = raw.trim()
    if (clean.isEmpty()) return fallback
    val normalized = if (clean.startsWith("#")) clean else "#$clean"
    return runCatching { AndroidColor.parseColor(normalized) }.getOrDefault(fallback)
}

private fun escapeWifiField(value: String): String {
    val sb = StringBuilder(value.length)
    for (c in value) {
        if (c == '\\' || c == ';' || c == ',' || c == ':') {
            sb.append('\\')
        }
        sb.append(c)
    }
    return sb.toString()
}

private fun formatWifiPayload(
    ssid: String,
    password: String,
    security: String,
    hidden: Boolean
): String {
    val s = escapeWifiField(ssid.trim())
    val p = if (security == "nopass") "" else escapeWifiField(password)
    val h = if (hidden) "true" else "false"
    return "WIFI:T:$security;S:$s;P:$p;H:$h;;"
}

private fun formatEmailPayload(address: String, subject: String, body: String): String {
    val addr = address.trim()
    if (addr.isEmpty()) return ""
    val params = buildList {
        if (subject.isNotBlank()) add("subject=${Uri.encode(subject.trim())}")
        if (body.isNotBlank()) add("body=${Uri.encode(body.trim())}")
    }
    return if (params.isEmpty()) "mailto:$addr" else "mailto:$addr?${params.joinToString("&")}"
}

private fun formatPhonePayload(number: String): String {
    val trimmed = number.trim()
    return if (trimmed.isEmpty()) "" else "tel:$trimmed"
}

private fun formatUpiPayload(
    vpa: String,
    payeeName: String,
    amount: String,
    note: String
): String {
    val cleanVpa = vpa.trim()
    if (cleanVpa.isEmpty()) return ""
    val params = buildList {
        add("pa=${Uri.encode(cleanVpa)}")
        if (payeeName.isNotBlank()) add("pn=${Uri.encode(payeeName.trim())}")
        if (amount.isNotBlank()) add("am=${Uri.encode(amount.trim())}")
        add("cu=INR")
        if (note.isNotBlank()) add("tn=${Uri.encode(note.trim())}")
    }
    return "upi://pay?${params.joinToString("&")}"
}

// ---------------------------------------------------------------------------
// 4. QrBatchReaderStudioPanel
// ---------------------------------------------------------------------------

@Composable
internal fun QrBatchReaderStudioPanel(
    def: ToolDefinition,
    state: ToolScreenState,
    onPickImages: () -> Unit,
    onRemoveFile: (Int) -> Unit,
    onMoveFile: ((Int, Int) -> Unit)? = null,
    onRunNow: () -> Unit,
    onOpenTool: (String) -> Unit = {},
    onShowMessage: (String, Boolean) -> Unit = { _, _ -> }
) {
    val colors = ZeltonTheme.colors
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current

    val pickerItems = state.selectedFiles.mapIndexed { idx, file ->
        val sizeLabel = if (file.sizeBytes >= 0L) SafFileHelper.formatBytes(file.sizeBytes) else "Unknown size"
        ZeltonFileItem(
            id = "${idx}_${file.uriString}",
            displayName = file.displayName,
            metadataText = "${file.mimeType} · $sizeLabel"
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.md)) {
        ZeltonFilePicker(
            title = "QR & Barcode Images (${state.selectedFiles.size})",
            files = pickerItems,
            isMulti = true,
            emptyHint = "Select one or more images containing QR codes or barcodes. All decoding stays offline.",
            onPickFiles = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPickImages()
            },
            onRemoveFile = { idx ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRemoveFile(idx)
            },
            onMoveFile = if (onMoveFile != null) {
                { from, to ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onMoveFile(from, to)
                }
            } else null,
            pickButtonLabel = "Add Images"
        )

        if (state.selectedFiles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ZeltonSpacing.sm)
            ) {
                state.selectedFiles.forEach { file ->
                    AsyncImage(
                        model = Uri.parse(file.uriString),
                        contentDescription = file.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(ZeltonTheme.shapes.input)
                            .background(colors.surfaceCard)
                            .border(1.dp, colors.borderSubtle, ZeltonTheme.shapes.input)
                    )
                }
            }
        }

        ZeltonPrimaryButton(
            text = def.actionLabel,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onRunNow()
            },
            enabled = state.selectedFiles.isNotEmpty() && !state.isRunning,
            isLoading = state.isRunning,
            leadingIcon = Icons.Rounded.QrCodeScanner,
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRunning) {
            ZeltonLoadingState(
                title = "Scanning ${state.selectedFiles.size} image(s)…",
                subtitle = state.progressMessage.ifBlank { "Checking 0° / 90° / 180° / 270° orientations" },
                progress = state.progress,
                modifier = Modifier.fillMaxWidth()
            )
        }

        when (val res = state.result) {
            is ToolExecutionResult.Error -> {
                ZeltonErrorBanner(message = res.message)
            }
            is ToolExecutionResult.TextOutput -> {
                if (res.stats.isNotEmpty()) {
                    StatSummaryStrip(stats = res.stats)
                }
                val batchItems = remember(res.secondaryPreview) {
                    parseBatchQrJson(res.secondaryPreview)
                }
                if (batchItems.isNotEmpty()) {
                    val decodedItems = batchItems.filter { it.success && it.text.isNotEmpty() }
                    if (decodedItems.isNotEmpty()) {
                        ZeltonCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Decoded ${decodedItems.size} of ${batchItems.size} image(s)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                ZeltonTextButton(
                                    text = "Copy All",
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val allText = decodedItems.joinToString("\n\n") { item ->
                                            "[${item.index}] ${item.displayName} (${item.format}):\n${item.text}"
                                        }
                                        clipboard.setText(AnnotatedString(allText))
                                        onShowMessage("Copied ${decodedItems.size} decoded payload(s)", false)
                                    },
                                    leadingIcon = Icons.Rounded.ContentCopy
                                )
                            }
                        }
                    }

                    batchItems.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(ZeltonSpacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${item.index} · ${item.displayName}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (item.success && item.rotationDeg != 0) {
                                    PixelBadge(text = "Rotated ${item.rotationDeg}°")
                                }
                            }
                            if (item.success && item.text.isNotEmpty()) {
                                SmartPayloadActionCard(
                                    rawText = item.text,
                                    formatLabel = item.format.takeIf { it.isNotBlank() },
                                    onOpenTool = onOpenTool,
                                    onShowMessage = onShowMessage
                                )
                            } else {
                                ZeltonErrorBanner(
                                    message = item.error.ifBlank { "No QR code or barcode found in ${item.displayName}" }
                                )
                            }
                        }
                    }
                } else {
                    ZeltonCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        MonospacePayloadBox(text = res.text)
                    }
                }
            }
            else -> Unit
        }
    }
}

private fun parseBatchQrJson(raw: String?): List<BatchQrDecodedItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    BatchQrDecodedItem(
                        index = obj.optInt("index", i + 1),
                        uri = obj.optString("uri", ""),
                        displayName = obj.optString("displayName", "Image ${i + 1}"),
                        success = obj.optBoolean("success", false),
                        format = obj.optString("format", ""),
                        text = obj.optString("text", ""),
                        rotationDeg = obj.optInt("rotationDeg", 0),
                        error = obj.optString("error", "")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

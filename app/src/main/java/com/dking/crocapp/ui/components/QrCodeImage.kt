package com.dking.crocapp.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Share
import com.dking.crocapp.croc.StoreShareParser
import com.dking.crocapp.util.QrCodeParser
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.dking.crocapp.R
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.tvFocusOutline
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

@Composable
fun QrCodeImage(
    data: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    padding: Dp = 12.dp,
    expandable: Boolean = true,
    showExpandHint: Boolean = true
) {
    var showExpandedDialog by remember { mutableStateOf(false) }

    // Always use black-on-white for scannable QR codes regardless of theme.
    // The outer container uses a white background to provide the quiet zone.
    val foregroundColor = android.graphics.Color.BLACK
    val backgroundColor = android.graphics.Color.WHITE

    val bitmap = remember(data) {
        if (data.isNotBlank()) {
            generateQrCodeBitmap(data, 512, foregroundColor, backgroundColor)
        } else null
    }

    if (bitmap != null) {
        val isClickable = expandable && data.isNotBlank()

        Box(
            modifier = modifier
                .then(
                    if (isClickable) {
                        Modifier
                            .tvFocusOutline(shape = RoundedCornerShape(16.dp), focusedScale = 1.04f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = stringResource(R.string.qr_code_tap_to_expand)
                            ) {
                                showExpandedDialog = true
                            }
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                    }
                )
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = stringResource(R.string.qr_code_tap_to_expand),
                modifier = Modifier.size(size)
            )

            if (isClickable && showExpandHint && size >= 70.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (showExpandedDialog) {
            QrCodeExpandedDialog(
                data = data,
                onDismiss = { showExpandedDialog = false }
            )
        }
    }
}

@Composable
fun QrCodeExpandedDialog(
    data: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val isTv = rememberIsTvDevice()

    val isStoreData = remember(data) { StoreShareParser.isStoredShare(data) }
    val trimmedData = remember(data) { data.trim() }
    val isStoreUrl = remember(isStoreData, trimmedData) {
        isStoreData && (trimmedData.startsWith("http://", ignoreCase = true) ||
            trimmedData.startsWith("https://", ignoreCase = true))
    }
    val codePhrase = remember(data, isStoreData) {
        if (isStoreData) trimmedData else QrCodeParser.parseCode(data)
    }
    val qrPayload = remember(codePhrase, isStoreData) {
        if (isStoreData) trimmedData else QrCodeParser.receiveDeepLink(codePhrase)
    }
    val dialogTitle = when {
        isStoreUrl -> stringResource(R.string.store_browser_link_qr_title)
        isStoreData -> stringResource(R.string.store_cli_token_qr_title)
        else -> stringResource(R.string.qr_code_title)
    }
    val copyToastRes = when {
        isStoreUrl -> R.string.qr_url_copied
        isStoreData -> R.string.store_token_copied
        else -> R.string.qr_code_copied
    }

    val expandedBitmap = remember(qrPayload) {
        generateQrCodeBitmap(
            qrPayload,
            if (isTv) 768 else 1024,
            android.graphics.Color.BLACK,
            android.graphics.Color.WHITE
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isTv) Modifier.fillMaxWidth(0.84f).widthIn(max = 720.dp)
                    else Modifier.fillMaxWidth(0.92f).widthIn(max = 420.dp)
                )
                .wrapContentHeight()
                .padding(16.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp
        ) {
            val detailsBlock: @Composable (Modifier) -> Unit = { blockModifier ->
                Column(
                    modifier = blockModifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dialogTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Code phrase display card with embedded copy button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = codePhrase,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isStoreData) 13.sp else 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = if (isStoreData) TextAlign.Start else TextAlign.Center,
                                maxLines = if (isStoreData) 3 else Int.MAX_VALUE,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(codePhrase))
                                    Toast.makeText(
                                        context,
                                        context.getString(copyToastRes),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.action_copy),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Subtitle hint
                    Text(
                        text = stringResource(R.string.qr_code_expanded_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )

                    // Action buttons: Share/Copy URL & Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isStoreData) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, qrPayload)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, null))
                                    }
                                } else {
                                    clipboardManager.setText(AnnotatedString(qrPayload))
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.qr_url_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusOutline(shape = RoundedCornerShape(12.dp)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isStoreData) Icons.Rounded.Share else Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(if (isStoreData) R.string.action_share else R.string.action_copy_url),
                                maxLines = 1,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusOutline(shape = RoundedCornerShape(12.dp)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_close),
                                maxLines = 1,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            if (isTv) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expandedBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(230.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = expandedBitmap.asImageBitmap(),
                                contentDescription = "Expanded QR Code for $codePhrase",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    detailsBlock(Modifier.weight(1f))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dialogTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // High-res QR Code container
                    if (expandedBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(Color.White)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = expandedBitmap.asImageBitmap(),
                                contentDescription = "Expanded QR Code for $codePhrase",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Code phrase display card with embedded copy button
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = codePhrase,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (isStoreData) 13.sp else 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = if (isStoreData) TextAlign.Start else TextAlign.Center,
                                maxLines = if (isStoreData) 3 else Int.MAX_VALUE,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(codePhrase))
                                    Toast.makeText(
                                        context,
                                        context.getString(copyToastRes),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.action_copy),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Subtitle hint
                    Text(
                        text = stringResource(R.string.qr_code_expanded_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )

                    // Action buttons: Share/Copy URL & Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isStoreData) {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, qrPayload)
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(shareIntent, null))
                                    }
                                } else {
                                    clipboardManager.setText(AnnotatedString(qrPayload))
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.qr_url_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusOutline(shape = RoundedCornerShape(12.dp)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isStoreData) Icons.Rounded.Share else Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(if (isStoreData) R.string.action_share else R.string.action_copy_url),
                                maxLines = 1,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Button(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusOutline(shape = RoundedCornerShape(12.dp)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.action_close),
                                maxLines = 1,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

fun generateQrCodeBitmap(
    text: String,
    size: Int,
    foregroundColor: Int,
    backgroundColor: Int
): Bitmap? {
    return try {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) foregroundColor else backgroundColor)
            }
        }
        bitmap
    } catch (e: Exception) {
        null
    }
}

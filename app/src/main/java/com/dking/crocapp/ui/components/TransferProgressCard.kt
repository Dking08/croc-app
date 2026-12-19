package com.dking.crocapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocEngine
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.ui.util.tvFocusOutline

@Composable
fun TransferProgressCard(
    state: CrocTransferState,
    isSending: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryLegacy: (() -> Unit)? = null,
    onSwitchToLegacy: (() -> Unit)? = null,
    activeEngine: CrocEngine = CrocEngine.CURRENT
) {
    val isLegacy = activeEngine == CrocEngine.LEGACY
    val accentColor = when (state) {
        is CrocTransferState.Error -> MaterialTheme.colorScheme.error
        is CrocTransferState.LegacyFallbackAvailable -> MaterialTheme.colorScheme.tertiary
        is CrocTransferState.Cancelled -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> if (isSending) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    }
    val accentContainer = when (state) {
        is CrocTransferState.Error -> MaterialTheme.colorScheme.errorContainer
        is CrocTransferState.LegacyFallbackAvailable -> MaterialTheme.colorScheme.tertiaryContainer
        is CrocTransferState.Cancelled -> MaterialTheme.colorScheme.surfaceContainerHighest
        else -> if (isSending) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
    }
    val directionLabel = if (isSending) stringResource(R.string.nav_send) else stringResource(R.string.nav_receive)
    val statusBadge = when (state) {
        is CrocTransferState.Preparing -> "Preparing"
        is CrocTransferState.WaitingForPeer -> if (isSending) "Ready" else "Listening"
        is CrocTransferState.Transferring -> if (isSending) "Sending" else "Receiving"
        is CrocTransferState.Completed -> "Complete"
        is CrocTransferState.Error -> "Failed"
        is CrocTransferState.Cancelled -> "Cancelled"
        is CrocTransferState.LegacyFallbackAvailable -> "Legacy"
        else -> ""
    }
    val peerIp = (state as? CrocTransferState.Transferring)?.peerIp
        ?: (state as? CrocTransferState.Completed)?.peerIp

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TransferStatusStrip(
                label = "$directionLabel • $statusBadge",
                accentColor = accentColor,
                accentContainer = accentContainer,
                trailingText = peerIp,
                showLegacyBadge = isLegacy && state !is CrocTransferState.LegacyFallbackAvailable
            )

            when (state) {
                is CrocTransferState.Preparing -> {
                    Text(
                        text = if (isSending) stringResource(R.string.transfer_preparing_upload)
                        else stringResource(R.string.transfer_preparing_download),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    WavyLinearProgressIndicator(
                        progress = null,
                        color = accentColor,
                        strokeWidth = 3.5.dp,
                        amplitude = 2.5.dp
                    )
                }

                is CrocTransferState.WaitingForPeer -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isSending) stringResource(R.string.transfer_waiting_peer)
                            else stringResource(R.string.transfer_connecting),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isSending) stringResource(R.string.transfer_share_code_hint)
                            else stringResource(R.string.transfer_verifying_code),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    WavyLinearProgressIndicator(
                        progress = null,
                        color = accentColor,
                        strokeWidth = 3.5.dp,
                        amplitude = 2.5.dp
                    )
                    CancelOutlineButton(onCancel = onCancel)
                }

                is CrocTransferState.Transferring -> {
                    val animatedProgress by animateFloatAsState(
                        targetValue = state.progress,
                        animationSpec = tween(300),
                        label = "progress"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = state.fileName.ifBlank {
                                    if (isSending) stringResource(R.string.transfer_uploading)
                                    else stringResource(R.string.transfer_downloading)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.totalFiles > 1) {
                                    "File ${state.currentFile} of ${state.totalFiles}"
                                } else {
                                    if (isSending) stringResource(R.string.transfer_uploading)
                                    else stringResource(R.string.transfer_downloading)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "${state.progressPercent}%",
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    }

                    WavyLinearProgressIndicator(
                        progress = animatedProgress,
                        color = accentColor,
                        strokeWidth = 4.dp,
                        amplitude = 3.dp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TelemetryCell(
                            label = "Transferred",
                            value = "${formatBytes(state.bytesTransferred)} / ${formatBytes(state.totalBytes)}",
                            modifier = Modifier.weight(1.25f)
                        )
                        TelemetryCell(
                            label = "Speed",
                            value = if (state.speedBytesPerSec > 0L) "${formatBytes(state.speedBytesPerSec)}/s" else "Connecting",
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryCell(
                            label = "ETA",
                            value = formatTransferEta(state.etaSeconds),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    CancelOutlineButton(onCancel = onCancel)
                }

                is CrocTransferState.Completed -> {
                    val count = state.fileCount
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(accentContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isSending) stringResource(R.string.transfer_upload_complete)
                                else stringResource(R.string.transfer_download_complete),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$count file${if (count != 1) "s" else ""} • ${formatBytes(state.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                is CrocTransferState.LegacyFallbackAvailable -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(R.string.transfer_legacy_fallback_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isSending) stringResource(R.string.transfer_legacy_fallback_send_desc)
                            else stringResource(R.string.transfer_legacy_fallback_receive_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!isSending || onRetryLegacy != null) {
                            Button(
                                onClick = {
                                    if (isSending) onRetryLegacy?.invoke()
                                    else (onSwitchToLegacy ?: onRetryLegacy)?.invoke()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .tvFocusOutline(shape = CircleShape),
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isSending) R.string.action_send_legacy
                                        else R.string.action_switch_legacy_receive
                                    ),
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        CancelOutlineButton(
                            onCancel = onCancel,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is CrocTransferState.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.transfer_failed),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                is CrocTransferState.Cancelled -> {
                    Text(
                        text = stringResource(R.string.transfer_cancelled),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                else -> {}
            }
        }
    }
}

@Composable
private fun TransferStatusStrip(
    label: String,
    accentColor: Color,
    accentContainer: Color,
    trailingText: String? = null,
    showLegacyBadge: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = accentContainer
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        if (!trailingText.isNullOrBlank()) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
        if (showLegacyBadge) {
            EngineBadge(engine = CrocEngine.LEGACY)
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CancelOutlineButton(
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onCancel,
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp)
            .tvFocusOutline(shape = CircleShape),
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Text(
            text = stringResource(R.string.action_cancel),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun formatTransferEta(seconds: Int): String {
    if (seconds <= 0) return "--"
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins >= 60) {
        val hrs = mins / 60
        val remMins = mins % 60
        "%dh %02dm".format(hrs, remMins)
    } else {
        "%d:%02d".format(mins, secs)
    }
}

fun formatBytes(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024 * 1024 * 1024 -> "%.1f MB".format(bytes / (1024.0 * 1024))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024 * 1024))
    }
}

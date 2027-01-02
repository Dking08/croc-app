package com.dking.crocapp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.delay
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocEngine
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.croc.StoreStage
import com.dking.crocapp.ui.util.tvFocusOutline
import com.dking.crocapp.util.QrCodeParser

@Composable
fun TransferProgressCard(
    state: CrocTransferState,
    isSending: Boolean,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryLegacy: (() -> Unit)? = null,
    onSwitchToLegacy: (() -> Unit)? = null,
    activeEngine: CrocEngine = CrocEngine.CURRENT,
    codePhrase: String = "",
    fileSummary: String = "",
    onCopyCode: ((String) -> Unit)? = null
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
        is CrocTransferState.StoreProgress -> "Store"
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
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (state is CrocTransferState.Completed) {
                    Modifier.completionSheen(accentColor = accentColor)
                } else {
                    Modifier
                }
            ),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier
                .padding(18.dp)
                .animateContentSize(
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state is CrocTransferState.StoreProgress) {
                Text(
                    text = "$directionLabel • $statusBadge",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                TransferStatusStrip(
                    label = "$directionLabel • $statusBadge",
                    accentColor = accentColor,
                    accentContainer = accentContainer,
                    trailingText = peerIp,
                    showLegacyBadge = isLegacy && state !is CrocTransferState.LegacyFallbackAvailable
                )
            }

            AnimatedContent(
                targetState = state,
                contentKey = { it::class },
                transitionSpec = {
                    ((fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        expandVertically(tween(260, easing = FastOutSlowInEasing))) togetherWith
                        (fadeOut(tween(150)) + shrinkVertically(tween(180))))
                        .using(SizeTransform(clip = false))
                },
                label = "transferCardBody"
            ) { currentState ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (currentState) {
                        is CrocTransferState.Preparing -> {
                            Text(
                                text = if (isSending) stringResource(R.string.transfer_preparing_upload)
                                else stringResource(R.string.transfer_preparing_download),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (fileSummary.isNotBlank()) {
                                Text(
                                    text = fileSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            WavyLinearProgressIndicator(
                                progress = null,
                                color = accentColor,
                                strokeWidth = 3.5.dp,
                                amplitude = 2.5.dp
                            )
                        }

                        is CrocTransferState.StoreProgress -> {
                            val activeStepIndex = when (currentState.stage) {
                                StoreStage.PREPARING,
                                StoreStage.HASHING,
                                StoreStage.RESERVING,
                                StoreStage.UPLOADING_MANIFEST,
                                StoreStage.CONNECTING -> 0
                                StoreStage.UPLOADING,
                                StoreStage.DOWNLOADING -> 1
                                StoreStage.FINALIZING,
                                StoreStage.VERIFYING -> 2
                            }
                            val stepLabels = if (currentState.isSending) {
                                listOf(
                                    stringResource(R.string.store_step_encrypt),
                                    stringResource(R.string.store_step_upload),
                                    stringResource(R.string.store_step_finalize)
                                )
                            } else {
                                listOf(
                                    stringResource(R.string.store_step_connect),
                                    stringResource(R.string.store_step_download),
                                    stringResource(R.string.store_step_verify)
                                )
                            }
                            val stageTitle = when (currentState.stage) {
                                StoreStage.PREPARING -> stringResource(R.string.store_stage_preparing)
                                StoreStage.HASHING -> stringResource(R.string.store_stage_hashing)
                                StoreStage.RESERVING -> stringResource(R.string.store_stage_reserving)
                                StoreStage.UPLOADING_MANIFEST -> stringResource(R.string.store_stage_manifest)
                                StoreStage.UPLOADING -> stringResource(R.string.store_stage_uploading)
                                StoreStage.FINALIZING -> stringResource(R.string.store_stage_finalizing)
                                StoreStage.CONNECTING -> stringResource(R.string.store_stage_connecting)
                                StoreStage.DOWNLOADING -> stringResource(R.string.store_stage_downloading)
                                StoreStage.VERIFYING -> stringResource(R.string.store_stage_verifying)
                            }
                            val stageSubtitle = when {
                                currentState.stage == StoreStage.FINALIZING ->
                                    stringResource(R.string.store_stage_finalizing_sub)
                                currentState.fileName.isNotBlank() -> currentState.fileName
                                currentState.detail.isNotBlank() -> currentState.detail
                                else -> fileSummary
                            }

                            StoreStageStepper(
                                labels = stepLabels,
                                activeStepIndex = activeStepIndex,
                                accentColor = accentColor,
                                accentContainer = accentContainer
                            )

                            if (currentState.hasDeterminateProgress) {
                                val animatedProgress by animateFloatAsState(
                                    targetValue = currentState.progress,
                                    animationSpec = tween(300),
                                    label = "storeProgress"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ExpressiveCircularProgressGauge(
                                        progress = animatedProgress,
                                        size = 144.dp,
                                        color = accentColor,
                                        trackColor = accentContainer.copy(alpha = 0.55f),
                                        strokeWidth = 7.dp,
                                        waveAmplitude = 3.dp,
                                        waveCount = 12
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${currentState.progressPercent}%",
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = accentColor
                                            )
                                            Text(
                                                text = if (currentState.speedBytesPerSec > 0L) {
                                                    "${formatBytes(currentState.speedBytesPerSec)}/s"
                                                } else {
                                                    stageTitle
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = stageTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (stageSubtitle.isNotBlank()) {
                                        Text(
                                            text = stageSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TelemetryCell(
                                        label = "Transferred",
                                        value = "${formatBytes(currentState.bytesTransferred)} / ${formatBytes(currentState.totalBytes)}",
                                        modifier = Modifier.weight(1.25f)
                                    )
                                    TelemetryCell(
                                        label = "Speed",
                                        value = if (currentState.speedBytesPerSec > 0L) "${formatBytes(currentState.speedBytesPerSec)}/s" else "--",
                                        modifier = Modifier.weight(1f)
                                    )
                                    TelemetryCell(
                                        label = "ETA",
                                        value = formatTransferEta(currentState.etaSeconds),
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = stageTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (stageSubtitle.isNotBlank()) {
                                        Text(
                                            text = stageSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (fileSummary.isNotBlank() && stageSubtitle != fileSummary) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            text = fileSummary,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                WavyLinearProgressIndicator(
                                    progress = null,
                                    color = accentColor,
                                    strokeWidth = 3.5.dp,
                                    amplitude = 2.5.dp
                                )
                            }

                            var isSlowUpload by remember { mutableStateOf(false) }
                            LaunchedEffect(currentState.stage, currentState.bytesTransferred, currentState.isSending) {
                                isSlowUpload = false
                                if (currentState.isSending) {
                                    delay(20_000L)
                                    isSlowUpload = true
                                }
                            }
                            AnimatedVisibility(
                                visible = isSlowUpload,
                                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(180)) + fadeOut(tween(130))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = stringResource(R.string.store_upload_slow_notice),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            CancelOutlineButton(onCancel = onCancel)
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
                            if (isSending && codePhrase.isNotBlank()) {
                                if (fileSummary.isNotBlank()) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.surfaceContainer
                                    ) {
                                        Text(
                                            text = fileSummary,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    QrCodeImage(
                                        data = QrCodeParser.receiveDeepLink(codePhrase),
                                        size = 148.dp
                                    )
                                }
                                Surface(
                                    onClick = { onCopyCode?.invoke(codePhrase) },
                                    enabled = onCopyCode != null,
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .tvFocusOutline(shape = MaterialTheme.shapes.medium)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.send_secret_code),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = codePhrase,
                                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (onCopyCode != null) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = stringResource(R.string.send_copy_code),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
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
                                targetValue = currentState.progress,
                                animationSpec = tween(300),
                                label = "progress"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                ExpressiveCircularProgressGauge(
                                    progress = animatedProgress,
                                    size = 144.dp,
                                    color = accentColor,
                                    trackColor = accentContainer.copy(alpha = 0.55f),
                                    strokeWidth = 7.dp,
                                    waveAmplitude = 3.dp,
                                    waveCount = 12
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "${currentState.progressPercent}%",
                                            style = MaterialTheme.typography.headlineMedium.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = accentColor
                                        )
                                        Text(
                                            text = if (currentState.speedBytesPerSec > 0L) {
                                                "${formatBytes(currentState.speedBytesPerSec)}/s"
                                            } else {
                                                "Connecting"
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = currentState.fileName.ifBlank {
                                        if (isSending) stringResource(R.string.transfer_uploading)
                                        else stringResource(R.string.transfer_downloading)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (currentState.totalFiles > 1) {
                                        "File ${currentState.currentFile} of ${currentState.totalFiles}"
                                    } else {
                                        if (isSending) stringResource(R.string.transfer_uploading)
                                        else stringResource(R.string.transfer_downloading)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TelemetryCell(
                                    label = "Transferred",
                                    value = "${formatBytes(currentState.bytesTransferred)} / ${formatBytes(currentState.totalBytes)}",
                                    modifier = Modifier.weight(1.25f)
                                )
                                TelemetryCell(
                                    label = "Speed",
                                    value = if (currentState.speedBytesPerSec > 0L) "${formatBytes(currentState.speedBytesPerSec)}/s" else "Connecting",
                                    modifier = Modifier.weight(1f)
                                )
                                TelemetryCell(
                                    label = "ETA",
                                    value = formatTransferEta(currentState.etaSeconds),
                                    modifier = Modifier.weight(0.7f)
                                )
                            }

                            CancelOutlineButton(onCancel = onCancel)
                        }

                        is CrocTransferState.Completed -> {
                            val count = currentState.fileCount
                            val checkColor = if (isSending) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onTertiary
                            }
                            if (isSending) {
                                // Balanced centered completion stage for SendScreen so Dismiss
                                // sits in comfortable thumb reach while keeping sent files visible below
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CompletedCheckBadge(
                                        accentColor = accentColor,
                                        accentContainer = accentContainer,
                                        badgeSize = 68.dp,
                                        checkColor = checkColor
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.transfer_upload_complete),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center
                                        )
                                        if (fileSummary.isNotBlank()) {
                                            Text(
                                                text = fileSummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        TelemetryCell(
                                            label = "Files",
                                            value = "$count ${if (count == 1) "file" else "files"}",
                                            modifier = Modifier.weight(1f)
                                        )
                                        TelemetryCell(
                                            label = "Transferred",
                                            value = formatBytes(currentState.totalBytes),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    CompletedCheckBadge(
                                        accentColor = accentColor,
                                        accentContainer = accentContainer,
                                        badgeSize = 48.dp,
                                        checkColor = checkColor
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.transfer_download_complete),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "$count file${if (count != 1) "s" else ""} • ${formatBytes(currentState.totalBytes)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
                                    text = currentState.message,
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
    }
}

@Composable
private fun StoreStageStepper(
    labels: List<String>,
    activeStepIndex: Int,
    accentColor: Color,
    accentContainer: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val isCompleted = index < activeStepIndex
            val isActive = index == activeStepIndex
            val chipBg = when {
                isActive -> accentContainer
                isCompleted -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
            val chipFg = when {
                isActive -> accentColor
                isCompleted -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                color = chipBg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = when {
                            isCompleted -> Icons.Rounded.CheckCircle
                            isActive -> Icons.Rounded.Schedule
                            else -> Icons.Rounded.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = chipFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isActive || isCompleted) FontWeight.Bold else FontWeight.Medium,
                        color = chipFg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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

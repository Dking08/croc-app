package com.dking.crocapp.ui.quick

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import com.dking.crocapp.ui.util.rememberHasCamera
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.safeLaunchPicker
import com.dking.crocapp.ui.util.tvDpadScrollable
import com.dking.crocapp.ui.util.tvFocusOutline
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import com.dking.crocapp.croc.CrocEngine
import com.dking.crocapp.ui.components.CompletedCheckBadge
import com.dking.crocapp.ui.components.EngineBadge
import com.dking.crocapp.ui.components.ReceiveCodeInputDialog
import com.dking.crocapp.ui.components.completionSheen
import com.dking.crocapp.ui.components.iconForFileName
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dking.crocapp.ui.components.CrocVerificationDialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.croc.StoreStage
import com.dking.crocapp.ui.components.ExpressiveCircularProgressGauge
import com.dking.crocapp.ui.components.LocalFilePickerDialog
import com.dking.crocapp.ui.components.LocalPickerMode
import com.dking.crocapp.ui.components.QrCodeImage
import com.dking.crocapp.ui.components.WavyLinearProgressIndicator
import com.dking.crocapp.util.QrCodeParser
import com.dking.crocapp.ui.components.formatBytes
import com.dking.crocapp.ui.receive.ReceivedFile
import com.dking.crocapp.ui.receive.openReceivedFile
import com.dking.crocapp.ui.receive.shareReceivedFile
import com.dking.crocapp.ui.util.hasRealDocumentPicker
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickScreen(
    viewModel: QuickViewModel = viewModel(),
    onOpenScanner: (onCodeScanned: (String) -> Unit) -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToGuide: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CrocVerificationDialog(viewModel.verificationPrompt, viewModel::answerVerification)
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var showReceiveCodeDialog by remember { mutableStateOf(false) }
    var showLocalFilePicker by remember { mutableStateOf(false) }

    val isTransferActive = uiState.transferState is CrocTransferState.Preparing ||
        uiState.transferState is CrocTransferState.WaitingForPeer ||
        uiState.transferState is CrocTransferState.StoreProgress ||
        uiState.transferState is CrocTransferState.Transferring
    val isTransferFinished = uiState.transferState is CrocTransferState.Completed ||
        uiState.transferState is CrocTransferState.Error ||
        uiState.transferState is CrocTransferState.Cancelled
    val isLegacyFallback = uiState.transferState is CrocTransferState.LegacyFallbackAvailable
    val showTransferSection = isTransferActive || isTransferFinished || isLegacyFallback
    val showActionButtons = !isTransferActive && !isTransferFinished && !isLegacyFallback

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.sendFiles(uris)
        }
    }

    val isTv = rememberIsTvDevice()
    val hasCamera = rememberHasCamera()
    val primaryFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isTv, showActionButtons) {
        if (isTv && showActionButtons) {
            runCatching { primaryFocusRequester.requestFocus() }
        }
    }

    if (showReceiveCodeDialog) {
        ReceiveCodeInputDialog(
            onDismissRequest = { showReceiveCodeDialog = false },
            onConfirm = { code, saveAsDefault ->
                showReceiveCodeDialog = false
                viewModel.startReceiveWithCode(code, saveAsDefault = saveAsDefault)
            }
        )
    }

    if (showLocalFilePicker) {
        LocalFilePickerDialog(
            mode = LocalPickerMode.FILES,
            onDismissRequest = { showLocalFilePicker = false },
            onFilesSelected = { uris ->
                showLocalFilePicker = false
                if (uris.isNotEmpty()) {
                    viewModel.sendFiles(uris)
                }
            }
        )
    }

    val onSendClick: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (uiState.quickSendCode.isBlank()) {
            val code = viewModel.ensureQuickSendCode()
            Toast.makeText(
                context,
                context.getString(R.string.quick_code_auto_set_toast, code),
                Toast.LENGTH_LONG
            ).show()
        }
        if (hasRealDocumentPicker(context, isTree = false)) {
            safeLaunchPicker(context) {
                filePickerLauncher.launch(arrayOf("*/*"))
            }
        } else {
            showLocalFilePicker = true
        }
    }
    val onClipboardSendClick: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val text = clipboardManager.getText()?.text ?: ""
        if (text.isBlank()) {
            Toast.makeText(context, R.string.quick_clipboard_empty_toast, Toast.LENGTH_SHORT).show()
        } else {
            if (uiState.quickSendCode.isBlank()) {
                val code = viewModel.ensureQuickSendCode()
                Toast.makeText(
                    context,
                    context.getString(R.string.quick_code_auto_set_toast, code),
                    Toast.LENGTH_LONG
                ).show()
            }
            viewModel.sendClipboardText(text)
        }
    }
    val onReceiveClick: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (uiState.quickReceiveCode.isBlank()) {
            showReceiveCodeDialog = true
        } else {
            viewModel.startReceive()
        }
    }
    val onQrReceiveClick: () -> Unit = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (hasCamera) {
            onOpenScanner { code ->
                viewModel.startReceiveFromQr(code)
            }
        } else {
            Toast.makeText(context, R.string.camera_unavailable_toast, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.croc_icon),
                            contentDescription = "croc-app icon",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                        )
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToGuide,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = stringResource(R.string.guide_title))
                    }
                    IconButton(
                        onClick = onNavigateToSettings,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.nav_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        if (isTv && showActionButtons) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    QuickBrandHeader(isTv = true)
                    if (uiState.savedCodePhrases.isNotEmpty()) {
                        QuickSavedCodesTvButton(
                            savedCodes = uiState.savedCodePhrases,
                            onSelectCode = { code -> viewModel.startReceiveWithCode(code) }
                        )
                    }
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    QuickActionButtons(
                        enabled = true,
                        savedCodes = uiState.savedCodePhrases,
                        showQrReceive = hasCamera,
                        primaryFocusRequester = primaryFocusRequester,
                        onSendTap = onSendClick,
                        onClipboardSendTap = onClipboardSendClick,
                        onReceiveTap = onReceiveClick,
                        onQrReceiveTap = onQrReceiveClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            AnimatedContent(
                targetState = showTransferSection,
                transitionSpec = {
                    if (targetState) {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            slideInVertically(
                                initialOffsetY = { it / 14 },
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                            ) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                            (fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                scaleOut(targetScale = 0.97f, animationSpec = tween(170)))
                    } else {
                        (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                            (fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                slideOutVertically(targetOffsetY = { it / 16 }, animationSpec = tween(180)))
                    }
                },
                label = "quickModeTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) { isTransferVisible ->
                if (isTransferVisible) {
                    TransferStatusSection(
                        state = uiState.transferState,
                        activeEngine = uiState.activeEngine,
                        lastAction = uiState.lastAction,
                        activeCode = uiState.activeCode,
                        sharePreview = uiState.sharePreview,
                        receivedText = uiState.receivedText,
                        receivedFiles = uiState.receivedFiles,
                        receiveLocationLabel = uiState.receiveLocationLabel,
                        isTv = isTv,
                        onCancel = { viewModel.cancelTransfer() },
                        onRetryLegacy = { viewModel.retryWithLegacy() },
                        onRetrySend = { viewModel.retrySend() },
                        onSwitchToLegacy = { viewModel.switchToLegacyForNextReceive() },
                        onDismiss = { viewModel.dismissResult() },
                        onCopyText = { text ->
                            clipboardManager.setText(AnnotatedString(text))
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    var showSavedCodesDock by remember { mutableStateOf(false) }
                    var hoveredSavedCode by remember { mutableStateOf<String?>(null) }
                    val savedCodeBounds = remember { mutableStateMapOf<String, Rect>() }

                    BackHandler(enabled = showSavedCodesDock) {
                        showSavedCodesDock = false
                        hoveredSavedCode = null
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 24.dp, vertical = 4.dp)
                                .padding(bottom = 264.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            QuickBrandHeader(isTv = isTv)
                        }

                        if (showSavedCodesDock) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        showSavedCodesDock = false
                                        hoveredSavedCode = null
                                    }
                            )
                        }

                        QuickSavedCodesDock(
                            visible = showSavedCodesDock && uiState.savedCodePhrases.isNotEmpty(),
                            savedCodes = uiState.savedCodePhrases,
                            hoveredCode = hoveredSavedCode,
                            onItemPositioned = { code, bounds -> savedCodeBounds[code] = bounds },
                            onSelectCode = { code ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showSavedCodesDock = false
                                hoveredSavedCode = null
                                viewModel.startReceiveWithCode(code)
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 264.dp)
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QuickActionButtons(
                                enabled = true,
                                savedCodes = uiState.savedCodePhrases,
                                showQrReceive = hasCamera,
                                primaryFocusRequester = if (isTv) primaryFocusRequester else null,
                                onSendTap = onSendClick,
                                onClipboardSendTap = onClipboardSendClick,
                                onReceiveTap = onReceiveClick,
                                onOpenSavedCodesDock = {
                                    hoveredSavedCode = null
                                    showSavedCodesDock = true
                                },
                                onSlideUpdate = { rootPos ->
                                    val hit = savedCodeBounds.entries.firstOrNull { it.value.contains(rootPos) }?.key
                                    if (hit != hoveredSavedCode) {
                                        hoveredSavedCode = hit
                                        if (hit != null) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                },
                                onSlideRelease = { rootPos ->
                                    val hit = savedCodeBounds.entries.firstOrNull { it.value.contains(rootPos) }?.key
                                        ?: hoveredSavedCode
                                    hoveredSavedCode = null
                                    if (hit != null) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showSavedCodesDock = false
                                        viewModel.startReceiveWithCode(hit)
                                    }
                                },
                                onQrReceiveTap = onQrReceiveClick,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickSavedCodesTvButton(
    savedCodes: List<String>,
    onSelectCode: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        FilledTonalButton(
            onClick = { expanded = true },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.quick_saved_codes))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            savedCodes.take(10).forEach { code ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = code,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectCode(code)
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
                )
            }
        }
    }
}

@Composable
private fun QuickBrandHeader(
    isTv: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.quick_hero_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.quick_send_files_label),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (isTv) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.quick_tv_hint),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun TransferStatusSection(
    state: CrocTransferState,
    activeEngine: CrocEngine,
    lastAction: String,
    activeCode: String,
    sharePreview: List<QuickSharePreview>,
    receivedText: String?,
    receivedFiles: List<ReceivedFile>,
    receiveLocationLabel: String = "Downloads/croc-received",
    isTv: Boolean = false,
    onCancel: () -> Unit,
    onRetryLegacy: (() -> Unit)? = null,
    onRetrySend: (() -> Unit)? = null,
    onSwitchToLegacy: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isSending = lastAction == "send" || lastAction == "clipboard"
    val isLegacy = activeEngine == CrocEngine.LEGACY
    val isError = state is CrocTransferState.Error
    val isCompleted = state is CrocTransferState.Completed
    val isCancelled = state is CrocTransferState.Cancelled
    val isTransferring = state is CrocTransferState.Transferring ||
        (state is CrocTransferState.StoreProgress && state.hasDeterminateProgress)
    val isWaitingOrPrep = state is CrocTransferState.Preparing ||
        state is CrocTransferState.WaitingForPeer ||
        (state is CrocTransferState.StoreProgress && !state.hasDeterminateProgress)
    val isFinished = isCompleted || isError || state is CrocTransferState.LegacyFallbackAvailable || isCancelled

    val isExcludedFromRetry = if (state is CrocTransferState.Error && isSending && onRetrySend != null) {
        state.message.contains("rate limit", ignoreCase = true) ||
            state.message.contains("relay admission", ignoreCase = true) ||
            state.message.contains("wait a minute", ignoreCase = true) ||
            (state.message.contains("relay", ignoreCase = true) && state.message.contains("time", ignoreCase = true)) ||
            state.message.contains("timeout", ignoreCase = true) ||
            state.message.contains("timed out", ignoreCase = true)
    } else true

    val showRetrySend = state is CrocTransferState.Error && isSending && onRetrySend != null && !isExcludedFromRetry
    val showLegacyButton = state is CrocTransferState.LegacyFallbackAvailable &&
        (!isSending || onRetryLegacy != null)

    val (accentColor, accentContainer) = when {
        isError -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        isCancelled -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHighest
        isSending -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.tertiary to MaterialTheme.colorScheme.tertiaryContainer
    }

    val statusBadge = when (state) {
        is CrocTransferState.Preparing -> "Preparing"
        is CrocTransferState.WaitingForPeer -> if (isSending) "Ready" else "Listening"
        is CrocTransferState.StoreProgress -> "Store"
        is CrocTransferState.Transferring -> if (isSending) "Sending" else "Receiving"
        is CrocTransferState.Completed -> if (isSending) "Sent" else "Complete"
        is CrocTransferState.Error -> "Failed"
        is CrocTransferState.Cancelled -> "Cancelled"
        is CrocTransferState.LegacyFallbackAvailable -> "Legacy"
        else -> "Quick"
    }

    val peerIp = (state as? CrocTransferState.Transferring)?.peerIp
        ?: (state as? CrocTransferState.Completed)?.peerIp
    val shortFolder = receiveLocationLabel.substringAfterLast("/").ifBlank { receiveLocationLabel }

    val heroScrollState = rememberScrollState()

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Scrollable / centered hero stage filling the viewport cleanly (zero empty void)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .tvDpadScrollable(heroScrollState)
                .verticalScroll(heroScrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Zone 1: Top Header Strip (unboxed, clean typography)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TransferHeroHeader(
                    directionLabel = if (isSending) "Send" else "Receive",
                    statusLabel = statusBadge,
                    accentColor = accentColor,
                    accentContainer = accentContainer,
                    trailingText = peerIp,
                    isLegacy = isLegacy
                )
                Text(
                    text = quickTransferTitle(state, isSending = isSending),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                if (!isTransferring && !isCompleted) {
                    Text(
                        text = quickTransferSubtitle(state, isSending = isSending),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Zone 2: Center Hero Stage tailored to the real live transfer phase
            val stageKey = when {
                isSending && isWaitingOrPrep && activeCode.isNotBlank() -> "SEND_WAITING"
                isTransferring -> "TRANSFERRING"
                !isSending && isWaitingOrPrep -> "RECEIVE_WAITING"
                isCompleted -> "COMPLETED"
                isError -> "ERROR"
                else -> "OTHER"
            }

            AnimatedContent(
                targetState = stageKey,
                transitionSpec = {
                    ((fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.97f, animationSpec = tween(260))) togetherWith
                        (fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 0.98f, animationSpec = tween(160))))
                        .using(SizeTransform(clip = false))
                },
                label = "transferStage",
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) { stage ->
                when (stage) {
                    "SEND_WAITING" -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    QrCodeImage(
                                        data = QrCodeParser.receiveDeepLink(activeCode),
                                        size = if (isTv) 136.dp else 184.dp,
                                        padding = 8.dp
                                    )
                                    Surface(
                                        onClick = {
                                            onCopyText(activeCode)
                                            Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.04f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = activeCode,
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = FontFamily.Monospace
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = stringResource(R.string.action_copy),
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.primary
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
                            }

                            if (sharePreview.isNotEmpty()) {
                                QuickManifestList(
                                    items = sharePreview,
                                    emptyLabel = "",
                                    isClipboard = lastAction == "clipboard"
                                )
                            }
                        }
                    }

                    "TRANSFERRING" -> {
                        val txState = state as? CrocTransferState.Transferring
                        val spState = state as? CrocTransferState.StoreProgress
                        val progress = txState?.progress ?: spState?.progress ?: 0f
                        val progressPct = txState?.progressPercent ?: spState?.progressPercent ?: 0
                        val fileName = txState?.fileName ?: spState?.fileName ?: ""
                        val bytesDone = txState?.bytesTransferred ?: spState?.bytesTransferred ?: 0L
                        val bytesTotal = txState?.totalBytes ?: spState?.totalBytes ?: 0L
                        val totalFiles = txState?.totalFiles ?: 1
                        val currentFile = txState?.currentFile ?: 1
                        val speedBytesPerSec = txState?.speedBytesPerSec ?: spState?.speedBytesPerSec ?: 0L
                        val etaSeconds = txState?.etaSeconds ?: spState?.etaSeconds ?: 0
                        if (txState != null || spState != null) {
                            val animatedProgress by animateFloatAsState(
                                targetValue = progress,
                                animationSpec = spring(stiffness = Spring.StiffnessLow),
                                label = "heroRingProgress"
                            )

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Spacer(modifier = Modifier.height(4.dp))

                                ExpressiveCircularProgressGauge(
                                    progress = animatedProgress,
                                    size = if (isTv) 128.dp else 184.dp,
                                    color = accentColor,
                                    strokeWidth = 9.dp,
                                    waveAmplitude = 3.5.dp
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$progressPct%",
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontFeatureSettings = "tnum"
                                            ),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (totalFiles > 1) {
                                            Text(
                                                text = "$currentFile / $totalFiles",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = fileName.ifBlank { "Transferring..." },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "${formatBytes(bytesDone)} of ${formatBytes(bytesTotal)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickMetricTile(
                                        label = "Transferred",
                                        value = "${formatBytes(bytesDone)} / ${formatBytes(bytesTotal)}",
                                        modifier = Modifier.weight(1.25f)
                                    )
                                    QuickMetricTile(
                                        label = "Speed",
                                        value = formatSpeed(speedBytesPerSec),
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickMetricTile(
                                        label = "ETA",
                                        value = formatEta(etaSeconds),
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }

                                if (isSending && sharePreview.isNotEmpty()) {
                                    QuickManifestList(
                                        items = sharePreview,
                                        emptyLabel = "",
                                        isClipboard = lastAction == "clipboard"
                                    )
                                }
                            }
                        }
                    }

                    "RECEIVE_WAITING" -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(accentContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }

                                WavyLinearProgressIndicator(
                                    progress = null,
                                    color = accentColor,
                                    strokeWidth = 3.5.dp,
                                    amplitude = 2.5.dp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    QuickMetricTile(
                                        label = "Secret code",
                                        value = activeCode.ifBlank { "Waiting" },
                                        monospace = activeCode.isNotBlank(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickMetricTile(
                                        label = "Save to",
                                        value = shortFolder,
                                        leadingIcon = Icons.Rounded.Folder,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    "COMPLETED" -> {
                        val doneState = state as? CrocTransferState.Completed
                        if (doneState != null) {
                            val fileCount = if (!isSending && receivedFiles.isNotEmpty()) receivedFiles.size else doneState.fileCount
                            val completedHeadline = quickTransferSubtitle(
                                doneState.copy(totalFileCount = fileCount),
                                isSending = isSending,
                                isClipboard = lastAction == "clipboard"
                            )
                            val sizeText = formatBytes(doneState.totalBytes)
                            val summaryDetail = when {
                                isSending -> sizeText
                                doneState.receivedText != null -> sizeText
                                else -> "$sizeText • $shortFolder"
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .completionSheen(accentColor = accentColor),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        QuickCompletedBanner(
                                            title = completedHeadline,
                                            detail = summaryDetail,
                                            accentColor = accentColor,
                                            accentContainer = accentContainer,
                                            checkColor = if (isSending) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onTertiary
                                            }
                                        )
                                    }
                                }

                                if (isSending && sharePreview.isNotEmpty()) {
                                    QuickManifestList(
                                        items = sharePreview,
                                        emptyLabel = "",
                                        isClipboard = lastAction == "clipboard"
                                    )
                                }
                                if (receivedFiles.isNotEmpty()) {
                                    QuickReceivedFilesCard(receivedFiles = receivedFiles)
                                }
                                if (receivedText != null) {
                                    QuickReceivedTextCard(
                                        receivedText = receivedText,
                                        totalBytes = doneState.totalBytes,
                                        onCopyText = onCopyText
                                    )
                                }
                            }
                        }
                    }

                    "ERROR" -> {
                        val errState = state as? CrocTransferState.Error
                        if (errState != null) {
                            QuickErrorPanel(message = errState.message)
                        }
                    }

                    else -> {
                        if (isWaitingOrPrep) {
                            WavyLinearProgressIndicator(
                                progress = null,
                                color = accentColor,
                                strokeWidth = 3.5.dp,
                                amplitude = 2.5.dp
                            )
                        }
                    }
                }
            }
        }

        // Zone 3: Bottom-Anchored Thumb Dock (never stranded mid-screen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showLegacyButton) {
                Button(
                    onClick = {
                        if (isSending) onRetryLegacy?.invoke()
                        else (onSwitchToLegacy ?: onRetryLegacy)?.invoke()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .tvFocusOutline(shape = CircleShape),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (isSending) R.string.action_send_legacy else R.string.action_switch_legacy_receive
                        ),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (showRetrySend) {
                Button(
                    onClick = { onRetrySend?.invoke() },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .tvFocusOutline(shape = CircleShape),
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_retry),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FilledTonalButton(
                onClick = if (isFinished) onDismiss else onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .tvFocusOutline(shape = CircleShape),
                shape = CircleShape
            ) {
                Text(
                    text = if (isFinished) stringResource(R.string.action_dismiss) else stringResource(R.string.action_cancel),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TransferHeroHeader(
    directionLabel: String,
    statusLabel: String,
    accentColor: Color,
    accentContainer: Color,
    trailingText: String? = null,
    isLegacy: Boolean = false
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
                text = "$directionLabel • $statusLabel",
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        if (isLegacy) {
            EngineBadge(engine = CrocEngine.LEGACY)
        }
    }
}

private fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "Connecting"
    return "${formatBytes(bytesPerSec)}/s"
}

private fun formatEta(seconds: Int): String {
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

@Composable
private fun QuickCompletedBanner(
    title: String,
    detail: String,
    accentColor: Color,
    accentContainer: Color,
    checkColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        CompletedCheckBadge(
            accentColor = accentColor,
            accentContainer = accentContainer,
            badgeSize = 54.dp,
            checkColor = checkColor
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
    leadingIcon: ImageVector? = null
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = if (monospace) {
                    MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace)
                } else {
                    MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickManifestList(
    items: List<QuickSharePreview>,
    emptyLabel: String,
    isClipboard: Boolean = false
) {
    if (items.isEmpty()) {
        if (emptyLabel.isNotBlank()) {
            QuickDetailPill(label = emptyLabel)
        }
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sharing",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isClipboard) "Clipboard"
                    else "${items.size} file${if (items.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                items.take(4).forEachIndexed { index, item ->
                    val itemIcon = if (isClipboard) {
                        Icons.Rounded.ContentCopy
                    } else {
                        iconForFileName(item.title)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = itemIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.subtitle.isNotBlank()) {
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = if (isClipboard) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (index < minOf(items.size, 4) - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 60.dp, end = 12.dp)
                                .height(1.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        )
                    }
                }

                if (items.size > 4) {
                    Text(
                        text = if (items.size - 4 == 1) stringResource(R.string.quick_more_items_one, items.size - 4)
                        else stringResource(R.string.quick_more_items_many, items.size - 4),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickReceivedFilesCard(receivedFiles: List<ReceivedFile>) {
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.quick_received_files),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                ) {
                    Text(
                        text = "${receivedFiles.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            receivedFiles.take(5).forEach { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f),
                            shape = MaterialTheme.shapes.medium
                        )
                        .clickable { openReceivedFile(context, file) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            iconForFileName(file.name),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = file.savedLocation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = { openReceivedFile(context, file) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(34.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = stringResource(R.string.action_open_file),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Surface(
                        onClick = { shareReceivedFile(context, file) },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .size(34.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.action_share_file),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            if (receivedFiles.size > 5) {
                QuickDetailPill(label = stringResource(R.string.label_more_saved, receivedFiles.size - 5))
            }
        }
    }
}

@Composable
private fun QuickReceivedTextCard(
    receivedText: String,
    totalBytes: Long,
    onCopyText: (String) -> Unit
) {
    val context = LocalContext.current
    val isUrl = receivedText.trim().let {
        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.quick_received_text),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = formatBytes(totalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isUrl) {
                        Surface(
                            onClick = {
                                try {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(receivedText.trim())
                                    )
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.06f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = stringResource(R.string.quick_open_url),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                    Surface(
                        onClick = {
                            onCopyText(receivedText)
                            Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.06f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(R.string.action_copy),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
            SelectionContainer {
                Text(
                    text = receivedText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickErrorPanel(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onErrorContainer
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun QuickDetailPill(
    label: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
private fun quickTransferTitle(state: CrocTransferState, isSending: Boolean): String {
    return when (state) {
        is CrocTransferState.Preparing -> if (isSending) stringResource(R.string.quick_preparing_send) else stringResource(R.string.quick_preparing_receive)
        is CrocTransferState.WaitingForPeer -> if (isSending) stringResource(R.string.quick_waiting_send) else stringResource(R.string.quick_waiting_receive)
        is CrocTransferState.StoreProgress -> when (state.stage) {
            StoreStage.CONNECTING -> stringResource(R.string.store_stage_connecting)
            StoreStage.DOWNLOADING -> stringResource(R.string.store_stage_downloading)
            StoreStage.VERIFYING -> stringResource(R.string.store_stage_verifying)
            StoreStage.HASHING -> stringResource(R.string.store_stage_hashing)
            StoreStage.RESERVING -> stringResource(R.string.store_stage_reserving)
            StoreStage.UPLOADING_MANIFEST -> stringResource(R.string.store_stage_manifest)
            StoreStage.UPLOADING -> stringResource(R.string.store_stage_uploading)
            StoreStage.FINALIZING -> stringResource(R.string.store_stage_finalizing)
            StoreStage.PREPARING -> stringResource(R.string.store_stage_preparing)
        }
        is CrocTransferState.Transferring -> if (isSending) stringResource(R.string.quick_transferring_send) else stringResource(R.string.quick_transferring_receive)
        is CrocTransferState.Completed -> if (isSending) stringResource(R.string.quick_completed_send) else stringResource(R.string.quick_completed_receive)
        is CrocTransferState.LegacyFallbackAvailable -> stringResource(R.string.transfer_legacy_fallback_title)
        is CrocTransferState.Error -> if (isSending) stringResource(R.string.quick_error_send) else stringResource(R.string.quick_error_receive)
        is CrocTransferState.Cancelled -> if (isSending) stringResource(R.string.quick_cancelled_send) else stringResource(R.string.quick_cancelled_receive)
        else -> stringResource(R.string.quick_transfer)
    }
}

@Composable
private fun quickTransferSubtitle(
    state: CrocTransferState,
    isSending: Boolean,
    isClipboard: Boolean = false
): String {
    return when (state) {
        is CrocTransferState.Preparing -> stringResource(R.string.quick_sub_preparing)
        is CrocTransferState.WaitingForPeer -> {
            if (isSending) stringResource(R.string.quick_sub_waiting_send)
            else stringResource(R.string.quick_sub_waiting_receive)
        }
        is CrocTransferState.StoreProgress -> state.fileName.ifBlank { state.detail }
        is CrocTransferState.Transferring -> {
            if (isSending) stringResource(R.string.quick_sub_transferring_send, state.fileName)
            else stringResource(R.string.quick_sub_transferring_receive)
        }
        is CrocTransferState.Completed -> {
            val durationText = CrocTransferState.formatDuration(state.durationMs)
            if (isSending) {
                when {
                    isClipboard -> stringResource(R.string.quick_sub_completed_send_text, durationText)
                    state.fileCount == 1 -> stringResource(R.string.quick_sub_completed_send_one, state.fileCount, durationText)
                    else -> stringResource(R.string.quick_sub_completed_send_many, state.fileCount, durationText)
                }
            } else if (state.receivedText != null) {
                stringResource(R.string.quick_sub_completed_receive_text, durationText)
            } else {
                if (state.fileCount == 1) stringResource(R.string.quick_sub_completed_receive_one, state.fileCount, durationText)
                else stringResource(R.string.quick_sub_completed_receive_many, state.fileCount, durationText)
            }
        }
        is CrocTransferState.LegacyFallbackAvailable -> stringResource(R.string.transfer_legacy_fallback_desc)
        is CrocTransferState.Error -> if (isSending) {
            stringResource(R.string.quick_sub_error_send)
        } else {
            stringResource(R.string.quick_sub_error_receive)
        }
        is CrocTransferState.Cancelled -> stringResource(R.string.quick_sub_cancelled)
        else -> ""
    }
}

// ═══════════════════════════════════════════════════════════════
// Section B: Quick Action Buttons — angled carved satellite circles + hero circles
// ═══════════════════════════════════════════════════════════════

private val QUICK_CHIP_GAP = 8.dp
private const val QUICK_CHIP_RADIUS_RATIO = 0.50f
private const val QUICK_CHIP_CARVE_RATIO = 0.44f
private const val QUICK_CHIP_CORNER_RATIO = 1f / 6f
private const val QUICK_CHIP_TILT_DEG = 22f
private val QUICK_CHIP_STROKE_WIDTH = 1.5.dp
private const val QUICK_CHIP_STROKE_ALPHA = 0.55f
private const val QUICK_CHIP_ICON_ALPHA = 0.85f
private val QUICK_CHIP_ICON_SIZE = 26.dp
private val QUICK_CLUSTER_SIDE_MARGIN = 8.dp
private val QUICK_MAIN_MIN_SIZE = 96.dp

private data class CarvedChipSpec(
    val chipRadius: Dp,
    val cutoutRadius: Dp,
    val carveDepth: Dp,
    val cornerRadius: Dp,
    val orbitDist: Dp,
    val tiltDeg: Float
)

private fun computeCarvedChipSpec(
    circleRadius: Dp,
    gap: Dp,
    tiltDeg: Float
): CarvedChipSpec {
    val chipRadius = circleRadius * QUICK_CHIP_RADIUS_RATIO
    val cutoutRadius = circleRadius + gap
    val carveDepth = chipRadius * QUICK_CHIP_CARVE_RATIO
    val cornerRadius = chipRadius * QUICK_CHIP_CORNER_RATIO
    val orbitDist = cutoutRadius + chipRadius - carveDepth
    return CarvedChipSpec(
        chipRadius = chipRadius,
        cutoutRadius = cutoutRadius,
        carveDepth = carveDepth,
        cornerRadius = cornerRadius,
        orbitDist = orbitDist,
        tiltDeg = tiltDeg
    )
}

@Composable
private fun QuickSavedCodesDock(
    visible: Boolean,
    savedCodes: List<String>,
    hoveredCode: String?,
    onItemPositioned: (String, Rect) -> Unit,
    onSelectCode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(
            initialScale = 0.88f,
            transformOrigin = TransformOrigin(0.75f, 1f),
            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
        ) + fadeIn(tween(180)),
        exit = scaleOut(
            targetScale = 0.92f,
            transformOrigin = TransformOrigin(0.75f, 1f),
            animationSpec = tween(140)
        ) + fadeOut(tween(130)),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.quick_saved_codes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = stringResource(R.string.quick_saved_slide_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    savedCodes.take(6).forEach { code ->
                        val isHovered = hoveredCode == code
                        val bgColor by animateColorAsState(
                            targetValue = if (isHovered) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = tween(140),
                            label = "savedDockBg"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isHovered) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = tween(140),
                            label = "savedDockFg"
                        )
                        val itemScale by animateFloatAsState(
                            targetValue = if (isHovered) 1.02f else 1f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                            label = "savedDockScale"
                        )
                        Surface(
                            onClick = { onSelectCode(code) },
                            shape = MaterialTheme.shapes.medium,
                            color = bgColor,
                            contentColor = contentColor,
                            border = if (isHovered) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .scale(itemScale)
                                .onGloballyPositioned { coords ->
                                    onItemPositioned(code, coords.boundsInRoot())
                                }
                                .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.02f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isHovered) contentColor else MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = code,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                    fontWeight = if (isHovered) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isHovered) contentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionButtons(
    enabled: Boolean,
    savedCodes: List<String>,
    showQrReceive: Boolean = true,
    primaryFocusRequester: FocusRequester? = null,
    onSendTap: () -> Unit,
    onClipboardSendTap: () -> Unit,
    onReceiveTap: () -> Unit,
    onOpenSavedCodesDock: () -> Unit = {},
    onSlideUpdate: (Offset) -> Unit = {},
    onSlideRelease: (Offset) -> Unit = {},
    onQrReceiveTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isTv = rememberIsTvDevice()
    val baseMainSize = if (isTv) 132.dp else 144.dp
    val mainIconSize = if (isTv) 32.dp else 34.dp
    val gapBetweenMains = if (isTv) 24.dp else 18.dp

    // Shrink the hero circles on narrow windows (small phones, split-screen, foldable cover
    // screens) so they never clip; the carved chips are built from circleRadius so they follow.
    BoxWithConstraints(modifier = modifier) {
    val fitSize = (maxWidth - gapBetweenMains) / 2f - QUICK_CLUSTER_SIDE_MARGIN
    val mainSize = minOf(baseMainSize, fitSize).coerceAtLeast(QUICK_MAIN_MIN_SIZE)
    val circleRadius = mainSize / 2f
    val clipSpec = computeCarvedChipSpec(
        circleRadius = circleRadius,
        gap = QUICK_CHIP_GAP,
        tiltDeg = -QUICK_CHIP_TILT_DEG
    )
    val qrSpec = computeCarvedChipSpec(
        circleRadius = circleRadius,
        gap = QUICK_CHIP_GAP,
        tiltDeg = QUICK_CHIP_TILT_DEG
    )

    CurvedActionCluster(
        modifier = Modifier,
        mainSize = mainSize,
        gapBetweenMains = gapBetweenMains,
        clipSpec = clipSpec,
        qrSpec = qrSpec
    ) {
        // Slot 0: Send (left hero circle)
        QuickCircleButton(
            icon = Icons.Rounded.Upload,
            label = stringResource(R.string.quick_send_label),
            size = mainSize,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            enabled = enabled,
            onClick = onSendTap,
            elevation = 2.dp,
            iconSize = mainIconSize,
            buttonModifier = if (primaryFocusRequester != null) {
                Modifier.focusRequester(primaryFocusRequester)
            } else {
                Modifier
            }
        )

        // Slot 1: Receive (right hero circle — exact visual twin; hold & slide to saved code)
        QuickCircleButtonWithLongPress(
            icon = Icons.Rounded.Download,
            label = stringResource(R.string.quick_receive_label),
            size = mainSize,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            enabled = enabled,
            hasSavedCodes = savedCodes.isNotEmpty(),
            isTv = isTv,
            onClick = onReceiveTap,
            onLongPressStart = {
                if (savedCodes.isNotEmpty()) {
                    onOpenSavedCodesDock()
                } else {
                    onReceiveTap()
                }
            },
            onSlideMove = onSlideUpdate,
            onSlideRelease = onSlideRelease,
            elevation = 2.dp,
            iconSize = mainIconSize
        )

        // Slot 2: Clipboard (angled small circle carved by Send circle, outlined in strong primary)
        QuickCarvedCircleChip(
            icon = Icons.Rounded.ContentCopy,
            label = stringResource(R.string.quick_clipboard_label),
            spec = clipSpec,
            accentColor = MaterialTheme.colorScheme.primary,
            enabled = enabled,
            onClick = onClipboardSendTap
        )

        // Slot 3: Scan QR (mirrored small circle carved by Receive circle, outlined in strong tertiary)
        if (showQrReceive) {
            QuickCarvedCircleChip(
                icon = Icons.Rounded.QrCodeScanner,
                label = stringResource(R.string.action_scan_qr),
                spec = qrSpec,
                accentColor = MaterialTheme.colorScheme.tertiary,
                enabled = enabled,
                onClick = onQrReceiveTap
            )
        } else {
            Spacer(modifier = Modifier.size(0.dp))
        }
    }
    }
}

/**
 * Places Send & Receive side-by-side and positions each angled carved chip relative to its hero
 * circle center so the concave bottom curve hugs the hero button with a uniform radial gap.
 */
@Composable
private fun CurvedActionCluster(
    modifier: Modifier = Modifier,
    mainSize: Dp,
    gapBetweenMains: Dp,
    clipSpec: CarvedChipSpec,
    qrSpec: CarvedChipSpec,
    content: @Composable () -> Unit
) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        require(measurables.size == 4) { "CurvedActionCluster requires exactly 4 children" }

        val mainPx = mainSize.roundToPx()
        val gapPx = gapBetweenMains.roundToPx()

        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val mainConstraints = looseConstraints.copy(maxWidth = mainPx, maxHeight = mainPx)

        val sendPlaceable = measurables[0].measure(mainConstraints)
        val recvPlaceable = measurables[1].measure(mainConstraints)
        val clipPlaceable = measurables[2].measure(looseConstraints)
        val qrPlaceable = measurables[3].measure(looseConstraints)

        val width = constraints.maxWidth
        val centerX = width / 2
        val sendCenterX = centerX - gapPx / 2 - mainPx / 2
        val recvCenterX = centerX + gapPx / 2 + mainPx / 2

        val clipAngleRad = Math.toRadians((-90f + clipSpec.tiltDeg).toDouble())
        val clipOrbitPx = clipSpec.orbitDist.toPx()
        val clipDx = (clipOrbitPx * cos(clipAngleRad)).roundToInt()
        val clipDy = (clipOrbitPx * sin(clipAngleRad)).roundToInt()

        val qrAngleRad = Math.toRadians((-90f + qrSpec.tiltDeg).toDouble())
        val qrOrbitPx = qrSpec.orbitDist.toPx()
        val qrDx = (qrOrbitPx * cos(qrAngleRad)).roundToInt()
        val qrDy = (qrOrbitPx * sin(qrAngleRad)).roundToInt()

        val topExtentPx = maxOf(
            -clipDy + clipSpec.chipRadius.toPx(),
            -qrDy + qrSpec.chipRadius.toPx()
        ) + 6.dp.toPx()

        val mainCenterY = topExtentPx.roundToInt()
        val totalHeight = mainCenterY + mainPx / 2

        layout(width, totalHeight) {
            // Place satellite chips before hero circles so Send & Receive keep z-priority inside R
            clipPlaceable.place(
                x = sendCenterX + clipDx - clipPlaceable.width / 2,
                y = mainCenterY + clipDy - clipPlaceable.height / 2
            )
            if (qrPlaceable.width > 0) {
                qrPlaceable.place(
                    x = recvCenterX + qrDx - qrPlaceable.width / 2,
                    y = mainCenterY + qrDy - qrPlaceable.height / 2
                )
            }
            sendPlaceable.place(
                x = sendCenterX - sendPlaceable.width / 2,
                y = mainCenterY - sendPlaceable.height / 2
            )
            recvPlaceable.place(
                x = recvCenterX - recvPlaceable.width / 2,
                y = mainCenterY - recvPlaceable.height / 2
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════
// Button Components
// ═══════════════════════════════════════════════════════════════

/**
 * Builds a tangent-continuous small circle whose bottom arc is carved concentrically by the
 * larger hero circle (`cutoutRadius`), joined cleanly by circular fillets of `cornerRadius`.
 */
private fun buildCarvedCirclePath(
    size: Size,
    spec: CarvedChipSpec,
    density: Density
): Path {
    val chipRadiusPx = with(density) { spec.chipRadius.toPx() }
    val cutoutRadiusPx = with(density) { spec.cutoutRadius.toPx() }
    val cornerRadiusPx = with(density) { spec.cornerRadius.toPx() }
        .coerceIn(1f, chipRadiusPx * 0.35f)
    val orbitPx = with(density) { spec.orbitDist.toPx() }

    val chipCx = size.width / 2f
    val chipCy = size.height / 2f

    val rayAngleDeg = -90f + spec.tiltDeg
    val rayAngleRad = Math.toRadians(rayAngleDeg.toDouble())
    val backAngleDeg = rayAngleDeg + 180f

    val bigCx = chipCx - orbitPx * cos(rayAngleRad).toFloat()
    val bigCy = chipCy - orbitPx * sin(rayAngleRad).toFloat()

    val a = orbitPx
    val b = (chipRadiusPx - cornerRadiusPx).coerceAtLeast(1f)
    val c = cutoutRadiusPx + cornerRadiusPx

    // Guard triangle inequality on extreme narrow layouts
    if (a >= b + c || a <= abs(c - b)) {
        return Path().apply {
            addOval(Rect(chipCx - chipRadiusPx, chipCy - chipRadiusPx, chipCx + chipRadiusPx, chipCy + chipRadiusPx))
        }
    }

    val cosAlpha = ((a * a + b * b - c * c) / (2f * a * b)).coerceIn(-1f, 1f)
    val cosBeta = ((a * a + c * c - b * b) / (2f * a * c)).coerceIn(-1f, 1f)
    val alphaDeg = Math.toDegrees(acos(cosAlpha).toDouble()).toFloat()
    val betaDeg = Math.toDegrees(acos(cosBeta).toDouble()).toFloat()

    val fLeftAngleRad = Math.toRadians((rayAngleDeg - betaDeg).toDouble())
    val fLeftCx = bigCx + c * cos(fLeftAngleRad).toFloat()
    val fLeftCy = bigCy + c * sin(fLeftAngleRad).toFloat()

    val fRightAngleRad = Math.toRadians((rayAngleDeg + betaDeg).toDouble())
    val fRightCx = bigCx + c * cos(fRightAngleRad).toFloat()
    val fRightCy = bigCy + c * sin(fRightAngleRad).toFloat()

    return Path().apply {
        // 1. Left corner fillet (cutout circle -> small circle)
        arcTo(
            rect = Rect(
                fLeftCx - cornerRadiusPx,
                fLeftCy - cornerRadiusPx,
                fLeftCx + cornerRadiusPx,
                fLeftCy + cornerRadiusPx
            ),
            startAngleDegrees = (rayAngleDeg - betaDeg) + 180f,
            sweepAngleDegrees = alphaDeg + betaDeg,
            forceMoveTo = true
        )
        // 2. Main top/outer circular arc
        arcTo(
            rect = Rect(
                chipCx - chipRadiusPx,
                chipCy - chipRadiusPx,
                chipCx + chipRadiusPx,
                chipCy + chipRadiusPx
            ),
            startAngleDegrees = backAngleDeg + alphaDeg,
            sweepAngleDegrees = 360f - 2f * alphaDeg,
            forceMoveTo = false
        )
        // 3. Right corner fillet (small circle -> cutout circle)
        arcTo(
            rect = Rect(
                fRightCx - cornerRadiusPx,
                fRightCy - cornerRadiusPx,
                fRightCx + cornerRadiusPx,
                fRightCy + cornerRadiusPx
            ),
            startAngleDegrees = backAngleDeg - alphaDeg,
            sweepAngleDegrees = alphaDeg + betaDeg,
            forceMoveTo = false
        )
        // 4. Concave bottom carved arc concentric with the larger circle
        arcTo(
            rect = Rect(
                bigCx - cutoutRadiusPx,
                bigCy - cutoutRadiusPx,
                bigCx + cutoutRadiusPx,
                bigCy + cutoutRadiusPx
            ),
            startAngleDegrees = rayAngleDeg + betaDeg,
            sweepAngleDegrees = -2f * betaDeg,
            forceMoveTo = false
        )
        close()
    }
}

@Composable
private fun QuickCarvedCircleChip(
    icon: ImageVector,
    label: String,
    spec: CarvedChipSpec,
    accentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isTv = rememberIsTvDevice()
    val inputModeManager = LocalInputModeManager.current
    var isFocused by remember { mutableStateOf(false) }
    val showFocus = isFocused && (isTv || inputModeManager.inputMode == InputMode.Keyboard)

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "carvedChipScale"
    )
    val focusScale by animateFloatAsState(
        targetValue = if (showFocus) 1.06f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "carvedChipFocusScale"
    )
    val scale = pressScale * focusScale

    val chipSize = spec.chipRadius * 2f
    val effectiveAccent = if (enabled) accentColor else accentColor.copy(alpha = 0.45f)
    val pressedTintAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.14f else 0f,
        animationSpec = tween(durationMillis = 110),
        label = "carvedChipTint"
    )

    val density = LocalDensity.current
    val carvedShape = remember(spec, density) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density
            ): Outline = Outline.Generic(buildCarvedCirclePath(size, spec, density))
        }
    }

    // Center the icon + label inside the carved interior rather than the uncarved circle center
    val rayAngleRad = Math.toRadians((-90f + spec.tiltDeg).toDouble())
    val centroidShift = spec.carveDepth / 2f
    val contentOffsetX = centroidShift * cos(rayAngleRad).toFloat()
    val contentOffsetY = centroidShift * sin(rayAngleRad).toFloat()

    Box(
        modifier = Modifier
            .size(chipSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val path = buildCarvedCirclePath(size, spec, this)
            if (pressedTintAlpha > 0f) {
                drawPath(
                    path = path,
                    color = effectiveAccent.copy(alpha = pressedTintAlpha)
                )
            }
            if (showFocus) {
                drawPath(
                    path = path,
                    color = accentColor.copy(alpha = 0.45f),
                    style = Stroke(width = QUICK_CHIP_STROKE_WIDTH.toPx() + 5.dp.toPx())
                )
            }
            drawPath(
                path = path,
                color = effectiveAccent.copy(alpha = effectiveAccent.alpha * QUICK_CHIP_STROKE_ALPHA),
                style = Stroke(width = QUICK_CHIP_STROKE_WIDTH.toPx())
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(carvedShape)
                .onFocusChanged { isFocused = it.isFocused }
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = effectiveAccent.copy(alpha = effectiveAccent.alpha * QUICK_CHIP_ICON_ALPHA),
                modifier = Modifier
                    .offset(x = contentOffsetX, y = contentOffsetY)
                    .size(QUICK_CHIP_ICON_SIZE)
            )
        }
    }
}

@Composable
private fun QuickCircleButton(
    icon: ImageVector,
    label: String,
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    elevation: Dp = 2.dp,
    iconSize: Dp = 32.dp,
    buttonModifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val animatedElevation by animateDpAsState(
        targetValue = if (isPressed) 0.dp else elevation,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "elevation"
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.4f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
        tonalElevation = 0.dp,
        shadowElevation = animatedElevation,
        interactionSource = interactionSource,
        modifier = buttonModifier
            .size(size)
            .scale(scale)
            .tvFocusOutline(shape = CircleShape, focusedScale = 1.07f)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickCircleButtonWithLongPress(
    icon: ImageVector,
    label: String,
    size: Dp,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    hasSavedCodes: Boolean,
    isTv: Boolean,
    onClick: () -> Unit,
    onLongPressStart: () -> Unit,
    onSlideMove: (Offset) -> Unit,
    onSlideRelease: (Offset) -> Unit,
    elevation: Dp = 2.dp,
    iconSize: Dp = 32.dp
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var buttonRootOrigin by remember { mutableStateOf(Offset.Zero) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    val animatedElevation by animateDpAsState(
        targetValue = if (isPressed) 0.dp else elevation,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "elevation"
    )

    val interactionModifier = if (isTv) {
        Modifier.combinedClickable(
            enabled = enabled,
            onClick = onClick,
            onLongClick = onLongPressStart,
            interactionSource = interactionSource,
            indication = LocalIndication.current
        )
    } else {
        Modifier
            .semantics {
                role = Role.Button
                this.onClick {
                    if (enabled) {
                        onClick()
                        true
                    } else false
                }
            }
            .indication(interactionSource, LocalIndication.current)
            .pointerInput(enabled, hasSavedCodes) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pressInteraction = PressInteraction.Press(down.position)
                    scope.launch { interactionSource.emit(pressInteraction) }

                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis.coerceAtMost(380L)
                    var longPressTriggered = false
                    var tapCancelled = false

                    try {
                        val releasedBeforeHold = withTimeoutOrNull(longPressTimeout) {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    return@withTimeoutOrNull change
                                }
                                if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop * 1.5f) {
                                    tapCancelled = true
                                    return@withTimeoutOrNull null
                                }
                            }
                        }

                        if (tapCancelled) {
                            scope.launch { interactionSource.emit(PressInteraction.Cancel(pressInteraction)) }
                            return@awaitEachGesture
                        }

                        if (releasedBeforeHold != null) {
                            scope.launch { interactionSource.emit(PressInteraction.Release(pressInteraction)) }
                            onClick()
                            return@awaitEachGesture
                        }

                        longPressTriggered = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch { interactionSource.emit(PressInteraction.Release(pressInteraction)) }
                        onLongPressStart()

                        if (!hasSavedCodes) return@awaitEachGesture

                        // Track continuous slide across Saved Codes dock without lifting finger
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val rootPos = buttonRootOrigin + change.position
                            onSlideMove(rootPos)
                            change.consume()
                            if (!change.pressed) {
                                onSlideRelease(rootPos)
                                break
                            }
                        }
                    } finally {
                        if (!longPressTriggered) {
                            scope.launch { interactionSource.emit(PressInteraction.Cancel(pressInteraction)) }
                        }
                    }
                }
            }
    }

    Surface(
        shape = CircleShape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.4f),
        contentColor = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
        tonalElevation = 0.dp,
        shadowElevation = animatedElevation,
        modifier = Modifier
            .size(size)
            .scale(scale)
            .onGloballyPositioned { coords ->
                buttonRootOrigin = coords.positionInRoot()
            }
            .tvFocusOutline(shape = CircleShape, focusedScale = 1.07f)
            .then(interactionModifier)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(iconSize)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

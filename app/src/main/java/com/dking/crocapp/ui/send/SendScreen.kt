package com.dking.crocapp.ui.send

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import android.widget.Toast
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dking.crocapp.ui.components.CrocVerificationDialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocEngine
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.croc.StoreShareParser
import com.dking.crocapp.ui.components.CompletedCheckBadge
import com.dking.crocapp.ui.components.EngineBadge
import com.dking.crocapp.ui.components.LocalFilePickerDialog
import com.dking.crocapp.ui.components.LocalPickerMode
import com.dking.crocapp.ui.components.QrCodeExpandedDialog
import com.dking.crocapp.ui.components.QrCodeImage
import com.dking.crocapp.util.QrCodeParser
import com.dking.crocapp.ui.components.TransferProgressCard
import com.dking.crocapp.ui.components.TvEditableFieldRow
import com.dking.crocapp.ui.components.formatBytes
import com.dking.crocapp.ui.components.generateQrCodeBitmap
import com.dking.crocapp.ui.components.iconForFileName
import com.dking.crocapp.ui.components.progressBorder
import com.dking.crocapp.ui.util.hasRealDocumentPicker
import com.dking.crocapp.ui.util.preventParentPagerSwipe
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.tvDpadScrollable
import com.dking.crocapp.ui.util.safeLaunchPicker
import com.dking.crocapp.ui.util.tvFocusOutline
import java.io.File
import java.io.FileOutputStream

private const val MAX_VISIBLE_FILES = 6

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SendScreen(
    viewModel: SendViewModel = viewModel(),
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CrocVerificationDialog(viewModel.verificationPrompt, viewModel::answerVerification)
    val context = LocalContext.current
    val isTv = rememberIsTvDevice()
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var showQrCode by remember { mutableStateOf(false) }
    var hideCodePhrase by remember { mutableStateOf(true) }
    var showAllFiles by remember { mutableStateOf(false) }
    var showLocalFilePicker by remember { mutableStateOf(false) }
    var showLocalFolderPicker by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addFiles(uris)
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.addFolder(uri)
        }
    }

    if (showLocalFilePicker) {
        LocalFilePickerDialog(
            mode = LocalPickerMode.FILES,
            onDismissRequest = { showLocalFilePicker = false },
            onFilesSelected = { uris ->
                showLocalFilePicker = false
                if (uris.isNotEmpty()) {
                    viewModel.addFiles(uris)
                }
            }
        )
    }

    if (showLocalFolderPicker) {
        LocalFilePickerDialog(
            mode = LocalPickerMode.FOLDER,
            onDismissRequest = { showLocalFolderPicker = false },
            onFolderSelected = { folder ->
                showLocalFolderPicker = false
                viewModel.addLocalFolder(folder)
            }
        )
    }

    val isTransferActive = uiState.transferState is CrocTransferState.Preparing ||
            uiState.transferState is CrocTransferState.WaitingForPeer ||
            uiState.transferState is CrocTransferState.StoreProgress ||
            uiState.transferState is CrocTransferState.Transferring
    val isStoreCompleted = uiState.transferState is CrocTransferState.StoreCompleted
    val isDirectCompleted = !uiState.isStoreMode && uiState.transferState is CrocTransferState.Completed
    val isTransferFinished = isDirectCompleted ||
            isStoreCompleted ||
            uiState.transferState is CrocTransferState.Error ||
            uiState.transferState is CrocTransferState.Cancelled
    val isLegacyFallback = uiState.transferState is CrocTransferState.LegacyFallbackAvailable
    val showTransferSection = isTransferActive || isTransferFinished || isLegacyFallback
    val canSend = (uiState.isStoreMode || uiState.codePhrase.isNotBlank()) && uiState.hasContent

    val fabLabel = when {
        isStoreCompleted -> stringResource(R.string.mode_normal_fab)
        isDirectCompleted -> stringResource(R.string.send_again)
        isLegacyFallback -> stringResource(R.string.action_retry_legacy)
        uiState.transferState is CrocTransferState.Error || uiState.transferState is CrocTransferState.Cancelled -> stringResource(R.string.action_retry)
        uiState.isStoreMode -> stringResource(R.string.send_action_store)
        else -> stringResource(R.string.action_send)
    }

    // Animated progress for the file card border
    val transferProgress = when (val state = uiState.transferState) {
        is CrocTransferState.Transferring -> state.fileCountProgress
        is CrocTransferState.StoreProgress -> if (state.hasDeterminateProgress) state.progress else 0f
        is CrocTransferState.Completed -> if (!uiState.isStoreMode) 1f else 0f
        is CrocTransferState.StoreCompleted -> 1f
        else -> 0f
    }
    val animatedBorderProgress by animateFloatAsState(
        targetValue = transferProgress,
        animationSpec = tween(400),
        label = "borderProgress"
    )
    val showFileBorder = isTransferActive || isDirectCompleted || isStoreCompleted
    val borderColor = MaterialTheme.colorScheme.primary

    val transferFileSummary = when (uiState.sendMode) {
        SendMode.FILES -> when (val count = uiState.selectedFiles.size) {
            0 -> ""
            1 -> "${uiState.selectedFiles.first().name} • ${formatBytes(uiState.selectedBytes)}"
            else -> "$count files • ${formatBytes(uiState.selectedBytes)}"
        }
        SendMode.FOLDER -> uiState.selectedFolderName?.let {
            "$it (${uiState.selectedFolderFileCount} files, ${formatBytes(uiState.selectedFolderSize)})"
        } ?: ""
        SendMode.TEXT -> if (uiState.textToSend.isNotBlank()) {
            "Text • ${uiState.textToSend.length} chars"
        } else ""
    }

    LaunchedEffect(showTransferSection) {
        if (showTransferSection) {
            scrollState.animateScrollTo(0)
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
                            stringResource(R.string.nav_send),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToHistory,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = stringResource(R.string.nav_history))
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
        },
        floatingActionButton = {
            if (!isTransferActive && !isStoreCompleted) {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isLegacyFallback) {
                            viewModel.retryWithLegacy()
                        } else if (isStoreCompleted) {
                            viewModel.dismissTransferResult()
                            viewModel.setDeliveryMode(DeliveryMode.DIRECT)
                        } else {
                            if (isTransferFinished) {
                                viewModel.dismissTransferResult()
                            }
                            viewModel.startSend()
                        }
                    },
                    icon = {
                        Icon(
                            when {
                                isLegacyFallback -> Icons.Rounded.History
                                isStoreCompleted -> Icons.AutoMirrored.Rounded.Send
                                uiState.isStoreMode -> Icons.Rounded.CloudUpload
                                else -> Icons.AutoMirrored.Rounded.Send
                            },
                            contentDescription = null
                        )
                    },
                    text = { Text(fabLabel, fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp
                    ),
                    expanded = canSend || isLegacyFallback || isStoreCompleted,
                    shape = CircleShape,
                    modifier = Modifier.tvFocusOutline(shape = CircleShape)
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // ──── Delivery Mode Toggle + Options at Top ────
            AnimatedVisibility(
                visible = !showTransferSection,
                enter = expandVertically(tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Subtle inline delivery selector at top (clean, minimal, out of thumb zone)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.isStoreMode) stringResource(R.string.send_delivery_store_hint)
                            else stringResource(R.string.send_delivery_direct_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                listOf(
                                    DeliveryMode.DIRECT to stringResource(R.string.delivery_mode_direct),
                                    DeliveryMode.STORE to stringResource(R.string.delivery_mode_store)
                                ).forEach { (mode, label) ->
                                    val selected = uiState.deliveryMode == mode
                                    val pillBg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent,
                                        animationSpec = tween(180),
                                        label = "deliveryModeBg"
                                    )
                                    val pillFg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        animationSpec = tween(180),
                                        label = "deliveryModeFg"
                                    )
                                    Surface(
                                        onClick = {
                                            if (!isTransferActive) {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.setDeliveryMode(mode)
                                            }
                                        },
                                        enabled = !isTransferActive,
                                        shape = CircleShape,
                                        color = pillBg,
                                        contentColor = pillFg,
                                        modifier = Modifier
                                            .height(30.dp)
                                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.04f)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.isStoreMode,
                        transitionSpec = {
                            val dir = if (targetState) 1 else -1
                            (slideInHorizontally(
                                initialOffsetX = { dir * it / 5 },
                                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                            ) + fadeIn(tween(200, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutHorizontally(
                                    targetOffsetX = { -dir * it / 5 },
                                    animationSpec = tween(170, easing = FastOutSlowInEasing)
                                ) + fadeOut(tween(150)))
                        },
                        label = "deliveryOptionsCard"
                    ) { isStore ->
                        if (isStore) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StoreConfigurationCard(
                                    expiration = uiState.storeExpiration,
                                    downloads = uiState.storeDownloads,
                                    enabled = !isTransferActive,
                                    onExpirationChange = { viewModel.setStoreExpiration(it) },
                                    onDownloadsChange = { viewModel.setStoreDownloads(it) }
                                )
                                AnimatedVisibility(
                                    visible = uiState.selectedBytes >= 25L * 1024L * 1024L,
                                    enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(130))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.large)
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = stringResource(R.string.store_large_file_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { viewModel.setDeliveryMode(DeliveryMode.DIRECT) },
                                            enabled = !isTransferActive
                                        ) {
                                            Text(
                                                text = stringResource(R.string.store_switch_to_direct),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.send_secret_code),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (uiState.defaultCodePhrase.isNotBlank() && uiState.defaultCodePhrase == uiState.codePhrase) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.label_default),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (uiState.defaultCodePhrase.isNotBlank() && !isTransferActive) {
                                        Surface(
                                            onClick = { viewModel.useCodePhrase(uiState.defaultCodePhrase) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                                        ) {
                                            Text(
                                                text = stringResource(R.string.action_reset),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                EngineBadge(
                                    engine = uiState.activeEngine,
                                    onClick = if (!isTransferActive) { { viewModel.toggleEngine() } } else null,
                                    showCurrentMode = true
                                )
                            }
                            if (isTv) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TvEditableFieldRow(
                                        label = stringResource(R.string.send_secret_code),
                                        value = uiState.codePhrase,
                                        placeholder = stringResource(R.string.send_code_placeholder),
                                        isPassword = true,
                                        passwordVisible = !hideCodePhrase,
                                        enabled = !isTransferActive,
                                        onValueConfirm = { viewModel.updateCodePhrase(it) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { hideCodePhrase = !hideCodePhrase },
                                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(
                                            imageVector = if (hideCodePhrase) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (hideCodePhrase) stringResource(R.string.send_show_code) else stringResource(R.string.send_hide_code)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboardManager.setText(AnnotatedString(uiState.codePhrase))
                                            Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.send_copy_code))
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = uiState.codePhrase,
                                    onValueChange = { viewModel.updateCodePhrase(it) },
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !isTransferActive,
                                    singleLine = true,
                                    placeholder = { Text(stringResource(R.string.send_code_placeholder)) },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                    ),
                                    visualTransformation = if (hideCodePhrase) PasswordVisualTransformation() else VisualTransformation.None,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None),
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { hideCodePhrase = !hideCodePhrase },
                                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                            ) {
                                                Icon(
                                                    imageVector = if (hideCodePhrase) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                    contentDescription = if (hideCodePhrase) stringResource(R.string.send_show_code) else stringResource(R.string.send_hide_code)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    clipboardManager.setText(AnnotatedString(uiState.codePhrase))
                                                    Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                                },
                                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.send_copy_code))
                                            }
                                        }
                                    }
                                )
                            }

                            // Clean equal-width 4-tile action dock (short labels prevent truncation)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SendCodeActionTile(
                                    icon = Icons.Rounded.Refresh,
                                    label = stringResource(R.string.send_regenerate_short),
                                    enabled = !isTransferActive,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.regenerateCode()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                SendCodeActionTile(
                                    icon = Icons.Rounded.Save,
                                    label = stringResource(R.string.action_save),
                                    enabled = !isTransferActive && uiState.codePhrase.isNotBlank(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.saveCurrentCode()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                SendCodeActionTile(
                                    icon = Icons.Rounded.QrCode2,
                                    label = if (showQrCode) stringResource(R.string.send_hide_qr) else stringResource(R.string.send_qr_short),
                                    enabled = uiState.codePhrase.isNotBlank(),
                                    selected = showQrCode,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showQrCode = !showQrCode
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                SendCodeActionTile(
                                    icon = Icons.Rounded.Share,
                                    label = stringResource(R.string.action_share),
                                    enabled = uiState.codePhrase.isNotBlank(),
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        shareQrCode(
                                            context = context,
                                            codePhrase = uiState.codePhrase
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Saved codes — clean single-row horizontal strip
                            if (uiState.savedCodePhrases.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = stringResource(R.string.quick_saved_codes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .preventParentPagerSwipe()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        uiState.savedCodePhrases.forEach { savedCode ->
                                            SavedCodeChipWithActions(
                                                code = savedCode,
                                                enabled = !isTransferActive,
                                                onUse = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.useCodePhrase(savedCode)
                                                },
                                                onCopy = {
                                                    clipboardManager.setText(AnnotatedString(savedCode))
                                                    Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                                },
                                                onShare = {
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_TEXT, savedCode)
                                                        putExtra(Intent.EXTRA_SUBJECT, "croc code")
                                                    }
                                                    runCatching {
                                                        context.startActivity(Intent.createChooser(shareIntent, "Share code"))
                                                    }
                                                },
                                                onShareQr = {
                                                    shareQrCode(
                                                        context = context,
                                                        codePhrase = savedCode
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // QR Code display
                            AnimatedVisibility(
                                visible = showQrCode && uiState.codePhrase.isNotBlank(),
                                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(160))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    QrCodeImage(
                                        // Deep link, so a phone camera opens the app directly.
                                        data = QrCodeParser.receiveDeepLink(uiState.codePhrase),
                                        size = 180.dp
                                    )
                                }
                            }
                        }
                    }
                        }
                    }
                }
            }

            // ──── Expanded Transfer Progress / Result Stage ────
            AnimatedVisibility(
                visible = showTransferSection,
                enter = expandVertically(tween(280, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isStoreCompleted) {
                        StoreCompletedCard(
                            state = uiState.transferState as CrocTransferState.StoreCompleted,
                            onDismiss = { viewModel.dismissTransferResult() },
                            onRevoke = { id ->
                                viewModel.revokeCurrentStore(id) { success, msg ->
                                    Toast.makeText(
                                        context,
                                        if (success) context.getString(R.string.store_revoked_success) else msg,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        )
                    } else {
                        TransferProgressCard(
                            state = uiState.transferState,
                            isSending = true,
                            onCancel = { viewModel.cancelTransfer() },
                            onRetryLegacy = { viewModel.retryWithLegacy() },
                            activeEngine = uiState.activeEngine,
                            codePhrase = if (uiState.isStoreMode) "" else uiState.codePhrase,
                            fileSummary = transferFileSummary,
                            onCopyCode = { code ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clipboardManager.setText(AnnotatedString(code))
                                Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.tvDpadScrollable(
                                scrollState = scrollState,
                                shape = MaterialTheme.shapes.large
                            )
                        )
                        if (isTransferFinished) {
                            FilledTonalButton(
                                onClick = { viewModel.dismissTransferResult() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .tvFocusOutline(shape = CircleShape),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = stringResource(R.string.action_dismiss),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Mode Toggle: Files / Folder / Text (folds neatly while transfer stage is active)
            AnimatedVisibility(
                visible = !showTransferSection,
                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
            ) {
                val modeOptions = if (uiState.isStoreMode) {
                    listOf(
                        Triple(SendMode.FILES, stringResource(R.string.send_mode_files), Icons.Rounded.AttachFile),
                        Triple(SendMode.TEXT, stringResource(R.string.send_mode_text), Icons.Outlined.TextFields)
                    )
                } else {
                    listOf(
                        Triple(SendMode.FILES, stringResource(R.string.send_mode_files), Icons.Rounded.AttachFile),
                        Triple(SendMode.FOLDER, stringResource(R.string.send_mode_folder), Icons.Rounded.FolderOpen),
                        Triple(SendMode.TEXT, stringResource(R.string.send_mode_text), Icons.Outlined.TextFields)
                    )
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        modeOptions.forEach { (mode, label, icon) ->
                            val selected = uiState.sendMode == mode
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                animationSpec = tween(200),
                                label = "sendModeBg"
                            )
                            val pillFg by animateColorAsState(
                                targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = tween(200),
                                label = "sendModeFg"
                            )
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setSendMode(mode)
                                },
                                shape = CircleShape,
                                color = pillBg,
                                contentColor = pillFg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .tvFocusOutline(shape = CircleShape, focusedScale = 1.03f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ──── Smooth Mode Content Stage (Files / Folder / Text) ────
            AnimatedContent(
                targetState = uiState.sendMode,
                transitionSpec = {
                    val dir = if (targetState.ordinal > initialState.ordinal) 1 else -1
                    (slideInHorizontally(
                        initialOffsetX = { dir * it / 5 },
                        animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(tween(200, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(
                            targetOffsetX = { -dir * it / 5 },
                            animationSpec = tween(170, easing = FastOutSlowInEasing)
                        ) + fadeOut(tween(150)))
                },
                label = "sendModeContent"
            ) { mode ->
                when (mode) {
                    SendMode.FILES -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (showFileBorder) {
                                        Modifier.progressBorder(
                                            progress = animatedBorderProgress,
                                            color = borderColor,
                                            cornerRadius = 22.dp
                                        )
                                    } else Modifier
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.AttachFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.send_files_title),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (uiState.selectedFiles.isNotEmpty()) {
                                        Text(
                                            text = "${uiState.selectedFiles.size} • ${formatBytes(uiState.selectedBytes)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (hasRealDocumentPicker(context, isTree = false)) {
                                                safeLaunchPicker(context) {
                                                    filePickerLauncher.launch(arrayOf("*/*"))
                                                }
                                            } else {
                                                showLocalFilePicker = true
                                            }
                                        },
                                        enabled = !isTransferActive,
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusOutline(shape = CircleShape),
                                        shape = CircleShape
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (uiState.selectedFiles.isEmpty()) stringResource(R.string.send_pick_files) else stringResource(R.string.send_add_more))
                                    }
                                    if (uiState.selectedFiles.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearFiles() },
                                            enabled = !isTransferActive,
                                            modifier = Modifier
                                                .weight(1f)
                                                .tvFocusOutline(shape = CircleShape),
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_clear))
                                        }
                                    }
                                }

                                if (uiState.selectedFiles.isNotEmpty()) {
                                    val filesToShow = if (showAllFiles) uiState.selectedFiles
                                    else uiState.selectedFiles.take(MAX_VISIBLE_FILES)

                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        filesToShow.forEach { file ->
                                            CompactFileRow(
                                                fileName = file.name,
                                                fileSize = file.size,
                                                onRemove = if (!isTransferActive) {
                                                    { viewModel.removeFile(file) }
                                                } else null
                                            )
                                        }
                                    }

                                    if (uiState.selectedFiles.size > MAX_VISIBLE_FILES) {
                                        val remaining = uiState.selectedFiles.size - MAX_VISIBLE_FILES
                                        AssistChip(
                                            onClick = { showAllFiles = !showAllFiles },
                                            label = {
                                                Text(
                                                    if (showAllFiles) "Show less"
                                                    else "+$remaining more file${if (remaining > 1) "s" else ""}"
                                                )
                                            }
                                        )
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.send_no_files),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    SendMode.FOLDER -> {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (showFileBorder && uiState.sendMode == SendMode.FOLDER) {
                                        Modifier.progressBorder(
                                            progress = animatedBorderProgress,
                                            color = borderColor,
                                            cornerRadius = 22.dp
                                        )
                                    } else Modifier
                                ),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = "Folder",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (uiState.selectedFolderName != null) {
                                        Text(
                                            text = "${uiState.selectedFolderFileCount} files • ${formatBytes(uiState.selectedFolderSize)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            if (hasRealDocumentPicker(context, isTree = true)) {
                                                safeLaunchPicker(context) {
                                                    folderPickerLauncher.launch(null)
                                                }
                                            } else {
                                                showLocalFolderPicker = true
                                            }
                                        },
                                        enabled = !isTransferActive,
                                        modifier = Modifier
                                            .weight(1f)
                                            .tvFocusOutline(shape = CircleShape),
                                        shape = CircleShape
                                    ) {
                                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (uiState.selectedFolderName == null) "Pick Folder" else "Change")
                                    }
                                    if (uiState.selectedFolderName != null) {
                                        OutlinedButton(
                                            onClick = { viewModel.clearFolder() },
                                            enabled = !isTransferActive,
                                            modifier = Modifier
                                                .weight(1f)
                                                .tvFocusOutline(shape = CircleShape),
                                            shape = CircleShape
                                        ) {
                                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(stringResource(R.string.action_clear))
                                        }
                                    }
                                }

                                if (uiState.selectedFolderName != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.FolderOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = uiState.selectedFolderName ?: "",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${uiState.selectedFolderFileCount} files, ${formatBytes(uiState.selectedFolderSize)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    Text(
                                        text = stringResource(R.string.send_no_folder),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    SendMode.TEXT -> {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Outlined.TextFields,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = stringResource(R.string.send_quick_text),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (uiState.textToSend.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "${uiState.textToSend.length} chars",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!isTransferActive) {
                                                Surface(
                                                    onClick = { viewModel.updateTextToSend("") },
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.action_clear),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                if (isTv) {
                                    TvEditableFieldRow(
                                        label = stringResource(R.string.send_quick_text),
                                        value = uiState.textToSend,
                                        placeholder = stringResource(R.string.send_text_placeholder),
                                        enabled = !isTransferActive,
                                        singleLine = false,
                                        onValueConfirm = { viewModel.updateTextToSend(it) }
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = uiState.textToSend,
                                        onValueChange = { viewModel.updateTextToSend(it) },
                                        placeholder = { Text(stringResource(R.string.send_text_placeholder)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 4,
                                        maxLines = 6,
                                        enabled = !isTransferActive,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom padding for FAB clearance
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun SendCodeActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = when {
        !enabled -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = bg,
        contentColor = fg,
        modifier = modifier
            .height(56.dp)
            .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.04f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (enabled && !selected) MaterialTheme.colorScheme.primary else fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactFileRow(
    fileName: String,
    fileSize: Long,
    onRemove: (() -> Unit)? = null
) {
    val fileIcon = iconForFileName(fileName)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fileIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = formatBytes(fileSize),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(30.dp)
                    .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Remove file",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun shareQrCode(
    context: Context,
    codePhrase: String
) {
    val cleanCode = QrCodeParser.parseCode(codePhrase)
    if (cleanCode.isBlank()) return
    val deepLinkUrl = QrCodeParser.receiveDeepLink(cleanCode)

    // Always use black-on-white for universally scannable QR codes
    val bitmap = generateQrCodeBitmap(
        deepLinkUrl, 1024,
        android.graphics.Color.BLACK,
        android.graphics.Color.WHITE
    ) ?: return

    runCatching {
        val shareDir = File(context.cacheDir, "qr-share").apply { mkdirs() }
        val safeName = cleanCode.replace(Regex("[^a-zA-Z0-9-_]"), "_")
        val file = File(shareDir, "croc-$safeName.png")

        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "croc receive QR")
            putExtra(Intent.EXTRA_TEXT, "Use this croc code: $cleanCode\n$deepLinkUrl")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(shareIntent, "Share QR code"))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedCodeChipWithActions(
    code: String,
    enabled: Boolean,
    onUse: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onShareQr: () -> Unit = {}
) {
    var showMenu by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = CircleShape,
            color = if (enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
            contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            modifier = Modifier
                .tvFocusOutline(shape = CircleShape, focusedScale = 1.04f)
                .clip(CircleShape)
                .combinedClickable(
                    enabled = enabled,
                    onClick = onUse,
                    onLongClick = { showMenu = true }
                )
        ) {
            Text(
                text = code,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }

        androidx.compose.material3.DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.history_use_code)) },
                onClick = {
                    showMenu = false
                    onUse()
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.action_copy)) },
                onClick = {
                    showMenu = false
                    onCopy()
                },
                leadingIcon = {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.action_share)) },
                onClick = {
                    showMenu = false
                    onShare()
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.send_share_qr)) },
                onClick = {
                    showMenu = false
                    onShareQr()
                },
                leadingIcon = {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                },
                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
            )
        }
    }
}

private enum class StoreResultTab {
    BROWSER_LINK,
    CLI_TOKEN
}

private fun formatStoreExpirationParts(expiresAt: Long, rawText: String): Pair<String, String> {
    if (expiresAt > 0) {
        val date = java.util.Date(expiresAt)
        val dayFormat = java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault())
        val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return Pair(dayFormat.format(date), timeFormat.format(date))
    }
    if (rawText.isNotBlank()) {
        return Pair("In $rawText", "auto-delete")
    }
    return Pair("Active", "temporary")
}

@Composable
private fun StoreConfigurationCard(
    expiration: String,
    downloads: Int,
    enabled: Boolean,
    onExpirationChange: (String) -> Unit,
    onDownloadsChange: (Int) -> Unit
) {
    val presetExpirations = listOf("30m", "1h", "1d", "1w")
    val presetDownloads = listOf(1, 2, 5, 10)

    var isCustomExpiration by remember(expiration) {
        mutableStateOf(expiration !in presetExpirations)
    }
    var customExpirationInput by remember(expiration) {
        mutableStateOf(if (expiration !in presetExpirations) expiration else "")
    }

    var isCustomDownloads by remember(downloads) {
        mutableStateOf(downloads !in presetDownloads)
    }
    var customDownloadsInput by remember(downloads) {
        mutableStateOf(if (downloads !in presetDownloads) downloads.toString() else "")
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.store_configuration_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.store_info_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                EngineBadge(
                    engine = CrocEngine.CURRENT,
                    onClick = null,
                    showCurrentMode = true
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )

            // Expiration Lifetime Section (Line 1: Scrollable Chips, Line 2: Custom Input)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.store_expiration_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // Line 1: Single scrollable row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .preventParentPagerSwipe()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presetExpirations.forEach { preset ->
                        FilterChip(
                            selected = !isCustomExpiration && expiration == preset,
                            onClick = {
                                if (enabled) {
                                    isCustomExpiration = false
                                    onExpirationChange(preset)
                                }
                            },
                            enabled = enabled,
                            label = { Text(preset) },
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                    FilterChip(
                        selected = isCustomExpiration,
                        onClick = {
                            if (enabled) {
                                isCustomExpiration = true
                                if (customExpirationInput.isNotBlank() && customExpirationInput.matches(Regex("^[1-9][0-9]*[mhdw]$"))) {
                                    onExpirationChange(customExpirationInput)
                                }
                            }
                        },
                        enabled = enabled,
                        label = { Text(stringResource(R.string.store_custom_label)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = MaterialTheme.shapes.medium
                    )
                }

                // Line 2: Custom input with real-time validation (m, h, d, w)
                AnimatedVisibility(visible = isCustomExpiration) {
                    val isInvalid = customExpirationInput.isNotBlank() && !customExpirationInput.matches(Regex("^[1-9][0-9]*[mhdw]$"))
                    OutlinedTextField(
                        value = customExpirationInput,
                        onValueChange = { input ->
                            val clean = input.trim().lowercase()
                            customExpirationInput = clean
                            if (clean.matches(Regex("^[1-9][0-9]*[mhdw]$"))) {
                                onExpirationChange(clean)
                            }
                        },
                        enabled = enabled,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        placeholder = { Text(stringResource(R.string.store_custom_expiration_hint)) },
                        supportingText = {
                            Text(
                                if (isInvalid) "Invalid format. Suffix must be m, h, d, or w (e.g. 45m, 12h, 3d, 2w)"
                                else stringResource(R.string.store_custom_expiration_desc)
                            )
                        },
                        isError = isInvalid,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None)
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )

            // Allowed Downloads Section (Line 1: Scrollable Numbers, Line 2: Custom Input)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.store_downloads_title),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )

                // Line 1: Single scrollable row with just 1, 2, 5, 10, Custom
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .preventParentPagerSwipe()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    presetDownloads.forEach { count ->
                        FilterChip(
                            selected = !isCustomDownloads && downloads == count,
                            onClick = {
                                if (enabled) {
                                    isCustomDownloads = false
                                    onDownloadsChange(count)
                                }
                            },
                            enabled = enabled,
                            label = { Text(count.toString()) },
                            shape = MaterialTheme.shapes.medium
                        )
                    }
                    FilterChip(
                        selected = isCustomDownloads,
                        onClick = {
                            if (enabled) {
                                isCustomDownloads = true
                                val parsed = customDownloadsInput.toIntOrNull()
                                if (parsed != null && parsed > 0) {
                                    onDownloadsChange(parsed)
                                }
                            }
                        },
                        enabled = enabled,
                        label = { Text(stringResource(R.string.store_custom_label)) },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = MaterialTheme.shapes.medium
                    )
                }

                // Line 2: Custom input for downloads count
                AnimatedVisibility(visible = isCustomDownloads) {
                    OutlinedTextField(
                        value = customDownloadsInput,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }
                            customDownloadsInput = digits
                            val parsed = digits.toIntOrNull()
                            if (parsed != null && parsed > 0) {
                                onDownloadsChange(parsed)
                            }
                        },
                        enabled = enabled,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        placeholder = { Text(stringResource(R.string.store_custom_downloads_hint)) },
                        supportingText = { Text(stringResource(R.string.store_custom_downloads_desc)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreCompletedCard(
    state: CrocTransferState.StoreCompleted,
    onDismiss: () -> Unit,
    onRevoke: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var selectedTab by remember { mutableStateOf(StoreResultTab.BROWSER_LINK) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var cmdCopied by remember { mutableStateOf(false) }

    val qrData = if (selectedTab == StoreResultTab.BROWSER_LINK && state.browserLink.isNotBlank()) {
        state.browserLink
    } else if (state.cliToken.isNotBlank()) {
        state.cliToken
    } else {
        state.browserLink
    }

    if (showQrDialog && qrData.isNotBlank()) {
        QrCodeExpandedDialog(
            data = qrData,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showRevokeDialog) {
        AlertDialog(
            onDismissRequest = { showRevokeDialog = false },
            title = { Text(stringResource(R.string.store_revoke_confirm_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.store_revoke_confirm_message)) },
            confirmButton = {
                Button(
                    onClick = {
                        showRevokeDialog = false
                        onRevoke(state.storeId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(stringResource(R.string.store_revoke_confirm_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRevokeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ──── 1. Clean Header (no redundant badge squeezing title) ────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompletedCheckBadge(
                    accentColor = MaterialTheme.colorScheme.primary,
                    accentContainer = MaterialTheme.colorScheme.primaryContainer,
                    badgeSize = 44.dp,
                    checkColor = MaterialTheme.colorScheme.onPrimary
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.store_result_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.store_result_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )

            // ──── 2. Perfectly Centered 3-Column Stats Strip ────
            val (expiresDate, expiresTime) = formatStoreExpirationParts(state.expiresAt, state.rawExpirationText)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.store_stats_expires),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = expiresDate,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = expiresTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.store_stats_size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = formatBytes(state.totalBytes),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = "${state.fileCount} ${if (state.fileCount == 1) "file" else "files"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(38.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.store_stats_downloads),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = if (state.downloadsLimit > 0) "${state.downloadsLimit}" else "∞",
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = stringResource(R.string.store_stats_available),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
            )

            // ──── 3. Sleek Segmented Selector + Clean Credential Card ────
            val activeContent = if (selectedTab == StoreResultTab.BROWSER_LINK) state.browserLink else state.cliToken

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isBrowserSelected = selectedTab == StoreResultTab.BROWSER_LINK
                    val browserBg by animateColorAsState(
                        targetValue = if (isBrowserSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = tween(200),
                        label = "storeTabBrowserBg"
                    )
                    val browserFg by animateColorAsState(
                        targetValue = if (isBrowserSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "storeTabBrowserFg"
                    )
                    Surface(
                        onClick = {
                            selectedTab = StoreResultTab.BROWSER_LINK
                            copied = false
                        },
                        shape = CircleShape,
                        color = browserBg,
                        contentColor = browserFg,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.03f)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Link,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.store_browser_link),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isBrowserSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val isCliSelected = selectedTab == StoreResultTab.CLI_TOKEN
                    val cliBg by animateColorAsState(
                        targetValue = if (isCliSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = tween(200),
                        label = "storeTabCliBg"
                    )
                    val cliFg by animateColorAsState(
                        targetValue = if (isCliSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "storeTabCliFg"
                    )
                    Surface(
                        onClick = {
                            selectedTab = StoreResultTab.CLI_TOKEN
                            copied = false
                        },
                        shape = CircleShape,
                        color = cliBg,
                        contentColor = cliFg,
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.03f)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Terminal,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.store_cli_token),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isCliSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(
                        if (selectedTab == StoreResultTab.BROWSER_LINK) R.string.store_browser_link_subtitle
                        else R.string.store_cli_token_subtitle
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                SelectionContainer {
                    Text(
                        text = activeContent,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // ──── Clean Icon-Only Action Dock ────
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StoreResultIconTile(
                        icon = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(
                            if (selectedTab == StoreResultTab.BROWSER_LINK) R.string.store_copy_link
                            else R.string.store_copy_token
                        ),
                        enabled = activeContent.isNotBlank(),
                        highlighted = copied,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboardManager.setText(AnnotatedString(activeContent))
                            copied = true
                            Toast.makeText(
                                context,
                                if (selectedTab == StoreResultTab.BROWSER_LINK) context.getString(R.string.qr_url_copied)
                                else context.getString(R.string.store_token_copied),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StoreResultIconTile(
                        icon = Icons.Rounded.Share,
                        contentDescription = stringResource(
                            if (selectedTab == StoreResultTab.BROWSER_LINK) R.string.store_share_link
                            else R.string.store_share_token
                        ),
                        enabled = activeContent.isNotBlank(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_TEXT, activeContent)
                                type = "text/plain"
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    StoreResultIconTile(
                        icon = Icons.Rounded.QrCode2,
                        contentDescription = stringResource(R.string.store_qr_code),
                        enabled = qrData.isNotBlank(),
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showQrDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedTab == StoreResultTab.BROWSER_LINK) {
                        StoreResultIconTile(
                            icon = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.store_open_link),
                            enabled = activeContent.isNotBlank(),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeContent.trim())))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val cliCommand = remember(state.cliToken) {
                            StoreShareParser.formatCliReceiveCommand(state.cliToken)
                        }
                        StoreResultIconTile(
                            icon = if (cmdCopied) Icons.Rounded.Check else Icons.Rounded.Terminal,
                            contentDescription = stringResource(R.string.store_copy_cli_cmd),
                            enabled = state.cliToken.isNotBlank(),
                            highlighted = cmdCopied,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                clipboardManager.setText(AnnotatedString(cliCommand))
                                cmdCopied = true
                                Toast.makeText(context, R.string.store_cmd_copied, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ──── 4. Compact Bottom Row: Revoke | Done ────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.storeId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { showRevokeDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .tvFocusOutline(shape = MaterialTheme.shapes.medium),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.store_revoke_action),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .tvFocusOutline(shape = MaterialTheme.shapes.medium),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(R.string.store_done),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StoreResultIconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = modifier
            .height(48.dp)
            .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.04f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp),
                tint = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.primary
                }
            )
        }
    }
}

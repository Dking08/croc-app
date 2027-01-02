package com.dking.crocapp.ui.receive

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dking.crocapp.ui.components.CrocVerificationDialog
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.dking.crocapp.R
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.ui.components.EngineBadge
import com.dking.crocapp.ui.components.TransferProgressCard
import com.dking.crocapp.ui.components.TvEditableFieldRow
import com.dking.crocapp.ui.components.formatBytes
import com.dking.crocapp.ui.components.iconForFileName
import com.dking.crocapp.ui.components.progressBorder
import com.dking.crocapp.ui.util.hasRealDocumentPicker
import com.dking.crocapp.ui.util.preventParentPagerSwipe
import com.dking.crocapp.ui.util.rememberHasCamera
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.tvDpadScrollable
import com.dking.crocapp.ui.util.safeLaunchPicker
import com.dking.crocapp.ui.util.tvFocusOutline

private const val MAX_VISIBLE_FILES = 6

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReceiveScreen(
    viewModel: ReceiveViewModel = viewModel(),
    onOpenScanner: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CrocVerificationDialog(viewModel.verificationPrompt, viewModel::answerVerification)
    val context = LocalContext.current
    val isTv = rememberIsTvDevice()
    val hasCamera = rememberHasCamera()
    val clipboardManager = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    var hideCodePhrase by remember { mutableStateOf(true) }
    var showAllFiles by remember { mutableStateOf(false) }
    val codeFocusRequester = remember { FocusRequester() }
    var highlightCodeInput by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.codePhrase) {
        if (uiState.codePhrase.isNotBlank()) {
            highlightCodeInput = false
        }
    }

    // SAF folder picker for session-level location override
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            // Take persistent read/write permission
            val flags = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(uri, flags)
            viewModel.setSessionOverrideLocation(uri)
        }
    }

    val isTransferActive = uiState.transferState is CrocTransferState.Preparing ||
            uiState.transferState is CrocTransferState.WaitingForPeer ||
            uiState.transferState is CrocTransferState.StoreProgress ||
            uiState.transferState is CrocTransferState.Transferring
    val isTransferFinished = uiState.transferState is CrocTransferState.Completed ||
            uiState.transferState is CrocTransferState.Error ||
            uiState.transferState is CrocTransferState.Cancelled
    val isLegacyFallback = uiState.transferState is CrocTransferState.LegacyFallbackAvailable
    val showTransferSection = isTransferActive || isTransferFinished || isLegacyFallback
    val canReceive = uiState.codePhrase.isNotBlank()
    val fabLabel = when (uiState.transferState) {
        is CrocTransferState.Completed -> stringResource(R.string.receive_again)
        is CrocTransferState.LegacyFallbackAvailable -> stringResource(R.string.action_retry_legacy)
        is CrocTransferState.Error, CrocTransferState.Cancelled -> stringResource(R.string.action_retry)
        else -> stringResource(R.string.nav_receive)
    }

    // Animated progress for the code card border
    val transferProgress = when (val state = uiState.transferState) {
        is CrocTransferState.Transferring -> state.fileCountProgress
        is CrocTransferState.StoreProgress -> if (state.hasDeterminateProgress) state.progress else 0f
        is CrocTransferState.Completed -> 1f
        else -> 0f
    }
    val animatedBorderProgress by animateFloatAsState(
        targetValue = transferProgress,
        animationSpec = tween(400),
        label = "codeBorderProgress"
    )
    val showCodeBorder = isTransferActive || uiState.transferState is CrocTransferState.Completed
    val borderColor = MaterialTheme.colorScheme.tertiary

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
                            stringResource(R.string.nav_receive),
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
            if (!isTransferActive) {
                ExtendedFloatingActionButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (isLegacyFallback) {
                            viewModel.retryWithLegacy()
                        } else {
                            if (uiState.codePhrase.isBlank()) {
                                highlightCodeInput = true
                                codeFocusRequester.requestFocus()
                            } else {
                                if (isTransferFinished) {
                                    viewModel.dismissTransferResult()
                                }
                                viewModel.startReceive()
                            }
                        }
                    },
                    icon = {
                        Icon(
                            if (isLegacyFallback) Icons.Rounded.History else Icons.Rounded.Download,
                            contentDescription = null
                        )
                    },
                    text = { Text(fabLabel, fontWeight = FontWeight.Bold) },
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 2.dp
                    ),
                    expanded = canReceive || isLegacyFallback,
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

            // ──── Code Entry Card — with animated progress border ────
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (showCodeBorder) {
                            Modifier.progressBorder(
                                progress = animatedBorderProgress,
                                color = borderColor,
                                cornerRadius = 22.dp
                            )
                        } else if (highlightCodeInput && uiState.codePhrase.isBlank()) {
                            Modifier.border(
                                width = 2.dp,
                                color = MaterialTheme.colorScheme.error,
                                shape = MaterialTheme.shapes.large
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
                                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Text(
                                text = "Secret Code",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (uiState.defaultCodePhrase.isNotBlank() && uiState.defaultCodePhrase == uiState.codePhrase) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "Default",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.tertiary,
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
                                label = stringResource(R.string.receive_secret_code),
                                value = uiState.codePhrase,
                                placeholder = stringResource(R.string.receive_code_placeholder),
                                isPassword = true,
                                passwordVisible = !hideCodePhrase,
                                enabled = !isTransferActive,
                                onValueConfirm = {
                                    highlightCodeInput = false
                                    viewModel.updateCodePhrase(it)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(codeFocusRequester)
                            )
                            IconButton(
                                onClick = { hideCodePhrase = !hideCodePhrase },
                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                            ) {
                                Icon(
                                    imageVector = if (hideCodePhrase) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (hideCodePhrase) stringResource(R.string.receive_show_code) else stringResource(R.string.receive_hide_code)
                                )
                            }
                            IconButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text ?: ""
                                    viewModel.updateCodePhrase(clip)
                                },
                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.receive_paste))
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = uiState.codePhrase,
                            onValueChange = {
                                highlightCodeInput = false
                                viewModel.updateCodePhrase(it)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(codeFocusRequester),
                            isError = highlightCodeInput && uiState.codePhrase.isBlank(),
                            enabled = !isTransferActive,
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.receive_code_placeholder)) },
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                            ),
                            visualTransformation = if (hideCodePhrase) PasswordVisualTransformation() else VisualTransformation.None,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.None,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (canReceive && !isTransferActive) {
                                        if (isTransferFinished) {
                                            viewModel.dismissTransferResult()
                                        }
                                        viewModel.startReceive()
                                    }
                                }
                            ),
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { hideCodePhrase = !hideCodePhrase },
                                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(
                                            imageVector = if (hideCodePhrase) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (hideCodePhrase) stringResource(R.string.receive_show_code) else stringResource(R.string.receive_hide_code)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val clip = clipboardManager.getText()?.text ?: ""
                                            if (clip.isBlank()) {
                                                Toast.makeText(context, R.string.quick_clipboard_empty_toast, Toast.LENGTH_SHORT).show()
                                            } else {
                                                viewModel.updateCodePhrase(clip)
                                            }
                                        },
                                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(Icons.Rounded.ContentPaste, contentDescription = stringResource(R.string.receive_paste))
                                    }
                                }
                            }
                        )
                    }

                    // Clean equal-width action tile dock (no ragged FlowRow wrapping)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (hasCamera) {
                            ReceiveCodeActionTile(
                                icon = Icons.Rounded.QrCodeScanner,
                                label = stringResource(R.string.action_scan_qr),
                                enabled = !isTransferActive,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenScanner()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        ReceiveCodeActionTile(
                            icon = Icons.Rounded.Save,
                            label = stringResource(R.string.action_save),
                            enabled = !isTransferActive && uiState.codePhrase.isNotBlank(),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.saveCurrentCode()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ReceiveCodeActionTile(
                            icon = Icons.Rounded.RestartAlt,
                            label = stringResource(R.string.action_clear),
                            enabled = !isTransferActive,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.resetTransfer()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Secondary options fold smoothly when transfer stage expands
                    AnimatedVisibility(
                        visible = !showTransferSection,
                        enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
                        exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // ── Save location row ──
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.sessionOverrideUri != null) stringResource(R.string.receive_save_to_session)
                                               else stringResource(R.string.receive_save_to),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = uiState.receiveLocationLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (uiState.sessionOverrideUri != null) {
                                    IconButton(
                                        onClick = { viewModel.clearSessionOverrideLocation() },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.RestartAlt,
                                            contentDescription = stringResource(R.string.receive_reset_location),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (hasRealDocumentPicker(context, isTree = true)) {
                                            safeLaunchPicker(context) {
                                                folderPickerLauncher.launch(null)
                                            }
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                R.string.folder_picker_unavailable_toast,
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    enabled = !isTransferActive,
                                    shape = CircleShape,
                                    color = if (!isTransferActive) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .tvFocusOutline(shape = CircleShape)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 13.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.receive_change_location),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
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
                                                    viewModel.startReceiveWithCode(savedCode)
                                                },
                                                onCopy = {
                                                    clipboardManager.setText(
                                                        androidx.compose.ui.text.AnnotatedString(savedCode)
                                                    )
                                                    Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                                },
                                                onShare = {
                                                    val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(android.content.Intent.EXTRA_TEXT, savedCode)
                                                        putExtra(android.content.Intent.EXTRA_SUBJECT, "croc code")
                                                    }
                                                    runCatching {
                                                        context.startActivity(android.content.Intent.createChooser(shareIntent, "Share code"))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ──── Expanded Transfer Progress — between code and received files ────
            AnimatedVisibility(
                visible = showTransferSection,
                enter = expandVertically(tween(280, easing = FastOutSlowInEasing)) + fadeIn(tween(240)),
                exit = shrinkVertically(tween(220, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransferProgressCard(
                        state = uiState.transferState,
                        isSending = false,
                        onCancel = { viewModel.cancelTransfer() },
                        onRetryLegacy = { viewModel.retryWithLegacy() },
                        onSwitchToLegacy = { viewModel.switchToLegacyForNextReceive() },
                        activeEngine = uiState.activeEngine,
                        modifier = Modifier.tvDpadScrollable(
                            scrollState = scrollState,
                            shape = MaterialTheme.shapes.large
                        )
                    )
                    if (isTransferFinished) {
                        androidx.compose.material3.FilledTonalButton(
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

            // ──── Received Files ────
            if (uiState.receivedFiles.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.receive_received_files),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${uiState.receivedFiles.size} file${if (uiState.receivedFiles.size > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val filesToShow = if (showAllFiles) uiState.receivedFiles
                        else uiState.receivedFiles.take(MAX_VISIBLE_FILES)

                        filesToShow.forEach { file ->
                            ReceivedFileRow(
                                file = file,
                                onOpen = { openReceivedFile(context, file) },
                                onShare = { shareReceivedFile(context, file) }
                            )
                        }

                        if (uiState.receivedFiles.size > MAX_VISIBLE_FILES) {
                            val remaining = uiState.receivedFiles.size - MAX_VISIBLE_FILES
                            AssistChip(
                                onClick = { showAllFiles = !showAllFiles },
                                label = {
                                    Text(
                                        if (showAllFiles) "Show less"
                                        else "+$remaining more file${if (remaining > 1) "s" else ""}"
                                    )
                                },
                                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small)
                            )
                        }
                    }
                }
            }

            // ──── Received Text ────
            val completedState = uiState.transferState as? CrocTransferState.Completed
            if (completedState?.receivedText != null) {
                val receivedText = completedState.receivedText ?: ""
                val isUrl = receivedText.trim().let {
                    it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.receive_received_text),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatBytes(completedState.totalBytes),
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isUrl) {
                                    IconButton(
                                        onClick = {
                                            try {
                                                val intent = android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(receivedText.trim())
                                                )
                                                context.startActivity(intent)
                                            } catch (_: Exception) {}
                                        },
                                        modifier = Modifier
                                            .size(32.dp)
                                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                    ) {
                                        Icon(
                                            Icons.Rounded.FolderOpen,
                                            contentDescription = "Open URL",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        clipboardManager.setText(
                                            androidx.compose.ui.text.AnnotatedString(receivedText)
                                        )
                                        Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentPaste,
                                        contentDescription = "Copy text",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        androidx.compose.foundation.text.selection.SelectionContainer {
                            Text(
                                text = receivedText,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 12,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.medium)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(12.dp)
                            )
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
private fun ReceivedFileRow(
    file: ReceivedFile,
    onOpen: () -> Unit,
    onShare: () -> Unit
) {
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
                .size(36.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconForFileName(file.name),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                style = MaterialTheme.typography.bodySmall,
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
            onClick = onOpen,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(34.dp)
                .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.FolderOpen,
                    contentDescription = "Open",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Surface(
            onClick = onShare,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(34.dp)
                .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Share,
                    contentDescription = "Share",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedCodeChipWithActions(
    code: String,
    enabled: Boolean,
    onUse: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Box {
        androidx.compose.material3.Surface(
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
                text = { Text(stringResource(R.string.receive_on_code)) },
                onClick = {
                    showMenu = false
                    onUse()
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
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
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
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
        }
    }
}

@Composable
private fun ReceiveCodeActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (enabled) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
    val fg = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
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
                tint = if (enabled) MaterialTheme.colorScheme.tertiary else fg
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

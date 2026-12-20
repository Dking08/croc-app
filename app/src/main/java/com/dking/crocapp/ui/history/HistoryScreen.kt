package com.dking.crocapp.ui.history

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Upload
import com.dking.crocapp.ui.components.iconForFileName
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dking.crocapp.R
import com.dking.crocapp.data.db.TransferHistory
import com.dking.crocapp.data.db.TransferType
import com.dking.crocapp.ui.components.EmptyState
import com.dking.crocapp.ui.components.QrCodeExpandedDialog
import com.dking.crocapp.ui.components.QrCodeImage
import com.dking.crocapp.ui.components.TvEditableFieldRow
import com.dking.crocapp.ui.components.formatBytes
import com.dking.crocapp.ui.receive.openHistoryTransfer
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.tvFocusOutline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = viewModel(),
    onCodeSelected: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val isTv = rememberIsTvDevice()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.nav_history),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            // Search
            if (isTv) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TvEditableFieldRow(
                        label = stringResource(R.string.nav_history),
                        value = uiState.searchQuery,
                        placeholder = stringResource(R.string.history_search_placeholder),
                        onValueConfirm = { viewModel.setSearchQuery(it) },
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { viewModel.setSearchQuery("") },
                            modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.history_clear_search))
                        }
                    }
                }
            } else {
                TextField(
                    value = uiState.searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = if (uiState.searchQuery.isNotBlank()) {
                        {
                            IconButton(
                                onClick = { viewModel.setSearchQuery("") },
                                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.history_clear_search))
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Single-line horizontal tonal filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val selected = uiState.filter == filter
                    Surface(
                        onClick = { viewModel.setFilter(filter) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .height(36.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.04f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val icon = when (filter) {
                                HistoryFilter.ALL -> null
                                HistoryFilter.SENT -> Icons.Rounded.CloudUpload
                                HistoryFilter.RECEIVED -> Icons.Rounded.Download
                                HistoryFilter.STORED -> Icons.Rounded.CloudDone
                                HistoryFilter.FAVORITES -> Icons.Rounded.Star
                            }
                            if (icon != null && selected) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = when (filter) {
                                    HistoryFilter.STORED -> stringResource(R.string.store_filter_label)
                                    else -> filter.name.lowercase().replaceFirstChar { it.uppercase() }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.batches.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.history_empty_title),
                    subtitle = stringResource(R.string.history_empty_subtitle)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = uiState.batches,
                        key = { it.id }
                    ) { batch ->
                        CompactHistoryCard(
                            batch = batch,
                            onOpenTransfer = { transfer -> openHistoryTransfer(context, transfer) },
                            onCodeSelected = onCodeSelected,
                            onCopyCode = {
                                clipboardManager.setText(AnnotatedString(batch.primary.code))
                                Toast.makeText(context, R.string.qr_code_copied, Toast.LENGTH_SHORT).show()
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(batch) },
                            onDelete = { viewModel.deleteBatch(batch) },
                            onRevoke = { viewModel.revokeStoredTransfer(batch.primary) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHistoryCard(
    batch: HistoryBatch,
    onOpenTransfer: (TransferHistory) -> Boolean,
    onCodeSelected: (String) -> Unit,
    onCopyCode: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDelete: () -> Unit,
    onRevoke: () -> Unit
) {
    val transfer = batch.primary
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showMenu by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showRevokeDialog by remember { mutableStateOf(false) }
    var expanded by rememberSaveable(batch.id) { mutableStateOf(false) }

    val canOpenSingle = !batch.isMultiFile &&
        transfer.type == TransferType.RECEIVE &&
        transfer.fileUri != null &&
        transfer.mimeType != null
    val isExpired = transfer.expiresAt != null && System.currentTimeMillis() > transfer.expiresAt
    val isStoreActive = transfer.isStored && !transfer.isRevoked && !isExpired
    val formattedTime = remember(transfer.timestamp) { formatTimestamp(transfer.timestamp) }
    val formattedSize = remember(batch.totalSize) { formatBytes(batch.totalSize) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "historyExpandChevron"
    )

    if (showQrDialog && !transfer.storeLink.isNullOrBlank()) {
        QrCodeExpandedDialog(
            data = transfer.storeLink,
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
                        onRevoke()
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

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.01f),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        onClick = {
            if (batch.isMultiFile) {
                expanded = !expanded
            } else if (transfer.isStored && !transfer.storeLink.isNullOrBlank()) {
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, transfer.storeLink)
                    type = "text/plain"
                }
                try {
                    context.startActivity(Intent.createChooser(sendIntent, null))
                } catch (_: Exception) {}
            } else if (canOpenSingle) {
                onOpenTransfer(transfer)
            } else {
                onCodeSelected(transfer.code)
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Direction icon with tinted background
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                transfer.isStored && transfer.type == TransferType.RECEIVE -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                transfer.isStored -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                transfer.type == TransferType.SEND -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                else -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            transfer.isStored && transfer.type == TransferType.RECEIVE -> Icons.Rounded.CloudDownload
                            transfer.isStored -> Icons.Rounded.CloudUpload
                            transfer.type == TransferType.SEND -> Icons.Rounded.Upload
                            else -> Icons.Rounded.Download
                        },
                        contentDescription = null,
                        tint = when {
                            transfer.isStored && transfer.type == TransferType.RECEIVE -> MaterialTheme.colorScheme.secondary
                            transfer.isStored -> MaterialTheme.colorScheme.primary
                            transfer.type == TransferType.SEND -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.tertiary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 2-line info
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = iconForFileName(transfer.fileName),
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = transfer.fileName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (batch.isMultiFile) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = stringResource(R.string.history_more_files_badge, batch.items.size - 1),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (batch.isFavorite) {
                            Icon(
                                Icons.Rounded.Star,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (transfer.isStored) {
                            when {
                                transfer.type == TransferType.RECEIVE -> {
                                    Text(
                                        text = stringResource(R.string.history_badge_received),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                transfer.isRevoked -> {
                                    Text(
                                        text = stringResource(R.string.store_revoked_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                isExpired -> {
                                    Text(
                                        text = stringResource(R.string.store_expired_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                                else -> {
                                    val expText = formatExpiration(transfer.expiresAt)
                                    Text(
                                        text = if (expText.isNotBlank()) stringResource(R.string.store_expires_in, expText) else stringResource(R.string.history_badge_stored),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (transfer.isStored && !transfer.storeToken.isNullOrBlank()) transfer.storeToken else transfer.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = formattedSize,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }

                if (batch.isMultiFile) {
                    IconButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier
                            .size(34.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(chevronRotation),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 3-dot menu
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .size(36.dp)
                            .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = stringResource(R.string.history_more_options),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        if (transfer.isStored) {
                            if (!transfer.storeLink.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.store_copy_link)) },
                                    onClick = {
                                        showMenu = false
                                        clipboardManager.setText(AnnotatedString(transfer.storeLink))
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.store_share_link)) },
                                    onClick = {
                                        showMenu = false
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, transfer.storeLink)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, null))
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.store_qr_code)) },
                                    onClick = {
                                        showMenu = false
                                        showQrDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                )
                            }
                            if (!transfer.storeToken.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.store_copy_token)) },
                                    onClick = {
                                        showMenu = false
                                        clipboardManager.setText(AnnotatedString(transfer.storeToken))
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp))
                                    }
                                )
                            }
                            if (isStoreActive && !transfer.storeId.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.store_revoke_action)) },
                                    onClick = {
                                        showMenu = false
                                        showRevokeDialog = true
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Block,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                )
                            }
                        } else {
                            DropdownMenuItem(
                                text = { Text(if (canOpenSingle) stringResource(R.string.history_open_file) else stringResource(R.string.history_use_code)) },
                                onClick = {
                                    showMenu = false
                                    if (canOpenSingle) {
                                        onOpenTransfer(transfer)
                                    } else {
                                        onCodeSelected(transfer.code)
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        if (canOpenSingle) Icons.Rounded.FolderOpen else Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.history_copy_code)) },
                                onClick = {
                                    showMenu = false
                                    onCopyCode()
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(if (batch.isFavorite) stringResource(R.string.history_unfavorite) else stringResource(R.string.history_favorite)) },
                            onClick = {
                                showMenu = false
                                onToggleFavorite()
                            },
                            leadingIcon = {
                                Icon(
                                    if (batch.isFavorite) Icons.Rounded.Star else Icons.Outlined.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_delete)) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        )
                    }
                }
            }

            // Expandable batch file list for multi-file transfers
            AnimatedVisibility(
                visible = batch.isMultiFile && expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(130))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    )
                    Text(
                        text = stringResource(R.string.history_batch_files_count, batch.items.size),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    batch.items.forEach { fileEntry ->
                        val canOpenItem = fileEntry.type == TransferType.RECEIVE &&
                            fileEntry.fileUri != null &&
                            fileEntry.mimeType != null
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (canOpenItem) {
                                        Modifier
                                            .clickable { onOpenTransfer(fileEntry) }
                                            .tvFocusOutline(shape = MaterialTheme.shapes.medium)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = iconForFileName(fileEntry.fileName),
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                    tint = if (canOpenItem) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fileEntry.fileName,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = if (canOpenItem && !fileEntry.savedLocation.isNullOrBlank()) {
                                        fileEntry.savedLocation
                                    } else if (fileEntry.fileSize > 0L) {
                                        formatBytes(fileEntry.fileSize)
                                    } else ""
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (canOpenItem) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = stringResource(R.string.history_open_file),
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.tertiary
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

private fun formatExpiration(expiresAt: Long?): String {
    if (expiresAt == null) return ""
    val diff = expiresAt - System.currentTimeMillis()
    if (diff <= 0) return ""
    val hours = diff / 3_600_000
    val days = hours / 24
    val remHours = hours % 24
    return when {
        days > 0 -> "${days}d ${remHours}h"
        hours > 0 -> "${hours}h"
        else -> "${diff / 60_000}m"
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        diff < 604_800_000 -> "${diff / 86_400_000}d ago"
        else -> {
            val sdf = SimpleDateFormat("MMM dd", Locale.getDefault())
            sdf.format(Date(timestamp))
        }
    }
}

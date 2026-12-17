package com.dking.crocapp.ui.components

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.dking.crocapp.R
import com.dking.crocapp.ui.util.safeLaunchPicker
import com.dking.crocapp.ui.util.tvFocusOutline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class LocalPickerMode {
    FILES,
    FOLDER
}

private enum class RootKind {
    INTERNAL,
    DOWNLOADS,
    DOCUMENTS,
    MOVIES,
    PICTURES,
    MUSIC,
    EXTERNAL_USB,
    MEDIA_LIBRARY
}

private data class StorageRoot(
    val label: String,
    val directory: File?,
    val kind: RootKind
) {
    val isMediaStore: Boolean get() = kind == RootKind.MEDIA_LIBRARY
}

private data class PickerEntry(
    val name: String,
    val uri: Uri,
    val file: File?,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val childCount: Int? = null,
    val subtitle: String? = null
)

@Composable
fun LocalFilePickerDialog(
    mode: LocalPickerMode,
    onDismissRequest: () -> Unit,
    onFilesSelected: (List<Uri>) -> Unit = {},
    onFolderSelected: (File) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val requiredPermissions = remember { requiredStoragePermissions() }
    var hasPermission by remember {
        mutableStateOf(hasAnyStoragePermission(context, requiredPermissions))
    }
    var hasAllFilesAccess by remember {
        mutableStateOf(isAllFilesAccessGranted())
    }
    val declaresManageExternalStorage = remember(context) {
        hasDeclaredPermission(context, "android.permission.MANAGE_EXTERNAL_STORAGE")
    }
    var requestedOnce by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = hasAnyStoragePermission(context, requiredPermissions)
        refreshNonce++
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val permNow = hasAnyStoragePermission(context, requiredPermissions)
                val allFilesNow = isAllFilesAccessGranted()
                if (permNow != hasPermission || allFilesNow != hasAllFilesAccess) {
                    hasPermission = permNow
                    hasAllFilesAccess = allFilesNow
                    refreshNonce++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !requestedOnce) {
            requestedOnce = true
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val roots = remember(context, mode, refreshNonce) {
        discoverStorageRoots(context, includeMediaStore = mode == LocalPickerMode.FILES)
    }
    var selectedRoot by remember(roots) { mutableStateOf(roots.firstOrNull()) }
    var currentDir by remember(selectedRoot) { mutableStateOf(selectedRoot?.directory) }
    var isLoading by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf<List<PickerEntry>>(emptyList()) }
    var cachedMediaFiles by remember(hasPermission, hasAllFilesAccess, refreshNonce) {
        mutableStateOf<List<PickerEntry>?>(null)
    }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    LaunchedEffect(hasPermission, hasAllFilesAccess, refreshNonce, selectedRoot, currentDir, mode) {
        isLoading = true
        val (loadedEntries, updatedMediaCache) = withContext(Dispatchers.IO) {
            val mediaFiles = if (mode == LocalPickerMode.FILES) {
                cachedMediaFiles ?: queryAllMediaStoreFiles(context)
            } else {
                emptyList()
            }
            val root = selectedRoot
            val list = if (root?.isMediaStore == true) {
                mediaFiles
            } else {
                listDirectoryWithMediaFallback(
                    directory = currentDir,
                    directoriesOnly = mode == LocalPickerMode.FOLDER,
                    mediaFiles = mediaFiles
                )
            }
            list to if (mode == LocalPickerMode.FILES) mediaFiles else cachedMediaFiles
        }
        cachedMediaFiles = updatedMediaCache
        entries = loadedEntries
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 920.dp)
                .fillMaxHeight(0.88f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        Icon(
                            imageVector = if (mode == LocalPickerMode.FOLDER) Icons.Rounded.FolderOpen else Icons.AutoMirrored.Rounded.DriveFileMove,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(
                                if (mode == LocalPickerMode.FOLDER) R.string.local_picker_title_folder
                                else R.string.local_picker_title_files
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                }

                // Permission banners (shown only when needed)
                if (!hasPermission) {
                    PermissionBanner(
                        message = stringResource(R.string.local_picker_permission_needed),
                        buttonText = stringResource(R.string.local_picker_grant_permission),
                        onClick = { permissionLauncher.launch(requiredPermissions) }
                    )
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && declaresManageExternalStorage && !hasAllFilesAccess) {
                    PermissionBanner(
                        message = stringResource(R.string.local_picker_all_files_access_needed),
                        buttonText = stringResource(R.string.local_picker_allow_all_files),
                        onClick = { launchAllFilesAccessSettings(context) }
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                // Responsive Explorer Body: 2-pane sidebar on TV/wide screens, top chips on narrow phones
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val useSidebar = maxWidth >= 560.dp

                    val explorerPane: @Composable (Modifier) -> Unit = { paneModifier ->
                        Column(
                            modifier = paneModifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Current path bar
                            val pathLabel = if (selectedRoot?.isMediaStore == true) {
                                selectedRoot?.label.orEmpty()
                            } else {
                                currentDir?.absolutePath.orEmpty()
                            }
                            if (pathLabel.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pathLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (entries.size == 1) stringResource(R.string.local_picker_folder_items_one, 1)
                                        else stringResource(R.string.local_picker_folder_items_many, entries.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (isLoading) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }

                            val parentDir = currentDir?.parentFile
                            val rootDir = selectedRoot?.directory
                            val canGoUp = selectedRoot?.isMediaStore != true &&
                                currentDir != null &&
                                rootDir != null &&
                                currentDir?.absolutePath != rootDir.absolutePath &&
                                parentDir != null &&
                                parentDir.canRead()

                            if (!isLoading && !canGoUp && entries.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.local_picker_empty_dir),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (canGoUp && parentDir != null) {
                                        item(key = "__parent__") {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.01f)
                                                    .clip(MaterialTheme.shapes.medium)
                                                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                    .clickable { currentDir = parentDir }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ArrowUpward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = stringResource(R.string.local_picker_parent_dir),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    items(
                                        items = entries,
                                        key = { it.uri.toString() + "_" + it.isDirectory }
                                    ) { entry ->
                                        val isChecked = !entry.isDirectory && selectedUris.contains(entry.uri)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.01f)
                                                .clip(MaterialTheme.shapes.medium)
                                                .background(
                                                    if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                                    else MaterialTheme.colorScheme.surfaceContainerLow
                                                )
                                                .clickable {
                                                    if (entry.isDirectory && entry.file != null) {
                                                        currentDir = entry.file
                                                    } else if (mode == LocalPickerMode.FILES) {
                                                        if (isChecked) selectedUris.remove(entry.uri)
                                                        else selectedUris.add(entry.uri)
                                                    }
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (entry.isDirectory) Icons.Rounded.Folder else iconForFileName(entry.name),
                                                contentDescription = null,
                                                tint = if (entry.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = entry.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (entry.isDirectory || isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                val detail = buildString {
                                                    if (entry.isDirectory && entry.childCount != null) {
                                                        append(
                                                            if (entry.childCount == 1) stringResource(R.string.local_picker_folder_items_one, 1)
                                                            else stringResource(R.string.local_picker_folder_items_many, entry.childCount)
                                                        )
                                                    } else {
                                                        if (entry.sizeBytes > 0L) {
                                                            append(formatBytes(entry.sizeBytes))
                                                        }
                                                        if (!entry.subtitle.isNullOrBlank()) {
                                                            if (isNotEmpty()) append(" • ")
                                                            append(entry.subtitle)
                                                        }
                                                    }
                                                }
                                                if (detail.isNotBlank()) {
                                                    Text(
                                                        text = detail,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (!entry.isDirectory && mode == LocalPickerMode.FILES) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = null
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (useSidebar) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .width(210.dp)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item(key = "__sidebar_header__") {
                                    Text(
                                        text = stringResource(R.string.local_picker_sidebar_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                items(
                                    items = roots,
                                    key = { "${it.kind}_${it.directory?.absolutePath ?: "media"}" }
                                ) { root ->
                                    val isSelected = selectedRoot == root
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.02f)
                                            .clip(MaterialTheme.shapes.medium)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceContainerLow
                                            )
                                            .clickable {
                                                selectedRoot = root
                                                currentDir = root.directory
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = iconForRootKind(root.kind),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = root.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            explorerPane(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (roots.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    roots.forEach { root ->
                                        FilterChip(
                                            selected = selectedRoot == root,
                                            onClick = {
                                                selectedRoot = root
                                                currentDir = root.directory
                                            },
                                            label = { Text(root.label) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = iconForRootKind(root.kind),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small)
                                        )
                                    }
                                }
                            }
                            explorerPane(Modifier.weight(1f))
                        }
                    }
                }

                // Bottom action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }

                    if (mode == LocalPickerMode.FOLDER) {
                        val activeDir = currentDir
                        Button(
                            onClick = {
                                if (activeDir != null) {
                                    onFolderSelected(activeDir)
                                }
                            },
                            enabled = activeDir != null && activeDir.canRead(),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.local_picker_use_this_folder))
                        }
                    } else {
                        if (selectedUris.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { selectedUris.clear() },
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                            ) {
                                Text(stringResource(R.string.action_clear))
                            }
                        }
                        Button(
                            onClick = {
                                if (selectedUris.isNotEmpty()) {
                                    onFilesSelected(selectedUris.toList())
                                }
                            },
                            enabled = selectedUris.isNotEmpty(),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                        ) {
                            Text(stringResource(R.string.local_picker_confirm_files, selectedUris.size))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionBanner(
    message: String,
    buttonText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Button(
            onClick = onClick,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.medium)
        ) {
            Text(buttonText)
        }
    }
}

private fun iconForRootKind(kind: RootKind): ImageVector {
    return when (kind) {
        RootKind.INTERNAL -> Icons.Rounded.Storage
        RootKind.DOWNLOADS -> Icons.Rounded.Download
        RootKind.DOCUMENTS -> Icons.Rounded.Description
        RootKind.MOVIES -> Icons.Rounded.Movie
        RootKind.PICTURES -> Icons.Rounded.Image
        RootKind.MUSIC -> Icons.Rounded.AudioFile
        RootKind.EXTERNAL_USB -> Icons.Rounded.Storage
        RootKind.MEDIA_LIBRARY -> Icons.Rounded.PermMedia
    }
}

private fun iconForFileName(name: String): ImageVector {
    return when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "mkv", "avi", "mov", "webm", "m4v" -> Icons.Rounded.VideoFile
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic" -> Icons.Rounded.Image
        "mp3", "wav", "flac", "aac", "ogg", "m4a" -> Icons.Rounded.AudioFile
        else -> Icons.Rounded.InsertDriveFile
    }
}

private fun requiredStoragePermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        arrayOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
            Manifest.permission.READ_MEDIA_AUDIO
        )
    } else {
        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }
}

private fun hasAnyStoragePermission(context: Context, permissions: Array<String>): Boolean {
    return permissions.any { perm ->
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }
}

private fun isAllFilesAccessGranted(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        true
    }
}

private fun hasDeclaredPermission(context: Context, permission: String): Boolean {
    return runCatching {
        val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        }
        packageInfo.requestedPermissions?.any { it == permission } == true
    }.getOrDefault(false)
}

private fun launchAllFilesAccessSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
    val appSpecific = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:${context.packageName}")
    )
    safeLaunchPicker(context) {
        if (appSpecific.resolveActivity(context.packageManager) != null) {
            context.startActivity(appSpecific)
        } else {
            context.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }
}

private fun discoverStorageRoots(context: Context, includeMediaStore: Boolean): List<StorageRoot> {
    val roots = mutableListOf<StorageRoot>()
    val seenPaths = mutableSetOf<String>()

    fun addDirRoot(label: String, dir: File?, kind: RootKind) {
        if (dir != null && dir.exists() && dir.canRead() && seenPaths.add(dir.absolutePath)) {
            roots.add(StorageRoot(label, dir, kind))
        }
    }

    // Start on Internal Storage so the user sees the full top-level folder tree right away
    addDirRoot(
        context.getString(R.string.local_picker_internal_storage),
        Environment.getExternalStorageDirectory(),
        RootKind.INTERNAL
    )
    addDirRoot(
        context.getString(R.string.local_picker_downloads),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        RootKind.DOWNLOADS
    )
    addDirRoot(
        context.getString(R.string.local_picker_documents),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
        RootKind.DOCUMENTS
    )
    addDirRoot(
        context.getString(R.string.local_picker_movies),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
        RootKind.MOVIES
    )
    addDirRoot(
        context.getString(R.string.local_picker_pictures),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
        RootKind.PICTURES
    )
    addDirRoot(
        context.getString(R.string.local_picker_music),
        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
        RootKind.MUSIC
    )

    // Discover mounted USB / SD volumes via StorageManager (API 30+) and /storage/*
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        storageManager?.storageVolumes?.forEach { volume ->
            val dir = volume.directory
            if (dir != null && !volume.isPrimary && dir.exists() && dir.canRead() && seenPaths.add(dir.absolutePath)) {
                val label = volume.getDescription(context)?.takeIf { it.isNotBlank() }
                    ?: "${context.getString(R.string.local_picker_usb_storage)} (${dir.name})"
                roots.add(StorageRoot(label, dir, RootKind.EXTERNAL_USB))
            }
        }
    }

    val candidateVolumes = mutableListOf<File>()
    context.getExternalFilesDirs(null).filterNotNull().forEach { appDir ->
        var current: File? = appDir
        while (current != null && current.parentFile != null && current.parentFile?.absolutePath != "/storage") {
            current = current.parentFile
        }
        if (current != null && current.parentFile?.absolutePath == "/storage") {
            candidateVolumes.add(current)
        }
    }
    File("/storage").listFiles()?.forEach { candidateVolumes.add(it) }

    candidateVolumes.forEach { volume ->
        val name = volume.name
        if (name != "emulated" && name != "self" && volume.exists() && volume.isDirectory && volume.canRead()) {
            if (seenPaths.add(volume.absolutePath)) {
                roots.add(StorageRoot("${context.getString(R.string.local_picker_usb_storage)} ($name)", volume, RootKind.EXTERNAL_USB))
            }
        }
    }

    if (includeMediaStore) {
        roots.add(StorageRoot(context.getString(R.string.local_picker_recent_files), directory = null, kind = RootKind.MEDIA_LIBRARY))
    }

    return roots
}

private fun listDirectoryWithMediaFallback(
    directory: File?,
    directoriesOnly: Boolean,
    mediaFiles: List<PickerEntry>
): List<PickerEntry> {
    if (directory == null || !directory.exists() || !directory.isDirectory) return emptyList()

    val directChildren = directory.listFiles().orEmpty()
        .filter { !it.name.startsWith(".") }
        .filter { it.isDirectory || (!directoriesOnly && it.isFile) }
        .map { file ->
            val childCount = if (file.isDirectory) {
                file.listFiles()?.count { !it.name.startsWith(".") }
            } else null
            PickerEntry(
                name = file.name,
                uri = Uri.fromFile(file),
                file = file,
                isDirectory = file.isDirectory,
                sizeBytes = if (file.isFile) file.length() else 0L,
                childCount = childCount
            )
        }

    if (directoriesOnly) {
        return directChildren.sortedBy { it.name.lowercase() }
    }

    val existingNames = directChildren.mapTo(mutableSetOf()) { it.name.lowercase() }
    val targetPath = directory.absolutePath.trimEnd('/')
    val primaryRoot = Environment.getExternalStorageDirectory()?.absolutePath?.trimEnd('/').orEmpty()
    val relativeTarget = if (primaryRoot.isNotEmpty() && targetPath.startsWith(primaryRoot)) {
        targetPath.removePrefix(primaryRoot).trim('/')
    } else null

    val mediaMatches = if (relativeTarget != null) {
        mediaFiles.filter { entry ->
            (entry.subtitle?.trim('/') ?: "").equals(relativeTarget, ignoreCase = true) &&
                existingNames.add(entry.name.lowercase())
        }
    } else {
        emptyList()
    }

    return (directChildren + mediaMatches)
        .sortedWith(compareBy<PickerEntry>({ !it.isDirectory }, { it.name.lowercase() }))
}

private fun queryAllMediaStoreFiles(context: Context): List<PickerEntry> {
    val results = mutableListOf<PickerEntry>()
    val seenKeys = mutableSetOf<String>()

    val collections = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL))
        }
        add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
        add(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
        add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        add(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Files.getContentUri("external")
            }
        )
    }

    for (collection in collections) {
        if (results.size >= 400) break
        queryCollection(context, collection, results, seenKeys)
    }
    return results
}

private fun queryCollection(
    context: Context,
    collection: Uri,
    out: MutableList<PickerEntry>,
    seenKeys: MutableSet<String>
) {
    val hasRelativePath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val projection = buildList {
        add(MediaStore.MediaColumns._ID)
        add(MediaStore.MediaColumns.DISPLAY_NAME)
        add(MediaStore.MediaColumns.SIZE)
        add(MediaStore.MediaColumns.MIME_TYPE)
        @Suppress("DEPRECATION")
        add(MediaStore.MediaColumns.DATA)
        if (hasRelativePath) {
            add(MediaStore.MediaColumns.RELATIVE_PATH)
        }
    }.toTypedArray()

    val sortOrder = "${MediaStore.MediaColumns.DATE_MODIFIED} DESC"
    runCatching {
        context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
            val mimeCol = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
            val relCol = if (hasRelativePath) cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH) else -1

            val primaryRoot = Environment.getExternalStorageDirectory()?.absolutePath?.trimEnd('/').orEmpty()

            while (cursor.moveToNext() && out.size < 400) {
                if (idCol < 0) continue
                val id = cursor.getLong(idCol)
                val rawData = if (dataCol >= 0) cursor.getString(dataCol) else null
                val rawName = if (nameCol >= 0) cursor.getString(nameCol) else null
                val name = rawName?.takeIf { it.isNotBlank() }
                    ?: rawData?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                    ?: continue
                if (name.startsWith(".")) continue

                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                if (mime.isNullOrBlank() && size == 0L) continue

                val relPath = when {
                    relCol >= 0 -> cursor.getString(relCol)?.trim('/')
                    rawData != null && primaryRoot.isNotEmpty() && rawData.startsWith(primaryRoot) ->
                        rawData.substringBeforeLast('/').removePrefix(primaryRoot).trim('/')
                    else -> null
                }

                val dedupKey = "${name.lowercase()}|$size|${relPath.orEmpty().lowercase()}"
                if (!seenKeys.add(dedupKey)) continue

                val uri = ContentUris.withAppendedId(collection, id)
                out.add(
                    PickerEntry(
                        name = name,
                        uri = uri,
                        file = null,
                        isDirectory = false,
                        sizeBytes = size,
                        subtitle = relPath
                    )
                )
            }
        }
    }
}

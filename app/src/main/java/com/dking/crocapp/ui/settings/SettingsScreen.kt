package com.dking.crocapp.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dking.crocapp.BuildConfig
import com.dking.crocapp.R
import com.dking.crocapp.ui.components.TvEditableFieldRow
import com.dking.crocapp.ui.components.TvTextEditDialog
import com.dking.crocapp.ui.util.hasRealDocumentPicker
import com.dking.crocapp.ui.util.rememberIsTvDevice
import com.dking.crocapp.ui.util.resolveTreeFolderLabel
import com.dking.crocapp.ui.util.safeLaunchPicker
import com.dking.crocapp.ui.util.tvFocusOutline
import com.dking.crocapp.ui.util.tvFocusableInfo

private const val MAX_VISIBLE_CODES = 6

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isTv = rememberIsTvDevice()
    var relayPasswordVisible by remember { mutableStateOf(false) }
    var defaultCodeVisible by remember { mutableStateOf(false) }
    var savedCodeDraft by remember { mutableStateOf("") }
    var showAddSavedCodeDialog by remember { mutableStateOf(false) }
    var showAllCodes by remember { mutableStateOf(false) }
    var showResetAdvancedDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.settings_title),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // App Header Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusableInfo(shape = MaterialTheme.shapes.large),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.croc_icon),
                            contentDescription = "croc-app icon",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape),
                            tint = Color.Unspecified
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} • croc " + stringResource(R.string.settings_croc_version_value),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Appearance
            SettingsSection(icon = Icons.Rounded.Palette, title = stringResource(R.string.settings_appearance)) {
                DropdownSetting(
                    label = stringResource(R.string.settings_theme_label),
                    value = prefs.themeMode,
                    options = listOf("system", "light", "dark"),
                    onValueChange = { viewModel.updateThemeMode(it) }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                SwitchSetting(
                    icon = Icons.Rounded.Palette,
                    label = stringResource(R.string.settings_amoled_dark),
                    description = stringResource(R.string.settings_amoled_dark_full_desc),
                    checked = prefs.amoledDark,
                    onCheckedChange = { viewModel.updateAmoledDark(it) }
                )
            }

            // Language — reads supported locales from locale_config.xml
            run {
                val context = LocalContext.current
                // Parse locale_config.xml to get only OUR app's supported locales
                val availableLocales = remember {
                    try {
                        val parser = context.resources.getXml(R.xml.locale_config)
                        val locales = mutableListOf<String>()
                        var eventType = parser.eventType
                        while (eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                            if (eventType == org.xmlpull.v1.XmlPullParser.START_TAG && parser.name == "locale") {
                                parser.getAttributeValue("http://schemas.android.com/apk/res/android", "name")
                                    ?.let { locales.add(it) }
                            }
                            eventType = parser.next()
                        }
                        parser.close()
                        locales.sorted()
                    } catch (_: Exception) {
                        emptyList()
                    }
                }

                // Only show the picker if there are 2+ languages
                if (availableLocales.size > 1) {
                    val currentLocaleList = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales()
                    val activeTag = if (currentLocaleList.isEmpty) "system"
                    else currentLocaleList.get(0)?.toLanguageTag() ?: "system"

                    val currentCode = when {
                        activeTag == "system" -> "system"
                        availableLocales.contains(activeTag) -> activeTag
                        else -> {
                            val lang = activeTag.split("-")[0]
                            availableLocales.find { it == lang || it.startsWith("$lang-") } ?: "system"
                        }
                    }

                    val systemDefaultLabel = stringResource(R.string.settings_language_system)
                    val displayNames = remember(availableLocales, systemDefaultLabel) {
                        val map = mutableMapOf("system" to systemDefaultLabel)
                        availableLocales.forEach { code ->
                            map[code] = getLocaleDisplayName(code)
                        }
                        map
                    }

                    SettingsSection(icon = Icons.Rounded.Cloud, title = stringResource(R.string.settings_language)) {
                        DropdownSetting(
                            label = stringResource(R.string.settings_language_label),
                            value = currentCode,
                            options = listOf("system") + availableLocales,
                            displayTransform = { displayNames[it] ?: it },
                            onValueChange = { code ->
                                if (code == "system") {
                                    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                                        androidx.core.os.LocaleListCompat.getEmptyLocaleList()
                                    )
                                } else {
                                    androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                                        androidx.core.os.LocaleListCompat.forLanguageTags(code)
                                    )
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_language_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Secret Codes
            SettingsSection(icon = Icons.Rounded.Security, title = stringResource(R.string.settings_secret_codes)) {
                PasswordTextFieldSetting(
                    label = stringResource(R.string.settings_default_secret_code),
                    value = prefs.defaultCodePhrase,
                    onValueChange = { viewModel.updateDefaultCodePhrase(it) },
                    placeholder = stringResource(R.string.settings_code_placeholder),
                    visible = defaultCodeVisible,
                    onToggleVisibility = { defaultCodeVisible = !defaultCodeVisible }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                if (isTv) {
                    FilledTonalButton(
                        onClick = { showAddSavedCodeDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusOutline(shape = MaterialTheme.shapes.large),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_add_saved_code))
                    }
                    if (showAddSavedCodeDialog) {
                        TvTextEditDialog(
                            title = stringResource(R.string.settings_add_saved_code),
                            initialValue = "",
                            placeholder = stringResource(R.string.settings_code_example_placeholder),
                            onDismiss = { showAddSavedCodeDialog = false },
                            onConfirm = { newCode ->
                                showAddSavedCodeDialog = false
                                if (newCode.isNotBlank()) {
                                    viewModel.saveCodePhrase(newCode)
                                }
                            }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = savedCodeDraft,
                            onValueChange = { savedCodeDraft = it },
                            label = { Text(stringResource(R.string.settings_add_saved_code)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.settings_code_example_placeholder)) },
                            shape = MaterialTheme.shapes.large
                        )
                        FilledTonalButton(
                            onClick = {
                                viewModel.saveCodePhrase(savedCodeDraft)
                                savedCodeDraft = ""
                            },
                            enabled = savedCodeDraft.isNotBlank(),
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                if (prefs.savedCodePhrases.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    val codesToShow = if (showAllCodes) prefs.savedCodePhrases
                    else prefs.savedCodePhrases.take(MAX_VISIBLE_CODES)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        codesToShow.forEach { code ->
                            SavedCodeRow(
                                code = code,
                                onDelete = { viewModel.deleteCodePhrase(code) }
                            )
                        }
                    }

                    if (prefs.savedCodePhrases.size > MAX_VISIBLE_CODES) {
                        val remaining = prefs.savedCodePhrases.size - MAX_VISIBLE_CODES
                        FilledTonalButton(
                            onClick = { showAllCodes = !showAllCodes },
                            modifier = Modifier
                                .fillMaxWidth()
                                .tvFocusOutline(shape = MaterialTheme.shapes.large),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(
                                if (showAllCodes) stringResource(R.string.settings_show_less)
                                else stringResource(R.string.settings_show_all_codes, prefs.savedCodePhrases.size)
                            )
                        }
                    }
                }
            }

            // Quick Transfer
            SettingsSection(icon = Icons.Rounded.Speed, title = stringResource(R.string.settings_quick_transfer)) {
                TextFieldSetting(
                    label = stringResource(R.string.settings_quick_send_code_label),
                    value = prefs.quickSendCode,
                    onValueChange = { viewModel.updateQuickSendCode(it) },
                    placeholder = if (prefs.defaultCodePhrase.isNotBlank())
                        stringResource(R.string.settings_quick_using_default, prefs.defaultCodePhrase)
                    else stringResource(R.string.settings_quick_leave_blank)
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                TextFieldSetting(
                    label = stringResource(R.string.settings_quick_receive_code_label),
                    value = prefs.quickReceiveCode,
                    onValueChange = { viewModel.updateQuickReceiveCode(it) },
                    placeholder = if (prefs.defaultCodePhrase.isNotBlank())
                        stringResource(R.string.settings_quick_using_default, prefs.defaultCodePhrase)
                    else stringResource(R.string.settings_quick_leave_blank)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_quick_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Storage / Receive Location
            val context = LocalContext.current
            val receiveLocationPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocumentTree()
            ) { uri: Uri? ->
                if (uri != null) {
                    // Persist read/write access across reboots
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    )
                    viewModel.updateReceiveLocation(uri.toString())
                }
            }

            SettingsSection(icon = Icons.Rounded.FolderOpen, title = stringResource(R.string.settings_storage)) {
                val conflictOverwriteLabel = stringResource(R.string.settings_receive_conflict_overwrite)
                val conflictRenameLabel = stringResource(R.string.settings_receive_conflict_rename)
                DropdownSetting(
                    label = stringResource(R.string.settings_receive_conflict_strategy),
                    value = prefs.receiveConflictStrategy,
                    options = listOf("rename", "overwrite"),
                    displayTransform = { if (it == "rename") conflictRenameLabel else conflictOverwriteLabel },
                    onValueChange = { viewModel.updateReceiveConflictStrategy(it) }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_receive_conflict_strategy_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )

                val currentUri = prefs.receiveLocationUri
                val customFolderLabel = stringResource(R.string.settings_receive_location_custom)
                val defaultLabel = stringResource(R.string.settings_receive_location_default)
                val displayPath = remember(currentUri, customFolderLabel, defaultLabel) {
                    val parsed = currentUri.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    resolveTreeFolderLabel(
                        context = context,
                        treeUri = parsed,
                        defaultLabel = defaultLabel,
                        fallbackLabel = customFolderLabel
                    )
                }

                Text(
                    text = stringResource(R.string.settings_receive_location),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = displayPath,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (hasRealDocumentPicker(context, isTree = true)) {
                                safeLaunchPicker(context) {
                                    receiveLocationPicker.launch(null)
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    R.string.folder_picker_unavailable_toast,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .tvFocusOutline(shape = MaterialTheme.shapes.large),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (currentUri.isBlank()) stringResource(R.string.settings_choose_folder) else stringResource(R.string.settings_change_folder))
                    }
                    if (currentUri.isNotBlank()) {
                        FilledTonalButton(
                            onClick = { viewModel.clearReceiveLocation() },
                            modifier = Modifier
                                .weight(1f)
                                .tvFocusOutline(shape = MaterialTheme.shapes.large),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_reset_folder))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.settings_receive_location_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Advanced Settings Toggle Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .tvFocusOutline(shape = MaterialTheme.shapes.large, focusedScale = 1.01f)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { viewModel.updateShowAdvancedSettings(!prefs.showAdvancedSettings) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_advanced_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_advanced_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center
                        ) {
                            if (prefs.hasCustomAdvancedSettings) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_advanced_customized_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            Switch(
                                checked = prefs.showAdvancedSettings,
                                onCheckedChange = null
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = prefs.showAdvancedSettings && prefs.hasCustomAdvancedSettings,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { showResetAdvancedDialog = true },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(36.dp)
                                        .tvFocusOutline(shape = MaterialTheme.shapes.large)
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.settings_advanced_revert_defaults),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Advanced Settings Sections (Collapsible)
            AnimatedVisibility(
                visible = prefs.showAdvancedSettings,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Relay Settings
                    SettingsSection(icon = Icons.Rounded.Cloud, title = stringResource(R.string.settings_relay_server)) {
                        TextFieldSetting(
                            label = stringResource(R.string.settings_relay_address_label),
                            value = prefs.relayAddress,
                            onValueChange = { viewModel.updateRelayAddress(it) },
                            placeholder = stringResource(R.string.settings_relay_automatic)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        TextFieldSetting(
                            label = stringResource(R.string.settings_relay6_address),
                            value = prefs.relay6Address,
                            onValueChange = { viewModel.updateRelay6Address(it) },
                            placeholder = stringResource(R.string.settings_relay6_placeholder)
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        PasswordTextFieldSetting(
                            label = stringResource(R.string.settings_relay_password_label),
                            value = prefs.relayPassword,
                            onValueChange = { viewModel.updateRelayPassword(it) },
                            placeholder = "pass123",
                            visible = relayPasswordVisible,
                            onToggleVisibility = { relayPasswordVisible = !relayPasswordVisible }
                        )
                    }

                    // Proxy & Privacy
                    SettingsSection(icon = Icons.Rounded.Security, title = stringResource(R.string.settings_proxy_privacy)) {
                        TextFieldSetting(
                            label = stringResource(R.string.settings_socks5_proxy),
                            value = prefs.socks5Proxy,
                            onValueChange = { viewModel.updateSocks5Proxy(it) },
                            placeholder = stringResource(R.string.settings_socks5_proxy_placeholder)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_socks5_proxy_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        TextFieldSetting(
                            label = stringResource(R.string.settings_http_proxy),
                            value = prefs.httpProxy,
                            onValueChange = { viewModel.updateHttpProxy(it) },
                            placeholder = stringResource(R.string.settings_http_proxy_placeholder)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_http_proxy_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Network
                    SettingsSection(icon = Icons.Rounded.Wifi, title = stringResource(R.string.settings_network)) {
                        SwitchSetting(
                            icon = Icons.Rounded.Wifi,
                            label = stringResource(R.string.settings_local_only),
                            description = stringResource(R.string.settings_local_only_desc),
                            checked = prefs.forceLocal,
                            onCheckedChange = { viewModel.updateForceLocal(it) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        SwitchSetting(
                            icon = Icons.Rounded.Cloud,
                            label = stringResource(R.string.settings_builtin_dns),
                            description = stringResource(R.string.settings_builtin_dns_desc),
                            checked = prefs.useInternalDns,
                            onCheckedChange = { viewModel.updateUseInternalDns(it) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        TextFieldSetting(
                            label = stringResource(R.string.settings_sender_ip),
                            value = prefs.senderIp,
                            onValueChange = { viewModel.updateSenderIp(it) },
                            placeholder = stringResource(R.string.settings_sender_ip_placeholder)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_sender_ip_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        TextFieldSetting(
                            label = stringResource(R.string.settings_multicast_address_label),
                            value = prefs.multicastAddress,
                            onValueChange = { viewModel.updateMulticastAddress(it) },
                            placeholder = "239.255.255.250"
                        )
                    }

                    // Encryption
                    SettingsSection(icon = Icons.Rounded.Security, title = stringResource(R.string.settings_encryption)) {
                        val autoPakeLabel = stringResource(R.string.settings_pake_auto)
                        DropdownSetting(
                            label = stringResource(R.string.settings_pake_curve_label),
                            value = prefs.pakeCurve.ifBlank { "auto" },
                            options = listOf("auto", "p256", "p384", "p521", "siec", "ed25519"),
                            displayTransform = {
                                if (it == "auto") autoPakeLabel else it
                            },
                            onValueChange = { viewModel.updatePakeCurve(it) }
                        )
                        SwitchSetting(
                            icon = Icons.Rounded.Security,
                            label = stringResource(R.string.settings_verify_transfer_words),
                            description = stringResource(R.string.settings_verify_transfer_words_desc),
                            checked = prefs.verifyTransferWords,
                            onCheckedChange = { viewModel.updateVerifyTransferWords(it) }
                        )
                    }

                    // Transfer
                    SettingsSection(icon = Icons.Rounded.Speed, title = stringResource(R.string.settings_transfer_options_label)) {
                        val transportAutoLabel = stringResource(R.string.transport_auto)
                        val transportDerpLabel = stringResource(R.string.transport_derp)
                        val transportRelayLabel = stringResource(R.string.transport_relay)
                        DropdownSetting(
                            label = stringResource(R.string.settings_transfer_transport_label),
                            value = prefs.transferTransport,
                            options = listOf("auto", "derp", "relay"),
                            displayTransform = {
                                when (it) {
                                    "derp" -> transportDerpLabel
                                    "relay" -> transportRelayLabel
                                    else -> transportAutoLabel
                                }
                            },
                            onValueChange = { viewModel.updateTransferTransport(it) }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_transfer_transport_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        DropdownSetting(
                            label = stringResource(R.string.settings_hash_algorithm),
                            value = prefs.hashAlgorithm,
                            options = listOf("xxhash", "imohash", "md5", "highway"),
                            onValueChange = { viewModel.updateHashAlgorithm(it) }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_hash_algorithm_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        SwitchSetting(
                            icon = Icons.Rounded.Speed,
                            label = stringResource(R.string.settings_disable_multiplexing),
                            description = stringResource(R.string.settings_disable_multiplexing_desc),
                            checked = prefs.disableMultiplexing,
                            onCheckedChange = { viewModel.updateDisableMultiplexing(it) }
                        )
                        if (!prefs.disableMultiplexing) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 2.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            DropdownSetting(
                                label = stringResource(R.string.settings_transfer_ports),
                                value = prefs.transferPorts,
                                options = listOf("1", "2", "4", "6", "8"),
                                onValueChange = { viewModel.updateTransferPorts(it) }
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_transfer_ports_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        SwitchSetting(
                            icon = Icons.Rounded.Speed,
                            label = stringResource(R.string.settings_disable_compression_label),
                            description = stringResource(R.string.settings_disable_compression_full_desc),
                            checked = prefs.disableCompression,
                            onCheckedChange = { viewModel.updateDisableCompression(it) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        SwitchSetting(
                            icon = Icons.Rounded.FolderOpen,
                            label = stringResource(R.string.settings_zip_folder),
                            description = stringResource(R.string.settings_zip_folder_desc),
                            checked = prefs.zipFolderBeforeSend,
                            onCheckedChange = { viewModel.updateZipFolderBeforeSend(it) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                        SwitchSetting(
                            icon = Icons.Rounded.History,
                            label = stringResource(R.string.settings_try_legacy_first),
                            description = stringResource(R.string.settings_try_legacy_first_desc),
                            checked = prefs.tryLegacyFirst,
                            onCheckedChange = { viewModel.updateTryLegacyFirst(it) }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 2.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        TextFieldSetting(
                            label = stringResource(R.string.settings_upload_speed_limit),
                            value = prefs.uploadThrottle,
                            onValueChange = { viewModel.updateUploadThrottle(it) },
                            placeholder = stringResource(R.string.settings_upload_speed_placeholder)
                        )
                        if (viewModel.isLegacyBinaryCached()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.settings_clear_legacy_binary),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_clear_legacy_binary_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                FilledTonalButton(
                                    onClick = { viewModel.clearLegacyBinary() },
                                    shape = MaterialTheme.shapes.large,
                                    modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.settings_clear_legacy_button))
                                }
                            }
                        }
                    }

                    // Stored Transfers (croc v11)
                    SettingsSection(
                        icon = Icons.Rounded.CloudUpload,
                        title = stringResource(R.string.settings_stored_transfers_title)
                    ) {
                        TextFieldSetting(
                            label = stringResource(R.string.settings_custom_store_url),
                            value = prefs.customStoreUrl,
                            onValueChange = { viewModel.updateCustomStoreUrl(it) },
                            placeholder = stringResource(R.string.settings_custom_store_url_placeholder)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_custom_store_url_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // About
            SettingsSection(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.settings_about_label),
                modifier = Modifier.tvFocusableInfo(shape = MaterialTheme.shapes.extraLarge)
            ) {
                InfoRow(label = stringResource(R.string.settings_app_version_label), value = BuildConfig.VERSION_NAME)
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                InfoRow(label = stringResource(R.string.settings_croc_version_label), value = stringResource(R.string.settings_croc_version_val))
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 2.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.settings_built_with),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.settings_croc_github),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showResetAdvancedDialog) {
        AlertDialog(
            onDismissRequest = { showResetAdvancedDialog = false },
            icon = {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.settings_advanced_revert_confirm_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_advanced_revert_confirm_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        viewModel.resetAdvancedSettings()
                        showResetAdvancedDialog = false
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_advanced_reverted_toast),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                ) {
                    Text(
                        stringResource(R.string.action_revert),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetAdvancedDialog = false },
                    modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.large)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun SavedCodeRow(
    code: String,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.Code,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = code,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .size(28.dp)
                .tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
        ) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = "Delete code",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TextFieldSetting(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = ""
) {
    if (rememberIsTvDevice()) {
        TvEditableFieldRow(
            label = label,
            value = value,
            placeholder = placeholder,
            onValueConfirm = onValueChange
        )
        return
    }

    // Buffer locally to prevent cursor jumps from DataStore recomposition
    var localValue by remember(value) { mutableStateOf(value) }

    OutlinedTextField(
        value = localValue,
        onValueChange = { newValue ->
            localValue = newValue
            onValueChange(newValue)
        },
        label = { Text(label) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        singleLine = true,
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder) }
        } else null,
        shape = MaterialTheme.shapes.large
    )
}

@Composable
private fun PasswordTextFieldSetting(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    visible: Boolean,
    onToggleVisibility: () -> Unit
) {
    if (rememberIsTvDevice()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TvEditableFieldRow(
                label = label,
                value = value,
                placeholder = placeholder,
                isPassword = true,
                passwordVisible = visible,
                onValueConfirm = onValueChange,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
            ) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide value" else "Show value"
                )
            }
        }
        return
    }

    // Buffer locally to prevent cursor jumps from DataStore recomposition
    var localValue by remember(value) { mutableStateOf(value) }

    OutlinedTextField(
        value = localValue,
        onValueChange = { newValue ->
            localValue = newValue
            onValueChange(newValue)
        },
        label = { Text(label) },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        singleLine = true,
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder) }
        } else null,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(
                onClick = onToggleVisibility,
                modifier = Modifier.tvFocusOutline(shape = CircleShape, focusedScale = 1.08f)
            ) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (visible) "Hide value" else "Show value"
                )
            }
        },
        shape = MaterialTheme.shapes.large
    )
}

@Composable
private fun SwitchSetting(
    icon: ImageVector,
    label: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.01f)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null
        )
    }
}

@Composable
private fun DropdownSetting(
    label: String,
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    displayTransform: (String) -> String = { it }
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .fillMaxWidth()
                .tvFocusOutline(shape = MaterialTheme.shapes.medium, focusedScale = 1.01f)
                .clip(MaterialTheme.shapes.medium)
                .clickable { expanded = !expanded }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = displayTransform(value),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                val isSelected = option == value
                DropdownMenuItem(
                    text = {
                        Text(
                            text = displayTransform(option),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier.tvFocusOutline(shape = MaterialTheme.shapes.small, focusedScale = 1.01f)
                )
            }
        }
    }
}

private fun getLocaleDisplayName(code: String): String {
    val locale = java.util.Locale.forLanguageTag(code)
    return when (code) {
        "hi-IN", "hi" -> "हिन्दी (Hindi)"
        "zh-CN" -> "简体中文 (Simplified Chinese)"
        "zh-TW" -> "繁體中文 (Traditional Chinese)"
        "es-ES" -> "Español (Spanish)"
        "en" -> "English"
        else -> {
            val nativeName = locale.getDisplayName(locale).replaceFirstChar { it.uppercase() }
            val englishName = locale.getDisplayName(java.util.Locale.ENGLISH).replaceFirstChar { it.uppercase() }
            if (nativeName.equals(englishName, ignoreCase = true) || englishName.isBlank()) {
                nativeName
            } else {
                "$nativeName ($englishName)"
            }
        }
    }
}

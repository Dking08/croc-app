package com.dking.crocapp.ui.send

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dking.crocapp.CrocApp
import com.dking.crocapp.croc.CodePhraseGenerator
import com.dking.crocapp.croc.CrocBinaryManager
import com.dking.crocapp.croc.CrocEngine
import com.dking.crocapp.croc.CrocProcess
import com.dking.crocapp.croc.CrocTransferState
import com.dking.crocapp.data.db.TransferHistory
import com.dking.crocapp.data.db.TransferStatus
import com.dking.crocapp.data.db.TransferType
import com.dking.crocapp.data.preferences.UserPreferencesRepository
import com.dking.crocapp.util.StorageCleaner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class SelectedFile(
    val uri: Uri,
    val name: String,
    val size: Long,
    val localPath: String? = null
)

enum class SendMode { FILES, FOLDER, TEXT }
enum class DeliveryMode { DIRECT, STORE }

data class SendUiState(
    val selectedFiles: List<SelectedFile> = emptyList(),
    val selectedBytes: Long = 0,
    val codePhrase: String = "",
    val defaultCodePhrase: String = "",
    val savedCodePhrases: List<String> = emptyList(),
    val sendMode: SendMode = SendMode.FILES,
    val deliveryMode: DeliveryMode = DeliveryMode.DIRECT,
    val storeExpiration: String = "1d",
    val storeDownloads: Int = 1,
    val textToSend: String = "",
    val transferState: CrocTransferState = CrocTransferState.Idle,
    val activeEngine: CrocEngine = CrocEngine.CURRENT,
    // Folder mode
    val selectedFolderName: String? = null,
    val selectedFolderFileCount: Int = 0,
    val selectedFolderSize: Long = 0,
    val selectedFolderPath: String? = null
) {
    // Backward compat helper
    val isTextMode: Boolean get() = sendMode == SendMode.TEXT
    val isStoreMode: Boolean get() = deliveryMode == DeliveryMode.STORE

    val hasContent: Boolean
        get() = when (sendMode) {
            SendMode.FILES -> selectedFiles.isNotEmpty()
            SendMode.FOLDER -> selectedFolderPath != null
            SendMode.TEXT -> textToSend.isNotBlank()
        }
}

class SendViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CrocApp
    private val prefsRepo = UserPreferencesRepository(application)
    private val binaryManager = CrocBinaryManager(application)
    private val crocProcess = CrocProcess(application, binaryManager, prefsRepo)
    val verificationPrompt = crocProcess.verificationPrompt

    fun answerVerification(prompt: CrocProcess.VerificationPrompt, matches: Boolean) {
        viewModelScope.launch { crocProcess.answerVerification(prompt, matches) }
    }

    private val _uiState = MutableStateFlow(SendUiState())
    val uiState: StateFlow<SendUiState> = _uiState.asStateFlow()
    private var replaceFilesOnNextPick = false
    private var isStartingTransfer = false
    private var userCustomizedStoreExpiration = false
    private var userCustomizedStoreDownloads = false

    private fun isActiveTransferState(state: CrocTransferState): Boolean =
        state is CrocTransferState.Preparing ||
            state is CrocTransferState.WaitingForPeer ||
            state is CrocTransferState.Transferring ||
            state is CrocTransferState.StoreProgress

    init {
        viewModelScope.launch {
            crocProcess.state.collect { state ->
                _uiState.update { it.copy(transferState = state) }

                // Save to history on completion and clean up staging cache
                if (state is CrocTransferState.Completed) {
                    replaceFilesOnNextPick = true
                    saveToHistory(state)
                    StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
                } else if (state is CrocTransferState.StoreCompleted) {
                    replaceFilesOnNextPick = true
                    saveStoreToHistory(state)
                    StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
                } else if (state is CrocTransferState.Error || state is CrocTransferState.Cancelled) {
                    if (!isStartingTransfer) {
                        replaceFilesOnNextPick = true
                        if (_uiState.value.sendMode != SendMode.FOLDER) {
                            StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        codePhrase = if (state.codePhrase.isBlank()) {
                            prefs.defaultCodePhrase.ifBlank { CodePhraseGenerator.generate() }
                        } else state.codePhrase,
                        defaultCodePhrase = prefs.defaultCodePhrase,
                        savedCodePhrases = prefs.savedCodePhrases,
                        storeExpiration = if (!userCustomizedStoreExpiration) prefs.defaultStoreExpiration else state.storeExpiration,
                        storeDownloads = if (!userCustomizedStoreDownloads) prefs.defaultStoreDownloads else state.storeDownloads
                    )
                }
            }
        }
    }

    fun addFiles(uris: List<Uri>) {
        val context = getApplication<CrocApp>()
        val newFiles = uris.mapNotNull { uri ->
            try {
                if (uri.scheme == ContentResolver.SCHEME_FILE) {
                    val file = uri.path?.let(::File) ?: return@mapNotNull null
                    SelectedFile(
                        uri = uri,
                        name = file.name.ifBlank { "unknown" },
                        size = file.length().coerceAtLeast(0L)
                    )
                } else {
                    val cursor = context.contentResolver.query(uri, null, null, null, null)
                    var name = "unknown"
                    var size = 0L
                    cursor?.use {
                        if (it.moveToFirst()) {
                            val nameIdx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = it.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0) name = it.getString(nameIdx)
                            if (sizeIdx >= 0) size = it.getLong(sizeIdx)
                        }
                    }
                    SelectedFile(uri = uri, name = name, size = size.coerceAtLeast(0))
                }
            } catch (e: Exception) {
                null
            }
        }
        val shouldReplace = replaceFilesOnNextPick
        replaceFilesOnNextPick = false
        _uiState.update { state ->
            val baseFiles = if (shouldReplace) emptyList() else state.selectedFiles
            val merged = (baseFiles + newFiles).distinctBy { it.uri.toString() }
            state.copy(
                selectedFiles = merged,
                selectedBytes = merged.sumOf { it.size }
            )
        }
    }

    fun removeFile(file: SelectedFile) {
        _uiState.update { state ->
            val updatedFiles = state.selectedFiles.filter { it.uri != file.uri }
            state.copy(
                selectedFiles = updatedFiles,
                selectedBytes = updatedFiles.sumOf { it.size }
            )
        }
    }

    fun clearFiles() {
        replaceFilesOnNextPick = false
        _uiState.update { it.copy(selectedFiles = emptyList(), selectedBytes = 0) }
        StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
    }

    fun addFolder(treeUri: Uri) {
        val context = getApplication<CrocApp>()
        val treeDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return
        val folderName = treeDoc.name ?: "folder"

        if (_uiState.value.deliveryMode == DeliveryMode.STORE) {
            val fileList = mutableListOf<Uri>()
            fun collectUris(doc: DocumentFile) {
                doc.listFiles().forEach { child ->
                    if (child.isDirectory) {
                        collectUris(child)
                    } else if (child.isFile) {
                        fileList.add(child.uri)
                    }
                }
            }
            collectUris(treeDoc)
            if (fileList.isNotEmpty()) {
                addFiles(fileList)
            }
            return
        }

        // Stage the entire folder tree into cache so croc can access it as a filesystem path
        val stagingDir = File(context.cacheDir, "croc-send-folder/$folderName").apply {
            deleteRecursively()
            mkdirs()
        }

        var fileCount = 0
        var totalSize = 0L

        fun copyTree(doc: DocumentFile, destDir: File) {
            doc.listFiles().forEach { child ->
                if (child.isDirectory) {
                    val subDir = File(destDir, child.name ?: "dir").apply { mkdirs() }
                    copyTree(child, subDir)
                } else if (child.isFile) {
                    val destFile = File(destDir, child.name ?: "file")
                    try {
                        context.contentResolver.openInputStream(child.uri)?.use { input ->
                            FileOutputStream(destFile).use { output -> input.copyTo(output) }
                        }
                        fileCount++
                        totalSize += destFile.length()
                    } catch (_: Exception) { }
                }
            }
        }

        copyTree(treeDoc, stagingDir)

        _uiState.update {
            it.copy(
                selectedFolderName = folderName,
                selectedFolderFileCount = fileCount,
                selectedFolderSize = totalSize,
                selectedFolderPath = stagingDir.absolutePath
            )
        }
    }

    fun addLocalFolder(folder: File) {
        if (!folder.exists() || !folder.isDirectory) return
        val context = getApplication<CrocApp>()
        val folderName = folder.name.ifBlank { "folder" }

        if (_uiState.value.deliveryMode == DeliveryMode.STORE) {
            val fileList = folder.walkTopDown()
                .filter { it.isFile }
                .map { Uri.fromFile(it) }
                .toList()
            if (fileList.isNotEmpty()) {
                addFiles(fileList)
            }
            return
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                // Stage into cache so clearFolder() and StorageCleaner stay isolated from user files.
                val stagingDir = File(context.cacheDir, "croc-send-folder/$folderName").apply {
                    deleteRecursively()
                    mkdirs()
                }
                var fileCount = 0
                var totalSize = 0L

                fun copyLocalTree(srcDir: File, destDir: File) {
                    srcDir.listFiles()?.forEach { child ->
                        if (child.isDirectory) {
                            val subDir = File(destDir, child.name).apply { mkdirs() }
                            copyLocalTree(child, subDir)
                        } else if (child.isFile) {
                            val destFile = File(destDir, child.name)
                            runCatching {
                                child.inputStream().use { input ->
                                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                                }
                                fileCount++
                                totalSize += destFile.length()
                            }
                        }
                    }
                }

                copyLocalTree(folder, stagingDir)
                Triple(stagingDir.absolutePath, fileCount, totalSize)
            }

            _uiState.update {
                it.copy(
                    selectedFolderName = folderName,
                    selectedFolderFileCount = result.second,
                    selectedFolderSize = result.third,
                    selectedFolderPath = result.first
                )
            }
        }
    }

    fun clearFolder() {
        val path = _uiState.value.selectedFolderPath
        if (path != null) {
            File(path).deleteRecursively()
        }
        _uiState.update {
            it.copy(
                selectedFolderName = null,
                selectedFolderFileCount = 0,
                selectedFolderSize = 0,
                selectedFolderPath = null
            )
        }
        StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
    }

    fun updateCodePhrase(code: String) {
        _uiState.update { it.copy(codePhrase = normalizeCodePhrase(code)) }
    }

    fun useCodePhrase(code: String) {
        _uiState.update { it.copy(codePhrase = normalizeCodePhrase(code)) }
    }

    fun saveCurrentCode() {
        viewModelScope.launch {
            prefsRepo.saveCodePhrase(_uiState.value.codePhrase)
        }
    }

    fun regenerateCode() {
        _uiState.update { it.copy(codePhrase = CodePhraseGenerator.generate()) }
    }

    fun setSendMode(mode: SendMode) {
        if (_uiState.value.sendMode != mode) {
            val transferState = _uiState.value.transferState
            if (transferState is CrocTransferState.Completed ||
                transferState is CrocTransferState.StoreCompleted ||
                transferState is CrocTransferState.Error ||
                transferState is CrocTransferState.Cancelled ||
                transferState is CrocTransferState.LegacyFallbackAvailable
            ) {
                crocProcess.reset()
            }
            _uiState.update { it.copy(sendMode = mode) }
        }
    }

    fun toggleTextMode() {
        val currentMode = _uiState.value.sendMode
        val nextMode = if (currentMode == SendMode.TEXT) SendMode.FILES else SendMode.TEXT
        setSendMode(nextMode)
    }

    fun updateTextToSend(text: String) {
        _uiState.update { it.copy(textToSend = text) }
    }

    fun setSharedText(text: String) {
        setSendMode(SendMode.TEXT)
        _uiState.update { it.copy(textToSend = text) }
    }

    fun setDeliveryMode(mode: DeliveryMode) {
        if (_uiState.value.deliveryMode != mode) {
            val transferState = _uiState.value.transferState
            if (transferState is CrocTransferState.Completed ||
                transferState is CrocTransferState.StoreCompleted ||
                transferState is CrocTransferState.Error ||
                transferState is CrocTransferState.Cancelled ||
                transferState is CrocTransferState.LegacyFallbackAvailable
            ) {
                crocProcess.reset()
            }
            _uiState.update {
                it.copy(
                    deliveryMode = mode,
                    sendMode = if (mode == DeliveryMode.STORE && it.sendMode == SendMode.FOLDER) SendMode.FILES else it.sendMode,
                    activeEngine = if (mode == DeliveryMode.STORE) CrocEngine.CURRENT else it.activeEngine
                )
            }
        }
    }

    fun setStoreExpiration(expiration: String) {
        userCustomizedStoreExpiration = true
        _uiState.update { it.copy(storeExpiration = expiration) }
    }

    fun setStoreDownloads(downloads: Int) {
        userCustomizedStoreDownloads = true
        _uiState.update { it.copy(storeDownloads = downloads) }
    }

    fun revokeCurrentStore(storeId: String, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            val result = crocProcess.revokeStore(storeId)
            result.onSuccess { msg ->
                app.database.transferHistoryDao().markAsRevokedByStoreId(storeId)
                _uiState.update { it.copy(transferState = CrocTransferState.Cancelled) }
                onResult(true, msg)
            }.onFailure { err ->
                onResult(false, err.message ?: "Revoke failed")
            }
        }
    }

    fun toggleEngine() {
        if (_uiState.value.isStoreMode) return // Store mode requires v11
        val next = if (_uiState.value.activeEngine == CrocEngine.CURRENT) CrocEngine.LEGACY else CrocEngine.CURRENT
        _uiState.update { it.copy(activeEngine = next) }
    }

    fun setEngine(engine: CrocEngine) {
        if (_uiState.value.isStoreMode && engine != CrocEngine.CURRENT) return
        _uiState.update { it.copy(activeEngine = engine) }
    }

    fun startSend(engine: CrocEngine? = null) {
        if (isStartingTransfer || isActiveTransferState(_uiState.value.transferState)) return
        replaceFilesOnNextPick = false
        viewModelScope.launch {
            val state = _uiState.value
            if (!state.hasContent) return@launch

            val isStore = state.deliveryMode == DeliveryMode.STORE
            val targetEngine = if (isStore) {
                CrocEngine.CURRENT
            } else {
                engine ?: _uiState.value.activeEngine.takeIf { it == CrocEngine.LEGACY }
                    ?: if (prefsRepo.preferencesFlow.first().tryLegacyFirst) {
                        CrocEngine.LEGACY
                    } else {
                        CrocEngine.CURRENT
                    }
            }

            _uiState.update { it.copy(activeEngine = targetEngine) }

            isStartingTransfer = true
            val stagedPaths: List<String>
            val stagingError: String?
            try {
                // Always reset before starting a new transfer; isStartingTransfer guards
                // the state collector from racing with StorageCleaner.cleanSendStaging().
                crocProcess.reset()
                kotlinx.coroutines.delay(50)

                val stagingResult = when {
                    isStore && state.sendMode == SendMode.FILES -> copyFilesToInternal(state.selectedFiles)
                    isStore && state.sendMode == SendMode.FOLDER -> {
                        val files = state.selectedFolderPath?.let { folderPath ->
                            val folder = File(folderPath)
                            if (folder.exists()) {
                                folder.walkTopDown().filter { it.isFile }.map { it.absolutePath }.toList()
                            } else emptyList()
                        } ?: emptyList()
                        if (files.isEmpty()) Result.failure(IllegalStateException("Selected folder contains no files."))
                        else Result.success(files)
                    }
                    isStore && state.sendMode == SendMode.TEXT -> withContext(Dispatchers.IO) {
                        runCatching {
                            val context = getApplication<CrocApp>()
                            val textFile = File(context.cacheDir, "croc-send/message.txt").apply {
                                parentFile?.mkdirs()
                                writeText(state.textToSend)
                            }
                            listOf(textFile.absolutePath)
                        }
                    }
                    !isStore && state.sendMode == SendMode.FILES -> copyFilesToInternal(state.selectedFiles)
                    !isStore && state.sendMode == SendMode.FOLDER -> {
                        val folderPath = state.selectedFolderPath
                        if (folderPath != null) Result.success(listOf(folderPath))
                        else Result.failure(IllegalStateException("No folder selected."))
                    }
                    else -> Result.success(emptyList())
                }
                stagedPaths = stagingResult.getOrElse { emptyList() }
                stagingError = stagingResult.exceptionOrNull()?.message
            } finally {
                isStartingTransfer = false
            }

            if (stagingError != null) {
                _uiState.update { it.copy(transferState = CrocTransferState.Error(stagingError)) }
                return@launch
            }

            if (isStore) {
                if (stagedPaths.isNotEmpty()) {
                    crocProcess.sendStore(
                        filePaths = stagedPaths,
                        expiration = state.storeExpiration,
                        downloads = state.storeDownloads
                    )
                }
                return@launch
            }

            when (state.sendMode) {
                SendMode.TEXT -> {
                    if (state.textToSend.isNotBlank()) {
                        crocProcess.sendText(state.textToSend, state.codePhrase, engine = targetEngine)
                    }
                }
                SendMode.FILES -> {
                    if (stagedPaths.isNotEmpty()) {
                        crocProcess.send(stagedPaths, state.codePhrase, engine = targetEngine)
                    }
                }
                SendMode.FOLDER -> {
                    if (stagedPaths.isNotEmpty()) {
                        crocProcess.send(stagedPaths, state.codePhrase, engine = targetEngine)
                    }
                }
            }
        }
    }

    fun retryWithLegacy() {
        startSend(engine = CrocEngine.LEGACY)
    }

    fun cancelTransfer() {
        crocProcess.cancel()
        StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
    }

    fun dismissTransferResult() {
        crocProcess.reset()
        StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
        if (_uiState.value.defaultCodePhrase.isBlank()) {
            _uiState.update { it.copy(codePhrase = CodePhraseGenerator.generate()) }
        }
    }

    fun resetSession() {
        replaceFilesOnNextPick = false
        crocProcess.reset()
        val path = _uiState.value.selectedFolderPath
        if (path != null) {
            File(path).deleteRecursively()
        }
        StorageCleaner.cleanSendStaging(getApplication<CrocApp>())
        _uiState.update {
            it.copy(
                selectedFiles = emptyList(),
                selectedBytes = 0,
                codePhrase = it.defaultCodePhrase.ifBlank { CodePhraseGenerator.generate() },
                textToSend = "",
                selectedFolderName = null,
                selectedFolderFileCount = 0,
                selectedFolderSize = 0,
                selectedFolderPath = null
            )
        }
    }

    private suspend fun copyFilesToInternal(files: List<SelectedFile>): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val context = getApplication<CrocApp>()
                val sendDir = File(context.cacheDir, "croc-send").apply {
                    if (exists()) deleteRecursively()
                    mkdirs()
                }
                val usedNames = mutableSetOf<String>()
                files.map { file ->
                    val rawName = File(file.name).name.ifBlank { "file" }
                    val uniqueName = allocateUniqueFileName(rawName, usedNames)
                    usedNames.add(uniqueName)
                    val dest = File(sendDir, uniqueName)
                    val input = context.contentResolver.openInputStream(file.uri)
                        ?: throw IllegalStateException("Could not read selected file: ${file.name}")
                    input.use { stream ->
                        FileOutputStream(dest).use { output ->
                            stream.copyTo(output)
                        }
                    }
                    if (!dest.exists()) {
                        throw IllegalStateException("Could not stage selected file: ${file.name}")
                    }
                    dest.absolutePath
                }
            }
        }

    private fun allocateUniqueFileName(baseName: String, usedNames: Set<String>): String {
        if (baseName !in usedNames) return baseName
        val dotIndex = baseName.lastIndexOf('.')
        val stem = if (dotIndex > 0) baseName.substring(0, dotIndex) else baseName
        val ext = if (dotIndex > 0) baseName.substring(dotIndex) else ""
        var counter = 1
        while (true) {
            val candidate = "$stem ($counter)$ext"
            if (candidate !in usedNames) return candidate
            counter++
        }
    }

    private suspend fun saveStoreToHistory(state: CrocTransferState.StoreCompleted) {
        if (state.browserLink.isBlank() && state.cliToken.isBlank()) return
        val uiState = _uiState.value
        val displayFileName = when (uiState.sendMode) {
            SendMode.FILES -> uiState.selectedFiles.joinToString(", ") { it.name }.ifBlank { state.fileNames.joinToString(", ") }
            SendMode.FOLDER -> uiState.selectedFolderName ?: "folder"
            SendMode.TEXT -> "text message"
        }
        val totalSize = uiState.selectedBytes.takeIf { it > 0L }
            ?: uiState.selectedFolderSize.takeIf { it > 0L }
            ?: state.totalBytes

        app.database.transferHistoryDao().insert(
            TransferHistory(
                code = state.cliToken.ifBlank { state.storeId },
                type = TransferType.SEND,
                fileName = displayFileName.ifBlank { "Stored Files (${state.fileCount})" },
                fileSize = totalSize,
                status = TransferStatus.COMPLETED,
                isStored = true,
                storeId = state.storeId,
                storeLink = state.browserLink,
                storeToken = state.cliToken,
                expiresAt = state.expiresAt,
                isRevoked = false,
                storeDownloads = state.downloadsLimit
            )
        )
    }

    private suspend fun saveToHistory(state: CrocTransferState.Completed) {
        val code = _uiState.value.codePhrase
        val uiState = _uiState.value

        when (uiState.sendMode) {
            SendMode.FILES -> {
                val files = uiState.selectedFiles
                if (files.isNotEmpty()) {
                    files.forEach { file ->
                        app.database.transferHistoryDao().insert(
                            TransferHistory(
                                code = code,
                                type = TransferType.SEND,
                                fileName = file.name,
                                fileSize = file.size,
                                status = TransferStatus.COMPLETED
                            )
                        )
                    }
                } else {
                    // Fallback: use parser data
                    app.database.transferHistoryDao().insert(
                        TransferHistory(
                            code = code,
                            type = TransferType.SEND,
                            fileName = state.fileNames.firstOrNull() ?: "file",
                            fileSize = state.totalBytes,
                            status = TransferStatus.COMPLETED
                        )
                    )
                }
            }
            SendMode.FOLDER -> {
                app.database.transferHistoryDao().insert(
                    TransferHistory(
                        code = code,
                        type = TransferType.SEND,
                        fileName = uiState.selectedFolderName ?: "folder",
                        fileSize = uiState.selectedFolderSize,
                        status = TransferStatus.COMPLETED
                    )
                )
            }
            SendMode.TEXT -> {
                app.database.transferHistoryDao().insert(
                    TransferHistory(
                        code = code,
                        type = TransferType.SEND,
                        fileName = state.fileNames.firstOrNull() ?: "text",
                        fileSize = state.totalBytes,
                        status = TransferStatus.COMPLETED
                    )
                )
            }
        }
    }

    private fun normalizeCodePhrase(code: String): String {
        return code.trim().replace(" ", "-")
    }
}

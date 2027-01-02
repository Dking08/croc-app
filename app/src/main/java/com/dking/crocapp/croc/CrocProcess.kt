package com.dking.crocapp.croc

import android.content.Context
import android.net.ConnectivityManager
import android.os.SystemClock
import android.util.Log
import com.dking.crocapp.R
import com.dking.crocapp.data.preferences.UserPreferencesRepository
import com.dking.crocapp.service.TransferService
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.InterruptedIOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Executes croc CLI commands and parses output for transfer progress.
 *
 * Current croc engine global flags:
 *   --yes, --relay, --pass, --curve, --overwrite,
 *   --no-compress, --local, --throttleUpload, --internal-dns,
 *   --classic, --multicast, --ip, --relay6, --out, --quiet
 *
 * send-specific flags we also use on Android:
 *   --no-local, --no-multi, --ignore-stdin
 */
class CrocProcess(
    private val context: Context,
    private val binaryManager: CrocBinaryManager,
    private val prefsRepository: UserPreferencesRepository
) {
    companion object {
        private const val TAG = "CrocProcess"
        internal const val MAX_SECURE_CHANNEL_RETRIES = 2
        internal const val INITIAL_BACKOFF_MS = 1000L
        internal fun relayFlags(
            relayAddress: String,
            relay6Address: String,
            engine: CrocEngine
        ): List<String> = buildList {
            val relay6 = relay6Address.trim()
            val relay = relayAddress.trim().ifEmpty {
                when {
                    relay6.isNotEmpty() -> ""
                    engine == CrocEngine.LEGACY -> UserPreferencesRepository.LEGACY_DEFAULT_RELAY
                    else -> ""
                }
            }
            if (relay.isNotEmpty()) addAll(listOf("--relay", relay))
            if (relay6.isNotEmpty()) addAll(listOf("--relay6", relay6))
        }

        internal fun disableLocalSend(forceLocal: Boolean, hasProxy: Boolean, engine: CrocEngine): Boolean =
            !forceLocal && (hasProxy || engine == CrocEngine.LEGACY)
        internal val verificationWords = Regex("""^Verification words: ([a-z]+ [a-z]+)$""")
        internal val progressLineRegex = Regex("""^\s*(?:(\d+)/(\d+)\s+)?(.+?)\s+(\d+)%\s*\|.*?\|\s*\((.+?)\)\s*(?:(\d+)/(\d+))?""")
        internal val speedRegex = Regex("""(\d+(?:\.\d+)?)\s*([kKmMgGtT]?[bB])/s""")
        internal val etaBracketRegex = Regex("""\[[^:\]]*:([^\]]+)\]""")
        private val ansiEscapeRegex = Regex("""\u001B\[[0-9;]*[A-Za-z]""")
        internal val bannerBorderRegex = Regex("""^\+-{3,}\+$""")

        internal fun stripAnsi(line: String): String = StoreShareParser.stripAnsi(line)

        internal fun parseExpirationDurationMillis(exp: String): Long {
            val trimmed = exp.trim().lowercase()
            val value = trimmed.dropLast(1).toLongOrNull() ?: return 86_400_000L
            return when (trimmed.takeLast(1)) {
                "m" -> value * 60_000L
                "h" -> value * 3_600_000L
                "d" -> value * 86_400_000L
                "w" -> value * 7 * 86_400_000L
                else -> 86_400_000L
            }
        }

        internal fun evaluateStoreResult(
            result: ProcessResult,
            fallbackExpiration: String,
            fallbackDownloads: Int,
            nowMs: Long = System.currentTimeMillis()
        ): CrocTransferState {
            if (result.exitCode != 0 || hasCliUsageExit(result.outputTail)) {
                return CrocTransferState.Error(formatErrorMessage(result.exitCode, result.outputTail))
            }

            val share = StoreShareParser.extractFromOutput(
                lines = result.outputTail,
                existingBrowserLink = result.storeBrowserLink,
                existingCliToken = result.storeCliToken,
                existingStoreId = result.storeId
            )

            if (share == null) {
                val diagnosticLine = result.outputTail
                    .asReversed()
                    .map { stripAnsi(it).trim() }
                    .firstOrNull { line ->
                        line.isNotBlank() &&
                            !isBannerBoxLine(line) &&
                            !isFallbackProgressLine(line) &&
                            !line.startsWith("Hashing", ignoreCase = true) &&
                            !line.startsWith("Uploading", ignoreCase = true) &&
                            !line.startsWith("Reserving", ignoreCase = true) &&
                            !line.startsWith("Finalizing", ignoreCase = true)
                    }
                val baseMessage =
                    "Stored upload did not return a shareable link or CLI token. Check your connection or Store URL and try again."
                return CrocTransferState.Error(
                    if (diagnosticLine.isNullOrBlank()) baseMessage else "$baseMessage ($diagnosticLine)"
                )
            }

            val expiresAt = result.storeExpiresAt.takeIf { it > 0L }
                ?: StoreShareParser.parseExpirationTimestamp(result.storeRawExpiration).takeIf { it > 0L }
                ?: (nowMs + parseExpirationDurationMillis(fallbackExpiration))
            val downloadsLimit = if (result.storeDownloadsLimit > 0) {
                result.storeDownloadsLimit
            } else {
                fallbackDownloads.coerceAtLeast(1)
            }
            val rawExpirationText = result.storeRawExpiration.ifBlank { fallbackExpiration }

            return CrocTransferState.StoreCompleted(
                browserLink = share.browserLink,
                cliToken = share.cliToken,
                storeId = share.storeId,
                expiresAt = expiresAt,
                fileNames = result.fileNames,
                totalBytes = result.totalBytes,
                rawExpirationText = rawExpirationText,
                downloadsLimit = downloadsLimit
            )
        }

        internal fun isBannerBoxLine(line: String): Boolean {
            val trimmed = stripAnsi(line).trim()
            return bannerBorderRegex.matches(trimmed) ||
                (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.length >= 2)
        }

        internal fun isFallbackProgressLine(line: String): Boolean {
            if (line.contains("Hashing")) return false
            if (isBannerBoxLine(line)) return false
            if ('|' !in line) return false
            return Regex("""(\d+)%""").containsMatchIn(line)
        }

        internal fun parseSpeedBytesPerSec(text: String): Long {
            val match = speedRegex.find(text) ?: return 0L
            val num = match.groupValues[1].toDoubleOrNull() ?: return 0L
            return when (match.groupValues[2].lowercase()) {
                "b" -> num.toLong()
                "kb" -> (num * 1024.0).toLong()
                "mb" -> (num * 1024.0 * 1024.0).toLong()
                "gb" -> (num * 1024.0 * 1024.0 * 1024.0).toLong()
                "tb" -> (num * 1024.0 * 1024.0 * 1024.0 * 1024.0).toLong()
                else -> 0L
            }
        }

        internal fun parseCrocDurationSeconds(text: String): Int {
            val cleaned = text.trim().lowercase()
            if (cleaned.isBlank()) return 0
            val hours = Regex("""(\d+)h""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val mins = Regex("""(\d+)m(?!s)""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val secs = Regex("""(\d+)s""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val total = hours * 3600 + mins * 60 + secs
            if (total > 0) return total
            val ms = Regex("""(\d+)ms""").find(cleaned)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            return if (ms > 0) 1 else 0
        }

        internal fun parseEtaSecondsFromLine(line: String): Int {
            val match = etaBracketRegex.find(line) ?: return 0
            return parseCrocDurationSeconds(match.groupValues[1])
        }

        internal fun isCouldNotSecureChannel(result: ProcessResult): Boolean {
            if (result.exitCode == 0) return false
            val fullOutput = result.outputTail.joinToString("\n").lowercase()
            return "could not secure channel" in fullOutput
        }

        internal fun shouldRetryWithInternalDns(
            result: ProcessResult,
            engine: CrocEngine,
            useInternalDns: Boolean,
            command: List<String>
        ): Boolean {
            if (result.exitCode == 0 || useInternalDns || command.contains("--internal-dns")) return false

            return result.outputTail.any {
                val line = it.lowercase()
                ("lookup" in line && "[::1]:53" in line) ||
                    "no such host" in line ||
                    "server misbehaving" in line ||
                    (engine == CrocEngine.LEGACY && "found no addresses" in line)
            }
        }

        internal fun hasCliUsageExit(outputTail: List<String>): Boolean {
            return outputTail.any {
                val line = it.lowercase()
                "on unix systems, to receive with croc you either need" in line ||
                        "on unix systems, to send with a custom code phrase" in line
            }
        }

        internal fun formatErrorMessage(exitCode: Int, outputTail: List<String>): String {
            if (hasCliUsageExit(outputTail)) {
                return "Transfer failed: croc rejected the command syntax and printed usage help."
            }
            if (outputTail.any { "no files transferred" in it.lowercase() }) {
                return "Transfer failed: no files were transferred."
            }
            if (exitCode == 0) {
                return "Transfer failed: croc exited without starting a file transfer."
            }

            val fullOutput = outputTail.joinToString("\n").lowercase()

            if ("admission" in fullOutput && "limit" in fullOutput) {
                return "Transfer failed: Public relay rate limit reached. Please wait a minute and retry."
            }
            if ("could not secure channel" in fullOutput) {
                return "Transfer failed: Could not secure channel. Check the code phrase on both devices and retry."
            }
            if ("flate: corrupt input" in fullOutput || "problem with decoding" in fullOutput) {
                return "Transfer failed: Network data corrupted during peer handshake. Please retry."
            }
            if ("room is full" in fullOutput) {
                return "Transfer failed: Room is already in use. Please generate a fresh code phrase."
            }
            if ("bad password" in fullOutput) {
                return "Transfer failed: Incorrect relay password."
            }
            if ("unexpected eof" in fullOutput || Regex("""\beof\b""", RegexOption.IGNORE_CASE).containsMatchIn(fullOutput)) {
                return "An error occurred in croc connection logic (EOF). Please try again."
            }

            val usefulLine = outputTail
                .asReversed()
                .firstOrNull { line ->
                    val trimmed = line.trim()
                    trimmed.isNotBlank() &&
                            !trimmed.startsWith("close decompressor:", ignoreCase = true) &&
                            !trimmed.startsWith("flate:", ignoreCase = true)
                }
                ?.trim()

            return if (usefulLine.isNullOrBlank()) {
                "Transfer failed (exit code $exitCode)"
            } else {
                "Transfer failed: $usefulLine"
            }
        }
    }

    private val _state = MutableStateFlow<CrocTransferState>(CrocTransferState.Idle)
    val state: StateFlow<CrocTransferState> = _state.asStateFlow()
    class VerificationPrompt internal constructor(val words: String, internal val process: Process)

    private val _verificationPrompt = MutableStateFlow<VerificationPrompt?>(null)
    val verificationPrompt = _verificationPrompt.asStateFlow()

    suspend fun answerVerification(prompt: VerificationPrompt, matches: Boolean) {
        withContext(Dispatchers.IO) {
            if (!_verificationPrompt.compareAndSet(prompt, null)) return@withContext
            try {
                val input = prompt.process.outputStream
                input.write(if (matches) "y\n".toByteArray() else "n\n".toByteArray())
                input.flush()
            } catch (e: java.io.IOException) {
                Log.w(TAG, "The verification prompt has expired", e)
            }
        }
    }

    private var currentProcess: Process? = null
    private val serviceTransferId = "transfer-${UUID.randomUUID()}"

    internal data class ProcessResult(
        val exitCode: Int,
        val fileNames: List<String>,
        val totalBytes: Long,
        val outputTail: List<String>,
        val peerIp: String = "",
        val totalFileCount: Int = 0,
        val receivedText: String? = null,
        val isLegacyFallback: Boolean = false,
        val announcedCode: String = "",
        val isStoreTransfer: Boolean = false,
        val storeBrowserLink: String = "",
        val storeCliToken: String = "",
        val storeId: String = "",
        val storeExpiresAt: Long = 0L,
        val storeRawExpiration: String = "",
        val storeDownloadsLimit: Int = 0,
        val durationMs: Long = 0L
    )

    private val homeDir: File
        get() = File(context.filesDir, "croc-home").also { it.mkdirs() }

    private val tmpDir: File
        get() = File(context.cacheDir, "croc-tmp").also { it.mkdirs() }

    private val configDir: File
        get() = File(homeDir, ".config/croc").also { it.mkdirs() }

    private fun baseEnv(systemDns: List<String>, extraEnv: Map<String, String> = emptyMap()): Map<String, String> {
        return buildMap {
            put("HOME", homeDir.absolutePath)
            put("TMPDIR", tmpDir.absolutePath)
            put("CROC_CONFIG_DIR", configDir.absolutePath)
            put("NO_COLOR", "1")
            if (systemDns.isNotEmpty()) {
                put("CROC_DNS", systemDns.joinToString(","))
            }
            putAll(extraEnv)
        }
    }

    fun isStoredToken(code: String?): Boolean = StoreShareParser.isStoredShare(code)

    private fun secretEnv(code: String?): Map<String, String> {
        if (code.isNullOrBlank()) return emptyMap()
        val trimmed = code.trim()
        return if (isStoredToken(trimmed)) {
            mapOf(
                "CROC_STORE_TOKEN" to trimmed,
                "CROC_SECRET" to trimmed
            )
        } else {
            mapOf("CROC_SECRET" to trimmed)
        }
    }

    /**
     * Build common global flags from preferences.
     */
    private fun buildGlobalFlags(
        prefs: UserPreferencesRepository.CrocPreferences,
        engine: CrocEngine
    ): List<String> {
        return buildList {
            if (prefs.useInternalDns) add("--internal-dns")
            addAll(relayFlags(prefs, engine))
            if (prefs.relayPassword.isNotBlank()) {
                add("--pass"); add(prefs.relayPassword)
            }
            if (prefs.pakeCurve.isNotBlank() && prefs.pakeCurve != "auto") {
                add("--curve"); add(prefs.pakeCurve)
            }
            if (prefs.forceLocal) add("--local")
            if (prefs.disableCompression) add("--no-compress")
            if (prefs.uploadThrottle.isNotBlank()) {
                add("--throttleUpload"); add(prefs.uploadThrottle)
            }
            if (prefs.multicastAddress.isNotBlank() && prefs.multicastAddress != "239.255.255.250") {
                add("--multicast"); add(prefs.multicastAddress)
            }
            if (prefs.senderIp.isNotBlank()) {
                add("--ip"); add(prefs.senderIp)
            }
        }
    }

    private fun relayFlags(
        prefs: UserPreferencesRepository.CrocPreferences,
        engine: CrocEngine
    ): List<String> {
        val flags = relayFlags(prefs.relayAddress, prefs.relay6Address, engine)
        // croc v10 still relies on Android to resolve its relay when running without a proxy.
        if (engine == CrocEngine.LEGACY && !hasProxy(prefs) && flags.firstOrNull() == "--relay") {
            return flags.toMutableList().apply { this[1] = resolveRelayAddress(this[1]) }
        }
        return flags
    }

    private fun hasProxy(prefs: UserPreferencesRepository.CrocPreferences) =
        prefs.socks5Proxy.isNotBlank() || prefs.httpProxy.isNotBlank()

    private fun MutableList<String>.addProxyFlags(prefs: UserPreferencesRepository.CrocPreferences) {
        if (prefs.socks5Proxy.isNotBlank()) {
            add("--socks5"); add(prefs.socks5Proxy)
        }
        if (prefs.httpProxy.isNotBlank()) {
            add("--connect"); add(prefs.httpProxy)
        }
    }

    private fun MutableList<String>.requireVerificationIfEnabled(
        prefs: UserPreferencesRepository.CrocPreferences,
        engine: CrocEngine
    ) {
        if (!prefs.verifyTransferWords) return
        check(engine == CrocEngine.CURRENT) {
            context.getString(R.string.transfer_verify_words_requires_current)
        }
        add("--confirm")
    }

    private fun getSystemDnsServers(): List<String> {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return emptyList()
            val activeNetwork = cm.activeNetwork ?: return emptyList()
            val linkProps = cm.getLinkProperties(activeNetwork) ?: return emptyList()
            linkProps.dnsServers.mapNotNull { it.hostAddress }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get system DNS servers", e)
            emptyList()
        }
    }

    private fun resolveRelayAddress(relayAddress: String): String {
        if (relayAddress.isBlank()) return relayAddress

        val parsed = parseRelayHostPort(relayAddress) ?: return relayAddress
        val (host, port) = parsed
        if (isIpLiteral(host)) return relayAddress

        return try {
            val resolved = InetAddress.getAllByName(host)
                .firstOrNull()
                ?: return relayAddress

            val ip = when (resolved) {
                is Inet6Address -> "[${resolved.hostAddress}]"
                else -> resolved.hostAddress
            }
            val resolvedAddress = "$ip:$port"
            Log.i(TAG, "Resolved relay '$relayAddress' to '$resolvedAddress'")
            resolvedAddress
        } catch (e: Exception) {
            Log.w(TAG, "Failed to resolve relay '$relayAddress', using original", e)
            relayAddress
        }
    }

    private fun parseRelayHostPort(relayAddress: String): Pair<String, Int>? {
        return try {
            val uri = URI("relay://$relayAddress")
            if (uri.host.isNullOrBlank() || uri.port == -1) null else uri.host to uri.port
        } catch (_: Exception) {
            null
        }
    }

    private fun isIpLiteral(host: String): Boolean {
        return host.matches(Regex("""\d{1,3}(\.\d{1,3}){3}""")) || ":" in host
    }
    
    suspend fun send(filePaths: List<String>, code: String? = null, engine: CrocEngine = CrocEngine.CURRENT) {
        withContext(Dispatchers.IO) {
            try {
                _state.value = CrocTransferState.Preparing
                val prefs = prefsRepository.preferencesFlow.first()
                val binaryPath = binaryManager.getBinaryPath(engine)
                val sendCode = code?.trim()?.takeIf { it.isNotEmpty() } ?: CodePhraseGenerator.generate()

                val command = mutableListOf(binaryPath, "--yes").apply {
                    requireVerificationIfEnabled(prefs, engine)
                    addAll(buildGlobalFlags(prefs, engine))
                    add("--ignore-stdin")
                    add("send")
                    addProxyFlags(prefs)
                    if (disableLocalSend(prefs.forceLocal, hasProxy(prefs), engine)) {
                        add("--no-local")
                    }
                    if (engine == CrocEngine.CURRENT && !prefs.forceLocal && prefs.transferTransport.isNotBlank() && prefs.transferTransport != "auto") {
                        add("--transport"); add(prefs.transferTransport)
                    }
                    // Multiplexing & transfer streams
                    if (prefs.disableMultiplexing) {
                        add("--no-multi")
                    } else if (prefs.transferPorts.isNotBlank() && prefs.transferPorts != "4") {
                        add("--transfers"); add(prefs.transferPorts)
                    }
                    // Hash algorithm
                    if (prefs.hashAlgorithm.isNotBlank() && prefs.hashAlgorithm != "xxhash") {
                        add("--hash"); add(prefs.hashAlgorithm)
                    }
                    // Zip folder before sending
                    if (prefs.zipFolderBeforeSend) {
                        add("--zip")
                    }
                    addAll(filePaths)
                }
                val workDir = File(filePaths.first()).parentFile ?: homeDir

                executeWithDnsFallback(
                    baseCommand = command,
                    workDir = workDir,
                    waitingState = CrocTransferState.WaitingForPeer(sendCode),
                    extraEnv = secretEnv(sendCode),
                    prefs = prefs,
                    opName = "Send",
                    code = sendCode,
                    engine = engine,
                    initialFileNames = filePaths.map { File(it).name }
                )
            } catch (e: Exception) {
                Log.e(TAG, "Send failed", e)
                _state.value = CrocTransferState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun sendText(text: String, code: String? = null, engine: CrocEngine = CrocEngine.CURRENT) {
        withContext(Dispatchers.IO) {
            try {
                _state.value = CrocTransferState.Preparing
                val prefs = prefsRepository.preferencesFlow.first()
                val binaryPath = binaryManager.getBinaryPath(engine)
                val sendCode = code?.trim()?.takeIf { it.isNotEmpty() } ?: CodePhraseGenerator.generate()

                val command = mutableListOf(binaryPath, "--yes").apply {
                    requireVerificationIfEnabled(prefs, engine)
                    addAll(buildGlobalFlags(prefs, engine))
                    add("--ignore-stdin")
                    add("send")
                    addProxyFlags(prefs)
                    if (disableLocalSend(prefs.forceLocal, hasProxy(prefs), engine)) {
                        add("--no-local")
                    }
                    if (engine == CrocEngine.CURRENT && !prefs.forceLocal && prefs.transferTransport.isNotBlank() && prefs.transferTransport != "auto") {
                        add("--transport"); add(prefs.transferTransport)
                    }
                    if (prefs.disableMultiplexing) {
                        add("--no-multi")
                    } else if (prefs.transferPorts.isNotBlank() && prefs.transferPorts != "4") {
                        add("--transfers"); add(prefs.transferPorts)
                    }
                    if (prefs.hashAlgorithm.isNotBlank() && prefs.hashAlgorithm != "xxhash") {
                        add("--hash"); add(prefs.hashAlgorithm)
                    }
                    add("--text"); add(text)
                }

                executeWithDnsFallback(
                    baseCommand = command,
                    workDir = homeDir,
                    waitingState = CrocTransferState.WaitingForPeer(sendCode),
                    extraEnv = secretEnv(sendCode),
                    prefs = prefs,
                    opName = "SendText",
                    code = sendCode,
                    engine = engine,
                    initialFileNames = listOf("text")
                )
            } catch (e: Exception) {
                Log.e(TAG, "SendText failed", e)
                _state.value = CrocTransferState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun receive(code: String, outputDir: File, engine: CrocEngine = CrocEngine.CURRENT) {
        withContext(Dispatchers.IO) {
            try {
                _state.value = CrocTransferState.Preparing
                val prefs = prefsRepository.preferencesFlow.first()
                val isStore = isStoredToken(code)
                val effectiveEngine = if (isStore) CrocEngine.CURRENT else engine
                val binaryPath = binaryManager.getBinaryPath(effectiveEngine)
                outputDir.mkdirs()

                val conflictFlag = if (prefs.receiveConflictStrategy == "rename") "--rename" else "--overwrite"
                val command = mutableListOf(binaryPath, "--yes", "--ignore-stdin", conflictFlag).apply {
                    if (prefs.useInternalDns) add("--internal-dns")
                    addProxyFlags(prefs)
                    if (!isStore) {
                        requireVerificationIfEnabled(prefs, effectiveEngine)
                        addAll(relayFlags(prefs, effectiveEngine))
                        if (prefs.relayPassword.isNotBlank()) {
                            add("--pass"); add(prefs.relayPassword)
                        }
                        if (prefs.pakeCurve.isNotBlank() && prefs.pakeCurve != "auto") {
                            add("--curve"); add(prefs.pakeCurve)
                        }
                        if (prefs.forceLocal) add("--local")
                        if (prefs.disableCompression) add("--no-compress")
                        if (prefs.multicastAddress.isNotBlank() && prefs.multicastAddress != "239.255.255.250") {
                            add("--multicast"); add(prefs.multicastAddress)
                        }
                        if (prefs.senderIp.isNotBlank()) {
                            add("--ip"); add(prefs.senderIp)
                        }
                    }
                }

                executeWithDnsFallback(
                    baseCommand = command,
                    workDir = outputDir,
                    waitingState = if (isStore) {
                        CrocTransferState.StoreProgress(stage = StoreStage.CONNECTING, isSending = false)
                    } else {
                        CrocTransferState.WaitingForPeer(code)
                    },
                    extraEnv = secretEnv(code),
                    prefs = prefs,
                    opName = if (isStore) "ReceiveStore" else "Receive",
                    code = code,
                    engine = effectiveEngine
                )
            } catch (e: Exception) {
                Log.e(TAG, "Receive failed", e)
                _state.value = CrocTransferState.Error(e.message ?: "Unknown error")
            }
        }
    }

    private var lastStoreExpiration: String = "1d"
    private var lastStoreDownloads: Int = 1

    suspend fun sendStore(
        filePaths: List<String>,
        expiration: String = "1d",
        downloads: Int = 1,
        customStoreUrl: String? = null
    ) {
        lastStoreExpiration = expiration
        lastStoreDownloads = downloads
        withContext(Dispatchers.IO) {
            try {
                _state.value = CrocTransferState.StoreProgress(stage = StoreStage.PREPARING, isSending = true)
                val prefs = prefsRepository.preferencesFlow.first()
                // Store is only supported on CURRENT engine (croc v11+)
                val binaryPath = binaryManager.getBinaryPath(CrocEngine.CURRENT)

                val effectiveStoreUrl = customStoreUrl?.takeIf { it.isNotBlank() }
                    ?: prefs.customStoreUrl.takeIf { it.isNotBlank() }

                val command = mutableListOf(binaryPath, "--yes", "--ignore-stdin", "--disable-clipboard").apply {
                    if (prefs.useInternalDns) add("--internal-dns")
                    add("store")
                    addProxyFlags(prefs)
                    if (expiration.isNotBlank()) {
                        add("--expiration"); add(expiration)
                    }
                    if (downloads > 0) {
                        add("--downloads"); add(downloads.toString())
                    }
                    if (!effectiveStoreUrl.isNullOrBlank()) {
                        add("--url"); add(effectiveStoreUrl)
                    }
                    addAll(filePaths)
                }

                val stagedTotalBytes = filePaths.sumOf { File(it).length().coerceAtLeast(0L) }
                executeWithDnsFallback(
                    baseCommand = command,
                    workDir = homeDir,
                    waitingState = CrocTransferState.StoreProgress(
                        stage = StoreStage.PREPARING,
                        totalBytes = stagedTotalBytes,
                        isSending = true
                    ),
                    extraEnv = emptyMap(),
                    prefs = prefs,
                    opName = "SendStore",
                    code = null,
                    engine = CrocEngine.CURRENT,
                    initialFileNames = filePaths.map { File(it).name },
                    initialTotalBytes = stagedTotalBytes
                )
            } catch (e: Exception) {
                Log.e(TAG, "SendStore failed", e)
                _state.value = CrocTransferState.Error(e.message ?: "Unknown error")
            }
        }
    }

    suspend fun revokeStore(storeId: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val binaryPath = binaryManager.getBinaryPath(CrocEngine.CURRENT)
                val prefs = prefsRepository.preferencesFlow.first()
                val command = mutableListOf(binaryPath, "--yes", "--revoke", storeId.trim()).apply {
                    if (prefs.useInternalDns) add("--internal-dns")
                    if (prefs.socks5Proxy.isNotBlank()) {
                        add("--socks5"); add(prefs.socks5Proxy)
                    }
                    if (prefs.httpProxy.isNotBlank()) {
                        add("--connect"); add(prefs.httpProxy)
                    }
                }

                val systemDns = getSystemDnsServers()
                val env = baseEnv(systemDns)

                var process = binaryManager.startProcess(
                    command = command,
                    workDir = homeDir,
                    extraEnv = env,
                    engine = CrocEngine.CURRENT
                ) ?: return@withContext Result.failure(Exception("Failed to start croc process"))

                var output = stripAnsi(process.inputStream.bufferedReader().readText())
                var exitCode = waitForExitCode(process, timeoutMs = 15_000)

                val probeResult = ProcessResult(
                    exitCode = exitCode,
                    fileNames = emptyList(),
                    totalBytes = 0L,
                    outputTail = output.lines()
                )
                if (shouldRetryWithInternalDns(probeResult, CrocEngine.CURRENT, prefs.useInternalDns, command)) {
                    addInternalDnsFlag(command)
                    process = binaryManager.startProcess(
                        command = command,
                        workDir = homeDir,
                        extraEnv = env,
                        engine = CrocEngine.CURRENT
                    ) ?: return@withContext Result.failure(Exception("Failed to start croc process"))
                    output = stripAnsi(process.inputStream.bufferedReader().readText())
                    exitCode = waitForExitCode(process, timeoutMs = 15_000)
                }

                if (exitCode == 0 || output.lowercase().contains("revoked")) {
                    Result.success(output.trim())
                } else {
                    val errorMsg = output.lines().filter { it.isNotBlank() }.lastOrNull() ?: "Revoke failed with code $exitCode"
                    Result.failure(Exception(errorMsg))
                }
            } catch (e: Exception) {
                Log.e(TAG, "revokeStore failed", e)
                Result.failure(e)
            }
        }
    }

    fun cancel() {
        _verificationPrompt.value = null
        currentProcess?.let { try { it.destroyForcibly() } catch (_: Exception) {} }
        currentProcess = null
        _state.value = CrocTransferState.Cancelled
    }

    fun reset() {
        cancel()
        _state.value = CrocTransferState.Idle
    }

    private suspend fun executeWithDnsFallback(
        baseCommand: MutableList<String>,
        workDir: File,
        waitingState: CrocTransferState,
        extraEnv: Map<String, String>,
        prefs: UserPreferencesRepository.CrocPreferences,
        opName: String,
        code: String?,
        engine: CrocEngine,
        initialFileNames: List<String> = emptyList(),
        initialTotalBytes: Long = 0L
    ) {
        val isSending = opName.startsWith("Send")
        val initialText = when (opName) {
            "SendStore" -> "Uploading to secure store…"
            "ReceiveStore" -> "Connecting to secure store…"
            else -> if (isSending) "Preparing transfer…" else "Connecting to sender…"
        }
        TransferService.startTransfer(
            context = context,
            transferId = serviceTransferId,
            isSending = isSending,
            text = initialText,
            onCancel = { cancel() }
        )
        try {
            executeWithDnsFallbackInternal(
                baseCommand = baseCommand,
                workDir = workDir,
                waitingState = waitingState,
                extraEnv = extraEnv,
                prefs = prefs,
                opName = opName,
                code = code,
                engine = engine,
                initialFileNames = initialFileNames,
                initialTotalBytes = initialTotalBytes
            )
        } finally {
            TransferService.stopTransfer(context, serviceTransferId)
        }
    }

    private suspend fun executeWithDnsFallbackInternal(
        baseCommand: MutableList<String>,
        workDir: File,
        waitingState: CrocTransferState,
        extraEnv: Map<String, String>,
        prefs: UserPreferencesRepository.CrocPreferences,
        opName: String,
        code: String?,
        engine: CrocEngine,
        initialFileNames: List<String> = emptyList(),
        initialTotalBytes: Long = 0L
    ) {
        val isStoreOp = opName.endsWith("Store")
        val isSendingOp = opName.startsWith("Send")
        val currentCommand = baseCommand.toMutableList()
        var currentEnv = extraEnv
        var currentWaitingState = waitingState
        var effectiveCode = code

        var attempt = 0
        var lastResult: ProcessResult? = null

        while (attempt <= MAX_SECURE_CHANNEL_RETRIES) {
            if (_state.value is CrocTransferState.Cancelled || !coroutineContext.isActive) {
                return
            }

            Log.d(TAG, "$opName ($engine) attempt $attempt command: ${redactCommandForLog(currentCommand)}")
            var result = runCommand(
                command = currentCommand,
                workDir = workDir,
                waitingState = currentWaitingState,
                extraEnv = currentEnv,
                engine = engine,
                initialFileNames = initialFileNames,
                isStoreOp = isStoreOp,
                isSendingOp = isSendingOp,
                initialTotalBytes = initialTotalBytes
            )
            lastResult = result

            // Check cancelled state FIRST — cancel() may have been called while parseOutput was running.
            if (_state.value is CrocTransferState.Cancelled || !coroutineContext.isActive) {
                return // keep the Cancelled state intact
            }

            if (result.isLegacyFallback) {
                if ("--confirm" in currentCommand) {
                    _state.value = CrocTransferState.Error(context.getString(R.string.transfer_verify_words_requires_current))
                    return
                }
                val effectiveRoom = if (!effectiveCode.isNullOrBlank()) effectiveCode else result.announcedCode.ifBlank { "" }
                _state.value = CrocTransferState.LegacyFallbackAvailable(
                    room = effectiveRoom,
                    reason = "The other device is using an older croc version (PAKE protocol version mismatch)."
                )
                return
            }

            if (shouldRetryWithInternalDns(result, engine, prefs.useInternalDns, currentCommand)) {
                addInternalDnsFlag(currentCommand)
                Log.w(TAG, "$opName ($engine) retry with --internal-dns: ${redactCommandForLog(currentCommand)}")
                result = runCommand(
                    command = currentCommand,
                    workDir = workDir,
                    waitingState = currentWaitingState,
                    extraEnv = currentEnv,
                    engine = engine,
                    initialFileNames = initialFileNames,
                    isStoreOp = isStoreOp,
                    isSendingOp = isSendingOp,
                    initialTotalBytes = initialTotalBytes
                )
                lastResult = result

                if (_state.value is CrocTransferState.Cancelled || !coroutineContext.isActive) {
                    return
                }

                if (result.isLegacyFallback) {
                    if ("--confirm" in currentCommand) {
                        _state.value = CrocTransferState.Error(context.getString(R.string.transfer_verify_words_requires_current))
                        return
                    }
                    val effectiveRoom = if (!effectiveCode.isNullOrBlank()) effectiveCode else result.announcedCode.ifBlank { "" }
                    _state.value = CrocTransferState.LegacyFallbackAvailable(
                        room = effectiveRoom,
                        reason = "The other device is using an older croc version (PAKE protocol version mismatch)."
                    )
                    return
                }
            }

            if (isSuccessfulTransfer(result)) {
                break
            }

            val canRetry = !opName.endsWith("Store") &&
                    isCouldNotSecureChannel(result) &&
                    attempt < MAX_SECURE_CHANNEL_RETRIES

            if (canRetry) {
                attempt++
                val backoffMs = attempt * INITIAL_BACKOFF_MS

                // SMART CODE PRESERVATION:
                // If code was not originally specified (e.g. sender auto-generated code),
                // reuse the code announced on attempt 0 so the peer can reconnect to the same room.
                if (effectiveCode.isNullOrBlank() && result.announcedCode.isNotBlank()) {
                    effectiveCode = result.announcedCode.trim()
                }

                if (!effectiveCode.isNullOrBlank()) {
                    currentEnv = secretEnv(effectiveCode)
                    currentWaitingState = CrocTransferState.WaitingForPeer(effectiveCode)
                    _state.value = currentWaitingState
                }

                Log.w(
                    TAG,
                    "$opName ($engine) could not secure channel on attempt ${attempt - 1}. " +
                            "Retrying ($attempt/$MAX_SECURE_CHANNEL_RETRIES) in ${backoffMs}ms with code '${effectiveCode ?: ""}'..."
                )
                delay(backoffMs)

                if (_state.value is CrocTransferState.Cancelled || !coroutineContext.isActive) {
                    return
                }
                continue
            }

            break
        }

        if (_state.value is CrocTransferState.Cancelled) {
            return
        }

        val finalResult = lastResult ?: return
        if (opName == "SendStore") {
            val evaluated = evaluateStoreResult(finalResult, lastStoreExpiration, lastStoreDownloads)
            _state.value = evaluated
            if (evaluated is CrocTransferState.StoreCompleted) {
                val count = evaluated.fileCount
                TransferService.notifyCompleteIfBackground(
                    context = context,
                    title = "Store upload complete",
                    text = "$count item${if (count == 1) "" else "s"} encrypted and uploaded"
                )
            }
            return
        }

        if (isSuccessfulTransfer(finalResult)) {
            val totalCount = finalResult.totalFileCount.coerceAtLeast(finalResult.fileNames.size)
            _state.value = CrocTransferState.Completed(
                fileNames = finalResult.fileNames,
                totalBytes = finalResult.totalBytes,
                peerIp = finalResult.peerIp,
                totalFileCount = totalCount,
                receivedText = finalResult.receivedText,
                durationMs = finalResult.durationMs
            )
            val isSend = opName.startsWith("Send")
            TransferService.notifyCompleteIfBackground(
                context = context,
                title = if (isSend) "Transfer sent" else "Transfer received",
                text = if (finalResult.receivedText != null) {
                    "Text message received"
                } else {
                    val count = totalCount.coerceAtLeast(1)
                    "$count file${if (count == 1) "" else "s"} ${if (isSend) "sent" else "saved"}"
                }
            )
        } else {
            _state.value = CrocTransferState.Error(errorMessageFor(finalResult))
        }
    }

    private suspend fun runCommand(
        command: List<String>,
        workDir: File,
        waitingState: CrocTransferState,
        extraEnv: Map<String, String>,
        engine: CrocEngine,
        initialFileNames: List<String> = emptyList(),
        isStoreOp: Boolean = false,
        isSendingOp: Boolean = true,
        initialTotalBytes: Long = 0L
    ): ProcessResult {
        val systemDns = getSystemDnsServers()
        val env = baseEnv(systemDns, extraEnv)
        currentProcess = binaryManager.startProcess(
            command = command,
            workDir = workDir,
            extraEnv = env,
            engine = engine
        )
        _state.value = waitingState
        return parseOutput(
            process = currentProcess!!,
            initialFileNames = initialFileNames,
            engine = engine,
            isStoreOp = isStoreOp,
            isSendingOp = isSendingOp,
            initialTotalBytes = initialTotalBytes
        )
    }

    private fun redactCommandForLog(command: List<String>): String {
        val redacted = command.toMutableList()
        var i = 0
        while (i < redacted.size) {
            if ((redacted[i] == "--pass" || redacted[i] == "--code") && i + 1 < redacted.size) {
                redacted[i + 1] = "****"
                i++
            }
            i++
        }
        return redacted.joinToString(" ")
    }

    private fun addInternalDnsFlag(command: MutableList<String>) {
        if (command.contains("--internal-dns")) return
        val index = if (command.size > 1) 2 else 1
        command.add(index, "--internal-dns")
    }

    internal fun errorMessageFor(result: ProcessResult): String {
        return formatErrorMessage(result.exitCode, result.outputTail)
    }

    private fun hasCliUsageExit(result: ProcessResult): Boolean {
        return hasCliUsageExit(result.outputTail)
    }

    private fun isSuccessfulTransfer(result: ProcessResult): Boolean {
        if (result.exitCode != 0 || hasCliUsageExit(result)) return false
        if (result.isStoreTransfer || result.storeBrowserLink.isNotBlank() || result.storeId.isNotBlank()) return true
        if (result.fileNames.isNotEmpty() || result.totalBytes > 0L) return true
        // If we captured a peer IP, the transfer happened
        if (result.peerIp.isNotBlank()) return true

        return result.outputTail.any {
            val line = it.lowercase()
            "sending '" in line || "receiving '" in line ||
                    "sending (" in line || "receiving (" in line ||
                    "stored transfer is encrypted" in line ||
                    "browser link:" in line ||
                    "verified download committed" in line ||
                    "encrypted upload complete" in line
        }
    }

    private fun waitForExitCode(process: Process, timeoutMs: Long = 15_000): Int {
        return try {
            if (process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)) {
                val exitCode = process.exitValue()
                Log.i(TAG, "croc exited: $exitCode")
                exitCode
            } else {
                -1
            }
        } catch (_: Exception) {
            -1
        }
    }

    private suspend fun parseOutput(
        process: Process,
        initialFileNames: List<String>,
        engine: CrocEngine,
        isStoreOp: Boolean = false,
        isSendingOp: Boolean = true,
        initialTotalBytes: Long = 0L
    ): ProcessResult {
        val reader = BufferedReader(InputStreamReader(process.inputStream))
        val fileNames = initialFileNames.toMutableList()
        var totalBytes = initialTotalBytes
        var currentFileName = fileNames.firstOrNull() ?: ""
        var peerIp = ""
        var totalFilesFromProgress = fileNames.size
        val outputTail = ArrayDeque<String>()
        var isTextTransfer = false
        var capturingText = false
        val receivedTextLines = mutableListOf<String>()
        var isLegacyFallback = false
        var announcedCode = ""
        var isStoreTransfer = isStoreOp
        var storeBrowserLink = ""
        var storeCliToken = ""
        var storeId = ""
        var storeExpiresAt = 0L
        var storeRawExpiration = ""
        var storeDownloadsLimit = 0
        var nextIsBrowserLink = false
        var nextIsCliToken = false
        var lastSpeedBytesPerSec = 0L
        var lastEtaSeconds = 0
        var inStartupBanner = false
        var hasSeenNonBannerOutput = false
        var peerConnectedAtMs = 0L
        var transferStartedAtMs = 0L

        // Output patterns shared by the current and legacy engines.
        // Matches: "Sending (->1.2.3.4:9009)", "Receiving (<-1.2.3.4:9009)", or "Sending (10.0.0.1->1.2.3.4)"
        val peerIpRegex = Regex("""(?:->|<-)([0-9a-fA-F:.]+)""")
        // Matches size: "(42/100 kB)", "(450 kB / 1.0 MB, 1.2 MB/s)", or "(23/23 B)"
        val sizeInProgressRegex = Regex("""(\d+(?:\.\d+)?)\s*([a-zA-Z]+)?\s*/\s*(\d+(?:\.\d+)?)\s*([a-zA-Z]+)""")
        // Matches old format: Sending 'filename' (100 kB)
        val oldSendingRegex = Regex("""'([^']+)'""")
        val oldSizeRegex = Regex("""\((\d+(?:\.\d+)?)\s*(\w+)\)""")

        // Track per-file sizes to compute total
        val fileSizeMap = mutableMapOf<String, Long>()

        try {
            var line: String?
            while (reader.readLine().also { line = it } != null && coroutineContext.isActive) {
                val rawLine = line ?: continue
                val l = stripAnsi(rawLine)
                if (!isStoreOp && engine == CrocEngine.CURRENT && !capturingText) {
                    val words = verificationWords.matchEntire(l)?.groupValues?.get(1)
                    if (words != null) {
                        if (currentProcess === process && _state.value is CrocTransferState.WaitingForPeer) {
                            _verificationPrompt.value = VerificationPrompt(words, process)
                        }
                        continue
                    }
                }
                if (!capturingText && peerIp.isBlank() && !hasSeenNonBannerOutput) {
                    val clean = l.trim()
                    if (bannerBorderRegex.matches(clean)) {
                        inStartupBanner = !inStartupBanner
                        continue
                    }
                    if (inStartupBanner || isBannerBoxLine(l)) {
                        continue
                    }
                    if (clean.isNotEmpty()) {
                        hasSeenNonBannerOutput = true
                    }
                }
                Log.d(TAG, "croc> $l")
                outputTail.addLast(l)
                if (outputTail.size > 80) outputTail.removeFirst()

                // Narrow match: only on literal substring "unsupported PAKE protocol version"
                if (l.lowercase().contains("unsupported pake protocol version")) {
                    isLegacyFallback = true
                    try { process.destroyForcibly() } catch (_: Exception) {}
                    break
                }

                // Skip blank / whitespace-only lines
                if (l.isBlank()) continue

                // In Store mode, extract credentials and lifecycle stages BEFORE any Direct-mode rules.
                if (isStoreOp) {
                    StoreShareParser.parse(l)?.let { parsed ->
                        isStoreTransfer = true
                        storeBrowserLink = parsed.browserLink
                        storeCliToken = parsed.cliToken
                        if (parsed.storeId.isNotBlank()) storeId = parsed.storeId
                        nextIsBrowserLink = false
                        nextIsCliToken = false
                    }

                    if (l.contains("Browser link:")) {
                        val inline = StoreShareParser.parse(l.substringAfter("Browser link:"))
                        if (inline != null) {
                            storeBrowserLink = inline.browserLink
                            storeCliToken = inline.cliToken
                            if (inline.storeId.isNotBlank()) storeId = inline.storeId
                            nextIsBrowserLink = false
                        } else {
                            nextIsBrowserLink = true
                        }
                        isStoreTransfer = true
                        continue
                    }
                    if (nextIsBrowserLink) {
                        val trimmed = l.trim()
                        val parsed = StoreShareParser.parse(trimmed)
                        if (parsed != null) {
                            storeBrowserLink = parsed.browserLink
                            storeCliToken = parsed.cliToken
                            if (parsed.storeId.isNotBlank()) storeId = parsed.storeId
                            nextIsBrowserLink = false
                            continue
                        } else if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
                            storeBrowserLink = trimmed
                            nextIsBrowserLink = false
                            continue
                        }
                    }

                    if (l.contains("CLI recipient:")) {
                        val inline = StoreShareParser.parse(l.substringAfter("CLI recipient:"))
                        if (inline != null) {
                            storeBrowserLink = inline.browserLink
                            storeCliToken = inline.cliToken
                            if (inline.storeId.isNotBlank()) storeId = inline.storeId
                            nextIsCliToken = false
                        } else {
                            nextIsCliToken = true
                        }
                        isStoreTransfer = true
                        continue
                    }
                    if (nextIsCliToken) {
                        val trimmed = l.trim()
                        val parsed = StoreShareParser.parse(trimmed)
                        if (parsed != null) {
                            storeBrowserLink = parsed.browserLink
                            storeCliToken = parsed.cliToken
                            if (parsed.storeId.isNotBlank()) storeId = parsed.storeId
                            nextIsCliToken = false
                            continue
                        } else if (trimmed.startsWith("croc-store-v1")) {
                            storeCliToken = trimmed
                            nextIsCliToken = false
                            continue
                        }
                    }

                    if (l.contains("croc --revoke")) {
                        storeId = l.substringAfter("croc --revoke").trim()
                        isStoreTransfer = true
                        continue
                    }

                    if (l.contains("Stored transfer is encrypted and available until") ||
                        l.contains("Encrypted stored transfer")) {
                        isStoreTransfer = true
                        if (l.contains("available until")) {
                            storeRawExpiration = l.substringAfter("available until").substringBefore(" or ").trim().removeSuffix(".")
                            val parsedTs = StoreShareParser.parseExpirationTimestamp(storeRawExpiration)
                            if (parsedTs > 0L) storeExpiresAt = parsedTs
                            if (l.contains(" or ")) {
                                val dlSection = l.substringAfter(" or ").lowercase()
                                if ("one verified download" in dlSection) {
                                    storeDownloadsLimit = 1
                                } else {
                                    Regex("""(\d+)\s+verified\s+downloads""").find(dlSection)?.let { m ->
                                        storeDownloadsLimit = m.groupValues[1].toIntOrNull() ?: 0
                                    }
                                }
                            }
                        }
                        continue
                    }

                    if (l.contains("Total:")) {
                        Regex("""Total:\s*(\d+(?:\.\d+)?)\s*(\w+)""").find(l)?.let { m ->
                            val num = m.groupValues[1].toDoubleOrNull() ?: 0.0
                            val unit = m.groupValues[2]
                            val parsedBytes = parseSize(num, unit)
                            if (parsedBytes > 0L) totalBytes = parsedBytes
                        }
                        continue
                    }

                    if (l.contains("Hashing")) {
                        val detail = when {
                            ":" in l -> l.substringAfter(":").trim()
                            else -> l.substringAfter("Hashing").trim()
                        }.removeSuffix("...").trim()
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.HASHING,
                            detail = detail,
                            fileName = detail,
                            totalBytes = totalBytes,
                            isSending = isSendingOp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = if (detail.isNotBlank()) "Hashing $detail…" else "Hashing files…",
                            indeterminate = true
                        )
                        continue
                    }

                    if (l.contains("Reserving encrypted temporary storage")) {
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.RESERVING,
                            totalBytes = totalBytes,
                            isSending = isSendingOp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "Reserving encrypted storage…",
                            indeterminate = true
                        )
                        continue
                    }

                    if (l.contains("Uploading encrypted manifest")) {
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.UPLOADING_MANIFEST,
                            totalBytes = totalBytes,
                            isSending = isSendingOp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "Uploading encrypted manifest…",
                            indeterminate = true
                        )
                        continue
                    }

                    if (l.contains("Finalizing encrypted transfer") || l.contains("Encrypted upload complete")) {
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.FINALIZING,
                            totalBytes = totalBytes,
                            isSending = true
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "Finalizing encrypted transfer…",
                            indeterminate = true
                        )
                        continue
                    }

                    if (l.contains("Verified download committed")) {
                        isStoreTransfer = true
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.VERIFYING,
                            totalBytes = totalBytes,
                            isSending = false
                        )
                        continue
                    }

                    val storeProgressMatch = progressLineRegex.find(l)
                    if (storeProgressMatch != null) {
                        val (_, _, name, percentText, sizeSection) = storeProgressMatch.destructured
                        val percent = percentText.toIntOrNull() ?: 0
                        val parsedSpeed = parseSpeedBytesPerSec(sizeSection).takeIf { it > 0L } ?: parseSpeedBytesPerSec(l)
                        if (parsedSpeed > 0L) lastSpeedBytesPerSec = parsedSpeed
                        val hasEtaBracket = etaBracketRegex.containsMatchIn(l)
                        val parsedEta = if (hasEtaBracket) parseEtaSecondsFromLine(l) else lastEtaSeconds
                        if (hasEtaBracket) lastEtaSeconds = parsedEta

                        var cleanedName = name.trim()
                        if (cleanedName.startsWith("Uploading ", ignoreCase = true)) {
                            cleanedName = cleanedName.substring(10).trim()
                        } else if (cleanedName.startsWith("Downloading ", ignoreCase = true)) {
                            cleanedName = cleanedName.substring(12).trim()
                        }
                        if (!Regex("""^\d+\s+files""").containsMatchIn(cleanedName)) {
                            val unElided = cleanedName.removeSuffix("...").trim()
                            val existingFullName = fileNames.firstOrNull { it.startsWith(unElided) || it == cleanedName }
                            currentFileName = existingFullName ?: unElided.ifBlank { cleanedName }
                            if (currentFileName.isNotBlank() && currentFileName !in fileNames && initialFileNames.isEmpty()) {
                                fileNames.add(currentFileName)
                            }
                        }

                        var transferredBytes = totalBytes * percent / 100
                        sizeInProgressRegex.find(sizeSection)?.let { size ->
                            val (transferred, transferredUnit, total, unit) = size.destructured
                            val parsedTotal = parseSize(total.toDoubleOrNull() ?: 0.0, unit)
                            if (parsedTotal > 0L) totalBytes = parsedTotal
                            transferredBytes = parseSize(
                                transferred.toDoubleOrNull() ?: 0.0,
                                transferredUnit.ifEmpty { unit }
                            )
                        }
                        val safeTotal = totalBytes.coerceAtLeast(1L)
                        if (transferStartedAtMs == 0L) transferStartedAtMs = SystemClock.elapsedRealtime()
                        _state.value = CrocTransferState.StoreProgress(
                            stage = if (isSendingOp) StoreStage.UPLOADING else StoreStage.DOWNLOADING,
                            fileName = currentFileName,
                            bytesTransferred = transferredBytes.coerceAtMost(safeTotal),
                            totalBytes = safeTotal,
                            speedBytesPerSec = lastSpeedBytesPerSec,
                            etaSeconds = parsedEta,
                            isSending = isSendingOp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "${if (isSendingOp) "Uploading" else "Downloading"} ${currentFileName.ifBlank { "files" }} ($percent%)",
                            progressPercent = percent,
                            indeterminate = false
                        )
                        continue
                    }

                    if (l.trimStart().startsWith("Uploading ")) {
                        val fName = l.substringAfter("Uploading ").trim()
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.UPLOADING,
                            fileName = fName,
                            totalBytes = totalBytes,
                            isSending = true
                        )
                        continue
                    }

                    if (l.trimStart().startsWith("Downloading ")) {
                        val fName = l.substringAfter("Downloading ").trim()
                        if (fName.isNotBlank()) {
                            currentFileName = fName
                            if (currentFileName !in fileNames && initialFileNames.isEmpty()) {
                                fileNames.add(currentFileName)
                            }
                        }
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.DOWNLOADING,
                            fileName = fName,
                            totalBytes = totalBytes,
                            isSending = false
                        )
                        continue
                    }

                    if (l.trimStart().startsWith("Verifying ")) {
                        val fName = l.substringAfter("Verifying ").trim()
                        if (fName.isNotBlank() && fName !in fileNames && initialFileNames.isEmpty()) {
                            fileNames.add(fName)
                        }
                        _state.value = CrocTransferState.StoreProgress(
                            stage = StoreStage.VERIFYING,
                            fileName = fName,
                            totalBytes = totalBytes,
                            isSending = false
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = if (fName.isNotBlank()) "Verifying $fName…" else "Verifying download…",
                            indeterminate = true
                        )
                        continue
                    }

                    if (isFallbackProgressLine(l)) {
                        Regex("(\\d+)%").find(l)?.let { match ->
                            val percent = match.groupValues[1].toIntOrNull() ?: 0
                            val parsedSpeed = parseSpeedBytesPerSec(l)
                            if (parsedSpeed > 0L) lastSpeedBytesPerSec = parsedSpeed
                            val hasEtaBracket = etaBracketRegex.containsMatchIn(l)
                            val parsedEta = if (hasEtaBracket) parseEtaSecondsFromLine(l) else lastEtaSeconds
                            if (hasEtaBracket) lastEtaSeconds = parsedEta
                            val safeTotal = totalBytes.coerceAtLeast(1L)
                            if (transferStartedAtMs == 0L) transferStartedAtMs = SystemClock.elapsedRealtime()
                            _state.value = CrocTransferState.StoreProgress(
                                stage = if (isSendingOp) StoreStage.UPLOADING else StoreStage.DOWNLOADING,
                                fileName = currentFileName,
                                bytesTransferred = safeTotal * percent / 100,
                                totalBytes = safeTotal,
                                speedBytesPerSec = lastSpeedBytesPerSec,
                                etaSeconds = parsedEta,
                                isSending = isSendingOp
                            )
                            TransferService.updateTransfer(
                                context = context,
                                transferId = serviceTransferId,
                                text = "${if (isSendingOp) "Uploading" else "Downloading"} ($percent%)",
                                progressPercent = percent,
                                indeterminate = false
                            )
                        }
                        continue
                    }

                    continue
                }

                // Code announcement
                if (l.contains("Code is:")) {
                    val code = l.substringAfter("Code is:").trim()
                    announcedCode = code
                    _state.value = CrocTransferState.WaitingForPeer(code)
                    continue
                }

                // Interruption & live secure retry announcement
                if (l.contains("detected a transfer interruption") || l.contains("Retrying securely")) {
                    _state.value = CrocTransferState.WaitingForPeer("Connection interrupted. Retrying securely...")
                    continue
                }

                // Detect text transfer: "Receiving text message (5 B)"
                // MUST be checked before the generic "Receiving" check below
                if (l.contains("Receiving text message")) {
                    isTextTransfer = true
                    // Parse text size from the prompt
                    oldSizeRegex.find(l)?.let { match ->
                        val num = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        val unit = match.groupValues[2]
                        totalBytes = parseSize(num, unit)
                    }
                    continue
                }

                // If we are capturing text content, collect lines
                if (capturingText) {
                    receivedTextLines.add(l)
                    continue
                }

                // Peer connection line: "Sending (->IP:PORT)" or "Receiving (<-IP:PORT)"
                if (l.contains("Sending") || l.contains("Receiving")) {
                    peerIpRegex.find(l)?.let { match ->
                        val rawIp = match.groupValues[1]
                        peerIp = if ('.' in rawIp && rawIp.count { it == ':' } == 1) rawIp.substringBefore(":") else rawIp
                        if (peerConnectedAtMs == 0L) peerConnectedAtMs = SystemClock.elapsedRealtime()
                    }
                    // If this is a text transfer, start capturing text after the Receiving line
                    if (isTextTransfer && l.contains("Receiving")) {
                        capturingText = true
                        continue
                    }
                    // Old format: Sending 'filename' (100 kB)
                    oldSendingRegex.find(l)?.let { match ->
                        currentFileName = match.groupValues[1]
                        if (currentFileName !in fileNames) fileNames.add(currentFileName)
                    }
                    oldSizeRegex.find(l)?.let { match ->
                        val num = match.groupValues[1].toDoubleOrNull() ?: 0.0
                        val unit = match.groupValues[2]
                        totalBytes = parseSize(num, unit)
                    }
                    continue
                }

                // File preparation / hashing detection (e.g. "Hashing 1/3: filename.txt" or "Hashing filename.txt... 50% |...| (114/229 MB)")
                if (l.contains("Hashing")) {
                    val hashingName = when {
                        ":" in l -> l.substringAfter(":").trim()
                        l.contains("Hashing ") -> l.substringAfter("Hashing ").substringBefore("...").substringBefore("%").trim()
                        else -> ""
                    }.removeSuffix("...").trim()

                    // If size information is present in the hashing line, pre-populate fileSizeMap
                    sizeInProgressRegex.find(l)?.let { sizeMatch ->
                        val totalNum = sizeMatch.groupValues[3].toDoubleOrNull() ?: 0.0
                        val totalUnit = sizeMatch.groupValues[4]
                        val fileTotalBytes = parseSize(totalNum, totalUnit)
                        if (fileTotalBytes > 0L) {
                            val matchedFile = if (initialFileNames.isNotEmpty()) {
                                fileNames.firstOrNull { it.startsWith(hashingName) || hashingName.startsWith(it) }
                                    ?: fileNames.firstOrNull()
                            } else {
                                hashingName.ifBlank { null }
                            }
                            if (matchedFile != null) {
                                fileSizeMap[matchedFile] = fileTotalBytes
                                if (totalBytes == 0L) {
                                    totalBytes = fileTotalBytes
                                }
                            }
                        }
                    }
                    // Stay in Preparing state during hashing; do not treat hashing as active transfer
                    continue
                }

                // Bundled progress starts with N/M and reports bytes for the whole transfer.
                val progressMatch = progressLineRegex.find(l)
                if (progressMatch != null) {
                    val (bundleFile, bundleCount, name, percentText, sizeSection, file, count) =
                        progressMatch.destructured
                    val rawName = name.trim()
                    if (rawName.startsWith("Hashing", ignoreCase = true)) {
                        continue
                    }
                    val percent = percentText.toIntOrNull() ?: 0
                    val currentFileNum = bundleFile.toIntOrNull() ?: file.toIntOrNull()
                    val totalFileNum = bundleCount.toIntOrNull() ?: count.toIntOrNull()

                    val parsedSpeed = parseSpeedBytesPerSec(sizeSection).takeIf { it > 0L } ?: parseSpeedBytesPerSec(l)
                    if (parsedSpeed > 0L) lastSpeedBytesPerSec = parsedSpeed
                    val hasEtaBracket = etaBracketRegex.containsMatchIn(l)
                    val parsedEta = if (hasEtaBracket) parseEtaSecondsFromLine(l) else lastEtaSeconds
                    if (hasEtaBracket) lastEtaSeconds = parsedEta
                    val effectiveSpeed = if (parsedSpeed > 0L) parsedSpeed else lastSpeedBytesPerSec

                    var cleanedName = rawName
                    if (cleanedName.startsWith("Uploading ", ignoreCase = true)) {
                        cleanedName = cleanedName.substring(10).trim()
                    } else if (cleanedName.startsWith("Downloading ", ignoreCase = true)) {
                        cleanedName = cleanedName.substring(12).trim()
                    }

                    val multiFilesMatch = Regex("""^(\d+)\s+files""").find(cleanedName)
                    if (multiFilesMatch != null) {
                        val totalCount = multiFilesMatch.groupValues[1].toIntOrNull()
                        if (totalCount != null && totalCount > 0) {
                            totalFilesFromProgress = totalCount
                        }
                    } else {
                        val unElided = cleanedName.removeSuffix("...").trim()
                        val existingFullName = fileNames.firstOrNull { it.startsWith(unElided) || it == cleanedName }
                        currentFileName = existingFullName ?: unElided.ifBlank { cleanedName }
                        if (currentFileName.isNotBlank() && currentFileName !in fileNames) {
                            // In send mode, do not add unknown phantom files
                            if (initialFileNames.isEmpty()) {
                                fileNames.add(currentFileName)
                            }
                        }
                    }

                    if (bundleCount.isNotEmpty()) {
                        val transferredBytes = sizeInProgressRegex.find(sizeSection)?.let { size ->
                            val (transferred, transferredUnit, total, unit) = size.destructured
                            totalBytes = parseSize(total.toDouble(), unit, unitBase = 1000L).coerceAtLeast(1)
                            parseSize(transferred.toDouble(), transferredUnit.ifEmpty { unit }, unitBase = 1000L)
                        } ?: totalBytes * percent / 100
                        totalFilesFromProgress = totalFileNum?.coerceAtLeast(1) ?: 1
                        if (transferStartedAtMs == 0L) transferStartedAtMs = SystemClock.elapsedRealtime()
                        _state.value = CrocTransferState.Transferring(
                            fileName = currentFileName,
                            currentFile = (currentFileNum ?: 1).coerceIn(1, totalFilesFromProgress),
                            totalFiles = totalFilesFromProgress,
                            currentFilePercent = percent,
                            bytesTransferred = transferredBytes.coerceAtMost(totalBytes),
                            totalBytes = totalBytes,
                            speedBytesPerSec = effectiveSpeed,
                            etaSeconds = parsedEta,
                            peerIp = peerIp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "${currentFileName.ifBlank { "Transferring" }} ($percent%)",
                            progressPercent = percent,
                            indeterminate = false
                        )
                        continue
                    }

                    // Parse per-file size from "(current/total unit)" or "(currentUnit / totalUnit)"
                    sizeInProgressRegex.find(sizeSection)?.let { sizeMatch ->
                        val totalNum = sizeMatch.groupValues[3].toDoubleOrNull() ?: 0.0
                        val totalUnit = sizeMatch.groupValues[4]

                        val fileTotalBytes = parseSize(totalNum, totalUnit)
                        fileSizeMap[currentFileName] = fileTotalBytes
                        if (fileTotalBytes > 0L && totalBytes == 0L) {
                            totalBytes = fileTotalBytes
                        }
                    }

                    // Update file count from N/M suffix
                    if (totalFileNum != null && totalFileNum > 0) {
                        totalFilesFromProgress = totalFileNum
                    }

                    // Compute cumulative total bytes from all known file sizes
                    val cumulativeTotal = fileSizeMap.values.sum()
                    if (cumulativeTotal > 0) {
                        totalBytes = cumulativeTotal
                    }

                    // Compute bytes transferred
                    val completedBytes = fileNames.filter { it != currentFileName }
                        .sumOf { fileSizeMap[it] ?: 0L }
                    val currentFileSize = fileSizeMap[currentFileName] ?: 0L
                    val currentFileTransferred = if (currentFileSize > 0) {
                        (currentFileSize * percent / 100)
                    } else {
                        (totalBytes * percent / 100)
                    }
                    val bytesTransferred = completedBytes + currentFileTransferred

                    val effectiveTotalFiles = if (initialFileNames.isNotEmpty()) {
                        initialFileNames.size
                    } else {
                        totalFilesFromProgress.coerceAtLeast(fileNames.size).coerceAtLeast(1)
                    }
                    val effectiveCurrentFile = if (currentFileNum != null) {
                        currentFileNum
                    } else {
                        val idx = fileNames.indexOf(currentFileName)
                        if (idx >= 0) idx + 1 else 1
                    }.coerceIn(1, effectiveTotalFiles)

                    if (transferStartedAtMs == 0L) transferStartedAtMs = SystemClock.elapsedRealtime()
                    _state.value = CrocTransferState.Transferring(
                        fileName = currentFileName,
                        currentFile = effectiveCurrentFile,
                        totalFiles = effectiveTotalFiles,
                        currentFilePercent = percent,
                        bytesTransferred = bytesTransferred.coerceAtMost(totalBytes.coerceAtLeast(1)),
                        totalBytes = totalBytes.coerceAtLeast(1),
                        speedBytesPerSec = effectiveSpeed,
                        etaSeconds = parsedEta,
                        peerIp = peerIp
                    )
                    TransferService.updateTransfer(
                        context = context,
                        transferId = serviceTransferId,
                        text = "${currentFileName.ifBlank { "Transferring" }} ($percent%)",
                        progressPercent = percent,
                        indeterminate = false
                    )
                    continue
                }

                // Store output parsing:
                if (l.contains("Stored transfer is encrypted and available until") ||
                    l.contains("Encrypted stored transfer")) {
                    isStoreTransfer = true
                    if (l.contains("available until")) {
                        storeRawExpiration = l.substringAfter("available until").substringBefore("or").trim()
                        if (l.contains(" or ")) {
                            val dlSection = l.substringAfter(" or ").lowercase()
                            if ("one verified download" in dlSection) {
                                storeDownloadsLimit = 1
                            } else {
                                Regex("""(\d+)\s+verified\s+downloads""").find(dlSection)?.let { m ->
                                    storeDownloadsLimit = m.groupValues[1].toIntOrNull() ?: 0
                                }
                            }
                        }
                    }
                }

                if (l.contains("Downloading ")) {
                    val fName = l.substringAfter("Downloading ").trim()
                    if (fName.isNotBlank()) {
                        currentFileName = fName
                        if (currentFileName !in fileNames) fileNames.add(currentFileName)
                    }
                    isStoreTransfer = true
                }

                if (l.contains("Verifying ")) {
                    val fName = l.substringAfter("Verifying ").trim()
                    if (fName.isNotBlank() && fName !in fileNames) {
                        fileNames.add(fName)
                    }
                    isStoreTransfer = true
                }

                if (l.contains("Total:")) {
                    Regex("""Total:\s*(\d+(?:\.\d+)?)\s*(\w+)""").find(l)?.let { m ->
                        val num = m.groupValues[1].toDoubleOrNull() ?: 0.0
                        val unit = m.groupValues[2]
                        totalBytes = parseSize(num, unit)
                    }
                }

                if (l.contains("Verified download committed") || l.contains("Encrypted upload complete")) {
                    isStoreTransfer = true
                }

                if (l.contains("Browser link:")) {
                    nextIsBrowserLink = true
                    continue
                }
                if (nextIsBrowserLink) {
                    if (l.trim().startsWith("http")) {
                        storeBrowserLink = l.trim()
                        nextIsBrowserLink = false
                    }
                } else if (l.trim().startsWith("http") && (l.contains("/s/") || l.contains("#v1."))) {
                    storeBrowserLink = l.trim()
                    isStoreTransfer = true
                }

                if (l.contains("CLI recipient:")) {
                    nextIsCliToken = true
                    continue
                }
                if (nextIsCliToken) {
                    if (l.trim().startsWith("croc-store-v1")) {
                        storeCliToken = l.trim()
                        nextIsCliToken = false
                    }
                } else if (l.trim().startsWith("croc-store-v1")) {
                    storeCliToken = l.trim()
                    isStoreTransfer = true
                }

                if (l.contains("croc --revoke")) {
                    storeId = l.substringAfter("croc --revoke").trim()
                    isStoreTransfer = true
                }

                // File count completion marker printed by croc: " 1/3" or "1/3"
                Regex("""^\s*(\d+)/(\d+)\s*$""").find(l)?.let { m ->
                    val total = m.groupValues[2].toIntOrNull()
                    if (total != null && total > 0) {
                        totalFilesFromProgress = total
                    }
                }

                // Fallback: simple percent match for lines we didn't parse above
                if (isFallbackProgressLine(l)) {
                    Regex("(\\d+)%").find(l)?.let { match ->
                        val percent = match.groupValues[1].toIntOrNull() ?: 0
                        val parsedSpeed = parseSpeedBytesPerSec(l)
                        if (parsedSpeed > 0L) lastSpeedBytesPerSec = parsedSpeed
                        val hasEtaBracket = etaBracketRegex.containsMatchIn(l)
                        val parsedEta = if (hasEtaBracket) parseEtaSecondsFromLine(l) else lastEtaSeconds
                        if (hasEtaBracket) lastEtaSeconds = parsedEta
                        val effectiveTotalFiles = if (initialFileNames.isNotEmpty()) {
                            initialFileNames.size
                        } else {
                            totalFilesFromProgress.coerceAtLeast(fileNames.size).coerceAtLeast(1)
                        }
                        val effectiveCurrentFile = (fileNames.indexOf(currentFileName) + 1).coerceIn(1, effectiveTotalFiles)
                        if (transferStartedAtMs == 0L) transferStartedAtMs = SystemClock.elapsedRealtime()
                        _state.value = CrocTransferState.Transferring(
                            fileName = currentFileName,
                            currentFile = effectiveCurrentFile,
                            totalFiles = effectiveTotalFiles,
                            currentFilePercent = percent,
                            bytesTransferred = totalBytes * percent / 100,
                            totalBytes = totalBytes.coerceAtLeast(1),
                            speedBytesPerSec = lastSpeedBytesPerSec,
                            etaSeconds = parsedEta,
                            peerIp = peerIp
                        )
                        TransferService.updateTransfer(
                            context = context,
                            transferId = serviceTransferId,
                            text = "${currentFileName.ifBlank { "Transferring" }} ($percent%)",
                            progressPercent = percent,
                            indeterminate = false
                        )
                    }
                }
            }

            val exitCode = waitForExitCode(process)
            val measuredStart = transferStartedAtMs.takeIf { it > 0L } ?: peerConnectedAtMs
            val durationMs = if (measuredStart > 0L) {
                (SystemClock.elapsedRealtime() - measuredStart).coerceAtLeast(0L)
            } else {
                0L
            }
            val receivedText = if (isTextTransfer && receivedTextLines.isNotEmpty()) {
                receivedTextLines.joinToString("\n")
            } else null
            val effectiveLegacyFallback = isLegacyFallback || outputTail.any {
                it.lowercase().contains("unsupported pake protocol version")
            }
            val derivedShare = StoreShareParser.extractFromOutput(
                lines = outputTail.toList(),
                existingBrowserLink = storeBrowserLink,
                existingCliToken = storeCliToken,
                existingStoreId = storeId
            )
            val finalBrowserLink = derivedShare?.browserLink ?: storeBrowserLink
            val finalCliToken = derivedShare?.cliToken ?: storeCliToken
            val effectiveStoreId = derivedShare?.storeId?.ifBlank { storeId }.orEmpty().ifBlank {
                if (finalBrowserLink.contains("/s/")) {
                    finalBrowserLink.substringAfter("/s/").substringBefore("#").trim()
                } else ""
            }
            return ProcessResult(
                exitCode = exitCode,
                fileNames = fileNames,
                totalBytes = totalBytes,
                outputTail = outputTail.toList(),
                peerIp = peerIp,
                totalFileCount = totalFilesFromProgress,
                receivedText = receivedText,
                isLegacyFallback = effectiveLegacyFallback,
                announcedCode = announcedCode,
                isStoreTransfer = isStoreTransfer || derivedShare != null || finalBrowserLink.isNotBlank(),
                storeBrowserLink = finalBrowserLink,
                storeCliToken = finalCliToken,
                storeId = effectiveStoreId,
                storeExpiresAt = storeExpiresAt,
                storeRawExpiration = storeRawExpiration,
                storeDownloadsLimit = storeDownloadsLimit,
                durationMs = durationMs
            )
        } catch (e: InterruptedIOException) {
            val exitCode = waitForExitCode(process)
            if (_state.value is CrocTransferState.Cancelled || !coroutineContext.isActive) {
                Log.i(TAG, "croc output interrupted during cancellation")
            } else {
                Log.w(TAG, "croc output stream interrupted; using process exit state", e)
            }
            val effectiveLegacyFallback = isLegacyFallback || outputTail.any {
                it.lowercase().contains("unsupported pake protocol version")
            }
            val derivedShare = StoreShareParser.extractFromOutput(
                lines = outputTail.toList(),
                existingBrowserLink = storeBrowserLink,
                existingCliToken = storeCliToken,
                existingStoreId = storeId
            )
            return ProcessResult(
                exitCode = exitCode,
                fileNames = fileNames,
                totalBytes = totalBytes,
                outputTail = if (outputTail.isEmpty()) {
                    listOf(e.message ?: "Stream interrupted")
                } else {
                    outputTail.toList()
                },
                peerIp = peerIp,
                totalFileCount = totalFilesFromProgress,
                isLegacyFallback = effectiveLegacyFallback,
                announcedCode = announcedCode,
                isStoreTransfer = isStoreTransfer || derivedShare != null || storeBrowserLink.isNotBlank(),
                storeBrowserLink = derivedShare?.browserLink ?: storeBrowserLink,
                storeCliToken = derivedShare?.cliToken ?: storeCliToken,
                storeId = derivedShare?.storeId?.ifBlank { storeId } ?: storeId,
                storeExpiresAt = storeExpiresAt,
                storeRawExpiration = storeRawExpiration,
                storeDownloadsLimit = storeDownloadsLimit
            )
        } catch (e: Exception) {
            Log.e(TAG, "Parse error", e)
            val effectiveLegacyFallback = isLegacyFallback || outputTail.any {
                it.lowercase().contains("unsupported pake protocol version")
            }
            return ProcessResult(
                exitCode = -1,
                fileNames = fileNames,
                totalBytes = totalBytes,
                outputTail = listOf(e.message ?: "Unknown error"),
                peerIp = peerIp,
                totalFileCount = totalFilesFromProgress,
                isLegacyFallback = effectiveLegacyFallback,
                announcedCode = announcedCode,
                isStoreTransfer = isStoreTransfer,
                storeBrowserLink = storeBrowserLink,
                storeCliToken = storeCliToken,
                storeId = storeId,
                storeExpiresAt = storeExpiresAt,
                storeRawExpiration = storeRawExpiration,
                storeDownloadsLimit = storeDownloadsLimit
            )
        } finally {
            val prompt = _verificationPrompt.value
            if (prompt?.process === process) _verificationPrompt.compareAndSet(prompt, null)
        }
    }

    private fun parseSize(num: Double, unit: String, unitBase: Long = 1024L): Long {
        return when (unit.lowercase()) {
            "b" -> num.toLong()
            "kb" -> (num * unitBase).toLong()
            "mb" -> (num * unitBase * unitBase).toLong()
            "gb" -> (num * unitBase * unitBase * unitBase).toLong()
            "tb" -> (num * unitBase * unitBase * unitBase * unitBase).toLong()
            else -> num.toLong()
        }
    }
}

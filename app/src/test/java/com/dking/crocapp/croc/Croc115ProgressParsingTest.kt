package com.dking.crocapp.croc

import com.dking.crocapp.data.db.TransferHistory
import com.dking.crocapp.data.db.TransferStatus
import com.dking.crocapp.data.db.TransferType
import com.dking.crocapp.data.preferences.UserPreferencesRepository.CrocPreferences
import com.dking.crocapp.ui.history.HistoryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Croc115ProgressParsingTest {

    private val progressLineRegex = CrocProcess.progressLineRegex
    private val sizeInProgressRegex = Regex("""(\d+(?:\.\d+)?)\s*([a-zA-Z]+)?\s*/\s*(\d+(?:\.\d+)?)\s*([a-zA-Z]+)""")
    private val peerIpRegex = Regex("""(?:->|<-)([0-9a-fA-F:.]+)""")

    private fun parseSize(num: Double, unit: String): Long {
        return when (unit.lowercase()) {
            "b" -> num.toLong()
            "kb" -> (num * 1024).toLong()
            "mb" -> (num * 1024 * 1024).toLong()
            "gb" -> (num * 1024 * 1024 * 1024).toLong()
            else -> num.toLong()
        }
    }

    @Test
    fun testSizeParsing_singleUnit() {
        val sizeSection = "42/100 kB"
        val match = sizeInProgressRegex.find(sizeSection)
        assertNotNull(match)
        val curNum = match!!.groupValues[1].toDoubleOrNull() ?: 0.0
        val curUnitGroup = match.groupValues[2]
        val totalNum = match.groupValues[3].toDoubleOrNull() ?: 0.0
        val totalUnit = match.groupValues[4]
        val curUnit = if (curUnitGroup.isNotBlank()) curUnitGroup else totalUnit

        assertEquals(42.0, curNum, 0.001)
        assertEquals("kB", curUnit)
        assertEquals(100.0, totalNum, 0.001)
        assertEquals("kB", totalUnit)
        assertEquals(42 * 1024L, parseSize(curNum, curUnit))
        assertEquals(100 * 1024L, parseSize(totalNum, totalUnit))
    }

    @Test
    fun testSizeParsing_dualUnitsWithRate() {
        val sizeSection = "450 kB / 1.0 MB, 1.2 MB/s"
        val match = sizeInProgressRegex.find(sizeSection)
        assertNotNull(match)
        val curNum = match!!.groupValues[1].toDoubleOrNull() ?: 0.0
        val curUnitGroup = match.groupValues[2]
        val totalNum = match.groupValues[3].toDoubleOrNull() ?: 0.0
        val totalUnit = match.groupValues[4]
        val curUnit = if (curUnitGroup.isNotBlank()) curUnitGroup else totalUnit

        assertEquals(450.0, curNum, 0.001)
        assertEquals("kB", curUnit)
        assertEquals(1.0, totalNum, 0.001)
        assertEquals("MB", totalUnit)
        assertEquals(450 * 1024L, parseSize(curNum, curUnit))
        assertEquals(1024 * 1024L, parseSize(totalNum, totalUnit))
    }

    @Test
    fun testSizeParsing_bytesFormat() {
        val sizeSection = "23/23 B, 10 kB/s"
        val match = sizeInProgressRegex.find(sizeSection)
        assertNotNull(match)
        val curNum = match!!.groupValues[1].toDoubleOrNull() ?: 0.0
        val curUnitGroup = match.groupValues[2]
        val totalNum = match.groupValues[3].toDoubleOrNull() ?: 0.0
        val totalUnit = match.groupValues[4]
        val curUnit = if (curUnitGroup.isNotBlank()) curUnitGroup else totalUnit

        assertEquals(23.0, curNum, 0.001)
        assertEquals("B", curUnit)
        assertEquals(23.0, totalNum, 0.001)
        assertEquals("B", totalUnit)
        assertEquals(23L, parseSize(curNum, curUnit))
    }

    @Test
    fun testProgressLineParsing_singleFileUpload() {
        val line = "Uploading report.pdf... 45% |█████████           | (450 kB / 1.0 MB, 1.2 MB/s)"
        val match = progressLineRegex.find(line)
        assertNotNull(match)

        val (_, _, rawName, percent, sizeSection) = match!!.destructured

        val cleanedName = rawName.removePrefix("Uploading ").trim()
        assertEquals("report.pdf...", cleanedName)
        assertEquals("report.pdf", cleanedName.removeSuffix("..."))
        assertEquals("45", percent)
        assertEquals("450 kB / 1.0 MB, 1.2 MB/s", sizeSection)
    }

    @Test
    fun testProgressLineParsing_multiFileUpload() {
        val line = "Uploading 3 files... 60% |████████████       | (600 kB / 1.0 MB, 2.0 MB/s)"
        val match = progressLineRegex.find(line)
        assertNotNull(match)

        val (_, _, rawName, percent) = match!!.destructured
        val cleanedName = rawName.removePrefix("Uploading ").trim()

        val multiFilesMatch = Regex("""^(\d+)\s+files""").find(cleanedName)
        assertNotNull(multiFilesMatch)
        assertEquals(3, multiFilesMatch!!.groupValues[1].toInt())
        assertEquals("60", percent)
    }

    @Test
    fun testProgressLineParsing_withFileCountSuffix() {
        val line = "document.txt 100% |████████████████████| (23/23 B, 10 kB/s) 1/2"
        val match = progressLineRegex.find(line)
        assertNotNull(match)

        val (_, _, name, percent, _, file, count) = match!!.destructured
        assertEquals("document.txt", name.trim())
        assertEquals("100", percent)
        assertEquals("1", file)
        assertEquals("2", count)
    }

    @Test
    fun testProgressLineParsing_withBundledFileCountPrefix() {
        val line = "2/3 image.png 42% |========            | (42/100 kB, 1.2 MB/s)"
        val match = progressLineRegex.find(line)
        assertNotNull(match)

        val (file, count, name, percent, sizeSection) = match!!.destructured
        assertEquals("2", file)
        assertEquals("3", count)
        assertEquals("image.png", name)
        assertEquals("42", percent)
        assertEquals("42/100 kB, 1.2 MB/s", sizeSection)
    }

    @Test
    fun testPeerIpRegex_withDirectionAndPort() {
        val senderLine = "Sending (->192.168.1.50:9009)"
        val match = peerIpRegex.find(senderLine)
        assertNotNull(match)
        val raw = match!!.groupValues[1]
        val ip = if (raw.contains(":") && !raw.contains("::")) raw.substringBefore(":") else raw
        assertEquals("192.168.1.50", ip)

        val p2pLine = "Sending (10.0.0.1->192.168.1.50:9009)"
        val matchP2p = peerIpRegex.find(p2pLine)
        assertNotNull(matchP2p)
        val rawP2p = matchP2p!!.groupValues[1]
        val ipP2p = if (rawP2p.contains(":") && !rawP2p.contains("::")) rawP2p.substringBefore(":") else rawP2p
        assertEquals("192.168.1.50", ipP2p)
    }

    @Test
    fun testTransportPreferences_customAdvancedSettingsCheck() {
        val defaultPrefs = CrocPreferences()
        assertFalse(defaultPrefs.hasCustomAdvancedSettings)
        assertEquals("auto", defaultPrefs.pakeCurve)
        assertTrue(CrocPreferences(pakeCurve = "p256").hasCustomAdvancedSettings)
        assertTrue(CrocPreferences(verifyTransferWords = true).hasCustomAdvancedSettings)
        assertEquals("auto", defaultPrefs.transferTransport)

        val derpPrefs = CrocPreferences(transferTransport = "derp")
        assertTrue(derpPrefs.hasCustomAdvancedSettings)

        val relayPrefs = CrocPreferences(transferTransport = "relay")
        assertTrue(relayPrefs.hasCustomAdvancedSettings)
    }

    @Test
    fun testVerificationWords_acceptsOnlyTheCliPrompt() {
        val prompt = CrocProcess.verificationWords
        assertEquals(
            "whiskey exhibit",
            prompt.matchEntire("Verification words: whiskey exhibit")?.groupValues?.get(1)
        )
        assertFalse(prompt.matches("Receiving 'Verification words: whiskey exhibit'"))
        assertFalse(prompt.matches("Verification words: whiskey exhibit 100%"))
    }

    @Test
    fun testHashingLine_doesNotPolluteFileNamesOrDuplicateTotalBytes() {
        val initialFileNames = listOf("bigfile.mp4")
        val fileNames = initialFileNames.toMutableList()
        val fileSizeMap = mutableMapOf<String, Long>()
        var totalBytes = 0L
        var currentFileName = fileNames.first()
        var totalFilesFromProgress = fileNames.size

        val hashingLine = "Hashing bigfile.mp4... 50% |██████████          | (114/229 MB, 150 MB/s)"

        // Hashing detection
        if (hashingLine.contains("Hashing")) {
            val hashingName = when {
                ":" in hashingLine -> hashingLine.substringAfter(":").trim()
                hashingLine.contains("Hashing ") -> hashingLine.substringAfter("Hashing ").substringBefore("...").substringBefore("%").trim()
                else -> ""
            }.removeSuffix("...").trim()

            sizeInProgressRegex.find(hashingLine)?.let { sizeMatch ->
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
            // In CrocProcess, hashing does a continue and does NOT emit Transferring
        }

        assertEquals(1, fileNames.size)
        assertEquals("bigfile.mp4", fileNames.first())
        assertEquals(229 * 1024 * 1024L, fileSizeMap["bigfile.mp4"])
        assertEquals(229 * 1024 * 1024L, totalBytes)

        // Now simulate the transfer line
        val transferLine = "bigfile.mp4 50% |██████████          | (114/229 MB, 1.2 MB/s)"
        val match = progressLineRegex.find(transferLine)
        assertNotNull(match)

        val (_, _, rawName, percentText, sizeSection) = match!!.destructured
        val percent = percentText.toIntOrNull() ?: 0

        var cleanedName = rawName
        val unElided = cleanedName.removeSuffix("...").trim()
        val existingFullName = fileNames.firstOrNull { it.startsWith(unElided) || it == cleanedName }
        currentFileName = existingFullName ?: unElided.ifBlank { cleanedName }

        sizeInProgressRegex.find(sizeSection)?.let { sizeMatch ->
            val totalNum = sizeMatch.groupValues[3].toDoubleOrNull() ?: 0.0
            val totalUnit = sizeMatch.groupValues[4]
            val fileTotalBytes = parseSize(totalNum, totalUnit)
            fileSizeMap[currentFileName] = fileTotalBytes
        }

        totalBytes = fileSizeMap.values.sum()
        val effectiveTotalFiles = if (initialFileNames.isNotEmpty()) initialFileNames.size else totalFilesFromProgress

        assertEquals(1, fileNames.size)
        assertEquals(1, effectiveTotalFiles)
        assertEquals(229 * 1024 * 1024L, totalBytes) // NOT 458MB!

        val completedBytes = fileNames.filter { it != currentFileName }.sumOf { fileSizeMap[it] ?: 0L }
        val currentFileSize = fileSizeMap[currentFileName] ?: 0L
        val currentFileTransferred = (currentFileSize * percent / 100)
        val bytesTransferred = completedBytes + currentFileTransferred

        val state = CrocTransferState.Transferring(
            fileName = currentFileName,
            currentFile = 1,
            totalFiles = effectiveTotalFiles,
            currentFilePercent = percent,
            bytesTransferred = bytesTransferred,
            totalBytes = totalBytes
        )

        assertEquals(1, state.totalFiles)
        assertEquals(1, state.currentFile)
        assertEquals(50, state.progressPercent)
        assertEquals(state.progress, state.fileCountProgress, 0.001f)
    }

    @Test
    fun testTransferState_borderProgressMatchesCardProgress() {
        val state = CrocTransferState.Transferring(
            fileName = "movie.mp4",
            currentFile = 1,
            totalFiles = 1,
            currentFilePercent = 45,
            bytesTransferred = 45 * 1024 * 1024L,
            totalBytes = 100 * 1024 * 1024L
        )

        assertEquals(0.45f, state.progress, 0.001f)
        assertEquals(0.45f, state.fileCountProgress, 0.001f)
        assertEquals(45, state.progressPercent)
    }

    @Test
    fun testErrorMessage_flateCorruptionMappedCleanly() {
        val outputTail = listOf(
            "close decompressor: flate: corrupt input before offset 5",
            "flate: corrupt input before offset 5",
            "problem with decoding: decompress message: decompress data: flate: corrupt input before offset 5",
            "close decompressor: flate: corrupt input before offset 5"
        )
        val msg = CrocProcess.formatErrorMessage(1, outputTail)
        assertEquals("Transfer failed: Network data corrupted during peer handshake. Please retry.", msg)
    }

    @Test
    fun testErrorMessage_admissionRateLimitedMappedCleanly() {
        val outputTail = listOf(
            "relay admission rate limited: room join limit exceeded"
        )
        val msg = CrocProcess.formatErrorMessage(1, outputTail)
        assertEquals("Transfer failed: Public relay rate limit reached. Please wait a minute and retry.", msg)
    }

    @Test
    fun testErrorMessage_couldNotSecureChannelMappedCleanly() {
        val outputTail = listOf(
            "error: could not secure channel"
        )
        val msg = CrocProcess.formatErrorMessage(1, outputTail)
        assertEquals("Transfer failed: Could not secure channel. Check the code phrase on both devices and retry.", msg)
    }

    @Test
    fun testErrorMessage_roomIsFullMappedCleanly() {
        val outputTail = listOf(
            "room is full"
        )
        val msg = CrocProcess.formatErrorMessage(1, outputTail)
        assertEquals("Transfer failed: Room is already in use. Please generate a fresh code phrase.", msg)
    }

    @Test
    fun testInterruptionLine_matchesInterruptionPattern() {
        val senderLine = "Sender detected a transfer interruption. Retrying securely..."
        val receiverLine = "Receiver detected a transfer interruption. Retrying securely..."

        assertTrue(senderLine.contains("detected a transfer interruption") || senderLine.contains("Retrying securely"))
        assertTrue(receiverLine.contains("detected a transfer interruption") || receiverLine.contains("Retrying securely"))
    }

    @Test
    fun testIsCouldNotSecureChannel_detectsFailureAccurately() {
        val failureResult = CrocProcess.ProcessResult(
            exitCode = 1,
            fileNames = emptyList(),
            totalBytes = 0L,
            outputTail = listOf("failed to negotiate", "could not secure channel: handshake timeout")
        )
        assertTrue(CrocProcess.isCouldNotSecureChannel(failureResult))

        val successResult = CrocProcess.ProcessResult(
            exitCode = 0,
            fileNames = listOf("file.txt"),
            totalBytes = 100L,
            outputTail = listOf("could not secure channel")
        )
        assertFalse(CrocProcess.isCouldNotSecureChannel(successResult))

        val otherErrorResult = CrocProcess.ProcessResult(
            exitCode = 1,
            fileNames = emptyList(),
            totalBytes = 0L,
            outputTail = listOf("room is full")
        )
        assertFalse(CrocProcess.isCouldNotSecureChannel(otherErrorResult))
    }

    @Test
    fun testUseInternalDns_defaultIsFalseAndFlagsCustomSettings() {
        val defaultPrefs = CrocPreferences()
        assertFalse("useInternalDns must default to false", defaultPrefs.useInternalDns)
        assertFalse("Default preferences should not be considered custom", defaultPrefs.hasCustomAdvancedSettings)

        val enabledPrefs = CrocPreferences(useInternalDns = true)
        assertTrue("Enabling internal DNS should flag custom settings", enabledPrefs.hasCustomAdvancedSettings)
    }

    @Test
    fun testSpeedAndEtaParsing_sendAndReceiveProgressLines() {
        val sendLine = "ViT-B-32.pt  29% |█████               | (103/354 MB, 30 MB/s) [3s:8s]"
        val sendMatch = progressLineRegex.find(sendLine)
        assertNotNull(sendMatch)
        assertEquals(30L * 1024L * 1024L, CrocProcess.parseSpeedBytesPerSec(sendMatch!!.groupValues[5]))
        assertEquals(8, CrocProcess.parseEtaSecondsFromLine(sendLine))

        val receiveLine = " sarangi 7 oct.aac  47% |█████████           | (46/97 MB, 14 MB/s) [3s:3s]]]]42s]"
        val receiveMatch = progressLineRegex.find(receiveLine)
        assertNotNull(receiveMatch)
        assertEquals(14L * 1024L * 1024L, CrocProcess.parseSpeedBytesPerSec(receiveMatch!!.groupValues[5]))
        assertEquals(3, CrocProcess.parseEtaSecondsFromLine(receiveLine))

        assertEquals(125, CrocProcess.parseCrocDurationSeconds("2m5s"))
        assertEquals(1, CrocProcess.parseCrocDurationSeconds("450ms"))
    }

    @Test
    fun testFormatErrorMessage_mapsEofToFriendlyMessage() {
        val eofMessage = CrocProcess.formatErrorMessage(1, listOf("read tcp: unexpected EOF"))
        assertTrue(eofMessage.contains("EOF", ignoreCase = true))
        assertTrue(eofMessage.contains("try again", ignoreCase = true))
    }

    @Test
    fun testGroupTransfers_batchesMultiFileTransfersAndPreservesSeparateRuns() {
        val t0 = 1_700_000_000_000L
        val entries = listOf(
            // Batch 1: 2 files sent together
            TransferHistory(id = 1, code = "1234-cat-dog", type = TransferType.SEND, fileName = "a.jpg", fileSize = 100L, timestamp = t0),
            TransferHistory(id = 2, code = "1234-cat-dog", type = TransferType.SEND, fileName = "b.jpg", fileSize = 250L, timestamp = t0 - 200L),
            // Separate earlier receive batch with same code (legacy duplicate totalBytes on each row)
            TransferHistory(id = 3, code = "1234-cat-dog", type = TransferType.RECEIVE, fileName = "c.pdf", fileSize = 500L, timestamp = t0 - 30_000L),
            TransferHistory(id = 4, code = "1234-cat-dog", type = TransferType.RECEIVE, fileName = "d.pdf", fileSize = 500L, timestamp = t0 - 30_100L),
            // Stored transfer remains separate
            TransferHistory(id = 5, code = "tok", type = TransferType.SEND, fileName = "e.zip", fileSize = 900L, timestamp = t0 - 60_000L, isStored = true, status = TransferStatus.COMPLETED)
        )

        val batches = HistoryViewModel.groupTransfers(entries)
        assertEquals(3, batches.size)
        assertEquals(2, batches[0].items.size)
        assertEquals(350L, batches[0].totalSize)
        assertEquals(2, batches[1].items.size)
        assertEquals(500L, batches[1].totalSize)
        assertEquals(1, batches[2].items.size)
    }

    @Test
    fun testStartupBannerWithPercent_doesNotTriggerProgressFallback() {
        val border = "+------------------------------------------------------------------+"
        val donationLine = "| Donations have covered 80% of the \$320/month server costs.       |"
        val coloredLine = "\u001B[35m|\u001B[0m Donations have covered 80% of the \$320/month server costs. \u001B[35m|\u001B[0m"
        val prosePercent = "Retry expected to be 50% faster"
        val realProgress = "file.bin  45% |█████████           | (45/100 MB, 10 MB/s)"

        assertTrue(CrocProcess.isBannerBoxLine(border))
        assertTrue(CrocProcess.isBannerBoxLine(donationLine))
        assertTrue(CrocProcess.isBannerBoxLine(coloredLine))
        assertFalse(CrocProcess.isFallbackProgressLine(border))
        assertFalse(CrocProcess.isFallbackProgressLine(donationLine))
        assertFalse(CrocProcess.isFallbackProgressLine(coloredLine))
        assertFalse(CrocProcess.isFallbackProgressLine(prosePercent))
        assertFalse(CrocProcess.isBannerBoxLine(realProgress))
        assertTrue(CrocProcess.isFallbackProgressLine(realProgress))
    }

    @Test
    fun testFormatTransferDuration() {
        assertEquals("< 1s", CrocTransferState.formatDuration(0L))
        assertEquals("< 1s", CrocTransferState.formatDuration(850L))
        assertEquals("4s", CrocTransferState.formatDuration(4_200L))
        assertEquals("1m", CrocTransferState.formatDuration(60_000L))
        assertEquals("1m 12s", CrocTransferState.formatDuration(72_000L))
        assertEquals("1h", CrocTransferState.formatDuration(3_600_000L))
        assertEquals("1h 5m", CrocTransferState.formatDuration(3_900_000L))
    }
}

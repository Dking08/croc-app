package com.dking.crocapp.croc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class StoreTransferParsingTest {

    private val origin = "https://getcroc.com"
    private val encodedOrigin = Base64.getUrlEncoder().withoutPadding()
        .encodeToString(origin.toByteArray(Charsets.UTF_8))
    private val transferId = "AbCdEfGhIjKlMnOpQrStUv"
    private val masterKey = Base64.getUrlEncoder().withoutPadding()
        .encodeToString(ByteArray(32) { (it + 1).toByte() })
    private val browserUrl = "$origin/s/$transferId#v1.$masterKey"
    private val cliToken = "croc-store-v1.$encodedOrigin.$transferId.$masterKey"

    @Test
    fun parse_canonicalBrowserUrl_derivesCliTokenAndStoreId() {
        val parsed = StoreShareParser.parse(browserUrl)
        assertNotNull(parsed)
        assertEquals(origin, parsed!!.origin)
        assertEquals(transferId, parsed.storeId)
        assertEquals(browserUrl, parsed.browserLink)
        assertEquals(cliToken, parsed.cliToken)
    }

    @Test
    fun parse_canonicalCliToken_derivesBrowserUrlAndStoreId() {
        val parsed = StoreShareParser.parse(cliToken)
        assertNotNull(parsed)
        assertEquals(origin, parsed!!.origin)
        assertEquals(transferId, parsed.storeId)
        assertEquals(browserUrl, parsed.browserLink)
        assertEquals(cliToken, parsed.cliToken)
    }

    @Test
    fun parse_stripsAnsiCodesAndExtractsInlineOrIndented() {
        val ansiBrowser = "\u001B[1mBrowser link:\u001B[0m \u001B[33m$browserUrl\u001B[0m"
        val ansiToken = "    \u001B[33m$cliToken\u001B[0m"

        val fromBrowser = StoreShareParser.parse(ansiBrowser)
        assertNotNull(fromBrowser)
        assertEquals(browserUrl, fromBrowser!!.browserLink)
        assertEquals(cliToken, fromBrowser.cliToken)

        val fromToken = StoreShareParser.parse(ansiToken)
        assertNotNull(fromToken)
        assertEquals(browserUrl, fromToken!!.browserLink)
        assertEquals(cliToken, fromToken.cliToken)
    }

    @Test
    fun parse_rejectsInvalidOrTruncatedStrings() {
        assertNull(StoreShareParser.parse(""))
        assertNull(StoreShareParser.parse("1234-cat-dog"))
        assertNull(StoreShareParser.parse("https://getcroc.com/s/$transferId"))
        assertNull(StoreShareParser.parse("https://getcroc.com/s/$transferId?tracking=1#v1.$masterKey"))
        assertNull(StoreShareParser.parse("croc-store-v1.only-two"))
    }

    @Test
    fun parseExpirationTimestamp_handlesNumericOffsetUtcGmtAndInvalid() {
        val withOffset = StoreShareParser.parseExpirationTimestamp("Sat, 02 Jan 2027 02:00:00 +0530")
        val withUtc = StoreShareParser.parseExpirationTimestamp("Fri, 01 Jan 2027 20:30:00 UTC")
        val withGmt = StoreShareParser.parseExpirationTimestamp("Fri, 01 Jan 2027 20:30:00 GMT")
        assertTrue(withOffset > 0L)
        assertEquals(withUtc, withOffset)
        assertEquals(withGmt, withUtc)
        assertEquals(0L, StoreShareParser.parseExpirationTimestamp("not-a-timestamp"))
    }

    @Test
    fun evaluateStoreResult_fullOutput_returnsPopulatedStoreCompleted() {
        val result = CrocProcess.ProcessResult(
            exitCode = 0,
            fileNames = listOf("report.pdf"),
            totalBytes = 2048L,
            outputTail = listOf(
                "Stored transfer is encrypted and available until Fri, 01 Jan 2027 20:30:00 UTC or 3 verified downloads.",
                "Browser link:",
                "    $browserUrl",
                "CLI recipient:",
                "    Run croc, then paste this token:",
                "    $cliToken",
                "Revoke before download:",
                "    croc --revoke $transferId"
            ),
            isStoreTransfer = true,
            storeBrowserLink = browserUrl,
            storeCliToken = cliToken,
            storeId = transferId,
            storeRawExpiration = "Fri, 01 Jan 2027 20:30:00 UTC",
            storeDownloadsLimit = 3
        )

        val state = CrocProcess.evaluateStoreResult(
            result = result,
            fallbackExpiration = "1d",
            fallbackDownloads = 1,
            nowMs = 1_700_000_000_000L
        )
        assertTrue(state is CrocTransferState.StoreCompleted)
        val completed = state as CrocTransferState.StoreCompleted
        assertEquals(browserUrl, completed.browserLink)
        assertEquals(cliToken, completed.cliToken)
        assertEquals(transferId, completed.storeId)
        assertEquals(2048L, completed.totalBytes)
        assertEquals(3, completed.downloadsLimit)
        assertEquals(
            StoreShareParser.parseExpirationTimestamp("Fri, 01 Jan 2027 20:30:00 UTC"),
            completed.expiresAt
        )
    }

    @Test
    fun evaluateStoreResult_onlyBrowserLink_derivesCliToken() {
        val result = CrocProcess.ProcessResult(
            exitCode = 0,
            fileNames = listOf("tiny.txt"),
            totalBytes = 12L,
            outputTail = listOf("Browser link: $browserUrl"),
            isStoreTransfer = true,
            storeBrowserLink = browserUrl
        )

        val completed = CrocProcess.evaluateStoreResult(result, "1d", 2) as CrocTransferState.StoreCompleted
        assertEquals(browserUrl, completed.browserLink)
        assertEquals(cliToken, completed.cliToken)
        assertEquals(transferId, completed.storeId)
        assertEquals(2, completed.downloadsLimit)
    }

    @Test
    fun evaluateStoreResult_onlyCliToken_derivesBrowserLink() {
        val result = CrocProcess.ProcessResult(
            exitCode = 0,
            fileNames = listOf("tiny.txt"),
            totalBytes = 12L,
            outputTail = listOf(cliToken),
            isStoreTransfer = true,
            storeCliToken = cliToken
        )

        val completed = CrocProcess.evaluateStoreResult(result, "2h", 1) as CrocTransferState.StoreCompleted
        assertEquals(browserUrl, completed.browserLink)
        assertEquals(cliToken, completed.cliToken)
        assertEquals(transferId, completed.storeId)
    }

    @Test
    fun evaluateStoreResult_exitZeroWithoutLinkOrToken_returnsErrorNeverEmptySuccess() {
        val result = CrocProcess.ProcessResult(
            exitCode = 0,
            fileNames = listOf("photo.jpg"),
            totalBytes = 4096L,
            outputTail = listOf(
                "Hashing 1/1: photo.jpg",
                "Encrypted upload complete"
            ),
            isStoreTransfer = true
        )

        val state = CrocProcess.evaluateStoreResult(result, "1d", 1)
        assertTrue("Expected Error when neither link nor token was returned", state is CrocTransferState.Error)
        val message = (state as CrocTransferState.Error).message
        assertTrue(message.contains("shareable link or CLI token"))
    }

    @Test
    fun evaluateStoreResult_nonZeroExit_returnsError() {
        val result = CrocProcess.ProcessResult(
            exitCode = 1,
            fileNames = listOf("photo.jpg"),
            totalBytes = 4096L,
            outputTail = listOf("storage service returned HTTP 429: too many requests"),
            isStoreTransfer = true
        )

        val state = CrocProcess.evaluateStoreResult(result, "1d", 1)
        assertTrue(state is CrocTransferState.Error)
        assertTrue((state as CrocTransferState.Error).message.contains("HTTP 429"))
    }

    @Test
    fun storeProgress_determinateOnlyDuringUploadOrDownloadWithBytes() {
        val hashing = CrocTransferState.StoreProgress(stage = StoreStage.HASHING, totalBytes = 100L, bytesTransferred = 50L)
        assertFalse(hashing.hasDeterminateProgress)

        val finalizing = CrocTransferState.StoreProgress(stage = StoreStage.FINALIZING, totalBytes = 100L, bytesTransferred = 100L)
        assertFalse(finalizing.hasDeterminateProgress)

        val uploadingNoBytes = CrocTransferState.StoreProgress(stage = StoreStage.UPLOADING, totalBytes = 100L, bytesTransferred = 0L)
        assertFalse(uploadingNoBytes.hasDeterminateProgress)

        val uploading = CrocTransferState.StoreProgress(stage = StoreStage.UPLOADING, totalBytes = 200L, bytesTransferred = 50L)
        assertTrue(uploading.hasDeterminateProgress)
        assertEquals(0.25f, uploading.progress, 0.001f)
        assertEquals(25, uploading.progressPercent)

        val downloading = CrocTransferState.StoreProgress(stage = StoreStage.DOWNLOADING, totalBytes = 200L, bytesTransferred = 150L, isSending = false)
        assertTrue(downloading.hasDeterminateProgress)
        assertEquals(75, downloading.progressPercent)
    }

    @Test
    fun formatCliReceiveCommand_usesEnvVarFormat() {
        assertEquals(
            "CROC_STORE_TOKEN='$cliToken' croc",
            StoreShareParser.formatCliReceiveCommand(" $cliToken ")
        )
    }
}

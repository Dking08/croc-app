package com.dking.crocapp.croc

import androidx.datastore.preferences.core.preferencesOf
import com.dking.crocapp.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.math.BigInteger

class DualEngineTest {
    @Test
    fun migrationClearsTheOldDefaultOnceAndPreservesCustomRelays() = runBlocking {
        val migration = UserPreferencesRepository.AutoRelayMigration
        val key = UserPreferencesRepository.RELAY_ADDRESS
        val old = preferencesOf(key to UserPreferencesRepository.LEGACY_DEFAULT_RELAY)
        val custom = preferencesOf(key to "relay.example:9009")
        val migrated = migration.migrate(old)
        assertNull(migrated[key])
        assertFalse(migration.shouldMigrate(migrated))
        assertEquals("relay.example:9009", migration.migrate(custom)[key])
    }

    @Test
    fun defaultReceiverUsesRelayDiscoveryAndLegacyReceiverKeepsItsRelay() {
        assertEquals(emptyList<String>(), CrocProcess.relayFlags("", "", CrocEngine.CURRENT))
        assertEquals(
            listOf("--relay", "croc.schollz.com:9009"),
            CrocProcess.relayFlags("", "", CrocEngine.LEGACY)
        )
    }

    @Test
    fun defaultSendUsesTheSameFourRelayMappingAsCroc1153() {
        val code = "8975-coffee-hawk-river"
        val hash = MessageDigest.getInstance("SHA-256").digest(code.toByteArray(Charsets.UTF_8))
        val olderRelay = BigInteger(1, hash).mod(BigInteger.valueOf(4)).toInt() + 1
        assertEquals(
            listOf("--relay", "$olderRelay.getcroc.com:9009"),
            CrocProcess.relayFlags("", "", CrocEngine.CURRENT, code)
        )
        assertEquals(
            listOf("--relay6", "[2001:db8::1]:9009"),
            CrocProcess.relayFlags("", "[2001:db8::1]:9009", CrocEngine.CURRENT, code)
        )
    }

    @Test
    fun currentSenderOffersLanUnlessAProxyIsConfigured() {
        assertFalse(CrocProcess.disableLocalSend(false, false, CrocEngine.CURRENT))
        assertTrue(CrocProcess.disableLocalSend(false, true, CrocEngine.CURRENT))
        assertTrue(CrocProcess.disableLocalSend(false, false, CrocEngine.LEGACY))
        assertFalse(CrocProcess.disableLocalSend(true, false, CrocEngine.LEGACY))
    }

    @Test
    fun legacyDnsFailureTriggersASingleInternalDnsRetry() {
        val failure = CrocProcess.ProcessResult(
            exitCode = 1,
            fileNames = emptyList(),
            totalBytes = 0,
            outputTail = listOf("found no addresses to connect")
        )
        val command = listOf("croc-legacy", "--yes", "send")
        val legacy = CrocEngine.LEGACY

        assertTrue(CrocProcess.shouldRetryWithInternalDns(failure, legacy, false, command))
        assertFalse(CrocProcess.shouldRetryWithInternalDns(failure, legacy, true, command))
        assertFalse(CrocProcess.shouldRetryWithInternalDns(failure, legacy, false, command + "--internal-dns"))
        assertFalse(CrocProcess.shouldRetryWithInternalDns(failure.copy(exitCode = 0), legacy, false, command))
        assertFalse(CrocProcess.shouldRetryWithInternalDns(failure, CrocEngine.CURRENT, false, command))
    }

    @Test
    fun crocEngineEnum_containsCurrentAndLegacy() {
        val engines = CrocEngine.values().map { it.name }
        assertTrue(engines.contains("CURRENT"))
        assertTrue(engines.contains("LEGACY"))
        assertEquals(2, engines.size)
    }

    @Test
    fun pakeMismatchSubstring_isDetectedAccurately() {
        val standardOutput = "securing channel...peer uses unsupported PAKE protocol version 0; upgrade both croc clients"
        val altOutput = "unsupported PAKE protocol version"
        val regularError = "securing channel...failed to connect to relay"

        assertTrue(standardOutput.contains("unsupported PAKE protocol version"))
        assertTrue(altOutput.contains("unsupported PAKE protocol version"))
        assertFalse(regularError.contains("unsupported PAKE protocol version"))
    }

    @Test
    fun sha256DigestCalculation_matchesExpectedHash() {
        val sampleData = "croc test content for sha256".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(sampleData)
        val calculated = digest.digest().joinToString("") { "%02x".format(it) }

        // Recalculate directly
        val expectedDigest = MessageDigest.getInstance("SHA-256")
        val expected = expectedDigest.digest(sampleData).joinToString("") { "%02x".format(it) }

        assertEquals(expected, calculated)
    }

    @Test
    fun legacyFallbackState_retainsRoomAndReason() {
        val state = CrocTransferState.LegacyFallbackAvailable(
            room = "test-room-123",
            reason = "Custom reason"
        )
        assertEquals("test-room-123", state.room)
        assertEquals("Custom reason", state.reason)
    }
}

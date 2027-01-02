package com.dking.crocapp.croc

import java.net.URI
import java.nio.charset.StandardCharsets
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.util.Base64
import java.util.Locale

data class ParsedStoreShare(
    val origin: String,
    val storeId: String,
    val browserLink: String,
    val cliToken: String
)

/**
 * Parses, validates, and cross-derives canonical croc v11 stored-transfer
 * browser URLs and CLI tokens matching `src/storecrypto/storecrypto.go`.
 */
object StoreShareParser {
    private const val PROTOCOL = "croc-store-v1"

    private val ansiEscapeRegex = Regex("""\u001B\[[0-9;]*[A-Za-z]""")
    private val cliTokenRegex = Regex("""croc-store-v1\.([A-Za-z0-9_-]+)\.([A-Za-z0-9_-]+)\.([A-Za-z0-9_-]+)""")
    private val browserUrlRegex = Regex("""https?://[^\s"'<>]+/s/([A-Za-z0-9_-]+)#v1\.([A-Za-z0-9_-]+)""")
    private val fallbackRfc1123Formatter: DateTimeFormatter = DateTimeFormatterBuilder()
        .parseCaseInsensitive()
        .appendPattern("EEE, d MMM yyyy HH:mm:ss ")
        .appendZoneText(TextStyle.SHORT)
        .toFormatter(Locale.ENGLISH)

    private val urlDecoder: Base64.Decoder = Base64.getUrlDecoder()
    private val urlEncoder: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()

    fun stripAnsi(text: String): String = ansiEscapeRegex.replace(text, "")

    /**
     * Parses either a canonical CLI token (`croc-store-v1.<b64origin>.<id>.<key>`)
     * or a canonical browser URL (`https://<origin>/s/<id>#v1.<key>`), returning
     * both forms derived from the same validated origin, ID, and key.
     */
    fun parse(input: String?): ParsedStoreShare? {
        if (input.isNullOrBlank()) return null
        val clean = stripAnsi(input).trim()

        cliTokenRegex.find(clean)?.let { match ->
            val encodedOrigin = match.groupValues[1]
            val id = match.groupValues[2]
            val key = match.groupValues[3]
            val originBytes = decodeBase64Url(encodedOrigin) ?: return null
            val origin = normalizeOrigin(String(originBytes, StandardCharsets.UTF_8)) ?: return null
            if (decodeBase64Url(key)?.isNotEmpty() != true) return null
            if (id.isBlank()) return null
            val canonicalOriginB64 = urlEncoder.encodeToString(origin.toByteArray(StandardCharsets.UTF_8))
            return ParsedStoreShare(
                origin = origin,
                storeId = id,
                browserLink = "$origin/s/$id#v1.$key",
                cliToken = "$PROTOCOL.$canonicalOriginB64.$id.$key"
            )
        }

        browserUrlRegex.find(clean)?.let { match ->
            val fullUrl = match.value
            val id = match.groupValues[1]
            val key = match.groupValues[2]
            val uri = try {
                URI(fullUrl)
            } catch (_: Exception) {
                return null
            }
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            if (uri.rawQuery != null) return null
            if (uri.userInfo != null) return null
            val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
            val authority = if (uri.port != -1) "$host:${uri.port}" else host
            val origin = normalizeOrigin("$scheme://$authority") ?: return null
            if (decodeBase64Url(key)?.isNotEmpty() != true) return null
            if (id.isBlank()) return null
            val canonicalOriginB64 = urlEncoder.encodeToString(origin.toByteArray(StandardCharsets.UTF_8))
            return ParsedStoreShare(
                origin = origin,
                storeId = id,
                browserLink = "$origin/s/$id#v1.$key",
                cliToken = "$PROTOCOL.$canonicalOriginB64.$id.$key"
            )
        }

        return null
    }

    /**
     * Returns true when [value] looks like a stored-transfer link or CLI token
     * (either fully valid or recognizable prefix/path).
     */
    fun isStoredShare(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val trimmed = stripAnsi(value).trim()
        if (parse(trimmed) != null) return true
        return trimmed.startsWith("$PROTOCOL.") ||
            ((trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)) &&
                trimmed.contains("/s/"))
    }

    /**
     * Searches already-captured values and raw output lines for either a browser URL
     * or CLI token and cross-derives the missing companion value.
     */
    fun extractFromOutput(
        lines: List<String>,
        existingBrowserLink: String = "",
        existingCliToken: String = "",
        existingStoreId: String = ""
    ): ParsedStoreShare? {
        val candidates = sequence {
            if (existingBrowserLink.isNotBlank()) yield(existingBrowserLink)
            if (existingCliToken.isNotBlank()) yield(existingCliToken)
            for (line in lines) {
                if (line.isNotBlank()) yield(line)
            }
        }
        var parsed: ParsedStoreShare? = null
        for (candidate in candidates) {
            val found = parse(candidate)
            if (found != null) {
                parsed = found
                break
            }
        }
        val share = parsed ?: return null
        return if (share.storeId.isBlank() && existingStoreId.isNotBlank()) {
            share.copy(storeId = existingStoreId.trim())
        } else {
            share
        }
    }

    /**
     * Parses Go's `time.RFC1123` output (numeric offsets like `+0530` as well as
     * short zone abbreviations like `UTC`, `GMT`, or `IST`) to epoch milliseconds.
     * Returns `0L` if parsing fails.
     */
    fun parseExpirationTimestamp(rawExpiration: String): Long {
        val cleaned = stripAnsi(rawExpiration).trim().removeSuffix(".")
        if (cleaned.isBlank()) return 0L
        return try {
            ZonedDateTime.parse(cleaned, DateTimeFormatter.RFC_1123_DATE_TIME)
                .toInstant()
                .toEpochMilli()
        } catch (_: Exception) {
            try {
                ZonedDateTime.parse(cleaned, fallbackRfc1123Formatter)
                    .toInstant()
                    .toEpochMilli()
            } catch (_: Exception) {
                0L
            }
        }
    }

    fun formatCliReceiveCommand(cliToken: String): String {
        return "CROC_STORE_TOKEN='${cliToken.trim()}' croc"
    }

    private fun decodeBase64Url(value: String): ByteArray? {
        if (value.isBlank()) return null
        return try {
            urlDecoder.decode(value)
        } catch (_: Exception) {
            null
        }
    }

    private fun normalizeOrigin(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isBlank()) return null
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme != "http" && scheme != "https") return null
            val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
            val path = uri.rawPath.orEmpty()
            if (path.isNotEmpty() && path != "/") return null
            if (uri.rawQuery != null || uri.rawFragment != null || uri.userInfo != null) return null
            val authority = if (uri.port != -1) "$host:${uri.port}" else host
            "$scheme://$authority"
        } catch (_: Exception) {
            null
        }
    }
}

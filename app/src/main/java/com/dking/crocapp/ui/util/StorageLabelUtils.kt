package com.dking.crocapp.ui.util

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * Resolves a human-readable folder label for a SAF tree URI without exposing raw provider IDs
 * such as "msd/10002...".
 */
fun resolveTreeFolderLabel(
    context: Context,
    treeUri: Uri?,
    defaultLabel: String = "Downloads/croc-received",
    fallbackLabel: String = "Custom folder"
): String {
    if (treeUri == null) return defaultLabel

    val rawSeg = runCatching { treeUri.lastPathSegment }.getOrNull().orEmpty()
    if (rawSeg.startsWith("primary:", ignoreCase = true)) {
        val cleaned = rawSeg.substringAfter(":", "").trim('/')
        if (cleaned.isNotBlank()) return cleaned
    }

    val docName = runCatching { DocumentFile.fromTreeUri(context, treeUri)?.name }.getOrNull()
    if (!docName.isNullOrBlank()) {
        return docName
    }

    return runCatching {
        val candidate = when {
            ':' in rawSeg -> rawSeg.substringAfter(':')
            '/' in rawSeg -> rawSeg.substringAfterLast('/')
            else -> rawSeg
        }.trim('/')
        if (candidate.isNotBlank() && !candidate.all { it.isDigit() }) {
            candidate
        } else {
            fallbackLabel
        }
    }.getOrDefault(fallbackLabel)
}

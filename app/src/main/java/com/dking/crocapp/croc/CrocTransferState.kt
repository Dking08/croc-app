package com.dking.crocapp.croc

/**
 * Represents the lifecycle stage of an encrypted stored-transfer upload or download.
 */
enum class StoreStage {
    PREPARING,
    HASHING,
    RESERVING,
    UPLOADING_MANIFEST,
    UPLOADING,
    FINALIZING,
    CONNECTING,
    DOWNLOADING,
    VERIFYING
}

/**
 * Represents the state of a croc file transfer operation.
 */
sealed class CrocTransferState {
    data object Idle : CrocTransferState()
    data object Preparing : CrocTransferState()

    data class WaitingForPeer(
        val code: String
    ) : CrocTransferState()

    data class StoreProgress(
        val stage: StoreStage,
        val detail: String = "",
        val fileName: String = "",
        val bytesTransferred: Long = 0L,
        val totalBytes: Long = 0L,
        val speedBytesPerSec: Long = 0L,
        val etaSeconds: Int = 0,
        val isSending: Boolean = true
    ) : CrocTransferState() {
        val hasDeterminateProgress: Boolean
            get() = (stage == StoreStage.UPLOADING || stage == StoreStage.DOWNLOADING) &&
                totalBytes > 0L && bytesTransferred > 0L

        val progress: Float
            get() = if (totalBytes > 0L) (bytesTransferred.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

        val progressPercent: Int
            get() = (progress * 100).toInt()
    }

    data class Transferring(
        val fileName: String,
        val currentFile: Int,
        val totalFiles: Int,
        val currentFilePercent: Int,
        val bytesTransferred: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long = 0,
        val etaSeconds: Int = 0,
        val peerIp: String = ""
    ) : CrocTransferState() {

        /** File-count-based overall progress (0..1).
         *  e.g. file 3/5 at 60% → (2 + 0.6) / 5 = 0.52
         *  This is used for the sweep-gradient border around cards. */
        val fileCountProgress: Float
            get() {
                if (totalBytes > 0) return progress
                if (totalFiles <= 0) return 0f
                return (((currentFile - 1f) + currentFilePercent / 100f) / totalFiles).coerceIn(0f, 1f)
            }

        /** Byte-based overall progress (0..1) for the linear progress bar. */
        val progress: Float
            get() = if (totalBytes > 0) (bytesTransferred.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f

        val progressPercent: Int
            get() = (progress * 100).toInt()
    }

    data class Completed(
        val fileNames: List<String>,
        val totalBytes: Long,
        val peerIp: String = "",
        val totalFileCount: Int = 0,
        val receivedText: String? = null,
        val durationMs: Long = 0L
    ) : CrocTransferState() {
        /** Actual number of files transferred. Prefers N/M from parser. */
        val fileCount: Int
            get() = if (totalFileCount > 0) totalFileCount else fileNames.size.coerceAtLeast(1)

        /** True when this transfer was a text-only transfer */
        val isTextTransfer: Boolean
            get() = receivedText != null
    }

    companion object {
        fun formatDuration(durationMs: Long): String {
            if (durationMs < 1_000L) return "< 1s"
            val totalSeconds = durationMs / 1_000L
            if (totalSeconds < 60L) return "${totalSeconds}s"
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            if (minutes < 60L) {
                return if (seconds == 0L) "${minutes}m" else "${minutes}m ${seconds}s"
            }
            val hours = minutes / 60L
            val remainingMinutes = minutes % 60L
            return if (remainingMinutes == 0L) "${hours}h" else "${hours}h ${remainingMinutes}m"
        }
    }

    data class StoreCompleted(
        val browserLink: String,
        val cliToken: String,
        val storeId: String,
        val expiresAt: Long,
        val fileNames: List<String>,
        val totalBytes: Long,
        val rawExpirationText: String = "",
        val downloadsLimit: Int = 1
    ) : CrocTransferState() {
        val fileCount: Int
            get() = fileNames.size.coerceAtLeast(1)
    }

    data class Error(
        val message: String
    ) : CrocTransferState()

    data class LegacyFallbackAvailable(
        val room: String,
        val reason: String = "The other device is using an older croc version (PAKE protocol version mismatch)."
    ) : CrocTransferState()

    data object Cancelled : CrocTransferState()
}

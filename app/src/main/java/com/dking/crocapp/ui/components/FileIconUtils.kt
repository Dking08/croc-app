package com.dking.crocapp.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Returns an appropriate Material Rounded icon for a filename based on its extension.
 */
fun iconForFileName(fileName: String): ImageVector {
    return when (fileName.substringAfterLast('.', "").lowercase()) {
        "jpg", "jpeg", "png", "gif", "webp", "heic", "heif", "bmp", "svg", "raw", "dng" ->
            Icons.Rounded.Image
        "mp4", "mkv", "avi", "mov", "webm", "m4v", "3gp", "flv", "ts" ->
            Icons.Rounded.Movie
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "opus", "wma" ->
            Icons.Rounded.AudioFile
        "pdf" ->
            Icons.Rounded.PictureAsPdf
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz" ->
            Icons.Rounded.FolderZip
        "apk", "apks", "xapk", "aab" ->
            Icons.Rounded.Android
        "kt", "java", "py", "js", "jsx", "tsx", "go", "rs", "c", "cpp", "h", "xml",
        "yaml", "yml", "json", "html", "css", "sh", "gradle", "kts", "sql" ->
            Icons.Rounded.Code
        "txt", "md", "log", "doc", "docx", "rtf", "odt", "csv", "xls", "xlsx", "ppt", "pptx" ->
            Icons.Rounded.Description
        else ->
            Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

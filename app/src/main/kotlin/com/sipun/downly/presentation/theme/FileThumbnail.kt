package com.sipun.downly.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InstallDesktop
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sipun.downly.data.MediaMode
import java.util.Locale

data class FileVisual(
    val icon: ImageVector,
    val tint: Color,
    val badge: String
)

fun resolveFileVisual(
    fileNameOrExt: String,
    mime: String = "",
    mode: MediaMode = MediaMode.FILE
): FileVisual {
    val cleanExt = fileNameOrExt.substringAfterLast('.', fileNameOrExt)
        .substringBefore('?')
        .trim()
        .lowercase(Locale.ROOT)
    val cleanMime = mime.lowercase(Locale.ROOT)

    fun badgeOr(fallback: String, validExts: Set<String> = emptySet()): String =
        cleanExt.takeIf { it.isNotBlank() && (validExts.isEmpty() || it in validExts) }
            ?.uppercase(Locale.ROOT)?.take(4)
            ?: fallback

    val docExts = setOf("doc", "docx", "odt", "rtf")
    val sheetExts = setOf("xls", "xlsx", "ods", "csv", "tsv")
    val slideExts = setOf("ppt", "pptx", "odp", "key")
    val textExts = setOf("txt", "md", "log", "ini", "cfg")
    val codeExts = setOf("json", "xml", "yaml", "yml", "html", "css", "js", "py", "kt", "java", "c", "cpp", "sh", "sql")
    val bookExts = setOf("epub", "mobi", "azw3", "fb2")
    val archiveExts = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "cbr", "cbz", "cb7")
    val apkExts = setOf("apk", "xapk", "apkm", "aab")
    val installerExts = setOf("exe", "msi", "deb", "rpm", "dmg", "appimage")
    val audioExts = setOf("mp3", "m4a", "wav", "flac", "aac", "ogg", "opus", "wma", "m4b")
    val imageExts = setOf("jpg", "jpeg", "png", "webp", "gif", "svg", "bmp", "ico", "heic", "tiff")
    val videoExts = setOf("mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "3gp", "m4v", "ts")

    return when {
        cleanExt == "pdf" || cleanMime.contains("pdf") ->
            FileVisual(Icons.Rounded.PictureAsPdf, Color(0xFFEF4444), "PDF")
        cleanExt in docExts || cleanMime.contains("word") ->
            FileVisual(Icons.Rounded.Description, Color(0xFF2563EB), badgeOr("DOC", docExts))
        cleanExt in sheetExts ||
                cleanMime.contains("sheet") || cleanMime.contains("excel") || cleanMime.contains("csv") ->
            FileVisual(Icons.Rounded.TableChart, Color(0xFF16A34A), badgeOr("XLS", sheetExts))
        cleanExt in slideExts ||
                cleanMime.contains("presentation") || cleanMime.contains("powerpoint") ->
            FileVisual(Icons.Rounded.Slideshow, Color(0xFFF97316), badgeOr("PPT", slideExts))
        cleanExt in textExts ->
            FileVisual(Icons.AutoMirrored.Rounded.Article, Color(0xFF64748B), badgeOr("TXT", textExts))
        cleanExt in codeExts || cleanMime.contains("json") || cleanMime.contains("xml") || cleanMime.contains("html") ->
            FileVisual(Icons.Rounded.Code, Color(0xFF06B6D4), badgeOr("CODE", codeExts))
        cleanExt in bookExts ->
            FileVisual(Icons.AutoMirrored.Rounded.MenuBook, Color(0xFFA855F7), badgeOr("BOOK", bookExts))
        cleanExt in apkExts ||
                cleanMime.contains("vnd.android.package-archive") ->
            FileVisual(Icons.Rounded.Android, Color(0xFF10B981), badgeOr("APK", apkExts))
        cleanExt in archiveExts ||
                cleanMime.contains("zip") || cleanMime.contains("compressed") || cleanMime.contains("archive") ->
            FileVisual(Icons.Rounded.FolderZip, Color(0xFFF59E0B), badgeOr("ZIP", archiveExts))
        cleanExt in installerExts ||
                cleanMime.contains("executable") ->
            FileVisual(Icons.Rounded.InstallDesktop, Color(0xFF6366F1), badgeOr("APP", installerExts))
        cleanExt == "torrent" || cleanMime.contains("torrent") ->
            FileVisual(Icons.Rounded.Download, Color(0xFFA855F7), "TORR")
        mode == MediaMode.AUDIO || cleanMime.startsWith("audio/") || cleanExt in audioExts ->
            FileVisual(Icons.Rounded.MusicNote, Color(0xFF8B5CF6), badgeOr("AUD", audioExts))
        cleanMime.startsWith("image/") || cleanExt in imageExts ->
            FileVisual(Icons.Rounded.Image, Color(0xFF14B8A6), badgeOr("IMG", imageExts))
        mode == MediaMode.VIDEO || cleanMime.startsWith("video/") || cleanExt in videoExts ->
            FileVisual(Icons.Rounded.VideoFile, Color(0xFF22C55E), badgeOr("VID", videoExts))
        cleanMime.startsWith("text/") ->
            FileVisual(Icons.AutoMirrored.Rounded.Article, Color(0xFF64748B), badgeOr("TXT", textExts))
        else ->
            FileVisual(Icons.AutoMirrored.Rounded.InsertDriveFile, Color(0xFF64748B), badgeOr("FILE"))
    }
}

@Composable
fun FilePlaceholderThumb(
    visual: FileVisual,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    iconSize: Dp = 24.dp,
    showBadge: Boolean = true
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        visual.tint.copy(alpha = 0.24f),
                        visual.tint.copy(alpha = 0.08f)
                    )
                )
            )
            .border(0.85.dp, visual.tint.copy(alpha = 0.30f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (showBadge) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        visual.icon,
                        contentDescription = null,
                        tint = visual.tint,
                        modifier = Modifier.size(iconSize)
                    )
                }
                Spacer(Modifier.height(1.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(visual.tint.copy(alpha = 0.90f))
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = visual.badge,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp,
                        maxLines = 1,
                        lineHeight = 9.sp
                    )
                }
            }
        } else {
            Icon(
                visual.icon,
                contentDescription = null,
                tint = visual.tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

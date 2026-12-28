package com.sipun.downly.utils

import android.content.Context
import android.util.Log
import com.sipun.downly.data.TorrentFileItem
import java.io.File
import java.net.URLDecoder
import java.util.concurrent.TimeUnit

data class TorrentProgress(
    val percent: Float,
    val downloaded: String,
    val total: String,
    val speed: String,
    val eta: String,
    val peers: Int,
    val seeds: Int
)

fun parseMagnetInfoHash(magnet: String): String {
    val btih = Regex("""xt=urn:btih:([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
        .find(magnet)?.groupValues?.getOrNull(1)
    if (!btih.isNullOrBlank()) return btih
    return Regex("""xt=urn:btmh:([A-Za-z0-9]+)""", RegexOption.IGNORE_CASE)
        .find(magnet)?.groupValues?.getOrNull(1).orEmpty()
}

fun parseMagnetDisplayName(magnet: String): String {
    val raw = Regex("""[?&]dn=([^&]+)""", RegexOption.IGNORE_CASE)
        .find(magnet)?.groupValues?.getOrNull(1)
    val decoded = raw?.let {
        runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull()
    }?.trim()?.takeIf { it.isNotBlank() }
    if (decoded != null) return decoded
    val hash = parseMagnetInfoHash(magnet)
    return if (hash.isNotBlank()) "Torrent (${hash.take(8)})" else "Torrent download"
}

fun buildAria2cArgs(
    source: String,
    outputDir: String,
    dhtFilePath: String,
    seedAfterComplete: Boolean,
    sequential: Boolean,
    selectedFileIndices: Set<Int> = emptySet()
): List<String> = buildList {
    add("--dir=$outputDir")
    add("--enable-dht=true")
    add("--bt-enable-lpd=true")
    add("--bt-max-peers=55")
    add("--continue=true")
    add("--allow-overwrite=true")
    add("--file-allocation=none")
    add("--check-certificate=false")
    add("--summary-interval=1")
    add("--console-log-level=notice")
    add("--dht-file-path=$dhtFilePath")
    if (!seedAfterComplete) {
        add("--seed-time=0")
        add("--seed-ratio=0.0")
    }
    if (sequential) {
        add("--bt-prioritize-piece=head,tail")
    }
    if (selectedFileIndices.isNotEmpty()) {
        add("--select-file=${selectedFileIndices.sorted().joinToString(",")}")
    }
    add(source)
}

fun parseAria2cShowFiles(output: String): List<TorrentFileItem> {
    val items = mutableListOf<TorrentFileItem>()
    val lines = output.lines()
    var i = 0
    val headerRegex = Regex("""^\s*(\d+)\|(.+)$""")
    val sizeRegex = Regex("""\(([0-9,]+)\)""")
    while (i < lines.size) {
        val match = headerRegex.find(lines[i])
        if (match != null) {
            val index = match.groupValues[1].toIntOrNull()
            val rawPath = match.groupValues[2].trim().removePrefix("./")
            var bytes = 0L
            if (i + 1 < lines.size && lines[i + 1].trimStart().startsWith("|")) {
                val sizeMatch = sizeRegex.find(lines[i + 1])
                bytes = sizeMatch?.groupValues?.getOrNull(1)?.replace(",", "")?.toLongOrNull() ?: 0L
                i++
            }
            if (index != null && rawPath.isNotBlank()) {
                items += TorrentFileItem(
                    index = index,
                    name = rawPath.substringAfterLast('/'),
                    sizeBytes = bytes
                )
            }
        }
        i++
    }
    return items
}

private fun aria2cEnv(context: Context): Map<String, String> {
    val packagesDir = File(context.noBackupFilesDir, "youtubedl-android/packages")
    val pythonDir = File(packagesDir, "python")
    return mapOf(
        "LD_LIBRARY_PATH" to listOf(
            File(pythonDir, "usr/lib").absolutePath,
            File(packagesDir, "ffmpeg/usr/lib").absolutePath,
            File(packagesDir, "aria2c/usr/lib").absolutePath
        ).joinToString(":"),
        "SSL_CERT_FILE" to File(pythonDir, "usr/etc/tls/cert.pem").absolutePath,
        "OPENSSL_CONF" to File(pythonDir, "usr/etc/tls/openssl.cnf").absolutePath,
        "OPENSSL_MODULES" to File(pythonDir, "usr/lib/ossl-modules").absolutePath,
        "TMPDIR" to context.cacheDir.absolutePath
    )
}

fun fetchTorrentFiles(context: Context, magnet: String, timeoutSeconds: Long = 45L): List<TorrentFileItem> {
    val binary = File(context.applicationInfo.nativeLibraryDir, "libaria2c.so")
    if (!binary.isFile) {
        Log.e("DownlyTorrent", "libaria2c.so not found at ${binary.absolutePath}")
        return emptyList()
    }
    val env = aria2cEnv(context)
    val tmpDir = File(context.cacheDir, "torrent-meta-${System.currentTimeMillis()}").apply { mkdirs() }
    val dhtFile = File(context.cacheDir, "dht.dat")
    return try {
        val metaCmd = listOf(
            binary.absolutePath,
            "--bt-metadata-only=true",
            "--bt-save-metadata=true",
            "--dir=${tmpDir.absolutePath}",
            "--enable-dht=true",
            "--dht-file-path=${dhtFile.absolutePath}",
            "--file-allocation=none",
            "--summary-interval=0",
            "--console-log-level=warn",
            magnet
        )
        val pb = ProcessBuilder(metaCmd).redirectErrorStream(true)
        pb.environment().putAll(env)
        val proc = pb.start()
        val metaOut = StringBuilder()
        val reader = Thread {
            runCatching {
                proc.inputStream.bufferedReader().forEachLine {
                    if (metaOut.length < 2000) metaOut.appendLine(it)
                }
            }
        }.apply { start() }
        val finished = proc.waitFor(timeoutSeconds, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroy()
            Log.w("DownlyTorrent", "Metadata fetch timed out after ${timeoutSeconds}s")
            return emptyList()
        }
        reader.join(2000)
        val torrentFile = tmpDir.listFiles()?.firstOrNull { it.extension.equals("torrent", ignoreCase = true) }
        if (torrentFile == null) {
            Log.w("DownlyTorrent", "No .torrent saved; output=${metaOut.toString().takeLast(600)}")
            return emptyList()
        }
        val showCmd = listOf(binary.absolutePath, "--show-files=true", torrentFile.absolutePath)
        val showPb = ProcessBuilder(showCmd).redirectErrorStream(true)
        showPb.environment().putAll(env)
        val showProc = showPb.start()
        val showOut = showProc.inputStream.bufferedReader().use { it.readText() }
        showProc.waitFor(15, TimeUnit.SECONDS)
        val parsed = parseAria2cShowFiles(showOut)
        Log.i("DownlyTorrent", "Fetched ${parsed.size} torrent file(s)")
        parsed
    } catch (e: Exception) {
        Log.w("DownlyTorrent", "fetchTorrentFiles failed", e)
        emptyList()
    } finally {
        tmpDir.deleteRecursively()
    }
}

fun parseAria2cProgress(line: String): TorrentProgress? {
    val match = Regex(
        """\[#[0-9a-f]+\s+([^/\s]+)/([^\s(]+)\((\d+)%\)(?:.*?CN:(\d+))?(?:.*?SD:(\d+))?(?:.*?DL:([^\s\]]+))?(?:.*?ETA:([^\s\]]+))?""",
        RegexOption.IGNORE_CASE
    ).find(line) ?: return null
    val downloaded = match.groupValues[1]
    val total = match.groupValues[2]
    val percent = match.groupValues[3].toFloatOrNull() ?: return null
    val peers = match.groupValues[4].toIntOrNull() ?: 0
    val seeds = match.groupValues[5].toIntOrNull() ?: 0
    val speed = match.groupValues[6]
    val eta = match.groupValues[7]
    return TorrentProgress(
        percent = percent.coerceIn(0f, 100f),
        downloaded = downloaded,
        total = total,
        speed = speed,
        eta = eta,
        peers = peers,
        seeds = seeds
    )
}

fun formatTorrentDetail(progress: TorrentProgress): String {
    val parts = mutableListOf<String>()
    parts += "${progress.percent.toInt()}% of ${progress.total}"
    if (progress.speed.isNotBlank()) parts += "at ${progress.speed}/s"
    if (progress.seeds > 0 || progress.peers > 0) parts += "${progress.seeds}S/${progress.peers}P"
    if (progress.eta.isNotBlank()) parts += "ETA ${progress.eta}"
    return parts.joinToString(" ")
}

fun runAria2c(
    context: Context,
    args: List<String>,
    onProcessStarted: (Process) -> Unit,
    onLine: (String) -> Unit
): Int {
    val binary = File(context.applicationInfo.nativeLibraryDir, "libaria2c.so")
    if (!binary.isFile) {
        Log.e("DownlyTorrent", "libaria2c.so not found at ${binary.absolutePath}")
        return -1
    }
    return runCatching {
        val pb = ProcessBuilder(listOf(binary.absolutePath) + args).redirectErrorStream(true)
        pb.environment().putAll(aria2cEnv(context))
        val process = pb.start()
        onProcessStarted(process)
        process.inputStream.bufferedReader().useLines { lines ->
            lines.forEach { line ->
                if (line.isNotBlank()) onLine(line)
            }
        }
        val code = process.waitFor()
        if (code != 0) Log.w("DownlyTorrent", "aria2c exited with $code")
        code
    }.onFailure {
        Log.e("DownlyTorrent", "aria2c execution failed", it)
    }.getOrDefault(-1)
}

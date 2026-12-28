package com.sipun.downly

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.presentation.theme.resolveFileVisual
import com.sipun.downly.utils.buildAria2cArgs
import com.sipun.downly.utils.formatTorrentPeers
import com.sipun.downly.utils.groupTorrentFiles
import com.sipun.downly.utils.isMagnetLink
import com.sipun.downly.utils.parseAria2cShowFiles
import com.sipun.downly.utils.parseMagnetDisplayName
import com.sipun.downly.utils.parseTorrentDetailPeers
import com.sipun.downly.utils.runAria2c
import com.sipun.downly.utils.showFilesFromTorrent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class TorrentInstrumentedTest {
    @Test
    fun aria2cNativeBinaryRunsWithAppRuntimeEnvironment() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val binary = File(context.applicationInfo.nativeLibraryDir, "libaria2c.so")
        assertTrue("libaria2c.so must exist", binary.isFile)
        val packagesDir = File(context.noBackupFilesDir, "youtubedl-android/packages")
        assumeTrue(
            "Runtime archives not yet installed on fresh test install",
            File(packagesDir, "python/usr/lib").isDirectory &&
                File(packagesDir, "aria2c/usr/lib").isDirectory
        )

        val lines = mutableListOf<String>()
        val exitCode = runAria2c(
            context = context,
            args = listOf("--version"),
            onProcessStarted = {},
            onLine = { lines += it }
        )

        assertEquals(0, exitCode)
        assertTrue(
            "Expected aria2 version output, got: ${lines.joinToString()}",
            lines.any { it.contains("aria2 version", ignoreCase = true) }
        )
    }

    @Test
    fun showFilesFromMissingTorrentReturnsEmptySafely() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val missing = File(context.cacheDir, "does-not-exist.torrent")
        assertTrue(showFilesFromTorrent(context, missing).isEmpty())
    }

    @Test
    fun magnetHelpersAndTorrentVisualWorkOnAndroid() {
        val magnet = "magnet:?xt=urn:btih:3fbae15a6101fa1234567890&dn=Sample+Anime"
        assertTrue(isMagnetLink(magnet))
        assertEquals("Sample Anime", parseMagnetDisplayName(magnet))
        assertEquals("P2P", resolveFileVisual("sample.torrent").badge)

        val args = buildAria2cArgs(
            source = magnet,
            outputDir = "/tmp/torrents",
            dhtFilePath = "/tmp/dht.dat",
            seedAfterComplete = false,
            sequential = true,
            selectedFileIndices = setOf(2)
        )
        assertTrue(args.contains("--select-file=2"))
        assertTrue(args.contains("--bt-remove-unselected-file=true"))
        assertTrue(args.contains("--seed-time=0"))

        val grouped = groupTorrentFiles(
            parseAria2cShowFiles(
                "1|./Show/Season 1/ep1.mkv\n|10B (10)\n2|./Show/Season 2/ep1.mkv\n|20B (20)"
            )
        )
        assertEquals(listOf("Season 1", "Season 2"), grouped.map { it.folderPath })
        assertEquals("4 seeds · 9 peers", formatTorrentPeers(4, 9))
        assertEquals("4 seeds · 9 peers", parseTorrentDetailPeers("50% of 2GB at 3MB/s 4S/9P ETA 3m"))
    }
}

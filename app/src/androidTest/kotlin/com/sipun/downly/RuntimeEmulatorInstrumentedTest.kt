package com.sipun.downly

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.utils.runFfmpeg
import com.sipun.downly.utils.runtimeLibraryPathEnvEntry
import com.sipun.youtubedl_android.YoutubeDL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class RuntimeEmulatorInstrumentedTest {
    @Test
    fun allArm64NativeExecutablesAreExtracted() {
        val nativeDir = File(InstrumentationRegistry.getInstrumentation().targetContext.applicationInfo.nativeLibraryDir)
        listOf("libpython.so", "libffmpeg.so", "libffprobe.so", "libqjs.so", "libaria2c.so").forEach { name ->
            val file = File(nativeDir, name)
            assertTrue("$name must be extracted to ${nativeDir.absolutePath}", file.isFile && file.length() > 0L)
        }
    }

    @Test
    fun libraryPathEnvMatchesHostAbi() {
        val expectedKey = if (Build.SUPPORTED_ABIS.any { it == "x86_64" || it == "x86" }) {
            "BERBERIS_GUEST_LD_LIBRARY_PATH"
        } else {
            "LD_LIBRARY_PATH"
        }
        assertEquals(expectedKey to "/tmp/libs", runtimeLibraryPathEnvEntry("/tmp/libs"))
    }

    @Test
    fun ffmpegAndYoutubeDlRunWhenRuntimeArchivesAreInstalled() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val packagesDir = File(context.noBackupFilesDir, "youtubedl-android/packages")
        assumeTrue(
            "Runtime archives not yet installed on fresh test install",
            File(packagesDir, "python/usr/lib").isDirectory &&
                File(packagesDir, "ffmpeg/usr/lib").isDirectory
        )
        assertTrue("FFmpeg -version should succeed", runFfmpeg(context, listOf("-version")))
        val librariesDir = File(context.noBackupFilesDir, ".libraries")
            .listFiles()
            ?.firstOrNull { it.isDirectory && File(it, "libpython.zip.so").isFile }
        val ytdlpDir = File(context.noBackupFilesDir, "youtubedl-android/yt-dlp")
        assumeTrue("Runtime libraries or yt-dlp asset not yet initialized", librariesDir != null && ytdlpDir.isDirectory)
        YoutubeDL.setRuntimeArchiveDirectory(librariesDir)
        YoutubeDL.init(context)
    }
}

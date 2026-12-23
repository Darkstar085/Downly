package com.sipun.downly

import android.os.Environment
import androidx.core.content.FileProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class FileProviderAuditTest {
    @Test
    fun fileProviderSupportsUpdatesAndDownloadsDirectories() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val authority = "${context.packageName}.files"

        val updateFile = File(File(context.filesDir, "updates"), "test.apk")
        updateFile.parentFile?.mkdirs()
        val updateUri = FileProvider.getUriForFile(context, authority, updateFile)
        assertEquals("content", updateUri.scheme)
        assertTrue(updateUri.toString().contains("updates/test.apk"))

        val downloadDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Downly"
        )
        val downloadFile = File(downloadDir, "sample.mp4")
        val downloadUri = FileProvider.getUriForFile(context, authority, downloadFile)
        assertEquals("content", downloadUri.scheme)
        assertTrue(downloadUri.toString().contains("downloads/sample.mp4"))
    }
}

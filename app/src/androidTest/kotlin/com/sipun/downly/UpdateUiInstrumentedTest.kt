package com.sipun.downly

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.ContextCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.sipun.downly.core.update.AppUpdate
import com.sipun.downly.core.update.DownloadProgress
import com.sipun.downly.presentation.theme.DownlyTheme
import com.sipun.downly.ui.components.DownloadProgressDialog
import com.sipun.downly.ui.components.UpdateDialog
import com.sipun.downly.ui.components.UpdatePermissionDialog
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class UpdateUiInstrumentedTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleUpdate = AppUpdate(
        tag = "v1.5",
        version = "1.5",
        name = "Downly 1.5",
        notes = listOf(
            "Faster ad blocking with auto-synced filter lists",
            "Back closes the active browser tab first",
            "Improved YouTube ad skipping",
            "Image links now open in new tabs properly",
            "Update permission prompt keeps downloaded APK",
            "Auto-installs saved update after returning from settings",
            "Removes update file automatically after install"
        ).joinToString("\n"),
        downloadUrl = "https://example.com/downly-1.5.apk",
        fileName = "downly-1.5.apk",
        size = 9_700_000L,
        digest = "sha256:0000",
        releaseDate = "Dec 25, 2026"
    )

    private fun saveScreenshot(name: String) {
        composeRule.waitForIdle()
        Thread.sleep(500)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(instrumentation.targetContext.externalCacheDir, "update_ui").apply { mkdirs() }
        FileOutputStream(File(dir, "$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    fun updatePopupDialogRendersAndDownloads() {
        var downloadClicked = false
        composeRule.setContent {
            DownlyTheme(darkTheme = false, liquidGlass = true) {
                UpdateDialog(
                    update = sampleUpdate,
                    onDownload = { downloadClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("New Downly update").assertIsDisplayed()
        composeRule.onNodeWithText("Size").assertIsDisplayed()
        composeRule.onNodeWithText("Download").assertIsDisplayed()
        saveScreenshot("1_popup")
        composeRule.onNodeWithText("Download").performClick()
        assertTrue(downloadClicked)
    }

    @Test
    fun updateDownloadingDialogRendersAndCancels() {
        var cancelClicked = false
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
        val iconBitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        drawable?.setBounds(0, 0, 96, 96)
        drawable?.draw(Canvas(iconBitmap))
        val appIcon = iconBitmap.asImageBitmap()

        composeRule.setContent {
            DownlyTheme(darkTheme = false, liquidGlass = true) {
                DownloadProgressDialog(
                    update = sampleUpdate,
                    appIcon = appIcon,
                    progress = DownloadProgress(
                        downloadedBytes = 6_200_000L,
                        totalBytes = 9_700_000L,
                        percent = 64
                    ),
                    onCancel = { cancelClicked = true }
                )
            }
        }
        composeRule.onNodeWithText("Downloading update").assertIsDisplayed()
        composeRule.onNodeWithText("64%").assertIsDisplayed()
        saveScreenshot("2_downloading")
        composeRule.onNodeWithText("Cancel").performClick()
        assertTrue(cancelClicked)
    }

    @Test
    fun updateReadyDialogRendersAndInstalls() {
        var installClicked = false
        composeRule.setContent {
            DownlyTheme(darkTheme = false, liquidGlass = true) {
                UpdateDialog(
                    update = sampleUpdate,
                    isDownloaded = true,
                    onDownload = {},
                    onInstall = { installClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Update ready").assertIsDisplayed()
        composeRule.onNodeWithText("Install").assertIsDisplayed()
        saveScreenshot("3_ready")
        composeRule.onNodeWithText("Install").performClick()
        assertTrue(installClicked)
    }

    @Test
    fun updatePermissionDialogRendersAndOpensSettings() {
        var openSettingsClicked = false
        composeRule.setContent {
            DownlyTheme(darkTheme = false, liquidGlass = true) {
                UpdatePermissionDialog(
                    onOpenSettings = { openSettingsClicked = true },
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithText("Allow app installs").assertIsDisplayed()
        composeRule.onNodeWithText("Open settings").assertIsDisplayed()
        saveScreenshot("4_permission")
        composeRule.onNodeWithText("Open settings").performClick()
        assertTrue(openSettingsClicked)
    }
}

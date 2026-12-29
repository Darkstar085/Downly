package com.sipun.downly.ui.update

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sipun.downly.BuildConfig
import com.sipun.downly.R
import com.sipun.downly.core.update.AppUpdate
import com.sipun.downly.core.update.DownloadProgress
import com.sipun.downly.core.update.UpdateInstaller
import com.sipun.downly.core.update.UpdateManager
import com.sipun.downly.presentation.theme.DownlyConcentricButton
import com.sipun.downly.presentation.theme.DownlyGlassDialogOverlay
import com.sipun.downly.presentation.theme.DownlyUiShapes
import com.sipun.downly.ui.components.DownloadProgressDialog
import com.sipun.downly.ui.components.UpdateDialog
import com.sipun.downly.ui.components.UpdatePermissionDialog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun UpdateContent(
    checkRequested: Boolean,
    onCheckRequestConsumed: () -> Unit,
    onRequestCheck: () -> Unit,
    notificationRequested: Boolean,
    onNotificationRequestConsumed: () -> Unit,
    installRequested: Boolean,
    onInstallRequestConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val installer = remember { UpdateInstaller(context.applicationContext) }
    val appIcon = remember {
        val drawable =
            androidx.core.content.ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
        val bitmap =
            android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888)
        drawable?.setBounds(0, 0, 96, 96)
        drawable?.draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap()
    }
    val updateDownloadFailedMessage = stringResource(R.string.update_download_failed)
    val updateFileMissingMessage = stringResource(R.string.update_file_missing)
    val updatePermissionRequiredMessage = stringResource(R.string.update_permission_required)
    val updateInstallFailedMessage = stringResource(R.string.update_install_failed)
    var pendingUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var downloadedUpdate by remember { mutableStateOf<AppUpdate?>(null) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<DownloadProgress?>(null) }
    var showNoUpdate by remember { mutableStateOf(false) }
    var checkingForUpdate by remember { mutableStateOf(false) }
    var updateCheckFailed by remember { mutableStateOf(false) }
    var updateCheckError by remember { mutableStateOf<String?>(null) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var waitingForInstallPermission by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun tryInstall() {
        when (installer.installDownloadedUpdate()) {
            UpdateInstaller.Result.Success -> showPermissionDialog = false
            UpdateInstaller.Result.FileMissing -> Toast.makeText(
                context,
                updateFileMissingMessage,
                Toast.LENGTH_LONG
            ).show()
            UpdateInstaller.Result.PermissionRequired -> showPermissionDialog = true
            UpdateInstaller.Result.Failed -> Toast.makeText(
                context,
                updateInstallFailedMessage,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    DisposableEffect(lifecycleOwner, waitingForInstallPermission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                waitingForInstallPermission &&
                installer.canRequestPackageInstalls()
            ) {
                waitingForInstallPermission = false
                tryInstall()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(installRequested) {
        if (!installRequested) return@LaunchedEffect
        onInstallRequestConsumed()
        tryInstall()
    }

    LaunchedEffect(Unit) {
        UpdateManager.enqueuePeriodicCheck(context)
        val stored = withContext(Dispatchers.IO) {
            UpdateManager.getValidatedPendingUpdate(context)
        }
        if (stored != null) {
            pendingUpdate = stored
            downloadedUpdate = withContext(Dispatchers.IO) {
                UpdateManager.getDownloadedUpdate(context)
            }
            withContext(Dispatchers.IO) {
                UpdateManager.getDownloadProgress(context, stored.tag)
            }?.let {
                if (!it.isFinished && !it.isFailed) {
                    progress = it
                    downloading = true
                }
            }
        }
    }

    LaunchedEffect(checkRequested) {
        if (!checkRequested) return@LaunchedEffect
        checkingForUpdate = true
        updateCheckFailed = false
        updateCheckError = null
        showNoUpdate = false
        try {
            val latest = withContext(Dispatchers.IO) {
                UpdateManager.findLatestUpdate(context)
            }
            if (latest != null) {
                UpdateManager.savePendingUpdate(context, latest)
                showNoUpdate = false
                updateCheckFailed = false
                pendingUpdate = latest
                downloadedUpdate = withContext(Dispatchers.IO) {
                    UpdateManager.getDownloadedUpdate(context)
                }
            } else {
                showNoUpdate = true
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("DownlyUpdateContent", "Update check failed", exception)
            updateCheckError = exception.message ?: exception.javaClass.simpleName
            updateCheckFailed = true
        } finally {
            checkingForUpdate = false
            onCheckRequestConsumed()
        }
    }

    LaunchedEffect(notificationRequested) {
        if (!notificationRequested) return@LaunchedEffect
        onNotificationRequestConsumed()
        val latest = pendingUpdate ?: withContext(Dispatchers.IO) {
            UpdateManager.getValidatedPendingUpdate(context)
        }
        if (latest != null) {
            showNoUpdate = false
            updateCheckFailed = false
            pendingUpdate = latest
            downloadedUpdate = withContext(Dispatchers.IO) {
                UpdateManager.getDownloadedUpdate(context)
            }
        }
    }

    LaunchedEffect(pendingUpdate?.tag, downloading) {
        val update = pendingUpdate ?: return@LaunchedEffect
        if (!downloading) return@LaunchedEffect
        UpdateManager.observeDownloadProgress(context, update.tag).collect { status ->
            if (status == null) return@collect
            progress = status
            if (status.isFinished) {
                downloadedUpdate = withContext(Dispatchers.IO) {
                    UpdateManager.getDownloadedUpdate(context)
                }
                downloading = false
                progress = null
            } else if (status.isFailed) {
                downloading = false
                progress = null
                Toast.makeText(
                    context,
                    updateDownloadFailedMessage,
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    pendingUpdate?.let { update ->
        if (downloading && progress != null) {
            DownloadProgressDialog(
                update = update,
                appIcon = appIcon,
                progress = progress!!,
                onCancel = {
                    UpdateManager.cancelDownload(context, update.tag)
                    downloading = false
                    progress = null
                },
            )
        } else {
            UpdateDialog(
                update = update,
                isDownloaded = downloadedUpdate?.tag == update.tag,
                isDownloading = downloading,
                onDownload = {
                    downloading = true
                    UpdateManager.enqueueDownload(context, update)
                },
                onInstall = ::tryInstall,
                onDismiss = {
                    pendingUpdate = null
                    downloadedUpdate = null
                    downloading = false
                    progress = null
                },
            )
        }
    }

    if (showPermissionDialog) {
        UpdatePermissionDialog(
            onOpenSettings = {
                showPermissionDialog = false
                waitingForInstallPermission = true
                installer.openInstallPermissionSettings()
            },
            onDismiss = {
                showPermissionDialog = false
                waitingForInstallPermission = false
            }
        )
    }

    if (checkingForUpdate) {
        DownlyGlassDialogOverlay(
            onDismissRequest = {},
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            shape = DownlyUiShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                }
                Text(
                    stringResource(R.string.update_checking),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.update_checking_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (updateCheckFailed) {
        val errorColor = MaterialTheme.colorScheme.error
        DownlyGlassDialogOverlay(
            onDismissRequest = {
                updateCheckFailed = false
                updateCheckError = null
            },
            shape = DownlyUiShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(errorColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = errorColor,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        stringResource(R.string.update_check_failed),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(R.string.update_check_failed_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!updateCheckError.isNullOrBlank()) {
                        Text(
                            updateCheckError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                DownlyConcentricButton(
                    onClick = {
                        updateCheckFailed = false
                        updateCheckError = null
                        onRequestCheck()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    primaryFill = true
                ) {
                    Text(stringResource(R.string.action_try_again), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    if (showNoUpdate) {
        val primary = MaterialTheme.colorScheme.primary
        DownlyGlassDialogOverlay(
            onDismissRequest = { showNoUpdate = false },
            shape = DownlyUiShapes.dialog,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    stringResource(R.string.update_up_to_date),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = CircleShape,
                    color = primary.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, primary.copy(alpha = 0.28f))
                ) {
                    Text(
                        "v${BuildConfig.VERSION_NAME}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
                Text(
                    stringResource(R.string.update_latest_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                DownlyConcentricButton(
                    onClick = { showNoUpdate = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    Text(stringResource(R.string.action_ok), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

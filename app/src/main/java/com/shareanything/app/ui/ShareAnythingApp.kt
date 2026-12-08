package com.shareanything.app.ui

import androidx.compose.foundation.background
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shareanything.app.MainViewModel
import com.shareanything.app.Tab
import com.shareanything.app.ToastType
import com.shareanything.app.data.SharedFile
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.ui.theme.Srisakdi
import com.shareanything.app.util.DownloadStatus
import com.shareanything.app.util.Downloader
import com.shareanything.app.util.Format
import kotlinx.coroutines.delay

@Composable
fun ShareAnythingApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val startDownload: (String, String) -> Unit = { url, name ->
        if (Downloader.start(context, url, name)) {
            vm.showToast(ToastType.Success, "Download started.")
        } else {
            vm.showToast(ToastType.Error, "Unable to start the download.")
        }
    }
    val copyLink: (SharedFile) -> Unit = { file ->
        clipboard.setText(AnnotatedString(Format.shareLink(file.name, file.id)))
        vm.showToast(ToastType.Info, "Link copied to clipboard.")
    }

    // Splash: shown until the first files request has finished (at least ~1.6 s, at most ~8 s).
    var showSplash by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        if (showSplash) {
            val started = System.currentTimeMillis()
            withTimeoutOrNull(8000) { snapshotFlow { vm.filesLoading }.first { !it } }
            val remaining = 1600 - (System.currentTimeMillis() - started)
            if (remaining > 0) delay(remaining)
            showSplash = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(AppColors.Background)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            modifier = Modifier.imePadding(),
            topBar = { AppHeader() },
            bottomBar = {
                AppBottomBar(
                    selected = vm.tab,
                    fileCount = vm.files.size,
                    onSelect = vm::selectTab,
                )
            },
        ) { inner ->
            Box(
                Modifier
                    .padding(inner)
                    .fillMaxSize()
            ) {
                when (vm.tab) {
                    Tab.Upload -> UploadScreen(vm)
                    Tab.Files -> FilesScreen(vm, onDownload = startDownload, onCopyLink = copyLink)
                    Tab.Admin -> AdminScreen(vm)
                }
                ToastHost(
                    toast = vm.toast,
                    onDismiss = vm::dismissToast,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp),
                )
            }
        }

        vm.passwordPrompt?.let { prompt ->
            PasswordDialog(
                prompt = prompt,
                onSubmit = vm::submitPassword,
                onDismiss = vm::dismissPasswordPrompt,
            )
        }
        vm.adminDeleteTarget?.let { file ->
            AdminDeleteDialog(
                fileName = file.name,
                onConfirm = vm::confirmAdminDelete,
                onDismiss = vm::dismissAdminDelete,
            )
        }
        vm.adminBulkRequest?.let { request ->
            AdminBulkDeleteDialog(
                count = request.files.size,
                label = request.label,
                onConfirm = vm::confirmAdminBulkDelete,
                onDismiss = vm::dismissAdminBulkDelete,
            )
        }
        vm.adminBulkDownloadRequest?.let { request ->
            AdminBulkDownloadDialog(
                count = request.files.size,
                label = request.label,
                totalSize = Format.fileSizeConverter(
                    request.files.sumOf { Format.parseSizeToBytes(it.size) }.toLong()
                ),
                onConfirm = vm::confirmAdminBulkDownload,
                onDismiss = vm::dismissAdminBulkDownload,
            )
        }
        vm.unlocked?.let { file ->
            UnlockedDialog(
                file = file,
                onDownload = { startDownload(file.downloadUrl, file.name) },
                onClose = vm::closeUnlocked,
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut(tween(400)),
        ) { SplashScreen() }
    }
}

@Composable
private fun AppHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppLogo(size = 24.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "shareanything",
            color = AppColors.TextPrimary,
            fontFamily = Srisakdi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.weight(1f))
        // Fixed size slot so the header does not change height when a download starts.
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            if (DownloadStatus.count > 0) {
                val progress = DownloadStatus.progress
                if (progress != null) {
                    CircularProgressIndicator(
                        progress = { progress },
                        color = AppColors.Primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    CircularProgressIndicator(
                        color = AppColors.Primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = "Downloading ${DownloadStatus.count} file(s)",
                    tint = AppColors.Primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Footer navigation: "Upload Files" and "All Files". */
@Composable
private fun AppBottomBar(selected: Tab, fileCount: Int, onSelect: (Tab) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = AppColors.Primary,
        selectedTextColor = AppColors.Primary,
        indicatorColor = AppColors.PrimarySoft,
        unselectedIconColor = AppColors.TextSecondary,
        unselectedTextColor = AppColors.TextSecondary,
    )
    Column {
        HorizontalDivider(color = AppColors.SurfaceBorder)
        NavigationBar(
            containerColor = Color.White,
            tonalElevation = 0.dp,
        ) {
            NavigationBarItem(
                selected = selected == Tab.Upload,
                onClick = { onSelect(Tab.Upload) },
                icon = { Icon(Icons.Outlined.CloudUpload, contentDescription = null) },
                label = { Text("Upload", fontWeight = FontWeight.Medium) },
                colors = colors,
            )
            NavigationBarItem(
                selected = selected == Tab.Files,
                onClick = { onSelect(Tab.Files) },
                icon = {
                    if (fileCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = AppColors.Primary, contentColor = Color.White) {
                                    Text(fileCount.toString())
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.Folder, contentDescription = null)
                        }
                    } else {
                        Icon(Icons.Outlined.Folder, contentDescription = null)
                    }
                },
                label = { Text("My Files", fontWeight = FontWeight.Medium) },
                colors = colors,
            )
            NavigationBarItem(
                selected = selected == Tab.Admin,
                onClick = { onSelect(Tab.Admin) },
                icon = { Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null) },
                label = { Text("ADMIN", fontWeight = FontWeight.Medium) },
                colors = colors,
            )
        }
    }
}

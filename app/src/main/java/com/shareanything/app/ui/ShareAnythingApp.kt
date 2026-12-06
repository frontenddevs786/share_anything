package com.shareanything.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shareanything.app.MainViewModel
import com.shareanything.app.R
import com.shareanything.app.Tab
import com.shareanything.app.ToastType
import com.shareanything.app.data.SharedFile
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.ui.theme.Srisakdi
import com.shareanything.app.util.Downloader
import com.shareanything.app.util.Format
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShareAnythingApp(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // Same behaviour as `window.open(downloadUrl)` after the "Download will start..." toast.
    val startDownload: (String, String) -> Unit = { url, name ->
        vm.showToast(ToastType.Success, "Download will start automatically within a sec.")
        scope.launch {
            delay(1500)
            if (!Downloader.start(context, url, name)) {
                vm.showToast(ToastType.Error, "Unable to start the download.")
            }
        }
    }
    val copyLink: (SharedFile) -> Unit = { file ->
        clipboard.setText(AnnotatedString(Format.shareLink(file.name, file.id)))
        vm.showToast(ToastType.Info, "Link copied to clipboard.")
    }

    Box(Modifier.fillMaxSize()) {
        AppBackground()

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
        vm.unlocked?.let { file ->
            UnlockedDialog(
                file = file,
                onDownload = { startDownload(file.downloadUrl, file.name) },
                onClose = vm::closeUnlocked,
            )
        }
    }
}

/** Website background: the illustration + the indigo gradient from globals.css. */
@Composable
private fun AppBackground() {
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.bg_uploader),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to AppColors.GradientTop,
                        0.9f to AppColors.GradientBottom,
                    )
                )
        )
        // `.app_layer` - subtle dark shade behind the status bar
        Box(
            Modifier
                .fillMaxWidth()
                .height(60.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x40000000), Color(0x1A000000), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun AppHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "shareanything",
            color = Color.White,
            fontFamily = Srisakdi,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            letterSpacing = 2.sp,
        )
    }
}

/** Footer navigation: "Upload Files" and "All Files". */
@Composable
private fun AppBottomBar(selected: Tab, fileCount: Int, onSelect: (Tab) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = AppColors.Primary,
        selectedTextColor = AppColors.Primary,
        indicatorColor = AppColors.Primary.copy(alpha = 0.12f),
        unselectedIconColor = Color(0xFF6B6B6B),
        unselectedTextColor = Color(0xFF6B6B6B),
    )
    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 0.dp,
        modifier = Modifier.shadow(12.dp),
    ) {
        NavigationBarItem(
            selected = selected == Tab.Upload,
            onClick = { onSelect(Tab.Upload) },
            icon = { Icon(Icons.Outlined.CloudUpload, contentDescription = null) },
            label = { Text("Upload Files") },
            colors = colors,
        )
        NavigationBarItem(
            selected = selected == Tab.Files,
            onClick = { onSelect(Tab.Files) },
            icon = {
                if (fileCount > 0) {
                    BadgedBox(badge = { Badge { Text(fileCount.toString()) } }) {
                        Icon(Icons.Outlined.Folder, contentDescription = null)
                    }
                } else {
                    Icon(Icons.Outlined.Folder, contentDescription = null)
                }
            },
            label = { Text("All Files") },
            colors = colors,
        )
    }
}

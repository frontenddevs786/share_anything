package com.shareanything.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shareanything.app.MainViewModel
import com.shareanything.app.PromptKind
import com.shareanything.app.Tab
import com.shareanything.app.data.SharedFile
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.util.Format

/** "My Files" tab - the website's /files page (src/app/files/page.js). */
@Composable
fun FilesScreen(
    vm: MainViewModel,
    onDownload: (url: String, name: String) -> Unit,
    onCopyLink: (SharedFile) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        if (!vm.filesLoading) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "My Files",
                        color = AppColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${vm.files.size} ${if (vm.files.size == 1) "file" else "files"}",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClickLabel = "Refresh") {
                            if (!vm.refreshing) vm.loadFiles(userInitiated = true)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (vm.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = AppColors.Primary,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Refresh",
                            tint = AppColors.Primary,
                        )
                    }
                }
            }
            if (vm.storageFull) {
                Box(Modifier.padding(horizontal = 20.dp)) { StorageBanner(onGoToFiles = null) }
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                vm.filesLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Loader() }
                }

                vm.files.isEmpty() -> {
                    EmptyState(onUpload = { vm.selectTab(Tab.Upload) })
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(vm.files, key = { it.id }) { file ->
                            FileCard(
                                file = file,
                                onUnlock = { vm.askPassword(PromptKind.Unlock, file) },
                                onDelete = { vm.askPassword(PromptKind.Delete, file) },
                                onDownload = { onDownload(file.downloadUrl, file.name) },
                                onCopyLink = { onCopyLink(file) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onUpload: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconTile(icon = Icons.Outlined.Folder, size = 76.dp, shape = CircleShape)
        Text(
            text = "No files yet",
            color = AppColors.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            text = "Files you upload will show up here.",
            color = AppColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 24.dp),
        )
        PillButton(text = "Upload files", icon = Icons.Outlined.UploadFile, onClick = onUpload)
    }
}

@Composable
private fun FileCard(
    file: SharedFile,
    onUnlock: () -> Unit,
    onDelete: () -> Unit,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
) {
    val expires = remember(file.createdAt) { Format.expiresIn(file.createdAt) }
    val visual = remember(file.name, file.type) { fileVisualFor(file.name, file.type) }
    val typeLabel = remember(file.name, file.type) { friendlyFileType(file.name, file.type) }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconTile(
                    icon = visual.icon,
                    tint = visual.tint,
                    background = visual.background,
                    size = 48.dp,
                )
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                ) {
                    Text(
                        text = file.name,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = AppColors.TextPrimary,
                    )
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (file.isProtected) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = "Password protected",
                                tint = AppColors.TextSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = "$typeLabel · ${file.size}",
                            fontSize = 13.sp,
                            color = AppColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (expires != null) {
                        val expired = expires == "Expired"
                        Chip(
                            text = if (expired) "Expired" else "Expires in $expires",
                            icon = Icons.Outlined.Schedule,
                            tint = if (expired) AppColors.DangerText else AppColors.TextSecondary,
                            background = if (expired) AppColors.DangerSoft else AppColors.Background,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (file.isProtected) {
                    PillButton(
                        text = "Unlock",
                        icon = Icons.Outlined.LockOpen,
                        onClick = onUnlock,
                        modifier = Modifier.weight(1f),
                    )
                    CircleIconButton(Icons.Outlined.ContentCopy, "Copy link", onCopyLink)
                    CircleIconButton(
                        icon = Icons.Outlined.Delete,
                        contentDescription = "Delete this file",
                        onClick = onDelete,
                        tint = AppColors.DangerText,
                        background = AppColors.DangerSoft,
                    )
                } else {
                    PillButton(
                        text = "Download",
                        icon = Icons.Outlined.Download,
                        onClick = onDownload,
                        modifier = Modifier.weight(1f),
                    )
                    CircleIconButton(Icons.Outlined.ContentCopy, "Copy link", onCopyLink)
                }
            }
        }
    }
}

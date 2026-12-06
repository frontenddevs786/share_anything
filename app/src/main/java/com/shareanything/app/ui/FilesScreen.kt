package com.shareanything.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shareanything.app.MainViewModel
import com.shareanything.app.PromptKind
import com.shareanything.app.data.SharedFile
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.util.Format

/** "All Files" tab - the website's /files page (src/app/files/page.js). */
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
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Total Files: ${vm.files.size}",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Surface(
                    onClick = { if (!vm.refreshing) vm.loadFiles(userInitiated = true) },
                    shape = RoundedCornerShape(3.dp),
                    color = Color.White,
                ) {
                    Text(
                        text = if (vm.refreshing) "Refreshing..." else "Refresh",
                        fontSize = 16.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                    )
                }
            }
            if (vm.storageFull) {
                Box(Modifier.padding(horizontal = 16.dp)) { StorageBanner(onGoToFiles = null) }
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                vm.filesLoading -> {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) { Loader() }
                }

                vm.files.isEmpty() -> {
                    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.TopCenter) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = Color.White,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                        ) {
                            Text(
                                text = "No File (s) to Show",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(30.dp),
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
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
private fun FileCard(
    file: SharedFile,
    onUnlock: () -> Unit,
    onDelete: () -> Unit,
    onDownload: () -> Unit,
    onCopyLink: () -> Unit,
) {
    val expires = remember(file.createdAt) { Format.expiresIn(file.createdAt) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
            Column(
                modifier = Modifier
                    .heightIn(min = 160.dp)
                    .padding(start = 15.dp, end = 15.dp, top = 10.dp, bottom = 10.dp),
            ) {
                Text(
                    text = file.name,
                    fontSize = 19.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = Color.Black,
                    modifier = Modifier
                        .padding(end = 72.dp, bottom = 5.dp)
                        .heightIn(min = 55.dp),
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Type: ") }
                        append(file.type)
                    },
                    fontSize = 15.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Size: ") }
                        append(file.size)
                    },
                    fontSize = 15.sp,
                    color = Color.Black,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (file.isProtected) {
                        PillButton(
                            text = "Enter Password",
                            icon = Icons.Outlined.Lock,
                            onClick = onUnlock,
                            modifier = Modifier.weight(1f),
                        )
                        CircleIconButton(Icons.Outlined.ContentCopy, "Copy to clipboard", onCopyLink)
                        CircleIconButton(Icons.Outlined.Delete, "Delete this file", onDelete)
                    } else {
                        PillButton(
                            text = "Download",
                            onClick = onDownload,
                            modifier = Modifier.weight(1f),
                        )
                        CircleIconButton(Icons.Outlined.ContentCopy, "Copy to clipboard", onCopyLink)
                    }
                }
            }

            // "Expire In" ribbon in the top-right corner (RemainingDaysTimer.js)
            if (expires != null) {
                Surface(
                    color = AppColors.Primary,
                    shape = RoundedCornerShape(bottomStart = 10.dp),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text("EXPIRE IN", color = Color.White, fontSize = 10.sp)
                        Text(
                            text = expires.uppercase(),
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shareanything.app.MainViewModel
import com.shareanything.app.ToastType
import com.shareanything.app.data.SharedFile
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.util.Format

private enum class AdminFilter(val label: String) {
    All("All"),
    Protected("Password"),
    Public("Public"),
}

/** "ADMIN" tab: every file (public and password protected), with delete for any of them. */
@Composable
fun AdminScreen(vm: MainViewModel) {
    if (!vm.adminUnlocked) {
        AdminLock(onSubmit = vm::unlockAdmin)
        return
    }

    val clipboard = LocalClipboardManager.current
    var filter by remember { mutableStateOf(AdminFilter.All) }

    val protectedCount = vm.files.count { it.isProtected }
    val publicCount = vm.files.size - protectedCount
    val visible = when (filter) {
        AdminFilter.All -> vm.files
        AdminFilter.Protected -> vm.files.filter { it.isProtected }
        AdminFilter.Public -> vm.files.filter { !it.isProtected }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Admin",
                        color = AppColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Manage every uploaded file",
                        color = AppColors.TextSecondary,
                        fontSize = 14.sp,
                    )
                }
                Row {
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
                            Icon(Icons.Outlined.Refresh, "Refresh", tint = AppColors.Primary)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClickLabel = "Lock admin", onClick = vm::lockAdmin),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Lock, "Lock admin", tint = AppColors.Primary)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCell("Total", vm.files.size, Modifier.weight(1f))
                StatCell("Password", protectedCount, Modifier.weight(1f))
                StatCell("Public", publicCount, Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AdminFilter.values().forEach { f ->
                    FilterPill(f.label, selected = filter == f, onClick = { filter = f })
                }
            }
        }

        if (vm.filesLoading) {
            item {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) { Loader() }
            }
        } else if (visible.isEmpty()) {
            item {
                Text(
                    text = "No files in this category.",
                    color = AppColors.TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                )
            }
        } else {
            items(visible, key = { it.id }) { file ->
                AdminFileCard(
                    file = file,
                    deleting = vm.adminDeletingId == file.id,
                    onDelete = { vm.askAdminDelete(file) },
                    onCopyPassword = {
                        clipboard.setText(AnnotatedString(file.password))
                        vm.showToast(ToastType.Info, "Password copied to clipboard.")
                    },
                )
            }
        }
    }
}

@Composable
private fun AdminLock(onSubmit: (String) -> Unit) {
    var code by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconTile(icon = Icons.Outlined.AdminPanelSettings, size = 76.dp, shape = CircleShape)
        Text(
            text = "Admin access",
            color = AppColors.TextPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 20.dp),
        )
        Text(
            text = "Enter the admin passcode to manage all files.",
            color = AppColors.TextSecondary,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp, bottom = 24.dp),
        )
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            placeholder = { Text("Admin passcode") },
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AppColors.Primary,
                unfocusedBorderColor = AppColors.SurfaceBorder,
                cursorColor = AppColors.Primary,
                focusedContainerColor = androidx.compose.ui.graphics.Color.White,
                unfocusedContainerColor = androidx.compose.ui.graphics.Color.White,
            ),
            trailingIcon = {
                Icon(
                    imageVector = if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = if (show) "Hide passcode" else "Show passcode",
                    tint = AppColors.TextSecondary,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { show = !show }
                        .padding(7.dp),
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        )
        PillButton(
            text = "Unlock",
            icon = Icons.Outlined.LockOpen,
            onClick = { onSubmit(code); code = "" },
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(top = 16.dp),
        )
    }
}

@Composable
private fun StatCell(label: String, value: Int, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value.toString(),
                color = AppColors.TextPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(label, color = AppColors.TextSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = if (selected) androidx.compose.ui.graphics.Color.White else AppColors.TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AppColors.Primary else androidx.compose.ui.graphics.Color.White)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun AdminFileCard(
    file: SharedFile,
    deleting: Boolean,
    onDelete: () -> Unit,
    onCopyPassword: () -> Unit,
) {
    val expires = remember(file.createdAt) { Format.expiresIn(file.createdAt) }
    val visual = remember(file.name, file.type) { fileVisualFor(file.name, file.type) }
    val typeLabel = remember(file.name, file.type) { friendlyFileType(file.name, file.type) }
    var showPassword by remember(file.id) { mutableStateOf(false) }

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
                    Text(
                        text = "$typeLabel · ${file.size}",
                        fontSize = 13.sp,
                        color = AppColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (file.isProtected) {
                            Chip(
                                text = "Password protected",
                                icon = Icons.Outlined.Lock,
                                tint = AppColors.Primary,
                                background = AppColors.PrimarySoft,
                            )
                        } else {
                            Chip(
                                text = "Public",
                                icon = Icons.Outlined.Public,
                                tint = AppColors.SuccessText,
                                background = AppColors.SuccessSoft,
                            )
                        }
                        if (expires != null) {
                            val expired = expires == "Expired"
                            Chip(
                                text = if (expired) "Expired" else "Expires in $expires",
                                icon = Icons.Outlined.Schedule,
                                tint = if (expired) AppColors.DangerText else AppColors.TextSecondary,
                                background = if (expired) AppColors.DangerSoft else AppColors.Background,
                            )
                        }
                    }
                }
            }

            if (file.isProtected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppColors.Background)
                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showPassword) file.password else "••••••••••",
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { showPassword = !showPassword }
                            .padding(10.dp),
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy password",
                        tint = AppColors.TextSecondary,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onCopyPassword)
                            .padding(10.dp),
                    )
                }
            }

            PillButton(
                text = if (deleting) "Deleting…" else "Delete file",
                icon = Icons.Outlined.Delete,
                onClick = onDelete,
                enabled = !deleting,
                containerColor = AppColors.DangerText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
            )
        }
    }
}

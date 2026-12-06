package com.shareanything.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
        AdminLock(vm)
        return
    }

    val context = LocalContext.current
    var filter by remember { mutableStateOf(AdminFilter.All) }
    var showSettings by remember { mutableStateOf(false) }
    var showChangePasscode by remember { mutableStateOf(false) }

    val protectedCount = vm.adminFiles.count { it.isProtected }
    val publicCount = vm.adminFiles.size - protectedCount
    val visible = when (filter) {
        AdminFilter.All -> vm.adminFiles
        AdminFilter.Protected -> vm.adminFiles.filter { it.isProtected }
        AdminFilter.Public -> vm.adminFiles.filter { !it.isProtected }
    }
    val selection = vm.adminSelection
    val selectedFiles = vm.adminFiles.filter { it.id in selection }
    val allVisibleSelected = visible.isNotEmpty() && visible.all { it.id in selection }
    val bulk = vm.adminBulkProgress
    val downloads = vm.adminDownloadProgress
    val anyBusy = bulk != null || downloads != null
    val deleteAllLabel = when (filter) {
        AdminFilter.All -> "All files"
        AdminFilter.Protected -> "All password-protected files"
        AdminFilter.Public -> "All public files"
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
                    HeaderIcon(onClick = { if (!vm.adminRefreshing) vm.loadAdminFiles(userInitiated = true) }, label = "Refresh") {
                        if (vm.adminRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = AppColors.Primary,
                            )
                        } else {
                            Icon(Icons.Outlined.Refresh, "Refresh", tint = AppColors.Primary)
                        }
                    }
                    HeaderIcon(onClick = { showSettings = true }, label = "Admin settings") {
                        Icon(Icons.Outlined.Settings, "Admin settings", tint = AppColors.Primary)
                    }
                    HeaderIcon(onClick = vm::lockAdmin, label = "Lock admin") {
                        Icon(Icons.Outlined.Lock, "Lock admin", tint = AppColors.Primary)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCell("Total", vm.adminFiles.size, Modifier.weight(1f))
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

        if (!vm.adminLoading && vm.adminFiles.isNotEmpty()) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (bulk != null || downloads != null) {
                            val (done, total) = bulk ?: downloads!!
                            Text(
                                text = if (bulk != null) "Deleting $done of $total…" else "Starting downloads $done of $total…",
                                color = AppColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            LinearProgressIndicator(
                                progress = { if (total == 0) 0f else done.toFloat() / total },
                                color = AppColors.Primary,
                                trackColor = AppColors.PrimarySoft,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        } else if (vm.adminSelecting) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${selectedFiles.size} selected",
                                    color = AppColors.TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Row {
                                    Text(
                                        text = if (allVisibleSelected) "Clear" else "Select all",
                                        color = AppColors.Primary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button) {
                                                if (allVisibleSelected) vm.selectAdminFiles(emptyList())
                                                else vm.selectAdminFiles(visible.map { it.id })
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                    Text(
                                        text = "Cancel",
                                        color = AppColors.TextSecondary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable(role = Role.Button, onClick = vm::stopAdminSelect)
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PillButton(
                                    text = "Download (${selectedFiles.size})",
                                    icon = Icons.Outlined.Download,
                                    enabled = selectedFiles.isNotEmpty(),
                                    onClick = { vm.askAdminBulkDownload(selectedFiles, "The selected files") },
                                    modifier = Modifier.weight(1f),
                                )
                                PillButton(
                                    text = "Delete (${selectedFiles.size})",
                                    icon = Icons.Outlined.Delete,
                                    containerColor = AppColors.DangerText,
                                    enabled = selectedFiles.isNotEmpty(),
                                    onClick = { vm.askAdminBulkDelete(selectedFiles, "The selected files") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryButton(
                                    text = "Select",
                                    icon = Icons.Outlined.CheckCircle,
                                    onClick = vm::startAdminSelect,
                                    modifier = Modifier.weight(1f),
                                )
                                SecondaryButton(
                                    text = "Download all",
                                    icon = Icons.Outlined.Download,
                                    enabled = visible.isNotEmpty(),
                                    onClick = { vm.askAdminBulkDownload(visible, deleteAllLabel) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            SecondaryButton(
                                text = "Delete all",
                                icon = Icons.Outlined.DeleteSweep,
                                contentColor = AppColors.DangerText,
                                borderColor = AppColors.DangerSoft,
                                enabled = visible.isNotEmpty(),
                                onClick = { vm.askAdminBulkDelete(visible, deleteAllLabel) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }

        if (vm.adminLoading) {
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
                    downloading = vm.adminDownloadingId == file.id,
                    busy = anyBusy,
                    selecting = vm.adminSelecting,
                    selected = file.id in selection,
                    onToggle = { vm.toggleAdminSelected(file.id) },
                    onDelete = { vm.askAdminDelete(file) },
                    onDownload = { vm.adminDownload(file) },
                )
            }
        }
    }

    if (showSettings) {
        val biometricAvailable = remember { Biometrics.isAvailable(context) }
        AdminSettingsDialog(
            biometricAvailable = biometricAvailable,
            biometricEnabled = vm.adminBiometricEnabled,
            onChangePasscode = {
                showSettings = false
                showChangePasscode = true
            },
            onToggleBiometric = { enable ->
                if (!enable) {
                    vm.setAdminBiometric(false)
                } else {
                    val activity = context.findFragmentActivity()
                    if (activity != null) {
                        Biometrics.prompt(
                            activity = activity,
                            title = "Enable fingerprint unlock",
                            subtitle = "Confirm your fingerprint to turn this on",
                            onSuccess = { vm.setAdminBiometric(true) },
                        )
                    }
                }
            },
            onDismiss = { showSettings = false },
        )
    }
    if (showChangePasscode) {
        ChangePasscodeDialog(
            onSubmit = vm::changeAdminPasscode,
            onDismiss = { showChangePasscode = false },
        )
    }
}

@Composable
private fun HeaderIcon(onClick: () -> Unit, label: String, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// ------------------------------------------------------------------ lock

@Composable
private fun AdminLock(vm: MainViewModel) {
    val context = LocalContext.current
    val canUseBiometric = remember { Biometrics.isAvailable(context) }
    val useFingerprint = vm.adminBiometricEnabled && canUseBiometric
    var code by remember { mutableStateOf("") }

    val promptFingerprint: () -> Unit = {
        context.findFragmentActivity()?.let { activity ->
            Biometrics.prompt(
                activity = activity,
                title = "Unlock admin",
                subtitle = "Confirm your fingerprint to continue",
                onSuccess = vm::unlockAdminWithBiometric,
            )
        }
    }
    val submit: () -> Unit = {
        vm.unlockAdmin(code)
        code = ""
    }

    // offer the fingerprint straight away when it is turned on
    LaunchedEffect(useFingerprint) {
        if (useFingerprint) promptFingerprint()
    }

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
        SecretField(
            value = code,
            onChange = { code = it },
            placeholder = "Admin passcode",
            onDone = submit,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
        )
        PillButton(
            text = "Unlock",
            icon = Icons.Outlined.LockOpen,
            onClick = submit,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(top = 16.dp),
        )
        if (useFingerprint) {
            SecondaryButton(
                text = "Use fingerprint",
                icon = Icons.Outlined.Fingerprint,
                onClick = promptFingerprint,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(top = 12.dp),
            )
        }
    }
}

/** Password-style outlined field with a show / hide toggle. */
@Composable
private fun SecretField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onDone: (() -> Unit)? = null,
) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        placeholder = { Text(placeholder) },
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = if (onDone != null) ImeAction.Done else ImeAction.Next,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AppColors.Primary,
            unfocusedBorderColor = AppColors.SurfaceBorder,
            cursorColor = AppColors.Primary,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
        ),
        trailingIcon = {
            Icon(
                imageVector = if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (show) "Hide" else "Show",
                tint = AppColors.TextSecondary,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { show = !show }
                    .padding(7.dp),
            )
        },
        modifier = modifier,
    )
}

// -------------------------------------------------------------- settings

@Composable
private fun AdminSettingsDialog(
    biometricAvailable: Boolean,
    biometricEnabled: Boolean,
    onChangePasscode: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
                Text(
                    text = "Admin settings",
                    color = AppColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(16.dp))
                SettingsRow(
                    icon = Icons.Outlined.VpnKey,
                    title = "Change passcode",
                    subtitle = "Set a new admin passcode",
                    onClick = onChangePasscode,
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = AppColors.TextSecondary)
                }
                if (biometricAvailable) {
                    SettingsRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "Unlock with fingerprint",
                        subtitle = "Skip typing the passcode on this phone",
                        onClick = { onToggleBiometric(!biometricEnabled) },
                    ) {
                        Switch(
                            checked = biometricEnabled,
                            onCheckedChange = null,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = AppColors.Primary,
                                checkedThumbColor = Color.White,
                            ),
                        )
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 8.dp),
                ) { Text("Done", color = AppColors.Primary, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon = icon, size = 42.dp)
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Text(title, color = AppColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = AppColors.TextSecondary, fontSize = 13.sp, lineHeight = 17.sp)
        }
        trailing()
    }
}

@Composable
private fun ChangePasscodeDialog(
    onSubmit: (current: String, new: String, confirm: String) -> String?,
    onDismiss: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val save: () -> Unit = {
        val problem = onSubmit(current, newCode, confirm)
        if (problem == null) onDismiss() else error = problem
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Change admin passcode",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppColors.TextPrimary,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecretField(current, { current = it; error = null }, "Current passcode", Modifier.fillMaxWidth())
                SecretField(newCode, { newCode = it; error = null }, "New passcode", Modifier.fillMaxWidth())
                SecretField(
                    value = confirm,
                    onChange = { confirm = it; error = null },
                    placeholder = "Confirm new passcode",
                    modifier = Modifier.fillMaxWidth(),
                    onDone = save,
                )
                error?.let {
                    Text(it, color = AppColors.DangerText, fontSize = 13.sp, lineHeight = 18.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = save) {
                Text("Save", color = AppColors.Primary, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = AppColors.TextSecondary) }
        },
    )
}

// ------------------------------------------------------------------ list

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
        color = if (selected) Color.White else AppColors.TextSecondary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) AppColors.Primary else Color.White)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun AdminFileCard(
    file: SharedFile,
    deleting: Boolean,
    downloading: Boolean,
    busy: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onDownload: () -> Unit,
) {
    val expires = remember(file.createdAt) { Format.expiresIn(file.createdAt) }
    val visual = remember(file.name, file.type) { fileVisualFor(file.name, file.type) }
    val typeLabel = remember(file.name, file.type) { friendlyFileType(file.name, file.type) }
    val shape = RoundedCornerShape(20.dp)

    AppCard(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(
                if (selecting) Modifier.clickable(role = Role.Checkbox, onClick = onToggle) else Modifier
            ),
        shape = shape,
        borderColor = if (selecting && selected) AppColors.Primary else AppColors.SurfaceBorder,
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                if (selecting) {
                    Checkbox(
                        checked = selected,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = AppColors.Primary),
                        modifier = Modifier
                            .padding(end = 10.dp, top = 12.dp)
                            .size(24.dp),
                    )
                }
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

            if (!selecting) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PillButton(
                        text = if (downloading) "Preparing…" else "Download/View File",
                        icon = Icons.Outlined.Download,
                        onClick = onDownload,
                        enabled = !downloading && !deleting && !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton(
                        text = if (deleting) "Deleting…" else "Delete File",
                        icon = Icons.Outlined.Delete,
                        onClick = onDelete,
                        enabled = !downloading && !deleting && !busy,
                        containerColor = AppColors.DangerText,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

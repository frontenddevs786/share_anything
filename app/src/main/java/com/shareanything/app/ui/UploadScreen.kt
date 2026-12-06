package com.shareanything.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoDelete
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shareanything.app.MainViewModel
import com.shareanything.app.Tab
import com.shareanything.app.UploadPhase
import com.shareanything.app.ui.theme.AppColors
import com.shareanything.app.ui.theme.Srisakdi
import com.shareanything.app.ui.theme.WorkSans
import com.shareanything.app.util.Format
import com.shareanything.app.util.PickedFile

/** "Upload" tab - the website's home page (src/app/page.js). */
@Composable
fun UploadScreen(vm: MainViewModel) {
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.onFilesPicked(uris)
    }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        vm.onFolderPicked(uri)
    }
    val selectFiles: () -> Unit = { if (!vm.storageFull) pickFiles.launch(arrayOf("*/*")) }
    val selectFolder: () -> Unit = { if (!vm.storageFull) pickFolder.launch(null) }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (vm.storageFull) {
                StorageBanner(onGoToFiles = { vm.selectTab(Tab.Files) })
            }
            when {
                vm.isBusy -> UploadProgressBox(vm)
                vm.picked.isNotEmpty() -> PickedFilesBox(vm, selectFiles, selectFolder)
                else -> Hero(selectFiles, selectFolder, enabled = !vm.storageFull)
            }
            Spacer(Modifier.height(24.dp))
        }

        if (vm.isBusy) {
            // thin progress bar across the top
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth((vm.progress / 100f).coerceIn(0f, 1f))
                    .height(3.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(AppColors.Primary)
            )
        }
    }
}

@Composable
fun StorageBanner(onGoToFiles: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AppColors.BannerBg,
        border = BorderStroke(1.dp, AppColors.BannerBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(Format.STORAGE_FULL_MESSAGE, color = AppColors.BannerText, fontSize = 14.sp)
            if (onGoToFiles != null) {
                Text(
                    text = "Go to My Files",
                    color = AppColors.BannerText,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .clickable(role = Role.Button, onClick = onGoToFiles),
                )
            }
        }
    }
}

// ------------------------------------------------------------------ hero

@Composable
private fun Hero(onSelectFiles: () -> Unit, onSelectFolder: () -> Unit, enabled: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .alpha(if (enabled) 1f else 0.6f),
    ) {
        AppCard(modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            ) {
                IconTile(
                    icon = Icons.Outlined.CloudUpload,
                    size = 76.dp,
                    shape = CircleShape,
                )
                Text(
                    text = "Transfer and have your files travel for free",
                    color = AppColors.TextPrimary,
                    fontSize = 22.sp,
                    lineHeight = 29.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 22.dp),
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = Srisakdi,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.Primary,
                                letterSpacing = 1.sp,
                            )
                        ) { append("shareanything") }
                        append(" is a simple and free way to securely share your files and folders.")
                    },
                    color = AppColors.TextSecondary,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
                PillButton(
                    text = "Select files",
                    icon = Icons.Outlined.UploadFile,
                    onClick = onSelectFiles,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp),
                )
                SecondaryButton(
                    text = "Select folder",
                    icon = Icons.Outlined.CreateNewFolder,
                    onClick = onSelectFolder,
                    enabled = enabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            Feature(Icons.Outlined.Lock, "Password\nprotected")
            Feature(Icons.Outlined.AutoDelete, "Auto-delete\nafter 7 days")
            Feature(Icons.Outlined.Bolt, "Free &\nfast")
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconTile(icon = icon, size = 40.dp, shape = CircleShape, background = Color.White,
            modifier = Modifier.border(1.dp, AppColors.SurfaceBorder, CircleShape))
        Text(
            text = label,
            color = AppColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

// ------------------------------------------------------------ picked files

@Composable
private fun PickedFilesBox(vm: MainViewModel, onSelectFiles: () -> Unit, onSelectFolder: () -> Unit) {
    AppCard(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .widthIn(max = 460.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            // "3 files · 12.40 MB" + clear all
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Selected files",
                        color = AppColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${vm.picked.size} ${if (vm.picked.size == 1) "file" else "files"} · " +
                            Format.fileSizeConverter(vm.totalPickedSize),
                        color = AppColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text(
                    text = "Clear all",
                    color = AppColors.DangerText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = vm::clearPicked)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(vm.picked, key = { it.id }) { file ->
                    PickedRow(file, onRemove = { vm.removePicked(file.id) })
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SecondaryButton(
                    text = "Add files",
                    icon = Icons.Outlined.UploadFile,
                    onClick = onSelectFiles,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    text = "Add folder",
                    icon = Icons.Outlined.CreateNewFolder,
                    onClick = onSelectFolder,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(
                color = AppColors.SurfaceBorder,
                modifier = Modifier.padding(vertical = 20.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Password (optional)",
                    color = AppColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = vm::generatePassword)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Icons.Outlined.Shuffle,
                        contentDescription = null,
                        tint = AppColors.Primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Generate",
                        color = AppColors.Primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            PasswordField(
                value = vm.password,
                show = vm.showPassword,
                onChange = vm::onPasswordChange,
                onToggleShow = vm::toggleShowPassword,
                modifier = Modifier.padding(top = 10.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppColors.WarnSoft)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = AppColors.OrangeRed,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Without a password, your file(s) will be public. Use a strong password to keep them private.",
                    color = AppColors.BannerText,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }

            PillButton(
                text = "Upload",
                icon = Icons.Outlined.CloudUpload,
                onClick = vm::startUpload,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
            )
        }
    }
}

@Composable
private fun PickedRow(file: PickedFile, onRemove: () -> Unit) {
    val (base, ext) = Format.splitName(file.name)
    val visual = fileVisualFor(file.name, file.mimeType)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppColors.Background)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(
            icon = visual.icon,
            tint = visual.tint,
            background = visual.background,
            size = 38.dp,
            shape = RoundedCornerShape(10.dp),
        )
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
        ) {
            Row {
                Text(
                    text = base,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = AppColors.TextPrimary,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = ext,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    color = AppColors.TextPrimary,
                )
            }
            Text(
                text = Format.fileSizeConverter(file.size),
                fontSize = 12.sp,
                color = AppColors.TextSecondary,
            )
        }
        Icon(
            Icons.Outlined.Close,
            contentDescription = "Remove ${file.name}",
            tint = AppColors.TextSecondary,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove)
                .padding(5.dp),
        )
    }
}

@Composable
private fun PasswordField(
    value: String,
    show: Boolean,
    onChange: (String) -> Unit,
    onToggleShow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percent = Format.passwordBarPercent(value)
    val (barColor, label) = when (percent) {
        25 -> AppColors.Strength25 to "Weak"
        50 -> AppColors.Strength50 to "Fair"
        75 -> AppColors.Strength75 to "Good"
        else -> AppColors.Strength100 to "Strong"
    }
    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(BorderStroke(1.dp, AppColors.SurfaceBorder), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(fontFamily = WorkSans, fontSize = 15.sp, color = AppColors.TextPrimary),
                cursorBrush = SolidColor(AppColors.Primary),
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 52.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            Text("Enter a password", color = Color(0xFF9CA3AF), fontSize = 15.sp)
                        }
                        inner()
                    }
                },
            )
            Icon(
                imageVector = if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                contentDescription = if (show) "Hide Password" else "Show Password",
                tint = AppColors.TextSecondary,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onToggleShow)
                    .padding(5.dp),
            )
        }
        if (percent > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(AppColors.StrengthTrack)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(percent / 100f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(barColor)
                    )
                }
                Text(label, fontSize = 12.sp, color = AppColors.TextSecondary)
            }
        }
    }
}

// ---------------------------------------------------------- upload progress

@Composable
private fun UploadProgressBox(vm: MainViewModel) {
    AppCard(
        modifier = Modifier
            .padding(top = 28.dp)
            .fillMaxWidth()
            .widthIn(max = 460.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (vm.phase == UploadPhase.Compressing) "Compressing…" else "Uploading…",
                color = AppColors.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (vm.phase == UploadPhase.Compressing) {
                    "Preparing your files"
                } else {
                    "Please keep the app open"
                },
                color = AppColors.TextSecondary,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
            )
            CircularPercent(progress = vm.progress, modifier = Modifier.size(170.dp))
            if (vm.phase == UploadPhase.Uploading) {
                Spacer(Modifier.height(28.dp))
                SecondaryButton(
                    text = "Cancel upload",
                    onClick = vm::cancelUpload,
                    contentColor = AppColors.DangerText,
                    borderColor = AppColors.DangerSoft,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

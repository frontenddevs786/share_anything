package com.shareanything.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
import androidx.compose.ui.unit.IntOffset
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

/** "Upload Files" tab - the website's home page (src/app/page.js). */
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
                .padding(horizontal = 16.dp),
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
            // `.current_progress` - thin green bar across the top.
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth((vm.progress / 100f).coerceIn(0f, 1f))
                    .height(5.dp)
                    .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                    .background(AppColors.ProgressGreen)
            )
        }
    }
}

@Composable
fun StorageBanner(onGoToFiles: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = AppColors.BannerBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.BannerBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(Format.STORAGE_FULL_MESSAGE, color = AppColors.BannerText, fontSize = 14.sp)
            if (onGoToFiles != null) {
                Text(
                    text = "Go to All Files",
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
    val textShadow = TextStyle(shadow = Shadow(Color(0xCC000000), Offset(1f, 1f), 8f))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.6f),
    ) {
        Text(
            text = "Transfer and have your files travel for free",
            color = Color.White,
            fontSize = 24.sp,
            lineHeight = 31.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            style = textShadow,
            modifier = Modifier.padding(top = 15.dp, bottom = 10.dp),
        )
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = Srisakdi,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                    )
                ) { append("shareanything") }
                append(" is a simple and free way to securely share your files and folders.")
            },
            color = Color.White,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
            style = textShadow,
        )
        StartButton(onClick = onSelectFiles, enabled = enabled)
        ChooserTooltip(onSelectFiles, onSelectFolder, enabled)
    }
}

@Composable
private fun StartButton(onClick: () -> Unit, enabled: Boolean) {
    val transition = rememberInfiniteTransition(label = "start")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 720f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "rotation",
    )
    val ripple by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearOutSlowInEasing)),
        label = "ripple",
    )
    val rotatorColors = listOf(
        Color(0xFFEA8B2E), Color(0xFFEB3F1F), Color(0xFFF3611E), Color(0xFFF66E1F), Color(0xFFEA8B2E),
    )

    Box(
        modifier = Modifier
            .padding(top = 18.dp)
            .size(300.dp),
        contentAlignment = Alignment.Center,
    ) {
        // uploader_ripple: expanding translucent rings around the button
        Canvas(Modifier.fillMaxSize()) {
            val base = 115.dp.toPx()
            listOf(0f, 0.33f, 0.66f).forEach { phase ->
                val t = (ripple + phase) % 1f
                drawCircle(
                    color = Color.White.copy(alpha = 0.28f * (1f - t)),
                    radius = base + t * 35.dp.toPx(),
                    style = Stroke(2.dp.toPx()),
                )
            }
        }
        Box(
            modifier = Modifier
                .size(230.dp)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // uploader_line_rotator: rotating orange ring
            Canvas(Modifier.fillMaxSize()) {
                val strokeWidth = 13.dp.toPx()
                rotate(rotation) {
                    drawCircle(
                        brush = Brush.sweepGradient(rotatorColors),
                        radius = size.minDimension / 2f - strokeWidth / 2f,
                        style = Stroke(strokeWidth),
                    )
                }
            }
            Text(
                text = "Start",
                color = AppColors.Orange,
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ChooserTooltip(onSelectFiles: () -> Unit, onSelectFolder: () -> Unit, enabled: Boolean) {
    val transition = rememberInfiniteTransition(label = "tooltip")
    val levitation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "levitation",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.offset { IntOffset(0, levitation.dp.roundToPx()) },
    ) {
        // little arrow pointing at the Start button
        Box(
            Modifier
                .size(width = 30.dp, height = 14.dp)
                .drawBehind {
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        lineTo(size.width / 2f, 0f)
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(path, Color.White)
                }
        )
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier.width(230.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 10.dp),
            ) {
                Text(
                    text = "Tap to choose your files",
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    letterSpacing = 0.5.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    HorizontalDivider(color = Color(0x549D9D9D))
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("OR", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 5.dp),
                ) {
                    ChooserIcon(Icons.Outlined.UploadFile, "Files", onSelectFiles, enabled, Modifier.weight(1f))
                    ChooserIcon(Icons.Outlined.CreateNewFolder, "Folder", onSelectFolder, enabled, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChooserIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Icon(
            icon,
            contentDescription = if (label == "Files") "Select files from your device" else "Select a folder from your device",
            tint = AppColors.Primary.copy(alpha = 0.8f),
            modifier = Modifier.size(26.dp),
        )
        Text(label, fontSize = 12.sp, color = Color(0xFF666666))
    }
}

// ------------------------------------------------------------ picked files

@Composable
private fun PickedFilesBox(vm: MainViewModel, onSelectFiles: () -> Unit, onSelectFolder: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .padding(top = 24.dp)
            .fillMaxWidth()
            .widthIn(max = 420.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AddSelector(Icons.Outlined.UploadFile, "Add more files", onSelectFiles, Modifier.weight(1f))
                AddSelector(Icons.Outlined.CreateNewFolder, "Add folders", onSelectFolder, Modifier.weight(1f))
            }

            // "3 files (12.40MB)" + trash all
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 15.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append("${vm.picked.size} ${if (vm.picked.size == 1) "file" else "files"}")
                        }
                        append(" (${Format.fileSizeConverter(vm.totalPickedSize)})")
                    },
                    fontSize = 15.sp,
                    color = Color.Black,
                )
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Remove all files",
                    tint = AppColors.Primary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(role = Role.Button, onClick = vm::clearPicked),
                )
            }

            HorizontalDivider(
                color = AppColors.Divider,
                modifier = Modifier.padding(top = 10.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .heightIn(max = 170.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(vm.picked, key = { it.id }) { file ->
                    PickedRow(file, onRemove = { vm.removePicked(file.id) })
                }
            }

            HorizontalDivider(
                color = AppColors.Divider,
                modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
            )

            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Note: ") }
                    append("If you don't set the password, file (s) will be public. Use stronger password instead.")
                },
                color = AppColors.OrangeRed,
                fontSize = 13.sp,
                textAlign = TextAlign.Justify,
            )

            PasswordField(
                value = vm.password,
                show = vm.showPassword,
                onChange = vm::onPasswordChange,
                onToggleShow = vm::toggleShowPassword,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = "GENERATE RANDOM PASSWORD",
                fontSize = 12.sp,
                color = Color.Black,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp, bottom = 10.dp)
                    .clickable(role = Role.Button, onClick = vm::generatePassword),
            )

            PillButton(
                text = "Upload file(s)",
                onClick = vm::startUpload,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AddSelector(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dash = Color(0x54454B85)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                drawRoundRect(
                    color = dash,
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    ),
                )
            }
            .padding(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = AppColors.Primary, modifier = Modifier.size(30.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
    }
}

@Composable
private fun PickedRow(file: PickedFile, onRemove: () -> Unit) {
    val (base, ext) = Format.splitName(file.name)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f)) {
            Text(
                text = base,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = Color.Black,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(text = ext, fontSize = 15.sp, maxLines = 1, softWrap = false, color = Color.Black)
        }
        Text(
            text = Format.fileSizeConverter(file.size),
            fontSize = 14.sp,
            color = Color.Black,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        Icon(
            Icons.Outlined.Close,
            contentDescription = "Remove ${file.name}",
            tint = AppColors.Remove,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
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
    val barColor = when (percent) {
        25 -> AppColors.Strength25
        50 -> AppColors.Strength50
        75 -> AppColors.Strength75
        else -> AppColors.Strength100
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .border(1.dp, AppColors.Border),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(fontFamily = WorkSans, fontSize = 15.sp, color = Color.Black),
            cursorBrush = SolidColor(AppColors.Primary),
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 44.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text("Enter Password ..", color = Color(0xFF9D9D9D), fontSize = 15.sp)
                    }
                    inner()
                }
            },
        )
        Icon(
            imageVector = if (show) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            contentDescription = if (show) "Hide Password" else "Show Password",
            tint = Color(0xFF555555),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 10.dp)
                .size(22.dp)
                .clickable(role = Role.Button, onClick = onToggleShow),
        )
        if (percent > 0) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(AppColors.StrengthTrack)
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(percent / 100f)
                    .height(2.dp)
                    .background(barColor)
            )
        }
    }
}

// ---------------------------------------------------------- upload progress

@Composable
private fun UploadProgressBox(vm: MainViewModel) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .padding(top = 40.dp)
            .fillMaxWidth()
            .widthIn(max = 420.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (vm.phase == UploadPhase.Compressing) {
                Text(
                    text = "Compressing...",
                    fontFamily = Srisakdi,
                    fontSize = 24.sp,
                    textAlign = TextAlign.Center,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 25.dp),
                )
            }
            CircularPercent(progress = vm.progress, modifier = Modifier.size(170.dp))
            if (vm.phase == UploadPhase.Uploading) {
                Spacer(Modifier.height(25.dp))
                PillButton(
                    text = "Cancel Upload",
                    onClick = vm::cancelUpload,
                    containerColor = AppColors.Danger,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

package com.shareanything.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.shareanything.app.R
import com.shareanything.app.ui.theme.Srisakdi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shareanything.app.ToastMessage
import com.shareanything.app.ToastType
import com.shareanything.app.ui.theme.AppColors
import kotlinx.coroutines.delay

/** White rounded card with a hairline border: the base surface used across the app. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    borderColor: Color = AppColors.SurfaceBorder,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        content = content,
    )
}

/** Solid primary button. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    containerColor: Color = AppColors.Primary,
    shape: Shape = RoundedCornerShape(14.dp),
    uppercase: Boolean = false,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (uppercase) text.uppercase() else text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** Outlined secondary button. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    contentColor: Color = AppColors.Primary,
    borderColor: Color = AppColors.SurfaceBorder,
    enabled: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** 48dp rounded tinted icon button used next to the card buttons (copy / delete). */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AppColors.Primary,
    background: Color = AppColors.PrimarySoft,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
    }
}

/** Soft tinted square holding an icon (file type, empty states, hero). */
@Composable
fun IconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    tint: Color = AppColors.Primary,
    background: Color = AppColors.PrimarySoft,
    shape: Shape = RoundedCornerShape(12.dp),
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Small rounded label (e.g. "Expires in 6 days"). */
@Composable
fun Chip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = AppColors.Primary,
    background: Color = AppColors.PrimarySoft,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        }
        Text(text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

/** Icon + accent colours for a file, based on its extension / mime type. */
data class FileVisual(val icon: ImageVector, val tint: Color, val background: Color)

fun fileVisualFor(name: String, mime: String?): FileVisual {
    val ext = name.substringAfterLast('.', "").lowercase()
    val type = mime.orEmpty().lowercase()
    return when {
        type.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "gif", "webp", "svg", "heic", "bmp") ->
            FileVisual(Icons.Outlined.Image, Color(0xFF0E9F6E), Color(0xFFE6F6EF))
        type.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") ->
            FileVisual(Icons.Outlined.Movie, Color(0xFF8B5CF6), Color(0xFFF1EBFE))
        type.startsWith("audio/") || ext in setOf("mp3", "wav", "m4a", "aac", "ogg", "flac") ->
            FileVisual(Icons.Outlined.AudioFile, Color(0xFFEC4899), Color(0xFFFDEAF4))
        type.contains("pdf") || ext == "pdf" ->
            FileVisual(Icons.Outlined.PictureAsPdf, Color(0xFFE5484D), Color(0xFFFDECEC))
        type.contains("zip") || type.contains("compressed") || ext in setOf("zip", "rar", "7z", "tar", "gz") ->
            FileVisual(Icons.Outlined.FolderZip, Color(0xFFF59E0B), Color(0xFFFFF4E0))
        type.startsWith("text/") || type.contains("word") || type.contains("sheet") ||
            type.contains("presentation") || ext in setOf("txt", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "csv", "md") ->
            FileVisual(Icons.Outlined.Description, Color(0xFF3B82F6), Color(0xFFE8F1FE))
        else -> FileVisual(Icons.Outlined.InsertDriveFile, AppColors.Primary, AppColors.PrimarySoft)
    }
}

/** "PDF", "ZIP", "PNG" ... short label for the file type. */
fun friendlyFileType(name: String, mime: String?): String {
    val ext = name.substringAfterLast('.', "")
    if (ext.isNotEmpty() && ext.length <= 5) return ext.uppercase()
    val sub = mime.orEmpty().substringAfter('/', "")
    return if (sub.isNotEmpty() && sub.length <= 12) sub.uppercase() else "FILE"
}

/** Spinner used while the files list is loading. */
@Composable
fun Loader(modifier: Modifier = Modifier, color: Color = AppColors.Primary) {
    CircularProgressIndicator(
        modifier = modifier.size(40.dp),
        color = color,
        strokeWidth = 4.dp,
        trackColor = AppColors.PrimarySoft,
    )
}

/** Circular percentage indicator: indigo arc on a soft track. */
@Composable
fun CircularPercent(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.075f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(
                color = AppColors.PrimarySoft,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke),
            )
            drawArc(
                color = AppColors.Primary,
                startAngle = -90f,
                sweepAngle = 360f * (progress / 100f).coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "${progress.toInt()}%",
            color = AppColors.TextPrimary,
            fontSize = 32.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Notification card shown above the footer tabs. */
@Composable
fun ToastHost(
    toast: ToastMessage?,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf<ToastMessage?>(null) }
    LaunchedEffect(toast) {
        if (toast != null) {
            shown = toast
            delay(4000)
            onDismiss(toast.id)
        }
    }
    AnimatedVisibility(
        visible = toast != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        shown?.let { message ->
            val (icon, tint) = when (message.type) {
                ToastType.Success -> Icons.Filled.CheckCircle to AppColors.ToastSuccess
                ToastType.Error -> Icons.Filled.Error to AppColors.ToastError
                ToastType.Warning -> Icons.Filled.Warning to AppColors.ToastWarning
                ToastType.Info -> Icons.Filled.Info to AppColors.ToastInfo
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AppColors.SurfaceBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDismiss(message.id) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                    Text(
                        text = message.text,
                        color = AppColors.TextPrimary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The official Share Anything logo (res/drawable-nodpi/logo.png). */
@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo),
        contentDescription = "Share Anything logo",
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size),
    )
}

/** Full-screen loading view: the logo gently zooms in and out above the app title. */
@Composable
fun SplashScreen() {
    val transition = rememberInfiniteTransition(label = "splash")
    val scale by transition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "logoScale",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            // swallow touches while the splash is visible
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(
                size = 112.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            )
            Spacer(Modifier.height(30.dp))
            Text(
                text = "shareanything",
                color = AppColors.TextPrimary,
                fontFamily = Srisakdi,
                fontWeight = FontWeight.SemiBold,
                fontSize = 32.sp,
                letterSpacing = 1.sp,
            )
        }
    }
}

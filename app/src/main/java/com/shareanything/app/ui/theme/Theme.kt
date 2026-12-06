package com.shareanything.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.shareanything.app.R

/** Colors taken from share_anything.module.css / share_anything_old.module.css. */
object AppColors {
    // ---- minimal light design system ----
    val Background = Color(0xFFF6F7FB)
    val SurfaceBorder = Color(0xFFE8EAF2)
    val TextPrimary = Color(0xFF111827)
    val TextSecondary = Color(0xFF6B7280)
    val PrimarySoft = Color(0xFFEEF0FB)
    val DangerSoft = Color(0xFFFDECEC)
    val DangerText = Color(0xFFD92D20)
    val WarnSoft = Color(0xFFFFF4E5)
    val SuccessSoft = Color(0xFFE8F6EC)
    val SuccessText = Color(0xFF1B8A3E)

    /** rgba(63, 81, 181, 1) - the website's primary indigo. */
    val Primary = Color(0xFF3F51B5)
    val Ink = Color(0xFF1F1F1F)
    val Orange = Color(0xFFF5681F)
    val OrangeRed = Color(0xFFF04812)
    val Danger = Color(0xFFFF0000)
    val Remove = Color(0xFFFF5656)
    val Divider = Color(0xFFDEDFF1)
    val Border = Color(0xFFDDDDDD)
    val ProgressGreen = Color(0xFF7DC483)
    val GradientTop = Color(0xFF3F50B3)
    val GradientBottom = Color(0x003EA1DB)

    // react-toastify colors
    val ToastSuccess = Color(0xFF07BC0C)
    val ToastError = Color(0xFFE74C3C)
    val ToastWarning = Color(0xFFF1C40F)
    val ToastInfo = Color(0xFF3498DB)

    // Storage-full banner
    val BannerBg = Color(0xFFFFF4E5)
    val BannerText = Color(0xFF7A4100)
    val BannerBorder = Color(0xFFFFCC80)

    // Password strength bar
    val StrengthTrack = Color(0xFFF1F1F1)
    val Strength25 = Color(0xFFF04812)
    val Strength50 = Color(0xFFF0BC12)
    val Strength75 = Color(0xFFC2EE00)
    val Strength100 = Color(0xFF12F024)
}

val WorkSans = FontFamily(
    Font(R.font.work_sans_regular, FontWeight.Normal),
    Font(R.font.work_sans_medium, FontWeight.Medium),
    Font(R.font.work_sans_semibold, FontWeight.SemiBold),
    Font(R.font.work_sans_bold, FontWeight.Bold),
)

/** Used for the "shareanything" wordmark, like the website. */
val Srisakdi = FontFamily(
    Font(R.font.srisakdi_regular, FontWeight.Normal),
    Font(R.font.srisakdi_bold, FontWeight.Bold),
    Font(R.font.srisakdi_bold, FontWeight.SemiBold),
)

private val base = Typography()
private val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = WorkSans),
    displayMedium = base.displayMedium.copy(fontFamily = WorkSans),
    displaySmall = base.displaySmall.copy(fontFamily = WorkSans),
    headlineLarge = base.headlineLarge.copy(fontFamily = WorkSans),
    headlineMedium = base.headlineMedium.copy(fontFamily = WorkSans),
    headlineSmall = base.headlineSmall.copy(fontFamily = WorkSans),
    titleLarge = base.titleLarge.copy(fontFamily = WorkSans),
    titleMedium = base.titleMedium.copy(fontFamily = WorkSans),
    titleSmall = base.titleSmall.copy(fontFamily = WorkSans),
    bodyLarge = base.bodyLarge.copy(fontFamily = WorkSans),
    bodyMedium = base.bodyMedium.copy(fontFamily = WorkSans),
    bodySmall = base.bodySmall.copy(fontFamily = WorkSans),
    labelLarge = base.labelLarge.copy(fontFamily = WorkSans),
    labelMedium = base.labelMedium.copy(fontFamily = WorkSans),
    labelSmall = base.labelSmall.copy(fontFamily = WorkSans),
)

@Composable
fun ShareAnythingTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = AppColors.Primary,
            onPrimary = Color.White,
            background = AppColors.Background,
            onBackground = AppColors.TextPrimary,
            surface = Color.White,
            onSurface = AppColors.TextPrimary,
            surfaceVariant = AppColors.PrimarySoft,
            outline = AppColors.SurfaceBorder,
        ),
        typography = AppTypography,
        content = content,
    )
}

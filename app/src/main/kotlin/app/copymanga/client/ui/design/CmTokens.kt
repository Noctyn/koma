package app.copymanga.client.ui.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CmRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
}

object CmSpace {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
}

val CmShapes = Shapes(
    extraSmall = RoundedCornerShape(CmRadius.xs),
    small = RoundedCornerShape(CmRadius.sm),
    medium = RoundedCornerShape(CmRadius.md),
    large = RoundedCornerShape(CmRadius.lg),
    extraLarge = RoundedCornerShape(CmRadius.xl),
)

val CmTypography = Typography().run {
    copy(
        displaySmall = displaySmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
        ),
        headlineMedium = headlineMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
        ),
        headlineSmall = headlineSmall.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = titleLarge.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.15).sp,
        ),
        titleMedium = titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
        ),
        titleSmall = titleSmall.copy(
            fontWeight = FontWeight.SemiBold,
        ),
        bodyLarge = bodyLarge.copy(
            lineHeight = 24.sp,
        ),
        bodyMedium = bodyMedium.copy(
            lineHeight = 22.sp,
        ),
        labelLarge = labelLarge.copy(
            fontWeight = FontWeight.SemiBold,
        ),
    )
}

object CmMotion {
    val press = spring<Float>(
        dampingRatio = 0.6f,
        stiffness = Spring.StiffnessMediumLow,
    )
    val indicator = spring<Dp>(
        dampingRatio = 0.75f,
        stiffness = 380f,
    )
    val bouncy = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

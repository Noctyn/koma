package app.copymanga.core.design

import android.animation.ValueAnimator
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object CmRadius {
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val sheet: Dp = 28.dp
    val xl: Dp = 32.dp
}

object CmSpace {
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val sm: Dp = 12.dp
    val md: Dp = 16.dp
    val lg: Dp = 20.dp
    val xl: Dp = 24.dp
    val xxl: Dp = 32.dp
}

object CmSize {
    val TouchTarget: Dp = 48.dp
    val IconVisualContainer: Dp = 38.dp
    val NavIcon: Dp = 22.dp
    val ActionIcon: Dp = 20.dp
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
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp),
        titleSmall = titleSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, lineHeight = 20.sp),
        bodyLarge = bodyLarge.copy(lineHeight = 24.sp),
        bodyMedium = bodyMedium.copy(lineHeight = 21.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
        labelMedium = labelMedium.copy(fontWeight = FontWeight.Normal, letterSpacing = 0.sp),
        labelSmall = labelSmall.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
    )
}

val CmNumericTextStyle: TextStyle
    get() = TextStyle(fontFeatureSettings = "tnum")

object CmMotion {
    const val DurationShortMs: Int = 150
    const val DurationMediumMs: Int = 240
    const val DurationLongMs: Int = 300

    val StandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    val press = spring<Float>(dampingRatio = 0.85f, stiffness = 520f)
    val indicator = spring<Dp>(dampingRatio = 0.84f, stiffness = 420f)
    val bouncy = spring<Float>(dampingRatio = 0.76f, stiffness = 420f)
    val iconPop = spring<Float>(dampingRatio = 0.62f, stiffness = 520f)
    val sheetSpec = spring<Float>(dampingRatio = 0.9f, stiffness = 420f)
}

data class CmMotionPolicy(
    val reduceMotion: Boolean,
    val pressScaleEnabled: Boolean,
    val autoplayEnabled: Boolean,
    val sharedElementEnabled: Boolean,
    val shimmerEnabled: Boolean,
)

fun resolveCmMotionPolicy(
    userReduceMotion: Boolean,
    systemDurationScale: Float,
): CmMotionPolicy {
    val reduced = userReduceMotion || systemDurationScale <= 0f
    return CmMotionPolicy(
        reduceMotion = reduced,
        pressScaleEnabled = !reduced,
        autoplayEnabled = !reduced,
        sharedElementEnabled = !reduced,
        shimmerEnabled = !reduced,
    )
}

val LocalCmReducedMotion = compositionLocalOf { false }

private fun readSystemAnimatorDurationScale(context: android.content.Context): Float = runCatching {
    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        ValueAnimator.getDurationScale()
    } else {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }
}.getOrDefault(1f)

@Composable
fun rememberSystemAnimationsEnabled(): State<Boolean> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(readSystemAnimatorDurationScale(context) > 0f) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                state.value = readSystemAnimatorDurationScale(context) > 0f
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
                false,
                observer,
            )
        }
        onDispose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }
    return state
}

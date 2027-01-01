package app.copymanga.core.design

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalCmSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalCmAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.cmSharedCoverElement(key: String?): Modifier {
    val sharedScope = LocalCmSharedTransitionScope.current ?: return this
    val animatedVisibilityScope = LocalCmAnimatedVisibilityScope.current ?: return this
    if (key.isNullOrBlank() || LocalCmReducedMotion.current) return this
    return with(sharedScope) {
        this@cmSharedCoverElement.sharedElement(
            rememberSharedContentState(key = key),
            animatedVisibilityScope,
        )
    }
}

package app.copymanga.core.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CmFeedbackController {
    val snackbarHostState: SnackbarHostState = SnackbarHostState()

    var bottomInset: Dp by mutableStateOf(0.dp)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeJob: Job? = null

    fun show(
        message: String,
        actionLabel: String? = null,
        duration: SnackbarDuration? = null,
        onAction: (() -> Unit)? = null,
    ) {
        if (message.isBlank()) return
        val resolvedDuration = duration ?: if (actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        activeJob?.cancel()
        activeJob = scope.launch {
            val result = snackbarHostState.showSnackbar(
                visuals = CmFeedbackVisuals(
                    message = message,
                    actionLabel = actionLabel,
                    duration = resolvedDuration,
                ),
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    fun dismiss() {
        activeJob?.cancel()
        snackbarHostState.currentSnackbarData?.dismiss()
    }

    fun launchAction(block: suspend CoroutineScope.() -> Unit): Job = scope.launch(block = block)

    internal fun dispose() {
        activeJob?.cancel()
        scope.cancel()
    }
}

private class CmFeedbackVisuals(
    override val message: String,
    override val actionLabel: String?,
    override val duration: SnackbarDuration,
) : SnackbarVisuals {
    override val withDismissAction: Boolean get() = actionLabel != null
}

private val FallbackFeedbackController by lazy { CmFeedbackController() }

val LocalCmFeedback = compositionLocalOf<CmFeedbackController> { FallbackFeedbackController }

val LocalCmFeedbackBottomInset = compositionLocalOf { 0.dp }

@Composable
fun CmFeedbackHost(
    controller: CmFeedbackController,
    modifier: Modifier = Modifier,
) {
    val windowLayout = LocalCmWindowLayout.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = LocalCmFeedbackBottomInset.current)
            .padding(horizontal = CmSpace.md, vertical = CmSpace.sm),
        contentAlignment = Alignment.BottomCenter,
    ) {
        SnackbarHost(
            hostState = controller.snackbarHostState,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
        ) { data ->
            Snackbar(
                snackbarData = data,
                actionOnNewLine = windowLayout.widthDp < 400.dp && data.visuals.actionLabel != null,
                shape = RoundedCornerShape(CmRadius.md),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                actionColor = MaterialTheme.colorScheme.inversePrimary,
            )
        }
    }
}

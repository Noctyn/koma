package app.copymanga.core.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

val LocalCmSheetClose = compositionLocalOf<() -> Unit> { {} }

/**
 * Adaptive modal surface:
 * - Phone: Material3 ModalBottomSheet with single owned bottom/IME insets.
 * - Expanded (useSideSheet): right-side sheet inside a focusable Popup, with enter/exit slide animation
 *   and animated scrim (no window dim flash on close).
 *
 * Children close programmatically via `LocalCmSheetClose.current()` so exit animations always play.
 */
@Composable
fun CmAdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    imePadding: Boolean = true,
    skipPartiallyExpanded: Boolean = true,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val windowLayout = LocalCmWindowLayout.current
    val reducedMotion = LocalCmReducedMotion.current
    val scope = rememberCoroutineScope()
    val isSideSheet = windowLayout.useSideSheet

    if (!isSideSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = skipPartiallyExpanded)
        var closing by remember { mutableStateOf(false) }
        val closeAnimated: () -> Unit = close@{
            if (closing) return@close
            closing = true
            scope.launch {
                runCatching { sheetState.hide() }
                if (!sheetState.isVisible) onDismissRequest()
            }
        }
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = CmRadius.sheet, topEnd = CmRadius.sheet),
            containerColor = containerColor,
            contentColor = contentColor,
            tonalElevation = 0.dp,
            scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f),
            dragHandle = if (showDragHandle) {
                { BottomSheetDefaults.DragHandle(color = contentColor.copy(alpha = 0.26f)) }
            } else {
                null
            },
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        ) {
            val maxHeight = (windowLayout.heightDp * 0.86f).coerceIn(280.dp, 860.dp)
            CompositionLocalProvider(LocalCmSheetClose provides closeAnimated) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight)
                        .navigationBarsPadding()
                        .then(if (imePadding) Modifier.imePadding() else Modifier),
                    content = content,
                )
            }
        }
    } else {
        var closing by remember { mutableStateOf(false) }
        val scrimAlpha = remember { Animatable(0f) }
        val panelOffset = remember { Animatable(if (reducedMotion) 0f else 1f) }
        val panelAlpha = remember { Animatable(if (reducedMotion) 0f else 1f) }

        val closeAnimated: () -> Unit = close@{
            if (closing) return@close
            closing = true
            scope.launch {
                coroutineScope {
                    launch { scrimAlpha.animateTo(0f, tween(160)) }
                    launch {
                        panelOffset.animateTo(
                            targetValue = 1f,
                            animationSpec = if (reducedMotion) {
                                tween(140)
                            } else {
                                tween(200, easing = CmMotion.StandardEasing)
                            },
                        )
                    }
                    if (reducedMotion) launch { panelAlpha.animateTo(0f, tween(140)) }
                }
                onDismissRequest()
            }
        }

        Popup(
            alignment = Alignment.TopStart,
            offset = IntOffset.Zero,
            onDismissRequest = { closeAnimated() },
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
            ),
        ) {
            LaunchedEffect(Unit) {
                launch { scrimAlpha.animateTo(1f, tween(if (reducedMotion) 120 else 200)) }
                launch {
                    panelOffset.animateTo(
                        targetValue = 0f,
                        animationSpec = if (reducedMotion) {
                            tween(120)
                        } else {
                            spring(dampingRatio = 0.9f, stiffness = 400f)
                        },
                    )
                }
                if (reducedMotion) launch { panelAlpha.animateTo(1f, tween(120)) }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = scrimAlpha.value }
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f))
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { closeAnimated() })
                        },
                )
                val sideWidth = windowLayout.sideSheetWidth
                Surface(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(sideWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            translationX = size.width * panelOffset.value
                            alpha = if (reducedMotion) panelAlpha.value else 1f
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {})
                        },
                    shape = RoundedCornerShape(topStart = CmRadius.xl, bottomStart = CmRadius.xl),
                    color = containerColor,
                    contentColor = contentColor,
                    tonalElevation = 0.dp,
                    shadowElevation = 8.dp,
                ) {
                    CompositionLocalProvider(LocalCmSheetClose provides closeAnimated) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .padding(top = CmSpace.sm, bottom = CmSpace.xs)
                                .then(if (imePadding) Modifier.imePadding() else Modifier),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CmSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClose: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val closeSheet = LocalCmSheetClose.current
    val isSideSheet = LocalCmWindowLayout.current.useSideSheet
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = CmSpace.lg,
                end = CmSpace.sm,
                top = if (isSideSheet) CmSpace.sm else CmSpace.xxs,
                bottom = CmSpace.xs,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(CmSpace.xxs))
            trailing()
        }
        Spacer(modifier = Modifier.width(CmSpace.xxs))
        CmIconButton(
            icon = Icons.Filled.Close,
            contentDescription = "关闭",
            onClick = { (onClose ?: closeSheet).invoke() },
            tint = contentColor,
            visualSize = 36.dp,
            iconSize = 20.dp,
        )
    }
}

data class CmSheetOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
    val icon: ImageVector? = null,
)

@Composable
fun <T> CmOptionPickerSheet(
    title: String,
    options: List<CmSheetOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    CmAdaptiveSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = containerColor,
        contentColor = contentColor,
    ) {
        val closeSheet = LocalCmSheetClose.current
        val windowLayout = LocalCmWindowLayout.current
        val isSideSheet = windowLayout.useSideSheet
        val optionsMaxHeight = (windowLayout.heightDp * 0.56f).coerceIn(160.dp, 520.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isSideSheet) Modifier.fillMaxHeight() else Modifier),
        ) {
            CmSheetHeader(
                title = title,
                subtitle = subtitle,
                contentColor = contentColor,
                onClose = closeSheet,
            )
            Spacer(modifier = Modifier.heightIn(min = CmSpace.xxs))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isSideSheet) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.heightIn(max = optionsMaxHeight)
                        },
                    )
                    .selectableGroup()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CmSpace.lg)
                    .padding(bottom = CmSpace.md),
            ) {
                options.forEach { option ->
                    val isSelected = option.value == selected
                    val shape = RoundedCornerShape(CmRadius.md)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .clip(shape)
                            .background(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                            )
                            .heightIn(min = CmSize.TouchTarget)
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    onSelect(option.value)
                                    closeSheet()
                                },
                            )
                            .padding(horizontal = CmSpace.md, vertical = CmSpace.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (option.icon != null) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(CmSpace.sm))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    contentColor
                                },
                            )
                            if (!option.description.isNullOrBlank()) {
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CmConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "取消",
    destructive: Boolean = true,
    icon: ImageVector? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        icon = if (icon != null) {
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        } else {
            null
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    contentColor = if (destructive) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = CmSize.TouchTarget),
            ) {
                Text(dismissText)
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
}

@Composable
fun CmFormSection(
    title: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CmSpace.sm),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = CmSpace.xs),
        )
        CmSurfaceCard(
            shape = RoundedCornerShape(CmRadius.md),
            showBorder = true,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(CmSpace.xs),
                content = content,
            )
        }
    }
}

package app.copymanga.core.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Shared comment / chapter-roast composer bar used by main app and manga reader.
 * Window insets (imePadding / navigationBarsPadding) MUST be handled once by the host
 * (Scaffold bottomBar or CmAdaptiveSheet); this component intentionally adds none.
 */
@Composable
fun CmCommentComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "发表友善评论…",
    maxLength: Int = 500,
    maxLines: Int = 4,
    isSubmitting: Boolean = false,
    enabled: Boolean = true,
    hintBanner: String? = null,
    hintActionLabel: String? = null,
    onHintAction: (() -> Unit)? = null,
    onClearHint: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    secondaryTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val cm = MaterialTheme.cm
    val reducedMotion = LocalCmReducedMotion.current
    val animMs = if (reducedMotion) 1 else 160
    val barShape = RoundedCornerShape(topStart = CmRadius.lg, topEnd = CmRadius.lg)
    val inputShape = RoundedCornerShape(CmRadius.md)
    val showCompactLoginOnly = !enabled && !hintBanner.isNullOrBlank()

    Surface(
        shape = barShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.5.dp, color = cardBorderColor())
            if (showCompactLoginOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CmSpace.sm),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = hintBanner.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hintActionLabel != null && onHintAction != null) {
                        FilledTonalButton(
                            onClick = onHintAction,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = CmSize.TouchTarget),
                        ) {
                            Text(hintActionLabel, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmSpace.md, vertical = CmSpace.xs),
                    verticalArrangement = Arrangement.spacedBy(CmSpace.xxs),
                ) {
                    AnimatedVisibility(
                        visible = hintBanner != null,
                        enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                        exit = shrinkVertically(tween(animMs)) + fadeOut(tween((animMs * 0.8).toInt())),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(CmRadius.sm),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(start = CmSpace.sm, end = if (onClearHint != null) 4.dp else CmSpace.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = hintBanner.orEmpty(),
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (hintActionLabel != null && onHintAction != null) {
                                    TextButton(onClick = onHintAction, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(hintActionLabel, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (onClearHint != null) {
                                    CmIconButton(
                                        icon = Icons.Rounded.Close,
                                        contentDescription = "取消回复",
                                        onClick = onClearHint,
                                        visualSize = CmSize.IconVisualContainer,
                                        iconSize = 18.dp,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        containerColor = Color.Transparent,
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CmSpace.xs),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { input -> if (maxLength <= 0 || input.length <= maxLength) onValueChange(input) },
                            placeholder = {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = secondaryTextColor,
                                )
                            },
                            enabled = enabled && !isSubmitting,
                            singleLine = false,
                            maxLines = maxLines.coerceAtLeast(1),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = contentColor),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            shape = inputShape,
                            modifier = Modifier
                                .weight(1f)
                                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
                        )
                        Button(
                            onClick = onSubmit,
                            enabled = enabled && !isSubmitting && value.isNotBlank(),
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            if (isSubmitting) {
                                CmLoading(size = 20.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "发送",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = value.isNotEmpty(),
                        enter = expandVertically(tween(animMs)) + fadeIn(tween(animMs)),
                        exit = shrinkVertically(tween(animMs)) + fadeOut(tween((animMs * 0.8).toInt())),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (maxLength > 0) "支持换行 · 友善发言" else "友善发言",
                                style = MaterialTheme.typography.labelMedium,
                                color = secondaryTextColor,
                            )
                            if (maxLength > 0) {
                                Text(
                                    text = "${value.length}/$maxLength",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    color = if (value.length >= maxLength) MaterialTheme.colorScheme.error else secondaryTextColor,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

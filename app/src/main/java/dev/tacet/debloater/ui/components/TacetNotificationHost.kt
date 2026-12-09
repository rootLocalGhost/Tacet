package dev.tacet.debloater.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.tacet.debloater.ui.theme.TacetMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TacetNotificationTone {
    SUCCESS,
    INFO,
    ERROR,
}

enum class TacetNotificationIcon {
    CHECK,
    UNINSTALL,
    FREEZE,
    RESTORE,
    INFO,
    ERROR,
}

data class TacetNotificationData(
    val id: Long,
    val title: String,
    val message: String,
    val tone: TacetNotificationTone = TacetNotificationTone.SUCCESS,
    val iconType: TacetNotificationIcon = when (tone) {
        TacetNotificationTone.SUCCESS -> TacetNotificationIcon.CHECK
        TacetNotificationTone.INFO -> TacetNotificationIcon.INFO
        TacetNotificationTone.ERROR -> TacetNotificationIcon.ERROR
    },
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val durationMs: Long = 3_800L,
)

@Stable
class TacetNotificationState {
    private var nextId by mutableLongStateOf(1L)
    var current by mutableStateOf<TacetNotificationData?>(null)
        private set

    fun show(
        title: String,
        message: String,
        tone: TacetNotificationTone = TacetNotificationTone.SUCCESS,
        iconType: TacetNotificationIcon = when (tone) {
            TacetNotificationTone.SUCCESS -> TacetNotificationIcon.CHECK
            TacetNotificationTone.INFO -> TacetNotificationIcon.INFO
            TacetNotificationTone.ERROR -> TacetNotificationIcon.ERROR
        },
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
        durationMs: Long = if (tone == TacetNotificationTone.ERROR) 4_800L else 3_600L,
    ) {
        current = TacetNotificationData(
            id = nextId++,
            title = title,
            message = message,
            tone = tone,
            iconType = iconType,
            actionLabel = actionLabel,
            onAction = onAction,
            durationMs = durationMs,
        )
    }

    fun dismiss() {
        current = null
    }
}

@Composable
fun rememberTacetNotificationState(): TacetNotificationState =
    remember { TacetNotificationState() }

@Composable
fun TacetNotificationHost(
    state: TacetNotificationState,
    modifier: Modifier = Modifier,
) {
    val notification = state.current
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(notification?.id) {
        if (notification != null) {
            haptic.performHapticFeedback(
                if (notification.tone == TacetNotificationTone.ERROR) {
                    HapticFeedbackType.LongPress
                } else {
                    HapticFeedbackType.TextHandleMove
                },
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedVisibility(
            visible = notification != null,
            enter = slideInVertically(
                animationSpec = TacetMotion.bouncySpatialSpring(),
                initialOffsetY = { -it * 2 },
            ) + scaleIn(
                animationSpec = TacetMotion.bouncySpatialSpring(),
                initialScale = 0.88f,
            ) + fadeIn(animationSpec = TacetMotion.crispEffectsSpring()),
            exit = slideOutVertically(
                animationSpec = TacetMotion.crispEffectsSpring(),
                targetOffsetY = { -it },
            ) + scaleOut(
                animationSpec = TacetMotion.crispEffectsSpring(),
                targetScale = 0.92f,
            ) + fadeOut(animationSpec = TacetMotion.crispEffectsSpring()),
        ) {
            if (notification != null) {
                ExpressiveNotificationBanner(
                    data = notification,
                    onDismiss = state::dismiss,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveNotificationBanner(
    data: TacetNotificationData,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember(data.id) { Animatable(0f) }
    val progress = remember(data.id) { Animatable(1f) }
    val snapBackSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(data.id) {
        progress.snapTo(1f)
        progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = data.durationMs.toInt(),
                easing = LinearEasing,
            ),
        )
        onDismiss()
    }

    val (containerColor, contentColor, badgeColor, badgeContentColor, borderColor) = when (data.tone) {
        TacetNotificationTone.SUCCESS -> listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.onPrimary,
            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
        )

        TacetNotificationTone.INFO -> listOf(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.onSecondary,
            MaterialTheme.colorScheme.outlineVariant,
        )

        TacetNotificationTone.ERROR -> listOf(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            MaterialTheme.colorScheme.error,
            MaterialTheme.colorScheme.onError,
            MaterialTheme.colorScheme.error,
        )
    }

    val icon: ImageVector = when (data.iconType) {
        TacetNotificationIcon.CHECK -> Icons.Rounded.CheckCircle
        TacetNotificationIcon.UNINSTALL -> Icons.Rounded.DeleteSweep
        TacetNotificationIcon.FREEZE -> Icons.Rounded.AcUnit
        TacetNotificationIcon.RESTORE -> Icons.Rounded.RestoreFromTrash
        TacetNotificationIcon.INFO -> Icons.Rounded.NotificationsActive
        TacetNotificationIcon.ERROR -> Icons.Rounded.ErrorOutline
    }

    val draggableState = rememberDraggableState { delta ->
        scope.launch {
            offsetX.snapTo(offsetX.value + delta)
        }
    }

    val shape = RoundedCornerShape(26.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                onDragStopped = { velocity ->
                    if (abs(offsetX.value) > 160f || abs(velocity) > 900f) {
                        onDismiss()
                    } else {
                        offsetX.animateTo(0f, snapBackSpring)
                    }
                },
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 8.dp,
        tonalElevation = 4.dp,
        border = BorderStroke(1.2.dp, borderColor),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 11.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = badgeColor,
                    contentColor = badgeContentColor,
                    modifier = Modifier.size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = data.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = data.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (data.actionLabel != null && data.onAction != null) {
                    FilledTonalButton(
                        onClick = {
                            data.onAction.invoke()
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            text = data.actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss notification",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Expressive countdown bar along the bottom edge of the notification pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 5.dp)
                    .height(3.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.16f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = progress.value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.78f)),
                )
            }
        }
    }
}

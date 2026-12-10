package com.zbrowser.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.zbrowser.ui.theme.ZAccent
import com.zbrowser.ui.theme.ZAccentContainer
import com.zbrowser.ui.theme.ZAccentPressed
import com.zbrowser.ui.theme.ZDanger
import com.zbrowser.ui.theme.ZDisabled
import com.zbrowser.ui.theme.ZInk
import com.zbrowser.ui.theme.ZOnAccent
import com.zbrowser.ui.theme.ZOutline
import com.zbrowser.ui.theme.ZSurface
import com.zbrowser.ui.theme.ZSurfaceVariant
import androidx.compose.material3.MaterialTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.tvClickable(
    radius: Dp = 16.dp,
    containerColor: Color = ZSurface,
    bordered: Boolean = true,
    selected: Boolean = false,
    focusScale: Float = 1.04f,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (focused && !pressed) focusScale else 1f, tween(120), label = "focusScale")
    val shape = RoundedCornerShape(radius)
    return this
        .zIndex(if (focused) 1f else 0f)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .background(if (pressed) ZAccentContainer else containerColor, shape)
        .drawBehind {
            val corner = radius.toPx()
            val ring = if (focused) 3.dp.toPx() else if (selected) 2.dp.toPx() else 0f
            if (ring > 0f) {
                drawRoundRect(
                    color = ZAccent,
                    topLeft = Offset(-ring / 2, -ring / 2),
                    size = Size(size.width + ring, size.height + ring),
                    cornerRadius = CornerRadius(corner + ring / 2),
                    style = Stroke(ring),
                )
            } else if (bordered) {
                val line = 1.dp.toPx()
                drawRoundRect(
                    color = ZOutline,
                    topLeft = Offset(line / 2, line / 2),
                    size = Size(size.width - line, size.height - line),
                    cornerRadius = CornerRadius(corner - line / 2),
                    style = Stroke(line),
                )
            }
        }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onLongClick = onLongClick,
            onClick = onClick,
        )
}

@Composable
fun TvControl(
    onClick: () -> Unit,
    modifier: Modifier,
    containerColor: Color,
    enabled: Boolean = true,
    content: @Composable (contentColor: Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val fill = if (pressed) ZAccentPressed else if (focused) ZAccent else containerColor
    val contentColor = if (pressed || focused) ZOnAccent else if (enabled) ZInk else ZDisabled
    Box(
        modifier = modifier
            .background(fill, RoundedCornerShape(20.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { if (enabled) onClick() },
            ),
        contentAlignment = Alignment.Center,
    ) { content(contentColor) }
}

@Composable
fun TvIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    containerColor: Color = Color.Transparent,
    content: @Composable (tint: Color) -> Unit,
) {
    TvControl(
        onClick = onClick,
        modifier = modifier.size(size),
        containerColor = containerColor,
        enabled = enabled,
        content = content,
    )
}

@Composable
fun TvButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
) {
    TvControl(
        onClick = onClick,
        modifier = modifier
            .height(40.dp)
            .defaultMinSize(minWidth = 88.dp),
        containerColor = if (primary) ZAccentContainer else ZSurfaceVariant,
    ) { contentColor ->
        val color = if (contentColor == ZInk) (if (danger) ZDanger else if (primary) ZAccent else ZInk) else contentColor
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = color,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
    }
}

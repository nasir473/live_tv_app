package com.streamsphere.tv.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.streamsphere.tv.ui.theme.TvColors

/**
 * Focusable + touch-clickable card that responds reliably to BOTH touchscreen taps
 * and Android TV D-pad navigation (DPAD_CENTER / ENTER).
 */
@Composable
fun AppCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = TvColors.CardBg,
    focusedContainerColor: Color = TvColors.AccentSoft,
    borderColor: Color = TvColors.BorderSubtle,
    focusedBorderColor: Color = TvColors.Accent,
    focusedScale: Float = 1.04f,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) focusedScale else 1f, label = "cardScale")

    val bg = if (focused) focusedContainerColor else containerColor
    val border = if (focused) BorderStroke(2.5.dp, focusedBorderColor) else BorderStroke(1.dp, borderColor)

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bg, shape)
            .border(border, shape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvColors.Accent),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        content = content,
    )
}

/**
 * Unified button supporting touchscreen taps and TV D-pad focus/Enter.
 */
@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = TvColors.SurfaceElevated,
    focusedContainerColor: Color = TvColors.Accent,
    contentColor: Color = TvColors.TextPrimary,
    focusedContentColor: Color = Color.White,
    borderColor: Color = TvColors.BorderStrong,
    focusedBorderColor: Color = TvColors.AccentBright,
    shape: Shape = RoundedCornerShape(10.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val bg = if (focused) focusedContainerColor else containerColor
    val fg = if (focused) focusedContentColor else contentColor
    val border = if (focused) BorderStroke(2.dp, focusedBorderColor) else BorderStroke(1.dp, borderColor)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(bg, shape)
            .border(border, shape)
            .focusable(enabled = enabled, interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvColors.Accent),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/**
 * Unified toggle chip supporting touchscreen taps and TV D-pad focus/Enter.
 */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = TvColors.Surface,
    selectedContainerColor: Color = TvColors.AccentSoft,
    focusedContainerColor: Color = TvColors.Accent,
    contentColor: Color = TvColors.TextSecondary,
    selectedContentColor: Color = TvColors.AccentSoftText,
    focusedContentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val bg = when {
        focused -> focusedContainerColor
        selected -> selectedContainerColor
        else -> containerColor
    }
    val fg = when {
        focused -> focusedContentColor
        selected -> selectedContentColor
        else -> contentColor
    }
    val border = when {
        focused -> BorderStroke(2.dp, TvColors.AccentBright)
        selected -> BorderStroke(1.dp, TvColors.Accent)
        else -> BorderStroke(1.dp, TvColors.BorderStrong)
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(bg, shape)
            .border(border, shape)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvColors.Accent),
                role = Role.Checkbox,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            content()
        }
    }
}

/**
 * Unified list item supporting touchscreen taps and TV D-pad focus/Enter.
 */
@Composable
fun AppListItem(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(10.dp),
    containerColor: Color = TvColors.Surface,
    selectedContainerColor: Color = TvColors.AccentSoft,
    focusedContainerColor: Color = TvColors.Accent,
    contentColor: Color = TvColors.TextPrimary,
    selectedContentColor: Color = TvColors.AccentSoftText,
    focusedContentColor: Color = Color.White,
    borderColor: Color = TvColors.BorderSubtle,
    focusedBorderColor: Color = TvColors.AccentBright,
    leadingContent: (@Composable () -> Unit)? = null,
    headlineContent: @Composable () -> Unit,
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val bg = when {
        focused -> focusedContainerColor
        selected -> selectedContainerColor
        else -> containerColor
    }
    val fg = when {
        focused -> focusedContentColor
        selected -> selectedContentColor
        else -> contentColor
    }
    val border = if (focused) {
        BorderStroke(2.dp, focusedBorderColor)
    } else if (borderColor != Color.Transparent) {
        BorderStroke(1.dp, borderColor)
    } else {
        null
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(shape)
            .background(bg, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .focusable(interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = TvColors.Accent),
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                headlineContent()
                if (supportingContent != null) {
                    supportingContent()
                }
            }
            if (trailingContent != null) {
                Spacer(Modifier.width(10.dp))
                trailingContent()
            }
        }
    }
}

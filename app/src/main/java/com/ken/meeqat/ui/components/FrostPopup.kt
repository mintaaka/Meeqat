package com.ken.meeqat.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

/** Room around the popup's glass for its shadow, which a popup window would otherwise cut off. */
private val ShadowRoom = 12.dp

/**
 * A small frosted panel that opens from a button, the way one button can hold several options.
 *
 * Put it in the same [Box] as its button: it opens just below the button (or above, when there
 * is no room below), lined up with the button's start edge, or its end edge when [alignEnd].
 * A tap outside or Back closes it.
 */
@Composable
fun FrostPopup(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    alignEnd: Boolean = false,
    width: Dp = 280.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    if (!visibility.currentState && !visibility.targetState) return

    val density = LocalDensity.current
    val position = remember(alignEnd, density) {
        with(density) {
            FrostPopupPosition(
                room = ShadowRoom.roundToPx(),
                gap = 6.dp.roundToPx(),
                margin = 4.dp.roundToPx(),
                alignEnd = alignEnd
            )
        }
    }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        AnimatedVisibility(
            visibleState = visibility,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.9f,
                animationSpec = tween(200),
                transformOrigin = TransformOrigin(if (alignEnd) 1f else 0f, 0f)
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(120),
                transformOrigin = TransformOrigin(if (alignEnd) 1f else 0f, 0f)
            )
        ) {
            Box(modifier = Modifier.padding(ShadowRoom)) {
                GlassSurface(
                    modifier = Modifier.widthIn(min = 200.dp, max = width),
                    cornerRadius = 26.dp,
                    panel = true,
                    contentPadding = PaddingValues(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 460.dp)
                            .verticalScroll(rememberScrollState()),
                        content = content
                    )
                }
            }
        }
    }
}

/** Below the anchor (above if it does not fit), clamped inside the window. */
private class FrostPopupPosition(
    private val room: Int,
    private val gap: Int,
    private val margin: Int,
    private val alignEnd: Boolean
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val toEnd = alignEnd != (layoutDirection == LayoutDirection.Rtl)
        val rawX = if (toEnd) anchorBounds.right - popupContentSize.width + room else anchorBounds.left - room
        val maxX = (windowSize.width - popupContentSize.width + room - margin).coerceAtLeast(0)
        val x = rawX.coerceIn(minOf(margin - room, maxX), maxX)
        val below = anchorBounds.bottom + gap - room
        val above = anchorBounds.top - gap - popupContentSize.height + room
        val fitsBelow = below + popupContentSize.height - room <= windowSize.height - margin
        val y = if (fitsBelow || above < margin - room) below else above
        return IntOffset(x, y)
    }
}

/** A heading inside a [FrostPopup]. */
@Composable
fun FrostPopupTitle(text: String) {
    val palette = LocalMeeqatPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = palette.textSecondary,
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp)
    )
}

/**
 * One choice inside a [FrostPopup]: lit like the open tab when [selected], with a check at the
 * end. [leading] draws an icon or a swatch at the start.
 */
@Composable
fun FrostPopupItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    role: Role = Role.RadioButton
) {
    val palette = LocalMeeqatPalette.current
    val pill = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(pill)
            .then(
                if (selected) {
                    Modifier.background(palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                } else {
                    Modifier
                }
            )
            .selectable(selected = selected, role = role, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (leading != null) leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) palette.accent else palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Spacer(modifier = Modifier.width(18.dp))
        }
    }
}

/** An on/off option inside a [FrostPopup]: the whole row toggles. */
@Composable
fun FrostPopupSwitch(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    supporting: String? = null
) {
    val palette = LocalMeeqatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(18.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) palette.accent else palette.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted
                )
            }
        }
        Switch(
            checked = checked,
            // The row handles the toggle, so the switch itself needs no click handler.
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.textOnAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textMuted,
                uncheckedTrackColor = palette.glassFillTop,
                uncheckedBorderColor = palette.glassBorderStart
            )
        )
    }
}

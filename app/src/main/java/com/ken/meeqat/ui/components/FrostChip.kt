package com.ken.meeqat.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

/**
 * A chip or small button in the tab bar's style: a frosted glass capsule.
 *
 * Like the bar's tabs, the selected one takes the accent colour for its icon and label on a
 * softly lit glass (a light accent wash, the rim catching the accent); the others sit dimmed on
 * plain frost. [contentColor] gives an action button (Retry, Use my location) its own colour.
 */
@Composable
fun FrostChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
    compact: Boolean = false,
    contentColor: Color? = null,
    /** A small icon after the label, such as an arrow showing the chip opens a choice. */
    trailingIcon: ImageVector? = null,
    role: Role = Role.Button
) {
    val palette = LocalMeeqatPalette.current
    val tint = contentColor ?: if (selected) {
        palette.accent
    } else {
        palette.textPrimary.copy(alpha = if (palette.isDark) 0.80f else 0.74f)
    }
    GlassSurface(
        modifier = modifier
            .heightIn(min = if (compact) 32.dp else 40.dp)
            .semantics {
                this.role = role
                this.selected = selected
            },
        capsule = true,
        fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
        borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
        contentPadding = PaddingValues(
            horizontal = if (compact) 11.dp else 14.dp,
            vertical = if (compact) 5.dp else 8.dp
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.heightIn(min = if (compact) 22.dp else 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when {
                leading != null -> leading()
                leadingIcon != null -> Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(if (compact) 14.dp else 16.dp)
                )
            }
            Text(
                text = label,
                style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // With an icon after it, a long label shortens rather than pushing the icon out.
                // (Only then: a weight would squash the label inside a horizontally scrolling row.)
                modifier = if (trailingIcon != null) Modifier.weight(1f, fill = false) else Modifier
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = tint.copy(alpha = tint.alpha * 0.8f),
                    modifier = Modifier.size(if (compact) 14.dp else 18.dp)
                )
            }
        }
    }
}

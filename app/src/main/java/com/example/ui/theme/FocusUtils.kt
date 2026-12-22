package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Lightweight, zero-jank Android TV / D-pad focus & click modifier.
 *
 * Uses a single Compose clickable focus target (avoiding the double-focus / double-click bug
 * caused by combining .focusable() + .clickable() + manual KeyUp handlers), renders an
 * unmistakable 2.5dp bright focus ring for 10-foot TV viewing, and supports an optional
 * [onFocused] callback (used by TV Guide rows to update the top preview banner on D-pad move).
 */
fun Modifier.tvRemoteFocusable(
    shape: Shape = RoundedCornerShape(12.dp),
    selected: Boolean = false,
    enabled: Boolean = true,
    onFocused: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }

    val borderWidth = when {
        isFocused -> 2.5.dp
        selected -> 1.5.dp
        else -> 0.dp
    }
    val borderColor = when {
        isFocused -> primary
        selected -> primary.copy(alpha = 0.65f)
        else -> Color.Transparent
    }
    val focusOverlay = if (isFocused) primary.copy(alpha = 0.16f) else Color.Transparent

    this
        .clip(shape)
        .then(
            if (focusOverlay != Color.Transparent) Modifier.background(focusOverlay, shape) else Modifier
        )
        .then(
            if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, shape) else Modifier
        )
        .onFocusChanged { state ->
            val nowFocused = state.isFocused
            if (nowFocused != isFocused) {
                isFocused = nowFocused
                if (nowFocused) onFocused?.invoke()
            }
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Adds a crisp, high-visibility Android TV D-pad focus outline to standard Material 3
 * interactive controls (Button, OutlinedButton, IconButton, FilterChip) without creating
 * a duplicate focus target.
 */
fun Modifier.tvFocusRing(
    shape: Shape = RoundedCornerShape(12.dp)
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val primary = MaterialTheme.colorScheme.primary

    this
        .then(
            if (isFocused) {
                Modifier
                    .border(2.5.dp, primary, shape)
                    .background(primary.copy(alpha = 0.14f), shape)
            } else {
                Modifier
            }
        )
        .onFocusChanged { isFocused = it.isFocused }
}

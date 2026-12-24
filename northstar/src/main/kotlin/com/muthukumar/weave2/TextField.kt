package com.muthukumar.weave2

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * A text field without a box. While you type, light runs along its line from the left, where typing starts.
 *
 * @param label what goes in it. Always shown, never only a placeholder.
 * @param placeholder an example, gone once there is text.
 * @param error what is wrong and how to fix it, or null.
 */
@Composable
public fun WeaveTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = Weave.colors
    val light = Weave.light
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val run = animateFloatAsState(if (focused || error != null) 1f else 0f, Weave.motion.gentle(), label = "light")
    // Kept while it leaves, so the message never blanks before it is gone.
    var message by remember { mutableStateOf(error.orEmpty()) }
    if (error != null) message = error
    Column(modifier.fillMaxWidth()) {
        // The field itself says its label and its error.
        WeaveText(label, Modifier.clearAndSetSemantics {}, Weave.type.small, colors.textSecondary)
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth().semantics {
                this[SemanticsProperties.HintText] = if (placeholder == null) label else "$label, $placeholder"
                if (error != null) error(error)
            },
            enabled = enabled,
            textStyle = Weave.type.input.copy(color = if (enabled) colors.text else colors.textTertiary),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            interactionSource = source,
            cursorBrush = SolidColor(colors.accent),
            decorator = { field ->
                val wrong = error != null
                Box(
                    Modifier
                        .drawWithCache {
                            fun fading(color: Color, from: Float) =
                                Brush.horizontalGradient(0f to color, from to color, 1f to color.copy(alpha = 0f))
                            val rest = fading(colors.lineStrong, .3f)
                            val lit = fading(if (wrong) colors.danger else colors.accent, .3f)
                            val glow = if (wrong) light.danger else light.mid
                            onDrawBehind {
                                val t = run.value.coerceIn(0f, 1f)
                                line(rest, size.height, 1.dp.toPx(), alpha = 1f - t)
                                val rx = size.width * .39f * t
                                pool(glow, Offset(rx, size.height), rx, 34.dp.toPx(), t)
                                line(lit, size.height, 2.dp.toPx(), width = size.width * t)
                            }
                        }
                        .heightIn(min = 48.dp)
                        .padding(vertical = Weave.space.s),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.text.isEmpty() && placeholder != null) {
                        WeaveText(placeholder, Modifier.clearAndSetSemantics {}, Weave.type.input, colors.textTertiary, maxLines = 1)
                    }
                    field()
                }
            },
        )
        AnimatedVisibility(
            visible = error != null,
            enter = expandVertically(Weave.motion.gentle()) + fadeIn(Weave.motion.fade()),
            exit = shrinkVertically(Weave.motion.gentle()) + fadeOut(Weave.motion.fade()),
        ) {
            WeaveText(message, Modifier.padding(top = 6.dp).clearAndSetSemantics {}, Weave.type.small, colors.danger)
        }
    }
}

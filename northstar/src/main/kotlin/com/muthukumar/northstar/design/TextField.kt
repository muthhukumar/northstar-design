package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

/**
 * A text field without a box. While you type, light runs along its line from the left, where typing starts.
 *
 * @param label what goes in it. Always shown, never only a placeholder.
 * @param placeholder an example, gone once there is text.
 * @param error what is wrong and how to fix it, or null.
 */
@Composable
public fun NorthstarTextField(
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
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    Column(modifier.fillMaxWidth()) {
        // The field itself says its label and its error.
        NorthstarText(label, Modifier.clearAndSetSemantics {}, Northstar.type.small, colors.textSecondary)
        BasicTextField(
            state = state,
            modifier = Modifier.fillMaxWidth().semantics {
                this[SemanticsProperties.HintText] = if (placeholder == null || placeholder == label) label else "$label, $placeholder"
                if (error != null) error(error)
            },
            enabled = enabled,
            textStyle = Northstar.type.input.copy(color = if (enabled) colors.text else colors.textTertiary),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            interactionSource = source,
            cursorBrush = SolidColor(colors.accent),
            decorator = { field ->
                Box(
                    Modifier
                        .fieldLine(source, wrong = error != null)
                        .heightIn(min = 48.dp)
                        .padding(vertical = Northstar.space.s),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (state.text.isEmpty() && placeholder != null) {
                        NorthstarText(placeholder, Modifier.clearAndSetSemantics {}, Northstar.type.input, colors.textTertiary, maxLines = 1)
                    }
                    field()
                }
            },
        )
        FieldError(error)
    }
}

/**
 * Text that is changed where it stands: a title, a note, a step. No label and no line until it is typed in, so a page
 * reads as a page and not as a form.
 *
 * @param label what it is, for a screen reader.
 * @param placeholder what it says while it is empty.
 * @param lit the letters that mean something: "tomorrow", "#home". They turn gold as they are typed.
 * @param struck true for something finished.
 * @param breaks true if Enter starts a new line, as in a note. Otherwise it is one paragraph, and Enter is
 * [onKeyboardAction].
 */
@Composable
public fun NorthstarInlineField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    style: TextStyle = Northstar.type.body,
    lit: List<TextRange> = emptyList(),
    struck: Boolean = false,
    breaks: Boolean = false,
    enabled: Boolean = true,
    imeAction: ImeAction = if (breaks) ImeAction.Default else ImeAction.Done,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val run = animateFloatAsState(if (focused) 1f else 0f, Northstar.motion.gentle(), label = "light")
    val ink by animateColorAsState(if (struck) colors.textTertiary else colors.text, Northstar.motion.fade(), label = "ink")
    var layout by remember { mutableStateOf<(() -> TextLayoutResult?)?>(null) }
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { this[SemanticsProperties.HintText] = if (placeholder == null) label else "$label, $placeholder" },
        enabled = enabled,
        inputTransformation = if (breaks) null else OneParagraph,
        textStyle = style.copy(color = ink, textDecoration = if (struck) TextDecoration.LineThrough else null),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = imeAction),
        onKeyboardAction = onKeyboardAction,
        lineLimits = TextFieldLineLimits.MultiLine(),
        onTextLayout = { layout = it },
        interactionSource = source,
        cursorBrush = SolidColor(colors.accent),
        outputTransformation = if (lit.isEmpty()) null else {
            OutputTransformation { for (it in lit) if (it.max <= length) addStyle(SpanStyle(colors.accent), it.min, it.max) }
        },
        decorator = { field ->
            Box(
                Modifier
                    .drawWithCache {
                        val line = Brush.horizontalGradient(listOf(colors.accent, colors.accent.copy(alpha = 0f)))
                        onDrawBehind { line(line, size.height, 2.dp.toPx(), width = size.width * run.value.coerceIn(0f, 1f)) }
                    }
                    .heightIn(min = 48.dp)
                    .padding(vertical = Northstar.space.s),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty() && placeholder != null) NorthstarText(placeholder, Modifier.clearAndSetSemantics {}, style, colors.textTertiary)
                Box(
                    Modifier.drawBehind {
                        val text = if (lit.isEmpty()) return@drawBehind else layout?.invoke() ?: return@drawBehind
                        for (it in lit) if (it.max <= text.layoutInput.text.length) mark(text, it, Mark.Set, colors, 5.dp.toPx())
                    },
                ) { field() }
            }
        },
    )
}

/** Keeps a title in one paragraph: a pasted line break becomes a space, and Enter at the end adds nothing. */
private val OneParagraph = InputTransformation {
    val typed = asCharSequence().toString()
    if ('\n' in typed) replace(0, length, typed.trimEnd('\n').replace(LineBreak, " "))
}
private val LineBreak = Regex("[ \t]*\n\\s*")

/** A field's line. Light runs along it from the left while the field is typed into, or while something is wrong. */
@Composable
private fun Modifier.fieldLine(source: InteractionSource, wrong: Boolean): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    val focused by source.collectIsFocusedAsState()
    val run = animateFloatAsState(if (focused || wrong) 1f else 0f, Northstar.motion.gentle(), label = "light")
    return drawWithCache {
        fun fading(color: Color) = Brush.horizontalGradient(0f to color, .3f to color, 1f to color.copy(alpha = 0f))
        val rest = fading(colors.lineStrong)
        val lit = fading(if (wrong) colors.danger else colors.accent)
        val glow = if (wrong) light.danger else light.mid
        onDrawBehind {
            val t = run.value.coerceIn(0f, 1f)
            line(rest, size.height, 1.dp.toPx(), alpha = 1f - t)
            val rx = size.width * .39f * t
            pool(glow, Offset(rx, size.height), rx, 34.dp.toPx(), t)
            line(lit, size.height, 2.dp.toPx(), width = size.width * t)
        }
    }
}

/** What is wrong, under the line. The field itself says it to a screen reader. */
@Composable
private fun FieldError(error: String?) {
    // Kept while it leaves, so the message never blanks before it is gone.
    var message by remember { mutableStateOf(error.orEmpty()) }
    if (error != null) message = error
    AnimatedVisibility(
        visible = error != null,
        enter = expandVertically(Northstar.motion.gentle()) + fadeIn(Northstar.motion.fade()),
        exit = shrinkVertically(Northstar.motion.gentle()) + fadeOut(Northstar.motion.fade()),
    ) {
        NorthstarText(message, Modifier.padding(top = 6.dp).clearAndSetSemantics {}, Northstar.type.small, Northstar.colors.danger)
    }
}

/** How good a password is, from 0 to 1, and what would make it better. */
@Immutable
public class NorthstarStrength(public val progress: Float, public val enough: Boolean, public val hint: String)

/** Long is what makes a password strong. A digit, a sign or a capital only lets it be a little shorter. */
public fun northstarStrength(password: CharSequence): NorthstarStrength {
    val n = password.length
    val mix = listOf(
        password.any { it.isDigit() },
        password.any { !it.isLetterOrDigit() },
        password.any { it.isUpperCase() } && password.any { it.isLowerCase() },
    ).count { it }
    val enough = n >= 12 || (n >= 10 && mix > 0)
    val hint = when {
        n == 0 -> "At least 10 characters"
        enough -> "Strong enough"
        n == 9 -> "1 more character"
        n < 10 -> "${10 - n} more characters"
        n == 11 -> "Add a number or a capital, or 1 more letter"
        else -> "Add a number or a capital, or 2 more letters"
    }
    return NorthstarStrength(if (enough) 1f else (n / 14f + mix * .1f).coerceAtMost(.85f), enough, hint)
}

/**
 * A password. While someone makes a new one, the field's line shows how strong it is, and the star lands at its end
 * once it is strong enough.
 *
 * @param strength judges a new password: usually `::northstarStrength`. Null where they type one they already have.
 * @param error what is wrong and how to fix it, or null.
 */
@Composable
public fun NorthstarPasswordField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    strength: ((CharSequence) -> NorthstarStrength)? = null,
    error: String? = null,
    enabled: Boolean = true,
    showLabel: String = "Show",
    hideLabel: String = "Hide",
    imeAction: ImeAction = ImeAction.Done,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val colors = Northstar.colors
    val source = remember { MutableInteractionSource() }
    var shown by rememberSaveable { mutableStateOf(false) }
    val judged = strength?.invoke(state.text)
    Column(modifier.fillMaxWidth()) {
        NorthstarText(label, Modifier.clearAndSetSemantics {}, Northstar.type.small, colors.textSecondary)
        Row(
            if (judged == null || error != null) Modifier.fieldLine(source, wrong = error != null) else Modifier.strengthLine(judged),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicSecureTextField(
                state = state,
                modifier = Modifier.weight(1f).semantics {
                    this[SemanticsProperties.HintText] = label
                    contentType = if (strength == null) ContentType.Password else ContentType.NewPassword
                    if (error != null) error(error)
                },
                enabled = enabled,
                textStyle = Northstar.type.input.copy(color = if (enabled) colors.text else colors.textTertiary),
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password, imeAction = imeAction),
                onKeyboardAction = onKeyboardAction,
                interactionSource = source,
                cursorBrush = SolidColor(colors.accent),
                decorator = { field -> Box(Modifier.heightIn(min = 48.dp).padding(vertical = Northstar.space.s), contentAlignment = Alignment.CenterStart) { field() } },
                textObfuscationMode = if (shown) TextObfuscationMode.Visible else TextObfuscationMode.System,
            )
            Word(if (shown) hideLabel else showLabel, { shown = !shown }, Modifier.padding(start = Northstar.space.m).widthIn(min = 48.dp), enabled = enabled, align = Alignment.CenterEnd)
        }
        if (judged != null && error == null) {
            val ink by animateColorAsState(if (judged.enough) colors.accent else colors.textSecondary, Northstar.motion.fade(), label = "hint")
            NorthstarText(judged.hint, Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, Northstar.type.small, ink)
        }
        FieldError(error)
    }
}

/** The line as a measure: lit as far as the password is strong. */
@Composable
private fun Modifier.strengthLine(judged: NorthstarStrength): Modifier {
    val colors = Northstar.colors
    val light = Northstar.light
    val far = animateFloatAsState(judged.progress.coerceIn(0f, 1f), Northstar.motion.gentle(), label = "strength")
    val star = animateFloatAsState(if (judged.enough) 1f else 0f, Northstar.motion.snappy(), label = "star")
    return drawWithCache {
        val rest = SolidColor(colors.lineStrong)
        val lit = Brush.horizontalGradient(listOf(colors.accent.copy(alpha = .2f), colors.accent))
        onDrawBehind {
            val u = 1.dp.toPx()
            // The star is where the line ends, so none of it shows past the star.
            val end = Offset(size.width - 12 * u * star.value.coerceIn(0f, 1f), size.height - u / 2)
            line(rest, size.height, u, width = end.x)
            // Stretched, not uncovered: its end is always the brightest part.
            scale(far.value.coerceIn(0f, 1f) * end.x / size.width, 1f, Offset(0f, size.height)) { line(lit, size.height + u / 2, 2 * u) }
            halo(light.star, end, 24 * u, alpha = star.value)
            star(end, 24 * u, colors.accent, star.value, ground = colors.background)
        }
    }
}

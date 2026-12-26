package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

// The steps inside one task: each is written in place, and a last line takes the next one.

/**
 * One step: its check, and its words, which are changed where they stand. While they are, a cross takes it away.
 *
 * @param label what it is, for a screen reader: "Step".
 */
@Composable
public fun NorthstarStep(
    state: TextFieldState,
    done: Boolean,
    onDoneChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
    removeLabel: String = "Remove",
) {
    var writing by remember { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().onFocusChanged { writing = it.hasFocus },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The circle stands on the page's edge, and its touch area past it.
        NorthstarCheck(done, onDoneChange, state.text.toString().ifBlank { label }, Modifier.offset(x = (-11).dp))
        NorthstarInlineField(
            state, label,
            Modifier.weight(1f).offset(x = (-11).dp).semantics {
                if (onRemove != null) customActions = listOf(CustomAccessibilityAction(removeLabel) { onRemove(); true })
            },
            struck = done,
        )
        if (onRemove != null) {
            AnimatedVisibility(writing, enter = fadeIn(Northstar.motion.fade()), exit = fadeOut(Northstar.motion.fade())) {
                NorthstarIconButton(NorthstarIcons.Close, removeLabel, onRemove, Modifier.offset(x = 13.dp))
            }
        }
    }
}

/**
 * A line that takes one thing after another: the keyboard's action adds it and stays for the next. It also adds what
 * was typed when the reader goes on to something else.
 *
 * @param state for a form that has to look whether something is still in it when it is saved.
 */
@Composable
public fun NorthstarAddField(
    placeholder: String,
    onAdd: (String) -> Unit,
    modifier: Modifier = Modifier,
    state: TextFieldState = rememberTextFieldState(),
) {
    fun add() {
        val text = state.text.trim().toString()
        if (text.isEmpty()) return
        state.clearText()
        onAdd(text)
    }
    NorthstarInlineField(state, placeholder, modifier.onFocusChanged { if (!it.hasFocus) add() }, placeholder, imeAction = ImeAction.Next, onKeyboardAction = { add() })
}

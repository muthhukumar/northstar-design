package com.muthukumar.northstar.design

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * One part of a [NorthstarSentence] that you fill in.
 *
 * @param text what it says now, or null while it is empty.
 * @param hint what it says while it is empty: "do something".
 * @param answer the field or the choices that fill it, shown under the sentence while this part is active.
 */
public class NorthstarBlank(
    internal val text: String?,
    internal val hint: String,
    internal val answer: @Composable ColumnScope.() -> Unit,
)

/**
 * A form you read instead of fill in: one sentence, with the parts you can change underlined. Tapping one lights it
 * and shows how to answer it below.
 *
 * @param template the sentence, with each blank's name in braces: "Remind me to {what} {day}." Translate it whole, so
 * every language can put the blanks in its own order.
 * @param active the name of the blank being answered, or null for none.
 */
@Composable
public fun NorthstarSentence(
    template: String,
    blanks: Map<String, NorthstarBlank>,
    active: String?,
    onActiveChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Northstar.colors
    Column(modifier.fillMaxWidth()) {
        LinkedText(
            template,
            blanks.mapValues { (name, blank) ->
                val text = blank.text?.takeIf { it.isNotBlank() }
                Linked(text ?: blank.hint, if (text == null) colors.textSecondary else colors.text, if (name == active) Mark.Lit else Mark.Rest)
            },
            onActiveChange,
            Northstar.type.title.copy(fontSize = 24.sp, lineHeight = 44.sp, fontWeight = FontWeight.Medium, color = colors.textTertiary),
        )
        AnimatedContent(
            active,
            Modifier.padding(top = Northstar.space.xl),
            transitionSpec = { fadeIn(NorthstarMotion.fade()) togetherWith fadeOut(NorthstarMotion.fade()) },
            label = "answer",
        ) { name -> Column(Modifier.fillMaxWidth()) { blanks[name]?.answer?.invoke(this) } }
    }
}

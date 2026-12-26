package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Colours for telling a reader's own things apart: projects, calendars. They are only ever a small [NorthstarRing]; the
 * star, and what is on or next, stays gold. The order is fixed, so that neighbours differ to a colour-blind eye too.
 */
public enum class NorthstarHue(internal val dark: Long, internal val light: Long) {
    Crimson(0xFFD13F59, 0xFFB01E3C),
    Teal(0xFF0FA3A0, 0xFF008A7C),
    Violet(0xFF8B66E0, 0xFF6A3FC0),
    Copper(0xFFC5701A, 0xFFA3560C),
    Blue(0xFF3A7FE0, 0xFF1F56B8),
    Magenta(0xFFD255A0, 0xFFAD2F7C),
    Green(0xFF3C9C50, 0xFF237A35),
    Graphite(0xFFAAAAAA, 0xFF4A4A4A),
}

/** [hue] as it reads on this theme's ground. */
public fun NorthstarColors.hue(hue: NorthstarHue): Color = Color(if (isDark) hue.dark else hue.light)

/** The colour of something. Each is shown the way it will be used, as a circle partly filled. */
@Composable
public fun NorthstarHuePicker(
    selected: NorthstarHue?,
    onSelect: (NorthstarHue) -> Unit,
    modifier: Modifier = Modifier,
    name: (NorthstarHue) -> String = { it.name },
) {
    val colors = Northstar.colors
    val haptics = Northstar.haptics
    Column(modifier.fillMaxWidth().selectableGroup()) {
        NorthstarHue.entries.chunked(4).forEach { four ->
            Row(Modifier.fillMaxWidth()) {
                four.forEach { hue ->
                    val here = hue == selected
                    val source = remember { MutableInteractionSource() }
                    val on = animateFloatAsState(if (here) 1f else 0f, Northstar.motion.snappy(), label = "ring")
                    val ink by animateColorAsState(if (here) colors.text else colors.textTertiary, Northstar.motion.fade(), label = "ink")
                    Column(
                        Modifier
                            .weight(1f)
                            .focusRing(source, 10.dp)
                            .selectable(here, source, indication = null, role = Role.RadioButton) {
                                haptics.tick()
                                onSelect(hue)
                            }
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 2.dp, vertical = Northstar.space.s),
                        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val color = colors.hue(hue)
                        NorthstarRing(
                            .6f, "",
                            Modifier.clearAndSetSemantics {}.drawBehind {
                                val t = on.value.coerceIn(0f, 1f)
                                if (t > 0f) drawCircle(color, size.width / 2 + 3.75f * density * t, alpha = t, style = Stroke(1.5f * density))
                            },
                            size = 22.dp, color = color,
                        )
                        val text = name(hue)
                        val style = Northstar.type.overline.copy(letterSpacing = Northstar.type.body.letterSpacing, fontWeight = if (here) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
                        NorthstarText(text, style = style.fitting(text, 72.dp), color = ink, maxLines = 1)
                    }
                }
            }
        }
    }
}

package com.muthukumar.northstar.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

// Icon tools leave out the spaces after an arc's two flags, and write several arcs after one letter:
// "a4 4 0 100 8 4 4 0 000-8". Compose draws the first of those and silently drops the rest, so the spaces go back in.
private const val NUMBER = """[-+]?(?:\d+\.?\d*|\.\d+)"""
private val Arc = Regex("""($NUMBER)[\s,]*($NUMBER)[\s,]*($NUMBER)[\s,]*([01])[\s,]*([01])[\s,]*($NUMBER)[\s,]*($NUMBER)""")
private val Arcs = Regex("[aA][^a-zA-Z]*")

internal fun spaced(path: String): String = Arcs.replace(path) { arc -> arc.value.take(1) + Arc.replace(arc.value.drop(1), "$1 $2 $3 $4 $5 $6 $7 ") }

/** An icon drawn as Northstar draws them: [path] on a 24 by 24 grid, as an open line. Lucide's icons fit as they are. */
public fun northstarIcon(path: String, stroke: Float = 1.75f): ImageVector =
    ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            addPathNodes(spaced(path)),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        .build()

/** The icons Northstar itself needs. An app makes its own with [northstarIcon]. */
public object NorthstarIcons {
    public val Add: ImageVector = northstarIcon("M5 12h14M12 5v14")
    public val Back: ImageVector = northstarIcon("M19 12H5M12 19l-7-7 7-7")
    public val Previous: ImageVector = northstarIcon("M15 18l-6-6 6-6")
    public val Next: ImageVector = northstarIcon("M9 18l6-6-6-6")
    public val Search: ImageVector = northstarIcon("M11 3a8 8 0 100 16 8 8 0 000-16ZM21 21l-4.3-4.3")
    public val Close: ImageVector = northstarIcon("M18 6L6 18M6 6l12 12")
    public val More: ImageVector = northstarIcon("M5 12h.01M12 12h.01M19 12h.01", stroke = 3f)
    internal val Grip: ImageVector = northstarIcon("M5 9.5h14M5 14.5h14")
}

/** An icon in one colour. It says nothing to a screen reader: whatever holds it must. */
@Composable
public fun NorthstarIcon(icon: ImageVector, modifier: Modifier = Modifier, color: Color = Northstar.colors.text, size: Dp = 22.dp) {
    Image(rememberVectorPainter(icon), contentDescription = null, modifier.size(size), colorFilter = ColorFilter.tint(color))
}

/**
 * An icon you can press. Light and a short line gather under it while it is on or held.
 *
 * @param label what it does, for a screen reader.
 * @param selected whether it is on, or null if it only does something.
 * @param hasNew marks it with a small star. Say so in [label] too.
 */
@Composable
public fun NorthstarIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    hasNew: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = Northstar.colors
    val light = Northstar.light
    val haptics = Northstar.haptics
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val on = animateFloatAsState(if (pressed || selected == true) 1f else 0f, Northstar.motion.snappy(), label = "light")
    val ink by animateColorAsState(if (selected == true) colors.text else colors.textSecondary, Northstar.motion.fade(), label = "ink")
    val action = if (selected == null) {
        Modifier.clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(selected, source, indication = null, enabled = enabled, role = Role.Switch) {
            haptics.toggle(it)
            onClick()
        }
    }
    Box(
        modifier
            .size(48.dp)
            .focusRing(source, 10.dp)
            .then(action)
            .semantics { contentDescription = label }
            .graphicsLayer { alpha = if (enabled) 1f else DISABLED }
            .drawWithCache {
                val u = 1.dp.toPx()
                val foot = Offset(size.width / 2, 44 * u)
                val beam = beam(colors.accent, size.width)
                onDrawWithContent {
                    val t = on.value.coerceIn(0f, 1f)
                    val half = size.width / 2 * lerp(.4f, 1f, on.value)
                    pool(light.mid, foot, half, 34 * u, t)
                    line(beam, foot.y, 2 * u, foot.x - half, half * 2, t)
                    drawContent()
                    if (hasNew) star(Offset(34.5f * u, 14.5f * u), 15 * u, colors.accent, ground = colors.background)
                }
            },
        contentAlignment = Alignment.Center,
    ) { NorthstarIcon(icon, color = ink) }
}

package com.muthukumar.northstar.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

// What fills the screen, and what any part of it can put in front.

/** Long enough for anything that opens over a screen to have left it. */
private const val LEAVE = 600L

@Stable
private class Front(val content: State<@Composable BoxScope.(NorthstarBackdrop) -> Unit>) {
    var left by mutableStateOf(false)
}

@Stable
private class Stage {
    val front = mutableStateListOf<Front>()
}

private val LocalStage = staticCompositionLocalOf<Stage?> { null }

/** True for what a page put in front, once that page itself has gone. It then closes, whatever its `open` says. */
internal val LocalLeft = compositionLocalOf { false }

/**
 * The box that fills the screen. Anything in [content], however deep, can open a sheet, a dialog or a [NorthstarAnswerBar]
 * over all of it with [NorthstarInFront].
 *
 * @param backdrop what they blur: [content].
 */
@Composable
public fun NorthstarStage(modifier: Modifier = Modifier, backdrop: NorthstarBackdrop = rememberNorthstarBackdrop(), content: @Composable BoxScope.() -> Unit) {
    val stage = remember { Stage() }
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalStage provides stage) {
            Box(Modifier.fillMaxSize().northstarBackdrop(backdrop), content = content)
            for (front in stage.front) key(front) {
                val show by front.content
                CompositionLocalProvider(LocalLeft provides front.left) { show(backdrop) }
                if (front.left) {
                    LaunchedEffect(Unit) {
                        delay(LEAVE)
                        stage.front -= front
                    }
                }
            }
        }
    }
}

/**
 * Puts [content] over the whole [NorthstarStage] this is in, from any page or row inside it. Give it the sheets a page can
 * open, each with the backdrop it is handed. They close by themselves if the page goes.
 */
@Composable
public fun NorthstarInFront(content: @Composable BoxScope.(backdrop: NorthstarBackdrop) -> Unit) {
    val stage = checkNotNull(LocalStage.current) { "NorthstarInFront needs a NorthstarStage around it" }
    val now = rememberUpdatedState(content)
    DisposableEffect(stage) {
        val front = Front(now)
        stage.front += front
        onDispose { front.left = true }
    }
}

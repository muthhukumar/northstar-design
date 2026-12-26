package com.muthukumar.northstar.design.demo

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.muthukumar.northstar.design.Northstar
import com.muthukumar.northstar.design.NorthstarAddButtonSpace
import com.muthukumar.northstar.design.NorthstarMenuHost
import com.muthukumar.northstar.design.NorthstarMotion
import com.muthukumar.northstar.design.NorthstarNavBar
import com.muthukumar.northstar.design.NorthstarNavItem
import com.muthukumar.northstar.design.NorthstarNoticeHost
import com.muthukumar.northstar.design.NorthstarSelectionAction
import com.muthukumar.northstar.design.NorthstarSelectionBar
import com.muthukumar.northstar.design.NorthstarTheme
import com.muthukumar.northstar.design.northstarBackdrop
import com.muthukumar.northstar.design.northstarIcon
import com.muthukumar.northstar.design.northstarNavBarHeight
import com.muthukumar.northstar.design.northstarSelectionBarHeight
import com.muthukumar.northstar.design.rememberNorthstarBackdrop

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val dark = Demo.dark ?: isSystemInDarkTheme()
            LaunchedEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(TRANSPARENT) else SystemBarStyle.light(TRANSPARENT, TRANSPARENT)
                enableEdgeToEdge(style, style)
            }
            NorthstarTheme(dark = dark, reduceMotion = Demo.still) { App() }
        }
    }
}

/** Lucide icons, for the bar. */
private val Sun = northstarIcon("M12 8a4 4 0 100 8 4 4 0 000-8ZM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M6.3 17.7l-1.4 1.4M19.1 4.9l-1.4 1.4")
private val Folder = northstarIcon("M20 20a2 2 0 002-2V8a2 2 0 00-2-2h-7.9a2 2 0 01-1.7-.9L9.6 3.9A2 2 0 007.9 3H4a2 2 0 00-2 2v13a2 2 0 002 2Z")
private val Layers = northstarIcon("M12 3L2 8l10 5 10-5ZM2 13l10 5 10-5")
private val Tick = northstarIcon("M12 2a10 10 0 100 20 10 10 0 000-20ZM9 12l2 2 4-4")
private val Forward = northstarIcon("M8 2v4M16 2v4M5 4h14a2 2 0 012 2v14a2 2 0 01-2 2H5a2 2 0 01-2-2V6a2 2 0 012-2ZM3 10h18M10 14l2 2-2 2")
private val Bin = northstarIcon("M3 6h18M19 6v14a2 2 0 01-2 2H7a2 2 0 01-2-2V6M8 6V4a2 2 0 012-2h4a2 2 0 012 2v2M10 11v6M14 11v6")
private val Places = listOf(NorthstarNavItem("Today", Sun), NorthstarNavItem("Browse", Folder), NorthstarNavItem("Parts", Layers))

@Composable
private fun App() {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pages = rememberSaveableStateHolder()
    val backdrop = rememberNorthstarBackdrop()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val picking = Demo.picked != null
    val bar = if (picking) northstarSelectionBarHeight() else northstarNavBarHeight()
    val covered = PaddingValues(top = top, bottom = bar)
    BackHandler(picking) { Demo.picked = null }
    Box(Modifier.fillMaxSize().background(Northstar.colors.background)) {
        Box(Modifier.fillMaxSize().northstarBackdrop(backdrop).background(Northstar.colors.background)) {
            pages.SaveableStateProvider(page) {
                val list = PaddingValues(top = top, bottom = bar + if (picking) 0.dp else NorthstarAddButtonSpace)
                when (page) {
                    0 -> TodayPage(list)
                    1 -> Browse(list)
                    else -> Parts(list)
                }
            }
            // One bar goes down as the other comes up.
            AnimatedContent(
                picking, Modifier.align(Alignment.BottomCenter),
                transitionSpec = { slideInVertically(NorthstarMotion.gentle()) { it } togetherWith slideOutVertically(NorthstarMotion.gentle()) { it } using SizeTransform(clip = false) },
                contentAlignment = Alignment.BottomCenter, label = "bar",
            ) { select ->
                if (select) PickedBar() else NorthstarNavBar(Places, page, { page = it }, addLabel = "New task") { Demo.adding = true }
            }
        }
        NorthstarNoticeHost(Demo.notices, contentPadding = covered, lift = if (picking) 0.dp else NorthstarAddButtonSpace, backdrop = backdrop)
        NorthstarMenuHost(Demo.menu, backdrop = backdrop)
        NewTask(backdrop)
        EditTask(backdrop)
        SearchTasks(backdrop)
        MoveTask(backdrop)
        EmptyTrash(backdrop)
    }
}

/** What can be done to every picked task at once. */
@Composable
private fun PickedBar() {
    val count = Demo.picked?.size ?: 0
    NorthstarSelectionBar(
        "$count selected",
        listOf(
            NorthstarSelectionAction("Done", Tick) { Demo.changePicked("done") { it.copy(done = true) } },
            NorthstarSelectionAction("Tomorrow", Forward) { Demo.changePicked("moved to tomorrow") { it.copy(day = Tomorrow) } },
            NorthstarSelectionAction("Trash", Bin, danger = true) { Demo.changePicked("moved to Trash") { it.copy(trashed = true) } },
        ),
        onClose = { Demo.picked = null },
    )
}

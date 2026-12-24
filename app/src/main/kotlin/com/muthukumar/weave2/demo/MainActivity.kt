package com.muthukumar.weave2.demo

import android.graphics.Color.TRANSPARENT
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveAddButtonSpace
import com.muthukumar.weave2.WeaveMenuHost
import com.muthukumar.weave2.WeaveNavBar
import com.muthukumar.weave2.WeaveNavItem
import com.muthukumar.weave2.WeaveNoticeHost
import com.muthukumar.weave2.WeaveTheme
import com.muthukumar.weave2.rememberWeaveBackdrop
import com.muthukumar.weave2.weaveBackdrop
import com.muthukumar.weave2.weaveIcon
import com.muthukumar.weave2.weaveNavBarHeight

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
            WeaveTheme(dark = dark) { App() }
        }
    }
}

/** Lucide icons, for the bar. */
private val Sun = weaveIcon("M12 8a4 4 0 100 8 4 4 0 000-8ZM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M6.3 17.7l-1.4 1.4M19.1 4.9l-1.4 1.4")
private val Folder = weaveIcon("M20 20a2 2 0 002-2V8a2 2 0 00-2-2h-7.9a2 2 0 01-1.7-.9L9.6 3.9A2 2 0 007.9 3H4a2 2 0 00-2 2v13a2 2 0 002 2Z")
private val Layers = weaveIcon("M12 3L2 8l10 5 10-5ZM2 13l10 5 10-5")
private val Places = listOf(WeaveNavItem("Today", Sun), WeaveNavItem("Browse", Folder), WeaveNavItem("Parts", Layers))

@Composable
private fun App() {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val pages = rememberSaveableStateHolder()
    val backdrop = rememberWeaveBackdrop()
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val covered = PaddingValues(top = top, bottom = weaveNavBarHeight())
    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
        Box(Modifier.fillMaxSize().weaveBackdrop(backdrop).background(Weave.colors.background)) {
            pages.SaveableStateProvider(page) {
                val list = PaddingValues(top = top, bottom = weaveNavBarHeight() + WeaveAddButtonSpace)
                when (page) {
                    0 -> TodayPage(list)
                    1 -> Browse(list)
                    else -> Parts(list)
                }
            }
            WeaveNavBar(Places, page, { page = it }, Modifier.align(Alignment.BottomCenter), addLabel = "New task") { Demo.adding = true }
        }
        WeaveNoticeHost(Demo.notices, contentPadding = covered, lift = WeaveAddButtonSpace, backdrop = backdrop)
        WeaveMenuHost(Demo.menu, backdrop = backdrop)
        NewTask(backdrop)
        SearchTasks(backdrop)
        MoveTask(backdrop)
        EmptyTrash(backdrop)
    }
}

package com.muthukumar.weave2.demo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave2.Weave
import com.muthukumar.weave2.WeaveBanner
import com.muthukumar.weave2.WeaveButton
import com.muthukumar.weave2.WeaveButtonKind
import com.muthukumar.weave2.WeaveCheck
import com.muthukumar.weave2.WeaveEmptyState
import com.muthukumar.weave2.WeaveFilterTag
import com.muthukumar.weave2.WeaveHorizon
import com.muthukumar.weave2.WeaveIconButton
import com.muthukumar.weave2.WeaveIcons
import com.muthukumar.weave2.WeaveLoadingRows
import com.muthukumar.weave2.WeavePasswordField
import com.muthukumar.weave2.WeavePriority
import com.muthukumar.weave2.WeaveRing
import com.muthukumar.weave2.WeaveRow
import com.muthukumar.weave2.WeaveSectionHeader
import com.muthukumar.weave2.WeaveSlider
import com.muthukumar.weave2.WeaveStepper
import com.muthukumar.weave2.WeaveSwitchRow
import com.muthukumar.weave2.WeaveText
import com.muthukumar.weave2.WeaveTextField
import com.muthukumar.weave2.WeaveViewSwitcher
import com.muthukumar.weave2.weaveIcon
import com.muthukumar.weave2.weaveStrength
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Flag = weaveIcon("M4 22V4a1 1 0 011-1h13l-3 5 3 5H4")
private val Bell = weaveIcon("M10.3 21a2 2 0 003.4 0M3.3 15.3A1 1 0 004 17h16a1 1 0 00.7-1.7C19.4 14 18 12.5 18 8A6 6 0 006 8c0 4.5-1.4 6-2.7 7.3Z")

/** Every component in every state, and the switches for the whole app's look. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Parts(covered: PaddingValues) {
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(covered).padding(horizontal = Weave.space.page),
    ) {
        WeaveText("Parts", Modifier.padding(top = Weave.space.xl), Weave.type.display)

        Part("Look") {
            val dark = Demo.dark ?: isSystemInDarkTheme()
            WeaveSwitchRow("Dark", dark, { Demo.dark = it }, detail = "True black")
            WeaveSwitchRow("Off and not available", false, {}, enabled = false)
        }
        Part("Button") {
            var working by remember { mutableStateOf(false) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.m), verticalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("Plan my day", { working = true; scope.launch { delay(2400); working = false } }, working = working)
                WeaveButton("Not now", {}, kind = WeaveButtonKind.Quiet)
                WeaveButton("Empty Trash", {}, kind = WeaveButtonKind.Danger)
                WeaveButton("Offline", {}, kind = WeaveButtonKind.Quiet, enabled = false)
            }
        }
        Part("Icon button") {
            var on by remember { mutableStateOf(true) }
            Row {
                WeaveIconButton(Flag, "Flag", { on = !on }, selected = on)
                WeaveIconButton(Bell, "Reminders, 1 new", {}, hasNew = true)
                WeaveIconButton(WeaveIcons.More, "More", {})
                WeaveIconButton(WeaveIcons.Close, "Not available", {}, enabled = false)
            }
        }
        Part("Section header") {
            WeaveSectionHeader("Now", now = true, count = "5")
            WeaveSectionHeader("From earlier", action = "Move to today")
        }
        Part("Plain row") {
            WeaveRow("Morning reminder", value = "09:00") {}
            WeaveRow("Shared with the people who live here and anyone they invite", value = "4 people") {}
            WeaveRow("Not available", value = "Off", enabled = false) {}
            WeaveRow("Version", value = "2.0")
        }
        Part("Check") {
            Row {
                WeavePriority.entries.forEach { priority ->
                    var on by remember { mutableStateOf(false) }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        WeaveCheck(on, { on = it }, "${priority.name} priority", priority = priority)
                        WeaveText(priority.name, style = Weave.type.small, color = Weave.colors.textSecondary)
                    }
                }
            }
        }
        Part("View switcher") {
            var view by rememberSaveable { mutableIntStateOf(0) }
            WeaveViewSwitcher(listOf("List", "Board", "Calendar", "Timeline"), view, { view = it })
        }
        Part("Filters") {
            var on by remember { mutableStateOf(setOf("Home", "Health")) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.s)) {
                listOf("Home", "Work", "Health", "Family", "Travel", "Errands", "Learning").forEach { name ->
                    WeaveFilterTag(name, name in on, { on = if (it) on + name else on - name })
                }
            }
        }
        Part("Text field") {
            val title = rememberTextFieldState("Send the rent receipt")
            val notes = rememberTextFieldState()
            val email = rememberTextFieldState("you@example")
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.l)) {
                WeaveTextField(title, "Title")
                WeaveTextField(notes, "Notes", placeholder = "Add a note", lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5))
                WeaveTextField(email, "Email", error = if (email.text.endsWith(".com")) null else "Add the ending, such as .com")
                WeaveTextField(rememberTextFieldState("Set by your school"), "Account", enabled = false)
            }
        }
        Part("Password") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.l)) {
                WeavePasswordField(rememberTextFieldState("monsoon"), "New password", strength = ::weaveStrength)
                WeavePasswordField(rememberTextFieldState("monsoon42"), "Password", error = "That isn’t the password for this account")
            }
        }
        Part("Focus: slider and ring") {
            var length by rememberSaveable { mutableIntStateOf(25) }
            var gone by rememberSaveable { mutableIntStateOf(15) }
            WeaveSlider(length, { length = it; gone = gone.coerceAtMost(it) }, 5..90 step 5, "Focus for", text = { "$it min" })
            val left = length - gone
            WeaveRing(
                gone / length.toFloat(), "Focus, $left minutes left", Modifier.padding(vertical = Weave.space.l).align(Alignment.CenterHorizontally),
                title = if (left == 0) "Done" else "$left:00", detail = if (left == 0) "$length minutes" else "left of $length",
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("5 min back", { gone = (gone - 5).coerceAtLeast(0) }, kind = WeaveButtonKind.Quiet, enabled = gone > 0)
                WeaveButton("5 min on", { gone = (gone + 5).coerceAtMost(length) }, kind = WeaveButtonKind.Quiet, enabled = left > 0)
            }
        }
        Part("Stepper") {
            var days by rememberSaveable { mutableIntStateOf(3) }
            WeaveStepper(days, { days = it }, 1..12, "Repeat every", unit = { if (it == 1) "day" else "days" })
        }
        Part("Trouble") {
            WeaveSwitchRow("Offline", Demo.offline, { Demo.offline = it }, detail = "Shows a banner on Today")
            WeaveSwitchRow("Today won’t load", Demo.broken, { Demo.broken = it }, detail = "Shows its error page")
            var stopped by rememberSaveable { mutableStateOf(true) }
            WeaveBanner(stopped, "Sync stopped", "Your password changed. Sign in to go on.", action = "Sign in", serious = true) { stopped = false }
        }
        Part("Progress") {
            var done by rememberSaveable { mutableIntStateOf(3) }
            WeaveHorizon(done / 8f, "$done of 8 done")
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.m)) {
                WeaveButton("Complete one", { done = (done + 1).coerceAtMost(8) }, kind = WeaveButtonKind.Quiet)
                WeaveButton("Undo one", { done = (done - 1).coerceAtLeast(0) }, kind = WeaveButtonKind.Quiet)
            }
        }
        Part("Loading") { WeaveLoadingRows("Loading your day", rows = 4) }
        Part("Notice") {
            WeaveText("In a list, the row itself becomes the notice. With no row to change, it floats.", style = Weave.type.small, color = Weave.colors.textSecondary)
            WeaveButton("Delete something", { Demo.notices.show("Reply to the school", "Moved to Trash", "Undo") {} }, kind = WeaveButtonKind.Quiet)
        }
        Part("Empty state") {
            WeaveEmptyState("All clear for today", "8 done. Tomorrow has 3 waiting.") { WeaveButton("See tomorrow", {}, kind = WeaveButtonKind.Quiet) }
        }
    }
}

@Composable
private fun Part(name: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = Weave.space.xxl, bottom = Weave.space.xs)) {
        WeaveText(name.uppercase(), Modifier.padding(bottom = Weave.space.m), Weave.type.overline, Weave.colors.textTertiary)
        content()
    }
}

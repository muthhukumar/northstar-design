package com.muthukumar.northstar.design.testing

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp

/** What a screen must never do, as named in every [assertA11y] message. */
private const val RULE_ROLE_OR_LABEL = "clickable without a role or label"
private const val RULE_IMAGE_DESCRIPTION = "image without a description that is not hidden"
private const val RULE_TOUCH_TARGET = "touch target smaller than 48dp"
private const val RULE_TEXT_CLIPPED = "text clipped at the current font scale"
private const val RULE_FOCUS_ORDER = "duplicate focus order"
private const val RULE_ANNOUNCEMENT = "announcement with no size"

/** The smallest thing a finger can be asked to hit. */
private val TOUCH_MIN = 48.dp

/** Bounds are pixels and come back rounded down; half a pixel is rounding, not a design choice. */
private const val PIXEL_SLACK = 0.5f

/**
 * Fails when what is on screen breaks one of these rules, naming every problem at once, each with its fix. It looks in
 * every window, dialogs too, and skips what is hidden from a screen reader.
 *
 * 1. What takes a tap says what it is (a role) and what it does (its text or a description), also while it is off. A link
 *    in a sentence is part of its text, and neither this nor the third rule is for it.
 * 2. An image is described, or hidden when it only decorates.
 * 3. What takes a tap is at least 48dp, or its tap target reaches 48dp without touching another control.
 * 4. Text is never cut off, unless its last line ends in an ellipsis on purpose.
 * 5. No two nodes in one group share a place in the reading order.
 * 6. An announcement has a size: Android never offers one of 0dp, so nothing would be said.
 */
fun ComposeContentTestRule.assertA11y() {
    waitForIdle()
    val roots = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().filter { it.layoutInfo.isAttached }
    if (roots.isEmpty()) {
        throw AssertionError(
            "assertA11y found no composed content to check, so it would pass silently. " +
                "Fix: set the content before it.",
        )
    }
    val checker = A11yChecker()
    for (root in roots) checker.node(root, hidden = false)
    checker.touchTargets()
    for (root in roots) checker.focusOrder(root, hidden = false)
    if (checker.problems.isNotEmpty()) {
        throw AssertionError(
            buildString {
                append("assertA11y found ${checker.problems.size} accessibility problem")
                append(if (checker.problems.size == 1) ":" else "s:")
                for (problem in checker.problems) append("\n  - ").append(problem)
            },
        )
    }
}

/** One walk of the tree: rules 1, 2 and 4 on the way down, then rules 3 and 5 over what was collected. */
private class A11yChecker {
    val problems = mutableListOf<String>()
    private val clickables = mutableListOf<SemanticsNode>()

    fun node(node: SemanticsNode, hidden: Boolean) {
        val config = node.config
        val hiddenHere = hidden || config.hiddenFromA11y()
        if (!hiddenHere) {
            val onClick = config.getOrNull(SemanticsActions.OnClick)
            // A text field answers a tap to place the cursor; it is labelled by its field semantics, not by a role.
            val textField = config.getOrNull(SemanticsProperties.EditableText) != null || config.getOrNull(SemanticsActions.SetText) != null
            if (onClick != null && !textField && !config.isLink()) {
                clickables += node
                if (config.getOrNull(SemanticsProperties.Role) == null) {
                    problems += problem(
                        RULE_ROLE_OR_LABEL, node, "it takes a tap but names no role.",
                        "pass a role (Button, Checkbox, RadioButton or Tab) to clickable, toggleable or selectable.",
                    )
                }
                if (label(node).isEmpty()) {
                    problems += problem(
                        RULE_ROLE_OR_LABEL, node, "it takes a tap but has no text and no content description.",
                        "give it a label: its text, or contentDescription for an icon-only control. A disabled control still needs one.",
                    )
                }
            }
            if (config.getOrNull(SemanticsProperties.Role) == Role.Image) {
                val described = config.getOrNull(SemanticsProperties.ContentDescription)?.any { it.isNotBlank() } == true
                if (!described) {
                    problems += problem(
                        RULE_IMAGE_DESCRIPTION, node, "it is an image with no content description.",
                        "describe what it shows, or hide it with hideFromAccessibility() when it is decorative.",
                    )
                }
            }
            checkText(node)
            if (config.getOrNull(SemanticsProperties.LiveRegion) != null && (node.size.width == 0 || node.size.height == 0) && label(node).isNotEmpty()) {
                problems += problem(
                    RULE_ANNOUNCEMENT, node, "it is an announcement (live region) with no size, so Android never offers it and nothing is said.",
                    "put the live region on something that is drawn, such as the dots, the banner or the cover that stops touches.",
                )
            }
        }
        for (child in node.children) node(child, hiddenHere)
    }

    /** Rule 3: the node's own size, or its extended tap target when that target is not shared with a neighbour. */
    fun touchTargets() {
        for (node in clickables) checkTouchTarget(node)
    }

    private fun checkTouchTarget(node: SemanticsNode) {
        val size = node.size
        if (size.width <= 0 || size.height <= 0) return
        val density = node.layoutInfo.density.density
        val min = TOUCH_MIN.value * density
        if (size.width >= min - PIXEL_SLACK && size.height >= min - PIXEL_SLACK) return
        val touch = node.touchBoundsInRoot
        if (touch.width < min - PIXEL_SLACK || touch.height < min - PIXEL_SLACK) {
            problems += problem(
                RULE_TOUCH_TARGET, node,
                "it is ${round(size.width / density)}×${round(size.height / density)}dp and its tap target is not extended to 48dp.",
                "make the tap target at least 48dp with sizeIn(minWidth, minHeight), and keep the visual smaller inside it.",
            )
            return
        }
        val neighbour = clickables.firstOrNull { other ->
            // Bounds belong to a window: the screen behind a dialog is not a neighbour of the dialog.
            other !== node && other.root === node.root &&
                other.boundsInRoot.width > 0 && other.boundsInRoot.height > 0 &&
                !isAncestor(node, other) && !isAncestor(other, node) &&
                touch.overlaps(other.boundsInRoot)
        }
        if (neighbour != null) {
            problems += problem(
                RULE_TOUCH_TARGET, node,
                "its 48dp tap target reaches into the own bounds of ${describe(neighbour)}, so the two targets overlap.",
                "space the controls so their extended targets do not overlap, or give this one a visual of its own 48dp.",
            )
        }
    }

    /** Rule 5: two non-zero traversal indexes in one traversal group; a nested group is its own namespace. */
    fun focusOrder(group: SemanticsNode, hidden: Boolean) {
        if (hidden || group.config.hiddenFromA11y()) return
        val seen = mutableMapOf<Float, SemanticsNode>()
        fun collect(node: SemanticsNode) {
            for (child in node.children) {
                if (child.config.hiddenFromA11y()) continue
                if (child.config.getOrNull(SemanticsProperties.IsTraversalGroup) == true) {
                    focusOrder(child, hidden = false)
                    continue
                }
                val index = child.config.getOrNull(SemanticsProperties.TraversalIndex)
                if (index != null && index != 0f) {
                    val first = seen.putIfAbsent(index, child)
                    if (first != null) {
                        problems += problem(
                            RULE_FOCUS_ORDER, child,
                            "it shares traversalIndex ${index.toInt()} with ${describe(first)} in the same traversal group.",
                            "give each node its own traversalIndex, or leave one at 0 and let the layout order do the work.",
                        )
                    }
                }
                collect(child)
            }
        }
        collect(group)
    }

    /** Rule 4: a text that overflowed its height without an ellipsis lost words; one-line labels may ellipsize. */
    private fun checkText(node: SemanticsNode) {
        val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return
        val layouts = mutableListOf<TextLayoutResult>()
        val _ = action(layouts)
        val layout = layouts.lastOrNull() ?: return
        val clipped = layout.didOverflowHeight && !layout.isLineEllipsized((layout.lineCount - 1).coerceAtLeast(0))
        if (clipped) {
            val density = node.layoutInfo.density.density
            problems += problem(
                RULE_TEXT_CLIPPED, node,
                "it needs ${layout.lineCount} line(s) but was given ${round(layout.size.height / density)}dp.",
                "let the text grow (no fixed height, no maxLines it cannot fit), or set overflow = TextOverflow.Ellipsis and maxLines so the last line ends in an ellipsis.",
            )
        }
    }
}

/**
 * A link inside a text. Android reads it as part of that text and offers it from there, and in a sentence it is as tall as
 * its line, so it has no words, role or 48dp of its own.
 */
private fun SemanticsConfiguration.isLink(): Boolean = any { (key, _) -> key.name == "LinkTestMarker" }

/** A node is hidden from accessibility through either property: the current one or the one it replaces. */
@Suppress("DEPRECATION")
private fun SemanticsConfiguration.hiddenFromA11y(): Boolean =
    getOrNull(SemanticsProperties.HideFromAccessibility) != null || getOrNull(SemanticsProperties.InvisibleToUser) != null

/**
 * True when [ancestor] is on [node]'s parent chain: an extended target may reach into its own container. Compared by
 * id because `parent` hands back a fresh `SemanticsNode` for the same node on every read.
 */
private fun isAncestor(ancestor: SemanticsNode, node: SemanticsNode): Boolean {
    if (ancestor.root !== node.root) return false
    var parent = node.parent
    while (parent != null) {
        if (parent.id == ancestor.id) return true
        parent = parent.parent
    }
    return false
}

/**
 * The node's own text, or failing that its descendants' — the words a screen reader would read for it in the merged
 * tree. Empty when the node says nothing at all.
 */
private fun label(node: SemanticsNode): String {
    val words = mutableListOf<String>()
    fun collect(n: SemanticsNode) {
        val config = n.config
        config.getOrNull(SemanticsProperties.Text)?.forEach { if (it.text.isNotBlank()) words += it.text }
        config.getOrNull(SemanticsProperties.ContentDescription)?.forEach { if (it.isNotBlank()) words += it }
        config.getOrNull(SemanticsProperties.EditableText)?.let { if (it.text.isNotBlank()) words += it.text }
        for (child in n.children) collect(child)
    }
    collect(node)
    return words.joinToString(" ").trim()
}

/** How a reader finds the node: its test tag, its text or its description. Never a bare pointer. */
private fun describe(node: SemanticsNode): String {
    val config = node.config
    val tag = config.getOrNull(SemanticsProperties.TestTag)?.takeIf { it.isNotBlank() }
    val text = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.takeIf { it.isNotBlank() }
        ?: label(node).takeIf { it.isNotBlank() }
    val description = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    val parts = buildList {
        if (tag != null) add("tag \"$tag\"")
        if (text != null) add("text \"${text.take(48)}\"")
        if (description != null) add("description \"$description\"")
    }
    if (parts.isEmpty()) {
        val bounds = node.boundsInRoot
        return "${bounds.left.toInt()},${bounds.top.toInt()} (no tag, text or description)"
    }
    return parts.joinToString(", ")
}

private fun problem(rule: String, node: SemanticsNode, detail: String, fix: String): String =
    "$rule — node ${describe(node)}: $detail Fix: $fix"

private fun round(value: Float): Int = kotlin.math.round(value).toInt()

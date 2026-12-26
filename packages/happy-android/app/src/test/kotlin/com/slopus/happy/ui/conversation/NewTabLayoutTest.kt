package com.slopus.happy.ui.conversation

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.ui.PHONE
import com.slopus.happy.ui.PHONE_WIDTH
import com.slopus.happy.ui.assertDp
import com.slopus.happy.ui.bounds
import com.slopus.happy.ui.chat.NewWorkTags
import com.slopus.happy.ui.isOnActivePage
import com.slopus.happy.ui.node
import com.slopus.happy.ui.setHappyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The New Tab page (NewTab.kt): one full-width list from the header's foot,
 * Thread, Channel and DM and then Go to's nine places, each row at least 56;
 * picking Thread, Channel or DM moves neither those three nor the composer.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewTabLayoutTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(page: NewTabSample = NewTabSample()) = page.also { rule.setHappyContent { it.Page() } }

    private fun starts() = NewTabStart.entries.map { rule.node(NewTabTags.start(it)).bounds }

    private fun places(): List<Any> = starts() + rule.node(NewTabTags.SLOT).bounds.top + rule.node(ConversationComposerTags.PILL).bounds

    private fun checked(tag: String) = rule.onNode(hasTestTag(NewTabTags.CHECK) and hasAnyAncestor(hasTestTag(tag)), useUnmergedTree = true)

    @Test fun `one full-width list from the header's foot, in order, with nothing over it`() {
        show()
        val rows = starts() + NewTabSample.goToKeys.map { rule.node(NewTabTags.goTo(it)).bounds }
        assertDp("the first row at the header's foot", rule.node(ConversationScreenTags.BAR).bounds.bottom, rows.first().top)
        rows.forEachIndexed { index, row ->
            assertDp("row $index starts at the edge", 0, row.left)
            assertDp("row $index is full width", PHONE_WIDTH, row.width)
            assertDp("row $index is 56", NewTabSpec.row, row.height)
            if (index > 0) assertDp("row $index follows the last", rows[index - 1].bottom, row.top)
        }
        rule.onNodeWithText("Talk to an agent").assertExists()
        rule.onNodeWithText("Run on a schedule").assertExists()
        // Neither new work's picture nor its note.
        rule.node(NewWorkTags.PANEL).assertDoesNotExist()
        rule.node(NewWorkTags.art(com.slopus.happy.ui.components.StateArt.Action)).assertDoesNotExist()
    }

    @Test fun `Thread is picked as it opens, and the checkmark follows a pick`() {
        show()
        rule.node(NewTabTags.start(NewTabStart.Thread)).assertIsSelected()
        checked(NewTabTags.start(NewTabStart.Thread)).assertExists()
        rule.node(NewTabTags.TARGET).assertDoesNotExist()
        rule.node(NewTabTags.start(NewTabStart.Channel)).performClick()
        rule.waitForIdle()
        rule.node(NewTabTags.start(NewTabStart.Channel)).assertIsSelected()
        rule.node(NewTabTags.start(NewTabStart.Thread)).assertIsNotSelected()
        checked(NewTabTags.start(NewTabStart.Channel)).assertExists()
        checked(NewTabTags.start(NewTabStart.Thread)).assertDoesNotExist()
        rule.node(NewTabTags.TARGET).assertExists()
    }

    @Test fun `switching Thread, Channel and DM moves neither them nor the composer`() {
        show()
        val thread = places()
        for (start in listOf(NewTabStart.Channel, NewTabStart.Dm, NewTabStart.Thread)) {
            rule.node(NewTabTags.start(start)).performClick()
            rule.waitForIdle()
            assertEquals("$start", thread, places())
            assertBelowHeader(rule)
        }
    }

    @Test fun `a finder takes Go to's place, its rows in the same list, and Thread brings Go to back`() {
        val page = show()
        rule.node(NewTabTags.start(NewTabStart.Channel)).performClick()
        rule.waitForIdle()
        rule.node(NewTabTags.goTo("spaces")).assertDoesNotExist()
        rule.node(NewTabTags.FIELD).assertExists()
        rule.node(NewTabTags.RECENT).assertExists()
        for (tag in listOf(NewTabTags.NEW, NewTabTags.item("channel-general"))) {
            val row = rule.node(tag).bounds
            assertDp("$tag full width", PHONE_WIDTH, row.width)
            assertDp("$tag 56", NewTabSpec.row, row.height)
        }
        rule.node(NewTabTags.item("channel-general")).performClick()
        rule.waitForIdle()
        assertEquals("#general", page.target?.title)
        checked(NewTabTags.item("channel-general")).assertExists()
        rule.node(NewTabTags.start(NewTabStart.Thread)).performClick()
        rule.waitForIdle()
        rule.node(NewTabTags.FIELD).assertDoesNotExist()
        rule.node(NewTabTags.goTo("spaces")).assertExists()
    }

    @Test fun `go to opens its place, and a dimmed one opens nothing`() {
        val page = show()
        rule.node(NewTabTags.goTo("plugins")).performClick()
        rule.node(NewTabTags.goTo("artifacts")).performClick()
        rule.node(NewTabTags.goTo("widgets")).assertIsNotEnabled().performClick()
        assertEquals(listOf("plugins", "artifacts"), page.opened)
    }

    @Test fun `without Happy Messaging Channel and DM can't be picked`() {
        val page = show(NewTabSample(messaging = false))
        rule.node(NewTabTags.start(NewTabStart.Channel)).assertIsNotEnabled().performClick()
        rule.node(NewTabTags.start(NewTabStart.Dm)).assertIsNotEnabled()
        assertEquals(NewTabStart.Thread, page.start)
    }

    @Test fun `a private thread keeps its timer over the list, whose rows a pick doesn't move`() {
        val page = show(NewTabSample(privateTasks = true))
        rule.node(PrivateTaskTags.TIMER).assertDoesNotExist()
        page.choice = page.choice.copy(private = true)
        rule.waitForIdle()
        val panel = rule.node(NewWorkTags.PANEL).bounds
        assertDp("at most 320 wide", 320, panel.width)
        assertBelowHeader(rule)
        assertDp("the list 12 under it", panel.bottom + 12.dp, starts().first().top)
        rule.node(PrivateTaskTags.TIMER).assertExists()
        val before = starts()
        rule.node(NewTabTags.start(NewTabStart.Channel)).performClick()
        rule.waitForIdle()
        assertEquals(before, starts())
    }

    @Test fun `home cards stand over the list whichever is picked`() {
        show(NewTabSample(cards = true))
        val before = starts()
        assertTrue(rule.node(HomeCardsTags.STACK).bounds.bottom < before.first().top)
        rule.node(NewTabTags.start(NewTabStart.Dm)).performClick()
        rule.waitForIdle()
        assertEquals(before, starts())
        rule.node(HomeCardsTags.STACK).assertExists()
        assertBelowHeader(rule)
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-xhdpi")
    fun `on a tablet the list holds to the content column`() {
        show()
        val row = rule.node(NewTabTags.start(NewTabStart.Thread)).bounds
        assertTrue("held: ${row.width}", row.width <= 768.dp)
        assertEquals("centred", (row.left + row.right).value / 2, 640f, 1f)
    }
}

/** Every row, the finder and what stands over the list are under the bar's foot, as the list rests. */
internal fun assertBelowHeader(rule: ComposeContentTestRule) {
    val header = rule.node(ConversationScreenTags.BAR).bounds.bottom
    val tags = NewTabStart.entries.map { NewTabTags.start(it) } + NewTabSample.goToKeys.map { NewTabTags.goTo(it) } +
        listOf(NewTabTags.SLOT, NewTabTags.FIELD, HomeCardsTags.GREETING, HomeCardsTags.STACK, NewWorkTags.PANEL, NewTabTags.TARGET)
    for (tag in tags) {
        val nodes = rule.onAllNodes(hasTestTag(tag) and isOnActivePage, useUnmergedTree = true).fetchSemanticsNodes()
        for (node in nodes.filter { it.layoutInfo.isPlaced }) {
            val top = with(rule.density) { node.positionInRoot.y.toDp() }
            assertTrue("$tag at $top is under the header ending at $header", top >= header - 0.34.dp)
        }
    }
}

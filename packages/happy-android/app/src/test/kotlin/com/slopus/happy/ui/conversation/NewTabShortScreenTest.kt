package com.slopus.happy.ui.conversation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.ui.PHONE
import com.slopus.happy.ui.TOLERANCE
import com.slopus.happy.ui.assertDp
import com.slopus.happy.ui.bounds
import com.slopus.happy.ui.node
import com.slopus.happy.ui.setHappyContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val SMALL = "w360dp-h640dp-xhdpi"

/**
 * The New Tab with less room than its list is long: a short phone, one on
 * its side, a larger font, the keyboard up. The list scrolls, its last row
 * resting clear of the composer; written in, the composer leaves Start's
 * rows at the top; a finder typed in stays between the header and the keyboard.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewTabShortScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private fun show(page: NewTabSample = NewTabSample()): NewTabSample {
        rule.setHappyContent { page.Page() }
        page.insets(rule, 0)
        return page
    }

    private fun starts() = NewTabStart.entries.map { rule.node(NewTabTags.start(it)).bounds }
    private val header get() = rule.node(ConversationScreenTags.BAR).bounds.bottom
    private val pill get() = rule.node(ConversationComposerTags.PILL).bounds.top

    private fun toTheEnd() {
        repeat(6) { rule.node(NewTabTags.PANEL).performTouchInput { swipeUp() } }
        rule.waitForIdle()
    }

    private fun assertScrollsToItsEnd() {
        show()
        assertDp("at the header's foot", header, starts().first().top)
        assertBelowHeader(rule)
        toTheEnd()
        val last = rule.node(NewTabTags.goTo("files"))
        last.assertIsDisplayed()
        assertTrue("the last row clear of the In: / To: row's room: ${last.bounds.bottom}, $pill", last.bounds.bottom + NewTabSpec.target <= pill + TOLERANCE)
    }

    @Test @Config(qualifiers = PHONE)
    fun `on a phone the list scrolls to its end`() = assertScrollsToItsEnd()

    @Test @Config(qualifiers = SMALL)
    fun `on a small phone the list scrolls to its end`() = assertScrollsToItsEnd()

    @Test @Config(qualifiers = "w891dp-h340dp-xxhdpi")
    fun `on its side the list scrolls to its end`() = assertScrollsToItsEnd()

    @Test @Config(qualifiers = SMALL)
    fun `a pick moves no Start row while the list is scrolled, however short the finder`() {
        show(NewTabSample(recents = false))
        rule.node(NewTabTags.start(NewTabStart.Dm)).performTouchInput { swipeUp(startY = centerY, endY = centerY - 60.dp.toPx(), durationMillis = 600) }
        rule.waitForIdle()
        val scrolled = starts()
        assertTrue("scrolled: $scrolled", scrolled.first().top < header - 10.dp)
        for (start in listOf(NewTabStart.Dm, NewTabStart.Channel, NewTabStart.Thread)) {
            rule.node(NewTabTags.start(start)).performClick()
            rule.waitForIdle()
            assertEquals("$start", scrolled, starts())
        }
    }

    @Test @Config(qualifiers = SMALL)
    fun `written in, the composer leaves Start at the top and Go to gives way`() {
        val page = show()
        val rest = starts()
        toTheEnd()
        rule.node(ConversationComposerTags.INPUT).performClick()
        page.insets(rule, NewTabSample.KEYBOARD)
        assertEquals("back at the top", rest, starts())
        rule.node(NewTabTags.goTo("spaces")).assertIsNotDisplayed()
        toTheEnd()
        // Gone, Go to leaves nothing to scroll to but Start's own rows.
        rule.node(NewTabTags.start(NewTabStart.Dm)).assertIsDisplayed()
        assertTrue("over the composer", starts().last().bottom <= pill)
    }

    private fun assertFinderInSight(start: NewTabStart, words: String, found: String) {
        val page = show()
        rule.node(NewTabTags.start(start)).performClick()
        rule.node(NewTabTags.FIELD).performClick()
        page.insets(rule, NewTabSample.KEYBOARD)
        rule.node(NewTabTags.FIELD).performTextInput(words)
        rule.waitForIdle()
        fun inSight() {
            val field = rule.node(NewTabTags.FIELD).bounds
            assertTrue("field $field under the header $header", field.top >= header)
            assertTrue("field $field over the To: row", field.bottom <= rule.node(NewTabTags.TARGET).bounds.top)
        }
        inSight()
        val row = rule.node(NewTabTags.item(found))
        row.assertIsDisplayed()
        assertTrue("a whole result in sight: ${row.bounds}", row.bounds.bottom <= rule.node(NewTabTags.TARGET).bounds.top + 8.dp)
        rule.node(NewTabTags.FIELD).performTextClearance()
        rule.waitForIdle()
        inSight()
    }

    @Test @Config(qualifiers = PHONE)
    fun `a DM finder typed in stays over the keyboard with what it finds`() = assertFinderInSight(NewTabStart.Dm, "ma", "person-Max")

    @Test @Config(qualifiers = SMALL)
    fun `on a small phone too`() = assertFinderInSight(NewTabStart.Dm, "ma", "person-Max")

    @Test @Config(qualifiers = PHONE, fontScale = 1.3f)
    fun `a larger font makes the rows taller, all alike, never under the header`() {
        show(NewTabSample(privateTasks = true, cards = true))
        rule.node(PrivateTaskTags.TOGGLE).assertIsDisplayed()
        val heights = starts().map { it.height }
        assertTrue("rows grew: $heights", heights.all { it > NewTabSpec.row })
        assertEquals("rows alike: $heights", 1, heights.map { it.value.toInt() }.distinct().size)
        assertBelowHeader(rule)
    }

    @Test @Config(qualifiers = "w411dp-h640dp-xxhdpi", fontScale = 1.3f)
    fun `with the Shared and Private pill and home cards on a short screen nothing reaches the header`() {
        show(NewTabSample(privateTasks = true, cards = true))
        rule.node(PrivateTaskTags.TOGGLE).assertIsDisplayed()
        assertBelowHeader(rule)
        toTheEnd()
        rule.node(NewTabTags.goTo("files")).assertIsDisplayed()
    }

    @Test
    fun `the In or To row is whole or gone at rest, and fades only over the keyboard's travel`() {
        // Room to spare at rest: shown, however little.
        assertEquals(1f, NewTabSpec.shown(clear = 5, most = 5, fade = 100f))
        assertEquals(0f, NewTabSpec.shown(clear = -5, most = -5, fade = 100f))
        // Half way through the last of its travel: half faded.
        assertEquals(0.5f, NewTabSpec.shown(clear = 20, most = 40, fade = 100f))
        assertEquals(0.5f, NewTabSpec.shown(clear = 50, most = 400, fade = 100f))
    }
}

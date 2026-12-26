package com.slopus.happy.ui.conversation

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.ui.PHONE
import com.slopus.happy.ui.node
import com.slopus.happy.ui.setHappyContent
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private const val SMALL = "w360dp-h640dp-xhdpi"

/**
 * The New Tab's list: at rest, at its end, the composer written in, a
 * Channel picked and a DM's finder typed in, light and dark, on a phone and
 * a small one, and with a larger font; written only when HAPPY_SHOTS_DIR is
 * set, as `new-tab-*.png`. The keyboard is told as the IME's insets and a
 * grey block stands for it.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewTabShots {
    @get:Rule val rule = createComposeRule()
    private val dir = System.getenv("HAPPY_SHOTS_DIR")?.let(::File)
    private var keyboard by mutableIntStateOf(0)

    private fun show(dark: Boolean, page: NewTabSample) {
        assumeTrue(dir != null)
        dir!!.mkdirs()
        rule.setHappyContent(dark) {
            Box(Modifier.fillMaxSize()) {
                page.Page()
                if (keyboard > 0) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(keyboard.dp).background(Color(0xFF8A8F98)))
            }
        }
        page.insets(rule, 0)
    }

    private fun NewTabSample.keyboard(up: Boolean) {
        keyboard = if (up) NewTabSample.KEYBOARD else 0
        insets(rule, keyboard)
    }

    private fun save(name: String) {
        // The pictures are read off the main thread.
        repeat(10) {
            Thread.sleep(50)
            rule.mainClock.advanceTimeBy(200)
            rule.waitForIdle()
        }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "new-tab-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun each(size: String, dark: Boolean) {
        val page = NewTabSample(privateTasks = true)
        show(dark, page)
        val suffix = "$size-${if (dark) "dark" else "light"}"
        save("thread-$suffix")
        repeat(6) { rule.node(NewTabTags.PANEL).performTouchInput { swipeUp() } }
        save("thread-end-$suffix")
        rule.node(ConversationComposerTags.INPUT).performClick()
        page.keyboard(up = true)
        rule.node(ConversationComposerTags.INPUT).performTextInput("Look into the slow build")
        save("thread-keyboard-$suffix")
        rule.node(NewTabTags.start(NewTabStart.Channel)).performClick()
        page.keyboard(up = false)
        page.target = NewTabTarget.Existing("c-design", "#design", dm = false)
        save("channel-$suffix")
        page.target = null
        rule.node(NewTabTags.start(NewTabStart.Dm)).performClick()
        rule.node(NewTabTags.FIELD).performClick()
        page.keyboard(up = true)
        rule.node(NewTabTags.FIELD).performTextInput("ma")
        save("dm-typing-$suffix")
    }

    @Test fun phoneLight() = each("phone", dark = false)
    @Test fun phoneDark() = each("phone", dark = true)
    @Test @Config(qualifiers = SMALL) fun smallLight() = each("small", dark = false)
    @Test @Config(qualifiers = SMALL) fun smallDark() = each("small", dark = true)
    @Test @Config(fontScale = 1.3f) fun largeFont() = each("font130", dark = false)

    @Test fun privateThread() {
        val page = NewTabSample(privateTasks = true)
        show(dark = false, page)
        page.choice = page.choice.copy(private = true)
        save("private-phone-light")
    }

    @Test fun homeCards() {
        show(dark = false, NewTabSample(cards = true))
        save("home-cards-phone-light")
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-xhdpi") fun tablet() {
        show(dark = false, NewTabSample())
        save("thread-tablet-light")
    }
}

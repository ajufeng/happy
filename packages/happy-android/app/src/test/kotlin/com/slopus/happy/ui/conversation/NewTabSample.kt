package com.slopus.happy.ui.conversation

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.slopus.happy.agent.HomeCard
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.conversation.ConversationState
import com.slopus.happy.conversation.NewWork
import com.slopus.happy.conversation.WorkChoice
import com.slopus.happy.ui.connection.PersonMark
import com.slopus.happy.ui.layout.ProvideWindowLayout

/** The New Tab page (the real [ConversationScreen]) over sample places, channels and people, and what was done on it. */
internal class NewTabSample(private val privateTasks: Boolean = false, private val cards: Boolean = false, private val recents: Boolean = true, private val messaging: Boolean = true) {
    var start by mutableStateOf(NewTabStart.Thread)
    var target by mutableStateOf<NewTabTarget?>(null)
    var choice by mutableStateOf(WorkChoice())
    val opened = mutableListOf<String>()
    private lateinit var view: View

    private fun place(key: String, label: String, description: String, animation: NewTabAnimation, enabled: Boolean = true) =
        NewTabGoTo(key, label, description, animation, enabled) { opened += key }

    private val goTo = listOf(
        place("spaces", "Spaces", "Build and open apps", NewTabAnimation.Spaces),
        place("plugins", "Plugins", "Add tools and skills", NewTabAnimation.Plugins),
        place("automations", "Automations", "Run on a schedule", NewTabAnimation.Automations),
        // Dimmed, where the connection has none.
        place("widgets", "Widgets", "Glance at live info", NewTabAnimation.Widgets, enabled = false),
        place("artifacts", "Artifacts", "Docs, pages and files", NewTabAnimation.Artifacts),
        place("activity", "Activity", "What your agents are doing", NewTabAnimation.Activity),
        place("handbook", "Handbook", "How work is done here", NewTabAnimation.Handbook),
        place("memory", "Memory", "What your team remembers", NewTabAnimation.Memory),
        place("files", "Files", "Your team’s vaults", NewTabAnimation.Files),
    )

    private val channels = listOf("general", "design", "launch", "random", "support").map { name ->
        NewTabItem("channel-$name", name, NewTabTarget.Existing("c-$name", "#$name", dm = false)) { NewTabChannelMark(name == "launch") }
    }
    private val people = listOf("Anna", "Kirill", "Sofia", "Max", "Marina").map { name ->
        NewTabItem("person-$name", name, NewTabTarget.Person("u-$name", name)) { PersonMark("u-$name", null, NewTabSpec.rowMark) }
    }

    private fun shown() = NewTabShown(
        start = start,
        onStart = { start = it },
        messaging = messaging,
        goTo = goTo,
        channels = NewTabFinder("Find a channel or type a new name…", "New channel", {}, if (recents) channels else emptyList(), channels) { NewTabTarget.NewChannel(it) },
        dms = NewTabFinder("Find a person…", "New group DM", {}, if (recents) people.take(3) else emptyList(), people),
        target = target,
        onTarget = { target = it },
        sending = false,
        notice = null,
        onSend = { _, _ -> false },
    )

    @Composable
    fun Page() {
        view = LocalView.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            ProvideWindowLayout {
                ConversationScreen(
                    ConversationState(created = false, loaded = true, newWork = NewWork(choice, bots = false, privateTasks = privateTasks)),
                    ConversationScreenActions(onChoiceChange = { choice = it }),
                    homeCards = if (!cards) null else HomeCardsShown(
                        listOf(
                            HomeCard("audit", "Audit the dependencies", "Find what is out of date", HomeCard.Icon.Emoji("🔍"), "Audit"),
                            HomeCard("triage", "Triage the inbox", "Sort what came in overnight", HomeCard.Icon.Emoji("📥"), "Triage"),
                        ),
                    ),
                    newTab = shown(),
                )
            }
        }
    }

    /** The window's status and gesture bars, and a keyboard [keyboard] dp high (0: down). */
    fun insets(rule: ComposeContentTestRule, keyboard: Int) {
        rule.runOnUiThread {
            val density = view.resources.displayMetrics.density
            fun px(dp: Int) = (dp * density).toInt()
            view.rootView.dispatchApplyWindowInsets(
                WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.statusBars(), Insets.of(0, px(BAR), 0, 0))
                    .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, px(BAR)))
                    .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, px(keyboard)))
                    .setVisible(WindowInsets.Type.ime(), keyboard > 0)
                    .build(),
            )
        }
        rule.waitForIdle()
    }

    companion object {
        const val BAR = 24
        /** Gboard's with its suggestion strip, over the gesture bar. */
        const val KEYBOARD = 300
        val goToKeys = listOf("spaces", "plugins", "automations", "widgets", "artifacts", "activity", "handbook", "memory", "files")
    }
}

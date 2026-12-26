package com.slopus.happy.ui.conversation

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.slopus.happy.AppGraph
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.connection.AccessToken
import com.slopus.happy.connection.CloudAccount
import com.slopus.happy.connection.HappyCloud
import com.slopus.happy.connection.OAuthCredential
import com.slopus.happy.connection.jwt
import com.slopus.happy.share.ShareTeam
import com.slopus.happy.testing.SoftwareKeys
import com.slopus.happy.ui.HappyApp
import com.slopus.happy.ui.PHONE
import com.slopus.happy.ui.SettingsRoute
import com.slopus.happy.ui.connection.offlineTransport
import com.slopus.happy.ui.connection.phoneCloud
import com.slopus.happy.ui.connection.tenantOrigin
import com.slopus.happy.ui.isOnActivePage
import com.slopus.happy.ui.node
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.CopyOnWriteArrayList

/** The New Tab in the whole app, over an in-memory server with channels: its pick is one page's own. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = PHONE)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NewTabFlowTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val team = ShareTeam()
    private val graph = AppGraph(
        ApplicationProvider.getApplicationContext<Context>(), "android/test", "http://127.0.0.1:9", SoftwareKeys(), databaseName = null,
        cloudHttp = phoneCloud(CopyOnWriteArrayList()), agentTransport = { if (it.oauth == null) offlineTransport else team },
    )
    private lateinit var nav: NavHostController

    private fun waitForStart(start: NewTabStart, matcher: androidx.compose.ui.test.SemanticsMatcher) = rule.waitUntil(20_000) {
        rule.waitForIdle()
        rule.onAllNodes(hasTestTag(NewTabTags.start(start)) and isOnActivePage and matcher, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test
    fun aPickIsKeptWhileItsPageIsOpenAndTheNextPageOpensOnThread() {
        val connection = runBlocking {
            graph.agentConnections.addServer(
                tenantOrigin, OAuthCredential("happy-accounts", CloudAccount.CLIENT_ID, "${HappyCloud.api!!.value}/token", "kept-refresh", "${tenantOrigin.value}/", "sam"),
                AccessToken(jwt(tenantOrigin.value, tag = "sam"), System.currentTimeMillis() + 3_600_000), "Acme",
            ).id.also { assertTrue(graph.openSignedIn(it).await()) }
        }
        graph.setForeground(true)
        rule.setContent { HappyApp(graph, onNavigationReady = { nav = it }) }
        rule.waitForIdle()

        rule.runOnUiThread { nav.composeConversation(connection) }
        waitForStart(NewTabStart.Thread, isSelected())
        waitForStart(NewTabStart.Channel, isEnabled())
        rule.node(NewTabTags.start(NewTabStart.Channel)).performClick()
        waitForStart(NewTabStart.Channel, isSelected())
        rule.node(NewTabTags.item("channel-general")).assertExists()

        // Another page over it and back: the same page, its pick with it.
        rule.runOnUiThread { nav.navigate(SettingsRoute()) }
        rule.waitForIdle()
        rule.runOnUiThread { nav.popBackStack() }
        waitForStart(NewTabStart.Channel, isSelected())

        // Closed and opened again: a new page, on Thread.
        rule.runOnUiThread { nav.popBackStack() }
        rule.waitForIdle()
        rule.runOnUiThread { nav.composeConversation(connection) }
        waitForStart(NewTabStart.Thread, isSelected())
        rule.node(NewTabTags.start(NewTabStart.Thread)).assertIsSelected()
        rule.node(NewTabTags.FIELD).assertDoesNotExist()
    }
}

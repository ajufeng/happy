package com.slopus.happy.ui.conversation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.slopus.happy.R
import com.slopus.happy.attachments.AttachmentPreview
import com.slopus.happy.config.NewTabStart
import com.slopus.happy.ui.chat.NewWorkSpec
import com.slopus.happy.ui.chat.reserved
import com.slopus.happy.ui.components.Icon
import com.slopus.happy.ui.components.Ionicon
import com.slopus.happy.ui.components.rememberReduceMotion
import com.slopus.happy.ui.connection.RowTile
import com.slopus.happy.ui.connection.TileMark
import com.slopus.happy.ui.layout.LocalWindowLayout
import com.slopus.happy.ui.layout.contentMaxWidth
import com.slopus.happy.ui.messaging.MarkTile
import com.slopus.happy.ui.theme.HappyTheme
import com.slopus.happy.ui.theme.happyTextStyle
import kotlin.math.roundToInt

object NewTabTags {
    const val PANEL = "newTab"
    /** Start's three rows. */
    const val START = "newTab.start"
    fun start(start: NewTabStart) = "newTab.start.${start.name}"
    /** The checkmark on the row picked: a Start's, or a finder's. */
    const val CHECK = "newTab.check"
    /** What follows Start's rows: Go to's rows, or a finder. */
    const val SLOT = "newTab.slot"
    fun goTo(key: String) = "newTab.goTo.$key"
    const val FIELD = "newTab.finder.field"
    const val NEW = "newTab.finder.new"
    const val CREATE = "newTab.finder.create"
    const val RECENT = "newTab.finder.recent"
    fun item(key: String) = "newTab.finder.item.$key"
    /** The In: or To: row over the composer. */
    const val TARGET = "newTab.target"
    const val TARGET_SEND = "newTab.target.send"
}

/**
 * The New Tab page's list (Steve's spec, the same on iOS): one plain
 * full-width list from the header's foot down to the composer: Start's
 * Thread, Channel and DM, then Go to's places, or the finder of a Channel
 * or DM picked.
 */
object NewTabSpec {
    /** A row, at least: a larger font makes it taller, never cuts it. */
    val row = 56.dp
    /** A row's content, in from the list's edges; its separator's end too. */
    val inset = 16.dp
    val rowPadding = 8.dp
    /** A row's picture. */
    val mark = 32.dp
    val markToText = 12.dp
    /** Where a row's words start, and its separator with them. */
    val textStart = inset + mark + markToText
    val textToTrailing = 12.dp
    val separator = 0.5.dp
    val check = 20.dp
    val chevron = 16.dp
    /** Around what stands over the list: a private thread's panel, or the home cards. */
    val aboveGap = 12.dp
    /** Under the last row. */
    val foot = 12.dp
    val field = 40.dp
    val fieldPadding = 8.dp
    /** A finder's mark, centred where the other rows have their pictures. */
    val rowMark = 26.dp
    /** What a finder being typed in keeps in sight under its field: two of its rows. */
    val fieldRoom = row * 2
    /** The In: / To: row over the composer, kept whichever is picked so the composer never moves. */
    val target = 44.dp
    /** How much of the keyboard's travel the In: / To: row fades over as the room it needs comes or goes. */
    val fade = 60.dp
    /** Under this a fading part is neither touched nor read out. */
    const val GONE_ALPHA = 0.1f

    /**
     * A part's opacity with [clear] room to spare this frame, of the [most] it has as the keyboard
     * rests at its lower end (the layout's): it fades over [fade] of the keyboard's travel, or over
     * all of the travel the part has when that is less, so it is never left half there at rest.
     */
    fun shown(clear: Int, most: Int, fade: Float): Float =
        if (most <= 0) 0f else (clear / minOf(fade, most.toFloat())).coerceIn(0f, 1f)
    const val DISABLED_ALPHA = 0.4f
    /**
     * Go to's rows stepping back while the composer is open: a critically damped spring (settled in
     * about 0.25 s, and turned from where it is by a change midway), shrinking to [GO_TO_SCALE] from
     * their top and sinking [goToDrift] as they fade. With animations off, a plain fade of [GO_TO_FADE_MILLIS].
     */
    const val GO_TO_STIFFNESS = 400f
    const val GO_TO_SCALE = 0.96f
    val goToDrift = 8.dp
    const val GO_TO_FADE_MILLIS = 150
    val name = happyTextStyle(fontSize = 16, lineHeight = 21)
    val description = happyTextStyle(fontSize = 13, lineHeight = 18)
    /** The finder's field's and the In: / To: row's. */
    val text = happyTextStyle(fontSize = 15, lineHeight = 20)
    val button = happyTextStyle(fontSize = 13, lineHeight = 16, weight = FontWeight.SemiBold)
    val heading = happyTextStyle(fontSize = 12, lineHeight = 16, weight = FontWeight.SemiBold)
}

/** What the In: or To: row holds: where the message goes. */
@Immutable
sealed interface NewTabTarget {
    val title: String

    /** A channel or a DM the person is in. */
    data class Existing(val channelId: String, override val title: String, val dm: Boolean) : NewTabTarget

    /** A channel made, under this name, as the message is sent. */
    data class NewChannel(val name: String) : NewTabTarget {
        override val title: String get() = "#$name"
    }

    /** A person, their DM opened (or made) as the message is sent. */
    data class Person(val userId: String, override val title: String) : NewTabTarget

    companion object {
        val saver: Saver<NewTabTarget?, List<String>> = Saver(
            save = { target ->
                when (target) {
                    null -> emptyList()
                    is Existing -> listOf("existing", target.channelId, target.title, target.dm.toString())
                    is NewChannel -> listOf("new", target.name)
                    is Person -> listOf("person", target.userId, target.title)
                }
            },
            restore = { saved ->
                when (saved.firstOrNull()) {
                    "existing" -> Existing(saved[1], saved[2], saved[3].toBoolean())
                    "new" -> NewChannel(saved[1])
                    "person" -> Person(saved[1], saved[2])
                    else -> null
                }
            },
        )
    }
}

/** One of a finder's rows: what picking it puts in the In: or To: row, and the words a search matches. */
@Immutable
class NewTabItem(
    val key: String,
    val title: String,
    val target: NewTabTarget,
    val mark: @Composable () -> Unit,
)

/**
 * A finder under Start's rows: its field, a first row that makes something
 * new ([newLabel]), then [recent] under "Recent". Typing filters [all];
 * [create] turns a typed name no row has exactly into a new target.
 */
@Immutable
class NewTabFinder(
    val placeholder: String,
    val newLabel: String?,
    val onNew: (() -> Unit)?,
    val recent: List<NewTabItem>,
    val all: List<NewTabItem>,
    val create: ((String) -> NewTabTarget?)? = null,
)

/** One of Go to's rows: a section of the app, opened in the New Tab's place. */
@Immutable
class NewTabGoTo(
    val key: String,
    val label: String,
    val description: String,
    /** Its picture ([NewTabAnimation]). */
    val animation: NewTabAnimation,
    /** The connection has this section; else the row stays, dimmed, so nothing moves. */
    val enabled: Boolean,
    val onOpen: () -> Unit,
)

/** What the New Tab page shows over new work, and what it does. */
@Immutable
class NewTabShown(
    val start: NewTabStart,
    val onStart: (NewTabStart) -> Unit,
    /** The connection has Happy Messaging: Channel and DM can be picked. */
    val messaging: Boolean,
    val goTo: List<NewTabGoTo>,
    val channels: NewTabFinder,
    val dms: NewTabFinder,
    val target: NewTabTarget?,
    val onTarget: (NewTabTarget) -> Unit,
    /** A send or a make on its way: the row's button spins and nothing else goes. */
    val sending: Boolean,
    /** Why the last send didn't go, in the row's place until the next pick. */
    val notice: String?,
    /**
     * Sends the composer's words (and pictures) where the row says, then
     * opens it in the New Tab's place; false (the words kept) when it didn't go.
     */
    val onSend: suspend (String, List<AttachmentPreview>) -> Boolean,
) {
    /** Thread is the composer as it always was; Channel and DM send through [onSend]. */
    val sendsElsewhere: Boolean get() = start != NewTabStart.Thread
}

/** Laid out and kept in place, but neither seen, read out nor touched: another pick's room. */
fun Modifier.inert(): Modifier = reserved().untouched()

/** Neither read out nor touched, however it is drawn: a part faded all but out. */
fun Modifier.untouched(): Modifier = clearAndSetSemantics { hideFromAccessibility() }.pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach(::press)
    }
}

/** Takes a press from what is under it, but not a drag: a swipe over it still takes the keyboard down. */
private fun press(change: androidx.compose.ui.input.pointer.PointerInputChange) {
    if (change.pressed != change.previousPressed) change.consume()
}

/**
 * The New Tab's list, from the top of the screen to the In: / To: row over
 * the composer: what stands [above] it (a private thread's panel, or the
 * home cards; usually nothing), Start's three rows, one picked, and what
 * follows them ([NewTabSlot]). It rests at the header's measured foot, never
 * centred, and is one plain scroll: longer than its room it passes under the
 * clear header to the top of the screen.
 *
 * A pick moves none of Start's rows, wherever the list is scrolled: a finder
 * shorter than Go to keeps the room that takes. The keyboard is read each
 * frame as the room is measured, so the list ends over the composer frame by
 * frame, a swipe's finger too. Under Thread the In: / To: row is empty, and
 * the list runs on over its room, its last row resting clear of it. A finder
 * typed in keeps its field, and [NewTabSpec.fieldRoom] of its rows, between
 * the header and the keyboard. A drag scrolls first; what is left of one down
 * past the top takes the keyboard down. [visible] false fades it out over
 * 0.2 s. While [composing] under Thread, Go to's rows fade away and the list
 * is back at its top.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NewTabRoom(
    shown: NewTabShown,
    keyboard: KeyboardLift,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    headerBottom: () -> Int = { 0 },
    /** The composer is open (focused, or holding words or pictures): Go to's rows step back ([NewTabGoToFade]). */
    composing: Boolean = false,
    above: (@Composable () -> Unit)? = null,
) {
    val reduceMotion = rememberReduceMotion()
    // Where this room starts in the window, so the header's measured foot can be told in its own terms.
    var rootTop by remember { mutableIntStateOf(0) }
    val head = { (headerBottom() - rootTop).coerceAtLeast(0) }
    val alpha by animateFloatAsState(
        if (visible) 1f else 0f,
        if (reduceMotion) snap() else tween(NewWorkSpec.FADE_MILLIS, easing = FastOutSlowInEasing),
        label = "new tab",
    )
    if (!visible && alpha == 0f) return
    val scroll = rememberScrollState()
    // How far it was scrolled at the last pick: what it now holds is at least long enough to stay there.
    val held = remember(shown.start) { Snapshot.withoutReadObservation { scroll.value } }
    val written = composing && !shown.sendsElsewhere
    LaunchedEffect(written) {
        if (written) if (reduceMotion) scroll.scrollTo(0) else scroll.animateScrollTo(0)
    }
    val ime = LocalSoftwareKeyboardController.current
    val hides = remember(ime) { NewTabHidesKeyboard { ime?.hide() } }
    val density = LocalDensity.current
    val latestHead by rememberUpdatedState(head)
    val inView = remember(density) { with(density) { NewTabFieldInView({ latestHead() + NewTabSpec.fieldPadding.toPx() * 2 }, NewTabSpec.fieldRoom.toPx()) } }
    // For this scroll alone: the field scrolls its own words as any does.
    val fieldsOwn = LocalBringIntoViewSpec.current
    Layout(
        content = {
            CompositionLocalProvider(LocalBringIntoViewSpec provides inView) {
                Column(Modifier.nestedScroll(hides).verticalScroll(scroll)) {
                    CompositionLocalProvider(LocalBringIntoViewSpec provides fieldsOwn) {
                        Column(
                            Modifier.fillMaxWidth().layout { measurable, constraints ->
                                val list = measurable.measure(constraints)
                                layout(list.width, maxOf(list.height, if (held > 0) scroll.viewportSize + held else 0)) { list.place(0, 0) }
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(Modifier.layout { measurable, constraints ->
                                val room = head()
                                val none = measurable.measure(constraints)
                                layout(none.width, room) {}
                            })
                            if (above != null) {
                                Spacer(Modifier.height(NewTabSpec.aboveGap))
                                above()
                                Spacer(Modifier.height(NewTabSpec.aboveGap))
                            }
                            Column(Modifier.contentMaxWidth(LocalWindowLayout.current)) {
                                NewTabStartRows(shown)
                                NewTabSlot(shown, composing = composing)
                            }
                            // Under Thread the list runs on over the In: / To: row's empty room, and ends clear of it.
                            Spacer(Modifier.height(if (shown.sendsElsewhere) NewTabSpec.foot else NewTabSpec.foot + NewTabSpec.target))
                        }
                    }
                }
            }
        },
        modifier = modifier.fillMaxSize()
            .onGloballyPositioned { rootTop = it.positionInRoot().y.roundToInt() }
            .testTag(NewTabTags.PANEL),
    ) { measurables, constraints ->
        // The keyboard on its way draws the composer higher than it was laid out.
        val row = if (shown.sendsElsewhere) NewTabSpec.target.roundToPx() else 0
        val room = (constraints.maxHeight - keyboard.lift - row).coerceAtLeast(0)
        val list = measurables.single().measure(Constraints(constraints.maxWidth, constraints.maxWidth, 0, room))
        layout(constraints.maxWidth, constraints.maxHeight) {
            list.placeWithLayer(0, 0) { this.alpha = alpha }
        }
    }
}

/** What is left of a drag or fling down past the top of the list [hide]s the keyboard. */
private class NewTabHidesKeyboard(private val hide: () -> Unit) : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (available.y > 0f && source == NestedScrollSource.UserInput) hide()
        return Offset.Zero
    }
}

/** Keeps the field typed in between the header, [top] down, and [under] over the list's end; short of room for both, under the header. */
@OptIn(ExperimentalFoundationApi::class)
private class NewTabFieldInView(private val top: () -> Float, private val under: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val over = offset - top()
        val past = offset + size - (containerSize - under)
        return if (over < 0f) over else past.coerceIn(0f, over)
    }
}

/** Start's three rows: Thread, Channel, DM, a checkmark on the one picked. */
@Composable
private fun NewTabStartRows(shown: NewTabShown) {
    Column(Modifier.fillMaxWidth().testTag(NewTabTags.START).selectableGroup()) {
        for (start in NewTabStart.entries) {
            NewTabOptionRow(
                label = stringResource(start.label),
                description = stringResource(start.description),
                animation = start.animation,
                enabled = start == NewTabStart.Thread || shown.messaging,
                onClick = { shown.onStart(start) },
                tag = NewTabTags.start(start),
                selected = shown.start == start,
            )
        }
    }
}

/** What follows Start's rows: Go to's, or the finder of the Channel or DM picked. */
@Composable
private fun NewTabSlot(shown: NewTabShown, composing: Boolean) {
    Box(Modifier.fillMaxWidth().testTag(NewTabTags.SLOT)) {
        when (shown.start) {
            NewTabStart.Thread -> NewTabGoToFade(hidden = composing) { NewTabGoToRows(shown.goTo) }
            NewTabStart.Channel -> NewTabFinderView(shown.channels, shown.target, shown.onTarget, key = "channel")
            NewTabStart.Dm -> NewTabFinderView(shown.dms, shown.target, shown.onTarget, key = "dm")
        }
    }
}

/**
 * Go to's rows while the composer is open (Steve): they fade out, shrinking
 * a little from their top and sinking a little, and come back the same way
 * as it closes and empties. One spring ([NewTabSpec.GO_TO_STIFFNESS]) carries
 * it both ways, so a tap away midway turns it back from where it is. [hidden]
 * they are neither touched nor read out at once; gone, they take no room, so
 * there is nothing to scroll to. With animations off, only a short fade.
 */
@Composable
private fun NewTabGoToFade(hidden: Boolean, content: @Composable () -> Unit) {
    val reduceMotion = rememberReduceMotion()
    val shown = animateFloatAsState(
        if (hidden) 0f else 1f,
        if (reduceMotion) tween(NewTabSpec.GO_TO_FADE_MILLIS) else spring(dampingRatio = 1f, stiffness = NewTabSpec.GO_TO_STIFFNESS),
        label = "go to",
    )
    val gone by remember { derivedStateOf { shown.value <= 0f } }
    val drift = with(LocalDensity.current) { NewTabSpec.goToDrift.toPx() }
    Box(
        Modifier
            // Still composed while gone, so its pictures don't play again as it comes back.
            .layout { measurable, constraints ->
                val rows = measurable.measure(constraints)
                if (gone) layout(rows.width, 0) {} else layout(rows.width, rows.height) { rows.place(0, 0) }
            }
            .graphicsLayer {
                val t = shown.value
                alpha = t
                if (!reduceMotion) {
                    val scale = NewTabSpec.GO_TO_SCALE + (1f - NewTabSpec.GO_TO_SCALE) * t
                    scaleX = scale
                    scaleY = scale
                    translationY = drift * (1f - t)
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
            }
            .then(if (hidden) Modifier.untouched() else Modifier),
    ) { content() }
}

/** Go to's rows, each opening its place, a quiet chevron at its end. */
@Composable
private fun NewTabGoToRows(goTo: List<NewTabGoTo>) {
    Column(Modifier.fillMaxWidth()) {
        goTo.forEachIndexed { index, place ->
            NewTabOptionRow(
                label = place.label,
                description = place.description,
                animation = place.animation,
                enabled = place.enabled,
                onClick = place.onOpen,
                tag = NewTabTags.goTo(place.key),
                separated = index < goTo.lastIndex,
            )
        }
    }
}

private val NewTabStart.label: Int
    get() = when (this) {
        NewTabStart.Thread -> R.string.new_tab_thread
        NewTabStart.Channel -> R.string.new_tab_channel
        NewTabStart.Dm -> R.string.new_tab_dm
    }

private val NewTabStart.description: Int
    get() = when (this) {
        NewTabStart.Thread -> R.string.new_tab_thread_description
        NewTabStart.Channel -> R.string.new_tab_channel_description
        NewTabStart.Dm -> R.string.new_tab_dm_description
    }

private val NewTabStart.animation: NewTabAnimation
    get() = when (this) {
        NewTabStart.Thread -> NewTabAnimation.Thread
        NewTabStart.Channel -> NewTabAnimation.Channel
        NewTabStart.Dm -> NewTabAnimation.Dm
    }

/** A channel's `#` on its tile, as home's channel rows wear it. */
@Composable
private fun ChannelGlyph(size: Dp, private: Boolean = false) {
    MarkTile(size = size) { ink ->
        if (private) Icon(Ionicon.LockClosedOutline, size * 0.5f, ink)
        else Text("#", style = happyTextStyle(fontSize = 15, lineHeight = 18, weight = FontWeight.SemiBold), color = ink, textAlign = TextAlign.Center)
    }
}

/**
 * One of the list's options: its [animation], its name and one line of
 * [description]. [selected] says whether a Start is the one picked (a
 * checkmark); null is a place to go to (a chevron). Dimmed while it can't be
 * used. The animation plays once as the page shows and again on each tap.
 */
@Composable
private fun NewTabOptionRow(
    label: String,
    description: String,
    animation: NewTabAnimation,
    enabled: Boolean,
    onClick: () -> Unit,
    tag: String,
    selected: Boolean? = null,
    separated: Boolean = true,
) {
    // Plays asked for: one as the page shows, one more per tap.
    var plays by rememberSaveable(animation) { mutableIntStateOf(1) }
    val tapped = {
        plays++
        onClick()
    }
    NewTabRow(
        title = label,
        description = description,
        tag = tag,
        press = if (selected != null) Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = tapped)
        else Modifier.clickable(enabled = enabled, role = Role.Button, onClick = tapped),
        enabled = enabled,
        separated = separated,
        mark = { NewTabAnimated(animation, plays, NewTabSpec.mark) },
        trailing = when (selected) {
            null -> ({ Icon(Ionicon.ChevronForward, NewTabSpec.chevron, HappyTheme.colors.textSecondary.copy(alpha = 0.6f)) })
            true -> ({ NewTabCheck() })
            false -> null
        },
    )
}

@Composable
private fun NewTabCheck() = Icon(Ionicon.Checkmark, NewTabSpec.check, HappyTheme.colors.text, Modifier.testTag(NewTabTags.CHECK))

/**
 * A row of the list, edge to edge and at least [NewTabSpec.row] high: a 32
 * box for its [mark] 16 in, 12 on its [title] and under it its [description],
 * one line each, and what stands at its end ([trailing]). A hairline at its
 * foot starts where the words do.
 */
@Composable
private fun NewTabRow(
    title: String,
    tag: String,
    press: Modifier,
    mark: @Composable () -> Unit,
    description: String? = null,
    enabled: Boolean = true,
    separated: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = HappyTheme.colors
    Box(Modifier.testTag(tag).fillMaxWidth().then(press)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = NewTabSpec.row)
                .alpha(if (enabled) 1f else NewTabSpec.DISABLED_ALPHA)
                .padding(horizontal = NewTabSpec.inset, vertical = NewTabSpec.rowPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(NewTabSpec.mark), contentAlignment = Alignment.Center) { mark() }
            Spacer(Modifier.width(NewTabSpec.markToText))
            Column(Modifier.weight(1f)) {
                Text(title, style = NewTabSpec.name, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (description != null) Text(description, style = NewTabSpec.description, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (trailing != null) {
                Spacer(Modifier.width(NewTabSpec.textToTrailing))
                trailing()
            }
        }
        if (separated) Box(
            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                .padding(start = NewTabSpec.textStart, end = NewTabSpec.inset).height(NewTabSpec.separator).background(colors.divider),
        )
    }
}

/**
 * A finder under Start's rows: its field ([NewTabSpec.field]), then its rows,
 * part of the page's one list and scroll. Empty, it is the new row and
 * "Recent"; typed, the rows whose name holds the words, led by "Create #name"
 * where [NewTabFinder.create] makes one of a name no row has exactly. A row
 * picked is what the In: or To: row holds, marked with a check.
 */
@Composable
private fun NewTabFinderView(finder: NewTabFinder, target: NewTabTarget?, onPick: (NewTabTarget) -> Unit, key: String) {
    val colors = HappyTheme.colors
    var query by rememberSaveable(key) { mutableStateOf("") }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = NewTabSpec.inset, vertical = NewTabSpec.fieldPadding)
                .heightIn(min = NewTabSpec.field).clip(CircleShape).background(colors.input.background).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ionicon.SearchOutline, 16.dp, colors.textSecondary)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(finder.placeholder, style = NewTabSpec.text, color = colors.input.placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = NewTabSpec.text.copy(color = colors.input.text),
                    cursorBrush = SolidColor(colors.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().testTag(NewTabTags.FIELD),
                )
            }
        }
        val words = query.trim()
        val matches = remember(finder, words) {
            if (words.isEmpty()) emptyList() else finder.all.filter { it.title.contains(words.removePrefix("#"), ignoreCase = true) }
        }
        val made = remember(finder, words, matches) {
            if (words.isEmpty()) null
            else finder.create?.invoke(words)?.takeIf { new -> matches.none { it.title.equals(new.title, ignoreCase = true) } }
        }
        val items = if (words.isEmpty()) finder.recent else matches
        if (words.isEmpty()) {
            if (finder.newLabel != null && finder.onNew != null) {
                FinderRow(finder.newLabel, picked = false, tag = NewTabTags.NEW, onClick = finder.onNew, separated = items.isNotEmpty()) {
                    TileMark(Ionicon.Add, RowTile.Gray, NewTabSpec.rowMark)
                }
            }
            if (items.isNotEmpty()) {
                Text(
                    stringResource(R.string.pins_recent),
                    style = NewTabSpec.heading,
                    color = colors.textSecondary,
                    modifier = Modifier.fillMaxWidth().padding(start = NewTabSpec.inset, end = NewTabSpec.inset, top = 12.dp, bottom = 4.dp).semantics { heading() }.testTag(NewTabTags.RECENT),
                )
            }
        } else if (made != null) {
            FinderRow(
                stringResource(R.string.new_tab_create_channel, (made as? NewTabTarget.NewChannel)?.name ?: made.title),
                picked = made == target, tag = NewTabTags.CREATE, onClick = { onPick(made) }, separated = items.isNotEmpty(),
            ) { TileMark(Ionicon.Add, RowTile.Gray, NewTabSpec.rowMark) }
        }
        items.forEachIndexed { index, item ->
            key(item.key) {
                FinderRow(item.title, picked = item.target == target, tag = NewTabTags.item(item.key), onClick = { onPick(item.target) }, separated = index < items.lastIndex, mark = item.mark)
            }
        }
    }
}

/** A finder's row in the list: its mark, its name, a check once it is the one picked. */
@Composable
private fun FinderRow(title: String, picked: Boolean, tag: String, onClick: () -> Unit, separated: Boolean, mark: @Composable () -> Unit) =
    NewTabRow(
        title = title, tag = tag, press = Modifier.clickable(role = Role.Button, onClick = onClick), mark = mark, separated = separated,
        trailing = if (picked) ({ NewTabCheck() }) else null,
    )

/** A finder row's mark for a channel or a group of people. */
@Composable
internal fun NewTabChannelMark(private: Boolean) = ChannelGlyph(NewTabSpec.rowMark, private)

/**
 * The In: (Channel) or To: (DM) row over the composer, [NewTabSpec.target]
 * high; with Thread picked the same room stays, empty, so the composer
 * never moves. It says where the message goes, or asks for one, or why
 * the last send didn't go; its button sends the composer's words there:
 * "Create & send" for a channel made as it goes, "Send" otherwise.
 */
@Composable
fun NewTabTargetRow(shown: NewTabShown, onSend: () -> Unit, modifier: Modifier = Modifier) {
    val colors = HappyTheme.colors
    Box(modifier.fillMaxWidth().height(NewTabSpec.target)) {
        if (!shown.sendsElsewhere) return@Box
        Row(
            Modifier
                .align(Alignment.Center)
                .contentMaxWidth(LocalWindowLayout.current)
                .padding(horizontal = ConversationComposerSpec.inset + 4.dp)
                .testTag(NewTabTags.TARGET),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(if (shown.start == NewTabStart.Channel) R.string.new_tab_in else R.string.new_tab_to),
                style = NewTabSpec.text.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textSecondary,
            )
            Spacer(Modifier.width(8.dp))
            val notice = shown.notice
            val target = shown.target
            Text(
                when {
                    notice != null -> notice
                    target != null -> target.title
                    shown.start == NewTabStart.Channel -> stringResource(R.string.new_tab_pick_channel)
                    else -> stringResource(R.string.new_tab_pick_person)
                },
                style = NewTabSpec.text,
                color = when {
                    notice != null -> colors.textDestructive
                    target != null -> colors.text
                    else -> colors.textSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            val enabled = target != null && !shown.sending
            Box(
                Modifier
                    .heightIn(min = 32.dp)
                    .clip(CircleShape)
                    .background(if (enabled) colors.text else colors.textSecondary.copy(alpha = 0.45f))
                    .clickable(enabled = enabled, role = Role.Button, onClick = onSend)
                    .padding(horizontal = 14.dp)
                    .testTag(NewTabTags.TARGET_SEND),
                contentAlignment = Alignment.Center,
            ) {
                // The spinner stands over the words, which keep the button's width.
                Text(
                    stringResource(if (target is NewTabTarget.NewChannel) R.string.new_tab_create_and_send else R.string.messaging_send),
                    style = NewTabSpec.button,
                    color = colors.surface,
                    modifier = if (shown.sending) Modifier.alpha(0f) else Modifier,
                )
                if (shown.sending) CircularProgressIndicator(Modifier.size(14.dp), color = colors.surface, strokeWidth = 2.dp)
            }
        }
    }
}

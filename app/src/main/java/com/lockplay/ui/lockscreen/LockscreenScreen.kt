package com.lockplay.ui.lockscreen

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.lockplay.design.AppTheme
import com.lockplay.lyrics.shouldShowCoachMark
import com.lockplay.lyrics.shouldShowHint
import com.lockplay.model.NowPlaying
import com.lockplay.ui.lockscreen.skin.CardSkin
import com.lockplay.ui.lockscreen.skin.CardSkinSpec
import com.lockplay.ui.lockscreen.skin.PlayerSkin
import com.lockplay.ui.lockscreen.skin.SkinScope
import kotlinx.coroutines.delay

private const val CoachMarkAutoDismissMs = 6_000L

private val MinTouchTarget = 48.dp

private val CoachMarkMaxWidth = 260.dp

/** Seed the ticker from the real sample extrapolated to now (see [NowPlaying.positionAt]). */
private fun seedPosition(state: NowPlaying): Long = state.positionAt(SystemClock.elapsedRealtime())

/**
 * The lockscreen surface. Hosts the cross-cutting behaviour every skin shares — an auto-ticking
 * playback position, swipe-up-to-unlock, and the horizontal flip to the lyrics overlay — then hands
 * the full surface to the selected [skin] to paint however it likes via a [SkinScope]. The skin owns
 * all layout, colors and chrome.
 *
 * [lyricsEnabled] / [lyricsHintSeen] come from [com.lockplay.lyrics.LyricsController]; when the
 * feature is off, the flip raises the one-time hint instead and reports it via [onLyricsHintSeen].
 */
@Composable
fun LockscreenScreen(
    skin: PlayerSkin,
    state: NowPlaying,
    onSeek: (Long) -> Unit,
    onPrev: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onUnlock: () -> Unit,
    lyricsEnabled: Boolean,
    lyricsHintSeen: Boolean,
    onLyricsHintSeen: () -> Unit,
    coachMarkSeen: Boolean,
    onCoachMarkSeen: () -> Unit,
) {
    // --- Auto-ticking position (hoisted ticker; skins read it lazily so reads stay scoped) ---
    var displayedPosition by remember { mutableLongStateOf(seedPosition(state)) }
    LaunchedEffect(state.isPlaying, state.positionMs, state.positionUpdateTime, state.playbackSpeed, state.durationMs) {
        displayedPosition = seedPosition(state)
        if (state.isPlaying) {
            while (true) {
                delay(1000)
                displayedPosition = seedPosition(state)
            }
        }
    }

    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    val settledOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = if (dragging) snap() else tween(150),
        label = "unlockDrag",
    )

    // --- Lyrics overlay state ---
    // rememberSaveable: a configuration change must not silently drop the user back to the player.
    var lyricsVisible by rememberSaveable { mutableStateOf(false) }
    var hintVisible by remember { mutableStateOf(false) }

    var rootCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var artworkBounds by remember(skin) { mutableStateOf(Rect.Zero) }
    var dismissBounds by remember { mutableStateOf(Rect.Zero) }
    val latestUnlock by rememberUpdatedState(onUnlock)
    val latestFlip by rememberUpdatedState {
        if (lyricsEnabled) {
            lyricsVisible = !lyricsVisible
        } else if (shouldShowHint(lyricsEnabled, lyricsHintSeen)) {
            hintVisible = true
            onLyricsHintSeen()
        }
    }
    val swipeInput = Modifier.lockscreenSwipes(
        skinId = skin.id,
        overlayOpen = lyricsEnabled && lyricsVisible,
        flipEnabled = lyricsEnabled || !lyricsHintSeen,
        onArtwork = { point -> rootCoordinates?.localToWindow(point)?.let(artworkBounds::contains) == true },
        inDismissArea = { point -> rootCoordinates?.localToWindow(point)?.let(dismissBounds::contains) == true },
        onDrag = {
            dragging = true
            dragOffset = it
        },
        onRelease = {
            dragging = false
            dragOffset = 0f
        },
        onDismiss = { latestUnlock() },
        onFlip = { latestFlip() },
    )

    // Local mirror so a dismissal takes effect this frame; the DataStore flow catches up after.
    var coachMarkDismissed by remember { mutableStateOf(false) }
    val dismissCoachMark = {
        if (!coachMarkDismissed) {
            coachMarkDismissed = true
            onCoachMarkSeen()
        }
    }

    val coachMarkVisible = shouldShowCoachMark(lyricsEnabled, coachMarkSeen || coachMarkDismissed, lyricsVisible)

    LaunchedEffect(lyricsVisible) {
        if (lyricsVisible) dismissCoachMark()
    }
    LaunchedEffect(coachMarkVisible) {
        if (coachMarkVisible) {
            delay(CoachMarkAutoDismissMs)
            dismissCoachMark()
        }
    }

    val scope = SkinScope(
        artworkBounds = Modifier.onGloballyPositioned { artworkBounds = it.boundsInWindow() },
        state = state,
        position = { displayedPosition },
        onSeek = onSeek,
        onPrev = onPrev,
        onPlayPause = onPlayPause,
        onNext = onNext,
        lyricsPill = if (!lyricsEnabled) {
            null
        } else {
            {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (coachMarkVisible) {
                        LyricsCoachMark(onDismiss = { dismissCoachMark() })
                    }
                    LyricsPill(
                        active = lyricsVisible,
                        onClick = { lyricsVisible = !lyricsVisible },
                    )
                }
            }
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootCoordinates = it }
            .then(swipeInput)
            .graphicsLayer { translationY = if (dragging) dragOffset else settledOffset },
    ) {
        val card = skin == CardSkinSpec
        if (card) {
            CardSkin(
                scope = scope,
                onToggleLyrics = if (lyricsEnabled) ({ lyricsVisible = !lyricsVisible }) else null,
                lyricsContent = if (lyricsEnabled && lyricsVisible) {
                    { ink -> LyricsOverlay(state, lyricsEnabled, onSeek, { lyricsVisible = false }, inlineInk = ink) }
                } else {
                    null
                },
                dismissModifier = Modifier.onGloballyPositioned { dismissBounds = it.boundsInWindow() },
                onDismiss = onUnlock,
            )
        } else {
            skin.content(scope)
        }

        if (!card && lyricsVisible && lyricsEnabled) {
            // The sheet turns with the skin: skins that draw their own content rotated (Cassette)
            // get lyrics rotated the same way, never upright over sideways content. Sized like
            // CassetteSkin does it — a quarter turn needs swapped dimensions via requiredSize, or
            // the rotated sheet lands as a sideways letterbox instead of filling the screen.
            val quarterTurned = skin.contentRotation % 180f != 0f
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = MinTouchTarget),
                contentAlignment = Alignment.Center,
            ) {
                LyricsOverlay(
                    state = state,
                    lyricsEnabled = lyricsEnabled,
                    onSeek = onSeek,
                    onClose = { lyricsVisible = false },
                    modifier = Modifier
                        .then(
                            if (quarterTurned) {
                                Modifier.requiredSize(width = maxHeight, height = maxWidth)
                            } else {
                                Modifier.fillMaxSize()
                            },
                        )
                        .graphicsLayer { rotationZ = skin.contentRotation },
                )
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(MinTouchTarget)
                    .onGloballyPositioned { dismissBounds = it.boundsInWindow() }
                    .background(AppTheme.colors.surfaceVariant)
                    .clickable(role = Role.Button, onClick = onUnlock),
                contentAlignment = Alignment.Center,
            ) {
                Text("Swipe up or tap to dismiss", style = AppTheme.typography.label, color = AppTheme.colors.textPrimary)
            }
        }

        if (hintVisible) {
            LyricsHintCard(
                onDismiss = { hintVisible = false },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(AppTheme.spacing.screenPadding),
            )
        }
    }
}

/** The app-styled lyrics affordance handed to skins via [SkinScope.lyricsPill]. */
@Composable
private fun LyricsPill(
    active: Boolean,
    onClick: () -> Unit,
) {
    val background = if (active) AppTheme.colors.accentMuted else AppTheme.colors.fillGhost
    val content = if (active) AppTheme.colors.accentOnSurface else AppTheme.colors.textPrimary
    Row(
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .background(background, AppTheme.shapes.pill)
            .then(
                if (active) {
                    Modifier
                } else {
                    Modifier.border(1.dp, AppTheme.colors.borderSubtle, AppTheme.shapes.pill)
                },
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = AppTheme.spacing.md, vertical = AppTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (active) Icons.Rounded.Close else Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(AppTheme.spacing.md),
        )
        Text(
            text = "Lyrics",
            style = AppTheme.typography.label,
            color = content,
        )
    }
}

/** One-time coach mark that rides above the pill, wherever the skin placed it. */
@Composable
private fun LyricsCoachMark(onDismiss: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = AppTheme.spacing.screenPadding, vertical = AppTheme.spacing.sm)
            .widthIn(max = CoachMarkMaxWidth)
            .background(AppTheme.colors.surfaceVariant, AppTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(AppTheme.spacing.md),
    ) {
        Text(
            text = "Tap for lyrics — or swipe the artwork",
            style = AppTheme.typography.body,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
    }
}

/** One-time discoverability card, raised by the flip gesture while the feature is still off. */
@Composable
private fun LyricsHintCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(AppTheme.colors.surfaceVariant, AppTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(AppTheme.spacing.md),
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("That swipe reveals lyrics") }
                append(" — turn on Lyrics in the LockPlay app to use it.")
            },
            style = AppTheme.typography.body,
            color = AppTheme.colors.textPrimary,
        )
    }
}

package com.lockplay.ui.lockscreen.skin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Card (portrait, variant A) — a clean, light/dark card layout: centered album art with rounded
 * corners, large title, a stylised bar-meter seek strip, and a standard transport row. All colours
 * are resolved locally from a two-palette (light/dark) set; AppTheme / MaterialTheme tokens are
 * intentionally ignored so the skin looks identical regardless of app theming.
 *
 * Light palette: bg #FBFBFD, ink #14141A.
 * Dark palette:  bg #0E0E12, ink #F3F3F6.
 * Muted label colour: #9A9AA6 in both modes.
 */

/**
 * Deterministic normalised height for bar [k] in the Card skin's bar-meter progress strip.
 * Returns a value in 0f..1f derived from a fixed waveform so the silhouette looks natural without
 * any animation state.
 *
 * Formula: `h = 0.2 + |sin(k * 1.7) * cos(k * 0.6)| * 0.8`
 */
fun cardBarHeight(k: Int): Float =
    0.2f + abs(sin(k * 1.7) * cos(k * 0.6)).toFloat() * 0.8f

private val MutedColor = Color(0xFF9A9AA6)
private const val BAR_COUNT = 48

@Composable
fun CardSkin(
    scope: SkinScope,
    onToggleLyrics: (() -> Unit)? = null,
    lyricsContent: (@Composable (Color) -> Unit)? = null,
    dismissModifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
) {
    val dark = isSystemInDarkTheme()
    val bg = if (dark) Color(0xFF0E0E12) else Color(0xFFFBFBFD)
    val ink = if (dark) Color(0xFFF3F3F6) else Color(0xFF14141A)
    // Play circle: inverted (dark ink circle in light mode, light circle in dark)
    val circleColor = if (dark) Color(0xFFF3F3F6) else Color(0xFF14141A)
    val circleIcon = if (dark) Color(0xFF0E0E12) else Color(0xFFFBFBFD)

    val compact by animateFloatAsState(if (lyricsContent != null) 1f else 0f, tween(420), label = "Card artwork")
    val clock = rememberClockText()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 26.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: chevron-down left, "Now Playing" centered, clock right
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (onDismiss != null) "Dismiss player" else null,
                    tint = ink,
                    modifier = dismissModifier.size(48.dp).then(if (onDismiss != null) Modifier.clickable(onClick = onDismiss) else Modifier).padding(8.dp),
                )
                Text(
                    text = if (lyricsContent != null) "Lyrics" else "Now Playing",
                    color = ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = clock,
                    color = ink,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                val fullSize = minOf(maxWidth, (maxHeight - 92.dp).coerceAtLeast(64.dp))
                val coverSize = lerp(fullSize, 64.dp, compact)
                val top = lerp(((maxHeight - fullSize - 78.dp) / 2).coerceAtLeast(0.dp), 8.dp, compact)
                SkinAlbumArt(
                    scope = scope,
                    shape = RoundedCornerShape(lerp(26.dp, 11.dp, compact)),
                    modifier = Modifier.offset(x = (maxWidth - fullSize) / 2 * (1f - compact), y = top)
                        .size(coverSize).then(scope.artworkBounds),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 78.dp * compact)
                        .offset(y = lerp(top + coverSize + 12.dp, 14.dp, compact)),
                    horizontalAlignment = BiasAlignment.Horizontal(-compact),
                ) {
                    Text(
                        scope.title,
                        color = ink,
                        fontSize = (26 - 5 * compact).sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (lyricsContent != null) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(scope.artist, color = MutedColor, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (lyricsContent != null) {
                    Box(Modifier.fillMaxSize().padding(top = 84.dp).graphicsLayer { alpha = compact }) { lyricsContent(ink) }
                }
            }

            // Bar-meter progress + times
            CardBarMeter(scope = scope, ink = ink)

            Spacer(Modifier.height(20.dp))

            // Controls row: prev / play/pause / next
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = ink,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(onClick = scope.onPrev),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(circleColor)
                            .clickable(onClick = scope.onPlayPause),
                    ) {
                        Icon(
                            if (scope.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (scope.isPlaying) "Pause" else "Play",
                            tint = circleIcon,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Icon(
                        Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = ink,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable(onClick = scope.onNext),
                    )
                }
                if (onToggleLyrics != null) {
                    IconButton(
                        onClick = onToggleLyrics,
                        modifier = Modifier.align(Alignment.CenterEnd).size(48.dp)
                            .background(if (lyricsContent != null) ink.copy(alpha = 0.12f) else Color.Transparent, CircleShape),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Chat, if (lyricsContent != null) "Return to artwork" else "Show lyrics", tint = ink)
                    }
                }
            }
        }
    }
}

/**
 * Stylised bar-meter that doubles as the seek control. The bar heights are static and deterministic
 * (see [cardBarHeight]) — they represent the track "shape" visually but carry no real audio data.
 *
 * ponytail: bar heights are derived from a fixed sinusoidal formula and do NOT reflect actual audio
 * waveform or frequency content. This is a decorative progress indicator only.
 */
@Composable
private fun CardBarMeter(scope: SkinScope, ink: Color) {
    // Key on scope: a track change hands in a new SkinScope, and durationMs is a plain value
    // (not Compose state) — a keyless remember would keep dividing by the old track's length.
    val fraction by remember(scope) { derivedStateOf { scope.progressFraction() } }
    val duration = scope.durationMs
    val faintColor = ink.copy(alpha = 0.38f)

    Column(modifier = Modifier.fillMaxWidth()) {
        // Bar strip — tappable to seek, but only when the duration is known (live streams report 0).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .pointerInput(duration, scope.onSeek) {
                    detectTapGestures { offset ->
                        seekFromTap(offset.x, size.width, duration, scope.onSeek)
                    }
                },
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            val played = (fraction * BAR_COUNT).toInt()
            repeat(BAR_COUNT) { k ->
                val barFrac = cardBarHeight(k)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(barFrac)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (k < played) ink else faintColor),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        // Times row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatTime(scope.position()),
                color = MutedColor,
                fontSize = 12.sp,
            )
            if (scope.durationMs > 0) {
                Text(
                    text = formatTime(scope.durationMs),
                    color = MutedColor,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

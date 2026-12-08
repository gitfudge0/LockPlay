package com.lockplay.ui.lockscreen.skin

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockplay.R

private val Lettering = Color(0xFFE5D4BB)
private val Amber = Color(0xFFFFA420)

/** Coordinates are measured on the 720 × 1280 faceplate, including the tonearm bearing. */
@Composable
fun TurntableSkin(scope: SkinScope) {
    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color(0xFF302E2C)).statusBarsPadding().navigationBarsPadding().clipToBounds(),
    ) {
        val x = maxWidth / 720
        val y = maxHeight / 1280
        val typeScale = minOf(x, y).value
        fun area(left: Int, top: Int, width: Int, height: Int) =
            Modifier.offset(x * left, y * top).size(x * width, y * height)

        Box(area(0, 100, 630, 815).then(scope.artworkBounds))
        Image(painterResource(R.drawable.turntable_deck), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        val spin = rememberSpinAngle(scope.isPlaying, 1800)
        Image(
            painterResource(R.drawable.graphite_label),
            null,
            area(37, 344, 302, 302).graphicsLayer { rotationZ = spin() },
            contentScale = ContentScale.FillBounds,
        )
        Image(painterResource(R.drawable.graphite_pin), null, area(171, 477, 34, 38), contentScale = ContentScale.FillBounds)
        val armAngle by animateFloatAsState(
            targetValue = if (scope.isPlaying) 0f else -16f,
            animationSpec = tween(durationMillis = 600),
            label = "Tonearm",
        )
        Image(
            painterResource(R.drawable.graphite_arm),
            null,
            area(366, 190, 286, 622).graphicsLayer {
                transformOrigin = TransformOrigin(273f / 286, 6f / 622)
                rotationZ = armAngle
            },
            contentScale = ContentScale.FillBounds,
        )
        Text(
            rememberClockText(),
            modifier = area(36, 10, 200, 68),
            color = Lettering,
            fontSize = (47 * typeScale).sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Box(Modifier.offset(x * 270, y * 6)) { scope.lyricsPill?.invoke() }
        Text(
            scope.title.uppercase(),
            modifier = area(36, 955, 648, 64),
            color = Lettering,
            fontSize = (45 * typeScale).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (2 * typeScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            scope.artist.uppercase(),
            modifier = area(38, 1012, 644, 43),
            color = Lettering,
            fontSize = (24 * typeScale).sp,
            letterSpacing = (5 * typeScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        GraphiteProgress(scope, x, y)
        val duration = scope.durationMs
        Box(
            area(54, 1144, 198, 100).clickable(enabled = duration > 0, role = Role.Button) {
                scope.onSeek((scope.position() - 10_000L).coerceIn(0, duration))
            }.semantics { contentDescription = "Back 10 seconds" },
        )
        Box(
            area(258, 1144, 204, 100).clickable(role = Role.Button, onClick = scope.onPlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (scope.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                if (scope.isPlaying) "Pause" else "Play",
                Modifier.size(x * 56),
                tint = Lettering,
            )
        }
        Box(
            area(468, 1144, 198, 100).clickable(enabled = duration > 0, role = Role.Button) {
                scope.onSeek((scope.position() + 10_000L).coerceIn(0, duration))
            }.semantics { contentDescription = "Forward 10 seconds" },
        )
    }
}

@Composable
private fun GraphiteProgress(scope: SkinScope, x: Dp, y: Dp) {
    val duration = scope.durationMs
    var drag by remember(scope.title, duration) { mutableStateOf<Float?>(null) }
    val position = drag?.let { (it.toDouble() * duration).toLong() } ?: scope.position()
    val fraction = drag ?: scope.progressFraction()
    val font = (24 * minOf(x, y).value).sp
    Box(Modifier.offset(x * 30, y * 1045).size(x * 77, y * 64), contentAlignment = Alignment.CenterStart) {
        Text(formatTime(position), color = Lettering, fontSize = font, maxLines = 1)
    }
    Box(Modifier.offset(x * 608, y * 1045).size(x * 82, y * 64), contentAlignment = Alignment.CenterEnd) {
        Text(formatTime(duration), color = Lettering, fontSize = font, maxLines = 1)
    }
    Box(Modifier.offset(x * 111, y * 1043).size(x * 494, y * 68), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val mid = size.height / 2
            val head = Offset(size.width * fraction, mid)
            drawLine(Lettering.copy(alpha = .5f), Offset(0f, mid), Offset(size.width, mid), 1.dp.toPx())
            drawLine(Amber, Offset(0f, mid), head, 2.dp.toPx())
            drawCircle(Amber, radius = x.toPx() * 7, center = head)
        }
        Slider(
            value = fraction,
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { scope.onSeek((it.toDouble() * duration).toLong()) }
                drag = null
            },
            enabled = duration > 0,
            modifier = Modifier.fillMaxSize().alpha(0f).semantics { contentDescription = "Playback position" },
        )
    }
}

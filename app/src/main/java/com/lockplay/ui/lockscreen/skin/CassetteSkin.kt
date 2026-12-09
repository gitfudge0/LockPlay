package com.lockplay.ui.lockscreen.skin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockplay.R
import kotlin.math.roundToInt

private val LabelTypeface = FontFamily(Font(R.font.liberation_sans))
private val LabelInk = Color(0xFF29251E)

@Composable
fun CassetteSkin(scope: SkinScope) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val portraitW = maxWidth
        val portraitH = maxHeight
        // Lay out the landscape tape at swapped dimensions, then rotate 90° to fill the portrait
        // screen. requiredSize ignores the (portrait) parent constraints so width can exceed it.
        Box(
            modifier = Modifier
                .requiredSize(width = portraitH, height = portraitW)
                .graphicsLayer { rotationZ = 90f },
        ) {
            CassetteBody(scope)
        }
    }
}

/** Static molded shell and paper stock, with live metadata, hubs and transport layered on top. */
@Composable
private fun CassetteBody(scope: SkinScope) {
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        BoxWithConstraints(Modifier.aspectRatio(1672f / 941f)) {
            val width = maxWidth
            val height = maxHeight
            val scale = height.value / 400f
            val shell = ImageBitmap.imageResource(R.drawable.cassette_shell)
            Image(shell, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            val progress = if (scope.durationMs > 0) scope.progressFraction() else 0f
            TapeWindow(shell, progress)

            Box(Modifier.offset(width * 0.16f, height * 0.28f).size(width * 0.69f, height * 0.30f).then(scope.artworkBounds))
            val spin = rememberSpinAngle(scope.isPlaying, 3500)
            for (center in listOf(0.281f, 0.716f)) {
                Image(
                    painterResource(R.drawable.cassette_hub),
                    null,
                    Modifier.offset(x = width * center - height * 0.09f, y = height * 0.331f)
                        .size(height * 0.18f).graphicsLayer { rotationZ = spin() }.clip(CircleShape),
                )
            }
            // The upper red stripe also indicates elapsed playback.
            Box(
                Modifier.offset(x = width * 0.033f, y = height * 0.06f)
                    .width(width * 0.936f * progress).height(height * 0.022f)
                    .background(Color.White.copy(alpha = 0.32f)),
            )
            Text(
                "ACOUSTIC CASSETTE",
                modifier = Modifier.offset(x = width * 0.053f, y = height * 0.093f),
                color = LabelInk,
                fontFamily = LabelTypeface,
                fontSize = (14.5f * scale).sp,
                letterSpacing = 0.sp,
                maxLines = 1,
            )
            Column(
                Modifier.offset(x = width * 0.28f, y = height * 0.076f)
                    .width(width * 0.44f).height(height * 0.164f),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    scope.title.uppercase(),
                    color = LabelInk,
                    fontFamily = LabelTypeface,
                    letterSpacing = 0.sp,
                    fontSize = (27 * scale).sp,
                    lineHeight = (33 * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    scope.artist.uppercase(),
                    color = LabelInk,
                    fontFamily = LabelTypeface,
                    letterSpacing = 0.sp,
                    fontSize = (19 * scale).sp,
                    lineHeight = (22 * scale).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.offset(x = width * 0.30f, y = height * 0.736f).width(width * 0.40f).height(height * 0.135f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TapeButton(Icons.Rounded.SkipPrevious, "Previous", scope.onPrev, scale)
                TapeButton(
                    if (scope.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    if (scope.isPlaying) "Pause" else "Play",
                    scope.onPlayPause,
                    scale,
                )
                TapeButton(Icons.Rounded.SkipNext, "Next", scope.onNext, scale)
            }
            Box(Modifier.offset(x = width * 0.04f, y = height * 0.71f)) { scope.lyricsPill?.invoke() }
        }
    }
}

/** Resize the photographed tape packs inside the window, keeping the molded frame fixed. */
@Composable
private fun TapeWindow(shell: ImageBitmap, progress: Float) {
    Canvas(Modifier.fillMaxSize()) {
        // Pixel bounds of the glass interior in the 1672 x 941 shell artwork.
        val left = 632
        val right = 1040
        val gap = 812
        val top = 308
        val bottom = 489
        val scaleX = size.width / shell.width
        val scaleY = size.height / shell.height
        val seam = ((right - 20 - (right - left - 40) * progress) * scaleX).roundToInt()
        val y = (top * scaleY).roundToInt()
        val height = (bottom * scaleY).roundToInt() - y
        fun drawPack(start: Int, end: Int, x: Int, width: Int) {
            if (width > 0 && height > 0) {
                drawImage(
                    shell,
                    srcOffset = IntOffset(start, top),
                    srcSize = IntSize(end - start, bottom - top),
                    dstOffset = IntOffset(x, y),
                    dstSize = IntSize(width, height),
                )
            }
        }
        val x = (left * scaleX).roundToInt()
        drawPack(left, gap, x, seam - x)
        drawPack(gap, right, seam, (right * scaleX).roundToInt() - seam)
    }
}

@Composable
private fun TapeButton(icon: ImageVector, label: String, action: () -> Unit, scale: Float) {
    Box(Modifier.size((48 * scale).dp).clickable(role = Role.Button, onClick = action), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size((26 * scale).dp), tint = Color(0xFFF2ECD9))
    }
}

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockplay.R
import kotlin.math.roundToInt
import kotlin.random.Random
import androidx.compose.ui.graphics.Canvas as BitmapCanvas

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
            val leftRadius = tapeRadius(1f - progress)
            val rightRadius = tapeRadius(progress)
            val leftAngle = rememberSpinAngle(scope.isPlaying, (leftRadius * 10).roundToInt())
            val rightAngle = rememberSpinAngle(scope.isPlaying, (rightRadius * 10).roundToInt())
            TapeWindow(shell, leftRadius, rightRadius, leftAngle, rightAngle)

            Box(Modifier.offset(width * 0.16f, height * 0.28f).size(width * 0.69f, height * 0.30f).then(scope.artworkBounds))
            for ((center, angle) in listOf(0.281f to leftAngle, 0.716f to rightAngle)) {
                Image(
                    painterResource(R.drawable.cassette_hub),
                    null,
                    Modifier.offset(x = width * center - height * 0.09f, y = height * 0.331f)
                        .size(height * 0.18f).graphicsLayer { rotationZ = -angle() }.clip(CircleShape),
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

/** Bake the fine edges once so their irregularities turn with the reel and stay stable on seeks. */
private fun windingTexture(seed: Int): ImageBitmap {
    val bitmap = ImageBitmap(784, 784)
    val random = Random(seed)
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, BitmapCanvas(bitmap), Size(784f, 784f)) {
        var radius = 132f
        while (radius < 393f) {
            val center = Offset(392f + random.nextFloat() * 2f - 1f, 392f + random.nextFloat() * 2f - 1f)
            val proud = random.nextInt(6) == 0
            val width = if (proud) 2.3f else 1.1f
            drawCircle(Color(0xA5150F0C), radius, center, style = Stroke(width))
            drawCircle(Color(0x557E5D47), radius + width, center, style = Stroke(1f))
            if (proud) {
                val extent = Offset(radius, radius)
                drawArc(
                    Color(0xA296745B),
                    random.nextFloat() * 360f,
                    80f + random.nextFloat() * 130f,
                    false,
                    center - extent,
                    Size(radius * 2f, radius * 2f),
                    style = Stroke(1.6f),
                )
            }
            radius += 2.8f + random.nextFloat() * 3.2f
        }
    }
    return bitmap
}

/** The opaque shell hides the packs except where their circular edges cross the glass. */
@Composable
private fun TapeWindow(
    shell: ImageBitmap,
    leftRadius: Float,
    rightRadius: Float,
    leftAngle: () -> Float,
    rightAngle: () -> Float,
) {
    val leftLayers = remember { windingTexture(17) }
    val rightLayers = remember { windingTexture(53) }
    val packClip = remember { Path() }
    Canvas(Modifier.fillMaxSize()) {
        scale(size.width / 1672f, size.height / 941f, Offset.Zero) {
            clipRect(632f, 308f, 1040f, 489f) {
                // Sample the exposed backing from the original window, including its top shadow.
                drawImage(shell, IntOffset(792, 308), IntSize(36, 181), IntOffset(632, 308), IntSize(408, 181))
                fun pack(center: Offset, radius: Float, angle: Float, layers: ImageBitmap) {
                    rotate(-angle, center) {
                        drawCircle(
                            Brush.sweepGradient(
                                listOf(Color(0xFF39271E), Color(0xFF241B18), Color(0xFF483328), Color(0xFF39271E)),
                                center,
                            ),
                            radius,
                            center,
                        )
                        packClip.reset()
                        packClip.addOval(Rect(center, radius))
                        clipPath(packClip) {
                            drawImage(layers, center - Offset(392f, 392f))
                        }
                    }
                    drawCircle(Color(0xAA211814), radius, center, style = Stroke(2f))
                }
                pack(Offset(1672f * 0.281f, 941f * 0.421f), leftRadius, leftAngle(), leftLayers)
                pack(Offset(1672f * 0.716f, 941f * 0.421f), rightRadius, rightAngle(), rightLayers)
                drawRect(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.58f), Color.Transparent), 308f, 355f))
            }
        }
    }
}

@Composable
private fun TapeButton(icon: ImageVector, label: String, action: () -> Unit, scale: Float) {
    Box(Modifier.size((48 * scale).dp).clickable(role = Role.Button, onClick = action), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size((26 * scale).dp), tint = Color(0xFFF2ECD9))
    }
}

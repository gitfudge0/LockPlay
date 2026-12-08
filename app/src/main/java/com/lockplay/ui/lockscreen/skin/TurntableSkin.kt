package com.lockplay.ui.lockscreen.skin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lockplay.R

private val DeckType = FontFamily(Font(R.font.liberation_sans))
private val Paper = Color(0xFFE8DFCB)
private val Ink = Color(0xFF29251E)

/** The record label turns independently of the photographed deck so reflections stay stationary. */
@Composable
fun TurntableSkin(scope: SkinScope) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color(0xFF211F1C))
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(rememberClockText(), color = Paper, fontSize = 14.sp, fontFamily = DeckType)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(6.dp).background(if (scope.isPlaying) Color(0xFFD98147) else Color.Gray, CircleShape))
                Text(if (scope.isPlaying) "PLAYING" else "PAUSED", color = Paper, fontSize = 10.sp, letterSpacing = 1.sp, fontFamily = DeckType)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            RecordDeck(scope)
        }
        scope.lyricsPill?.let { pill ->
            Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)) { pill() }
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                .background(Paper, RoundedCornerShape(2.dp)).padding(horizontal = 15.dp, vertical = 10.dp),
        ) {
            Text(scope.title.uppercase(), color = Ink, fontFamily = DeckType, fontSize = 24.sp, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(scope.artist.uppercase(), color = Ink, fontFamily = DeckType, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(9.dp))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DeckKey("PREVIOUS", scope.onPrev, Modifier.weight(1f))
            DeckKey(if (scope.isPlaying) "PAUSE" else "PLAY", scope.onPlayPause, Modifier.weight(1.3f))
            DeckKey("NEXT", scope.onNext, Modifier.weight(1f))
        }
    }
}

@Composable
private fun RecordDeck(scope: SkinScope) {
    val spin = rememberSpinAngle(scope.isPlaying, 1800)
    BoxWithConstraints(Modifier.aspectRatio(1f)) {
        Image(painterResource(R.drawable.turntable_deck), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        // Fractions are measured against the square asset, so the label stays on its spindle at every size.
        val diameter = maxWidth * 0.274f
        Box(
            Modifier.offset(x = maxWidth * 0.409f - diameter / 2, y = maxHeight * 0.471f - diameter / 2)
                .size(diameter).graphicsLayer { rotationZ = spin() },
            contentAlignment = Alignment.Center,
        ) {
            if (scope.state.albumArt != null) {
                SkinAlbumArt(scope, CircleShape, Modifier.fillMaxSize())
                Box(Modifier.size(diameter * 0.08f).background(Color(0xFFD2CFC4), CircleShape))
            } else {
                Text("33⅓", color = Ink, fontFamily = DeckType, fontSize = (diameter.value * 0.18f).sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = diameter * 0.12f))
            }
        }
    }
}

@Composable
private fun DeckKey(label: String, action: () -> Unit, modifier: Modifier) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(3.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFE2DFD4), Color(0xFFB5B2A7), Color(0xFF99978E))))
            .clickable(role = Role.Button, onClick = action),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontFamily = DeckType, color = Ink, fontSize = 12.sp, letterSpacing = 1.sp)
    }
}

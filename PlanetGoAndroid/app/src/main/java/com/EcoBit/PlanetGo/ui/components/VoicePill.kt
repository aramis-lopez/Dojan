package com.EcoBit.PlanetGo.ui.components

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.ai.BroteVoice
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Burbuja flotante con la cara de Brote mientras habla: mueve la boca con cada palabra.
 * Se puede arrastrar y se pega al borde más cercano (izquierda, derecha, arriba o abajo); recuerda dónde la dejaste.
 * Al tocarla aparece "Silenciar hoy".
 */
@Composable
fun VoiceBubble(speaking: Boolean, word: BroteVoice.WordTick?, onMuteToday: () -> Unit) {
    val prefs = LocalContext.current.getSharedPreferences("planetgo", Context.MODE_PRIVATE)
    var edge by remember { mutableIntStateOf(prefs.getInt("bubbleEdge", EDGE_RIGHT)) }
    var frac by remember { mutableStateOf(prefs.getFloat("bubbleFrac", 0.22f)) }
    var menu by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(menu) { if (menu) { delay(4500); menu = false } }

    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        val b = with(density) { BUBBLE.toPx() }
        val m = with(density) { 10.dp.toPx() }
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        fun spot(e: Int, f: Float): Offset {
            val fx = m + f * (w - b - 2 * m)
            val fy = m + f * (h - b - 2 * m)
            return when (e) {
                EDGE_LEFT -> Offset(m, fy)
                EDGE_RIGHT -> Offset(w - b - m, fy)
                EDGE_TOP -> Offset(fx, m)
                else -> Offset(fx, h - b - m)
            }
        }
        val pos = remember(w, h) { Animatable(spot(edge, frac), Offset.VectorConverter) }
        val scope = rememberCoroutineScope()

        fun snap() {
            val p = pos.value
            val dists = listOf(p.x - m, w - b - m - p.x, p.y - m, h - b - m - p.y)
            val e = dists.indices.minBy { dists[it] }
            val f = if (e == EDGE_LEFT || e == EDGE_RIGHT) (p.y - m) / (h - b - 2 * m) else (p.x - m) / (w - b - 2 * m)
            edge = e; frac = f.coerceIn(0f, 1f)
            prefs.edit().putInt("bubbleEdge", edge).putFloat("bubbleFrac", frac).apply()
            scope.launch { pos.animateTo(spot(edge, frac), spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
        }

        val visible = speaking || menu || dragging
        // Opción para silenciar, del lado de la pantalla con más espacio
        var chipW by remember { mutableIntStateOf(0) }
        var chipH by remember { mutableIntStateOf(0) }
        val gap = with(density) { 8.dp.toPx() }
        val p = pos.value
        val chipOffset = when (edge) {
            EDGE_LEFT -> Offset(p.x + b + gap, p.y + (b - chipH) / 2)
            EDGE_RIGHT -> Offset(p.x - gap - chipW, p.y + (b - chipH) / 2)
            EDGE_TOP -> Offset((p.x + b / 2 - chipW / 2).coerceIn(m, w - chipW - m), p.y + b + gap)
            else -> Offset((p.x + b / 2 - chipW / 2).coerceIn(m, w - chipW - m), p.y - gap - chipH)
        }
        AnimatedVisibility(
            visible && menu, enter = fadeIn() + scaleIn(initialScale = 0.8f), exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier = Modifier.offset { IntOffset(chipOffset.x.roundToInt(), chipOffset.y.roundToInt()) }
                .onSizeChanged { chipW = it.width; chipH = it.height },
        ) {
            Row(
                Modifier.shadow(8.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(PG.Ink)
                    .clickable { menu = false; onMuteToday() }.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeOff, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Silenciar hoy", style = PGType.BodyBold.copy(color = Color.White, fontSize = 14.sp), maxLines = 1, softWrap = false)
            }
        }

        AnimatedVisibility(
            visible, enter = fadeIn() + scaleIn(initialScale = 0.5f), exit = fadeOut() + scaleOut(targetScale = 0.5f),
            modifier = Modifier.offset { IntOffset(pos.value.x.roundToInt(), pos.value.y.roundToInt()) },
        ) {
            Box(
                Modifier.size(BUBBLE)
                    .semantics { contentDescription = "Brote está hablando. Toca para silenciarlo." }
                    .pointerInput(w, h) {
                        detectDragGestures(
                            onDragStart = { dragging = true },
                            onDragEnd = { dragging = false; snap() },
                            onDragCancel = { dragging = false; snap() },
                        ) { change, drag ->
                            change.consume(); menu = false
                            scope.launch { pos.snapTo(Offset((pos.value.x + drag.x).coerceIn(0f, w - b), (pos.value.y + drag.y).coerceIn(0f, h - b))) }
                        }
                    }
                    .clickable { menu = !menu },
            ) {
                TalkingFace(word, Modifier.size(BUBBLE))
                // Pista de que se puede silenciar
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(3.dp, 3.dp).size(20.dp).clip(CircleShape).background(Color.White)
                        .border(1.5.dp, PG.Line, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Rounded.VolumeOff, null, tint = PG.Ink, modifier = Modifier.size(12.dp)) }
            }
        }
    }
}

/** La cara de Brote en un círculo; la boca se abre una vez por sílaba de cada palabra que dice. */
@Composable
private fun TalkingFace(word: BroteVoice.WordTick?, modifier: Modifier) {
    val mouth = remember { Animatable(0.15f) }
    LaunchedEffect(word?.seq) {
        val w = word ?: return@LaunchedEffect
        repeat(w.syllables) {
            mouth.animateTo(1f, tween(70))
            mouth.animateTo(0.15f, tween((w.syllableMs - 70).toInt().coerceAtLeast(60)))
        }
    }
    Box(
        modifier.shadow(10.dp, CircleShape).clip(CircleShape).background(PG.LeafLight).border(3.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Acercamos a Brote para que la copa (con la cara) llene el círculo
        Brote(Modifier.requiredSize(BUBBLE * 1.55f).offset(y = -BUBBLE * 0.01f), size = BUBBLE * 1.55f, mouth = mouth.value)
    }
}

private val BUBBLE = 62.dp
private const val EDGE_LEFT = 0
private const val EDGE_RIGHT = 1
private const val EDGE_TOP = 2
private const val EDGE_BOTTOM = 3

/** Permite que cualquier pantalla haga hablar a Brote: `LocalSay.current("Hola")`. */
val LocalSay = staticCompositionLocalOf<(String) -> Unit> { {} }

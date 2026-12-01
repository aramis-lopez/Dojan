package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.data.Profile
import com.EcoBit.PlanetGo.ui.components.SpeechBubble
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.topicColors
import kotlinx.coroutines.delay

private val zigzag = listOf(0, -56, -84, -56, 0, 56, 84, 56)

private val funFacts = listOf(
    "¿Sabías que un foco LED dura unos 15 años? 💡",
    "Una llave que gotea tira 30 litros al día 💧",
    "Reciclar una lata ahorra la energía de 3 horas de tele 📺",
    "Un árbol limpia unos 22 kg de CO₂ al año 🌳",
    "Las pilas nunca van a la basura 🔋",
    "¡Tú puedes! Una lección al día hace la diferencia ✨",
)

/** Camino de niveles estilo juego, con Brote junto a la lección actual. */
@Composable
fun LearningPath(
    topic: String,
    titles: List<String>,
    profile: Profile,
    onPractice: (() -> Unit)? = null,
    onStart: (Int) -> Unit,
) {
    val colors = topicColors(topic)
    val done = profile.progress[topic] ?: 0
    var fact by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(fact) { if (fact != null) { delay(3500); fact = null } }

    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        titles.forEachIndexed { i, title ->
            val state = when { i < done -> NodeState.Done; i == done -> NodeState.Current; else -> NodeState.Locked }
            val x = zigzag[i % zigzag.size]
            Box(Modifier.fillMaxWidth().height(if (state == NodeState.Current) 132.dp else 96.dp)) {
                Box(Modifier.align(Alignment.BottomCenter).offset(x = x.dp)) {
                    PathNode(
                        state = state, colorsMain = colors.main, colorsDark = colors.dark,
                        icon = if (i == titles.size - 1) NodeIcon.Trophy else NodeIcon.Star,
                        label = if (state == NodeState.Current) title else null,
                        onClick = { if (state != NodeState.Locked) onStart(i) },
                    )
                }
                // Brote acompaña la lección actual, del lado contrario del zigzag
                if (state == NodeState.Current) {
                    val side = if (x <= 0) 1 else -1
                    Box(
                        Modifier.align(Alignment.BottomCenter).offset(x = (x + side * 110).dp, y = 6.dp)
                            .clickable(remember { MutableInteractionSource() }, null) { fact = funFacts.random() },
                    ) {
                        Brote(size = 84.dp, mood = if (fact != null) BroteMood.Talk else BroteMood.Idle, lookX = -side * 0.6f)
                    }
                    androidx.compose.animation.AnimatedVisibility(
                        fact != null,
                        Modifier.align(Alignment.TopCenter).padding(horizontal = 16.dp).offset(y = (-12).dp),
                        enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut(),
                    ) {
                        SpeechBubble(fact.orEmpty(), Modifier.widthIn(max = 280.dp))
                    }
                }
            }
        }
        if (done >= titles.size) {
            Spacer(Modifier.height(16.dp))
            Text("¡Tema completado! Puedes repetir cualquier lección.", style = PGType.Caption.copy(color = colors.dark), textAlign = TextAlign.Center)
        }
        if (onPractice != null) {
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White)
                    .clickable(onClick = onPractice).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.dark, modifier = Modifier.size(26.dp))
                Spacer(Modifier.size(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Práctica con Brote", style = PGType.BodyBold)
                    Text("Opcional · preguntas nuevas hechas por IA según tu rutina", style = PGType.Caption)
                }
            }
        }
    }
}

private enum class NodeState { Done, Current, Locked }
private enum class NodeIcon { Star, Trophy }

@Composable
private fun PathNode(state: NodeState, colorsMain: Color, colorsDark: Color, icon: NodeIcon, label: String?, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "node")
    val bounce by t.animateFloat(0f, -6f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "b")
    val ring by t.animateFloat(1f, 1.25f, infiniteRepeatable(tween(1100), RepeatMode.Restart), label = "r")
    val size = if (state == NodeState.Current) 76.dp else 62.dp
    val face = if (state == NodeState.Locked) PG.Locked else colorsMain
    val edge = if (state == NodeState.Locked) PG.LockedDark else colorsDark

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (label != null) {
            Box(
                Modifier.widthIn(max = 210.dp).graphicsLayer { translationY = bounce * density }.clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .border(2.dp, PG.Line, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("EMPEZAR · $label", style = PGType.Caption.copy(color = colorsDark, fontSize = 12.sp), textAlign = TextAlign.Center, maxLines = 2)
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.clickable(remember { MutableInteractionSource() }, null, onClick = onClick)) {
            if (state == NodeState.Current) {
                Box(Modifier.size(size).graphicsLayer { scaleX = ring; scaleY = ring; alpha = (1.25f - ring) * 3f }.clip(CircleShape).background(colorsMain.copy(alpha = 0.35f)))
            }
            Box(Modifier.size(size).offset(y = 5.dp).clip(CircleShape).background(edge))
            Box(Modifier.size(size).clip(CircleShape).background(face), contentAlignment = Alignment.Center) {
                val iv = when {
                    state == NodeState.Locked -> Icons.Rounded.Lock
                    state == NodeState.Done -> Icons.Rounded.Check
                    icon == NodeIcon.Trophy -> Icons.Rounded.EmojiEvents
                    else -> Icons.Rounded.Star
                }
                Icon(iv, null, tint = if (state == NodeState.Locked) PG.LockedDark else Color.White, modifier = Modifier.size(size * 0.45f))
            }
        }
    }
}

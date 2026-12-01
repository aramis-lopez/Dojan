package com.EcoBit.PlanetGo.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Globo de diálogo con colita hacia la izquierda (para Brote). */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, color: Color = Color.White) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(12.dp, 18.dp).background(color, GenericShape { s, _ ->
                moveTo(s.width, 0f); lineTo(0f, s.height / 2); lineTo(s.width, s.height); close()
            }),
        )
        Box(Modifier.clip(RoundedCornerShape(18.dp)).background(color).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(text, style = PGType.Body.copy(fontSize = 15.sp))
        }
    }
}

/** Panel inferior tras COMPROBAR. Los errores usan coral suave y un mensaje amable, nunca rojo ni castigos. */
@Composable
fun FeedbackPanel(visible: Boolean, correct: Boolean, title: String, explain: String, onContinue: () -> Unit) {
    AnimatedVisibility(visible, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
        val bg = if (correct) PG.LeafLight else PG.CoralLight
        val fg = if (correct) PG.LeafDark else Color(0xFFD9592B)
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(bg)
                .navigationBarsPadding().padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(if (correct) Icons.Rounded.Check else Icons.Rounded.Lightbulb, null, tint = fg)
                }
                Spacer(Modifier.size(10.dp))
                Text(title, style = PGType.Heading.copy(color = fg))
            }
            if (explain.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(explain, style = PGType.Body.copy(color = fg))
            }
            Spacer(Modifier.height(16.dp))
            GameButton("Continuar", style = if (correct) ButtonStyle.Primary else ButtonStyle.Danger, onClick = onContinue)
        }
    }
}

/** Brote se asoma desde un lado con un mensaje (como Duo entre lecciones). */
@Composable
fun BroteCoach(visible: Boolean, text: String, modifier: Modifier = Modifier, mood: BroteMood = BroteMood.Cheer) {
    AnimatedVisibility(
        visible, modifier = modifier,
        enter = slideInHorizontally(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)) { -it } + fadeIn(),
        exit = slideOutHorizontally(tween(250)) { -it } + fadeOut(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
            Brote(size = 110.dp, mood = mood)
            SpeechBubble(text, Modifier.widthIn(max = 220.dp))
        }
    }
}

@Composable
fun PGTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    container: Color = Color.White,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, style = PGType.Body.copy(color = PG.Muted)) },
        modifier = modifier.fillMaxWidth(),
        singleLine = singleLine,
        textStyle = PGType.Body,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = container, unfocusedContainerColor = container,
            focusedBorderColor = PG.Leaf, unfocusedBorderColor = container, cursorColor = PG.Leaf,
        ),
    )
}

/** Confeti de hojitas y estrellas para celebrar. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 40) {
    val pieces = remember {
        List(count) {
            Triple(Random.nextFloat(), Random.nextFloat() * 0.6f + 0.4f, listOf(PG.Leaf, PG.Sun, PG.Water, PG.Air, PG.Coral)[Random.nextInt(5)])
        }
    }
    val t = rememberInfiniteTransition(label = "confetti")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3200)), label = "fall")
    Canvas(modifier.fillMaxSize()) {
        pieces.forEachIndexed { i, (x, speed, color) ->
            val prog = (p * speed + i / count.toFloat()) % 1f
            val y = prog * size.height * 1.1f - 40f
            val dx = sin((prog * 6 + i) * 1.3f) * 30f
            rotate(prog * 360f * (if (i % 2 == 0) 1 else -1), pivot = Offset(x * size.width + dx, y)) {
                if (i % 3 == 0) drawCircle(color, 7f, Offset(x * size.width + dx, y))
                else drawRoundRect(color, Offset(x * size.width + dx - 8f, y - 4f), Size(16f, 8f), androidx.compose.ui.geometry.CornerRadius(4f))
            }
        }
    }
}

/** Puntos animados de "Brote está escribiendo". */
@Composable
fun TypingDots(color: Color = PG.Muted, dot: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "typing")
    val phase by t.animateFloat(0f, 1f, infiniteRepeatable(tween(900)), label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(3) { i ->
            val a = ((sin((phase * 2 * Math.PI) - i * 0.8) + 1) / 2).toFloat()
            Box(Modifier.size(dot).clip(CircleShape).background(color.copy(alpha = 0.35f + a * 0.65f)))
        }
    }
}

@Suppress("unused")
private fun polar(r: Float, a: Float) = Offset(r * cos(a), r * sin(a))

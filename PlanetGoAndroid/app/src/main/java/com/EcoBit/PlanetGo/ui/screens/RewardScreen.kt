package com.EcoBit.PlanetGo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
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
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.ui.components.Co2Link
import com.EcoBit.PlanetGo.ui.components.Co2Sheet
import com.EcoBit.PlanetGo.ui.components.Co2Words
import com.EcoBit.PlanetGo.ui.components.Confetti
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.topicColors
import kotlinx.coroutines.delay

/** Cierre de lección: qué lograste, tu reto para la semana (con su impacto explicado) y qué sigue. */
@Composable
fun RewardScreen(vm: AppViewModel, nav: NavController) {
    val r = vm.lastReward
    var co2Info by remember { mutableStateOf(false) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(250); pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
    BackHandler { nav.popBackStack() }
    if (r == null) { LaunchedEffect(Unit) { nav.popBackStack() }; return }
    val c = topicColors(r.topic)

    Box(Modifier.fillMaxSize().background(PG.LeafLight)) {
        Confetti()
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 20.dp)) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(12.dp))
                Brote(size = 150.dp, mood = BroteMood.Cheer)
                Text(
                    when { r.topicDone -> "¡Tema completado!"; r.practice -> "¡Práctica terminada!"; else -> "¡Lección completada!" },
                    style = PGType.Display.copy(color = PG.LeafDark, fontSize = 30.sp), textAlign = TextAlign.Center,
                )
                Text("Terminaste «${r.lessonTitle}»", style = PGType.Body.copy(color = PG.InkSoft), textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))

                // Resultado de la lección
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stat(Modifier.weight(1f), Icons.Rounded.CheckCircle, PG.LeafDark, "${r.correct} de ${r.total}", "respuestas bien")
                    Stat(Modifier.weight(1f), Icons.Rounded.Star, PG.SunDark, "+${r.xp}", "estrellas")
                    Stat(Modifier.weight(1f), Icons.Rounded.LocalFireDepartment, PG.Coral, "${r.streak}", if (r.streak == 1) "día de racha" else "días de racha")
                }
                Spacer(Modifier.height(14.dp))

                // Reto de la semana con su impacto en palabras
                Column(
                    Modifier.fillMaxWidth().graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                        .clip(RoundedCornerShape(22.dp)).background(Color.White).padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Flag, null, tint = c.dark, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (r.kid) "Tu misión en casa" else "Tu reto para esta semana", style = PGType.Caption.copy(color = c.dark))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(r.habit, style = PGType.Heading)
                    Spacer(Modifier.height(10.dp))
                    Text(impactSentence(r.kid, r.pesosMes, r.kgMes), style = PGType.Body.copy(fontSize = 15.sp, color = PG.InkSoft))
                    if (r.kgMes > 0) {
                        Spacer(Modifier.height(6.dp))
                        Co2Link("¿Qué es el CO₂?") { co2Info = true }
                    }
                }
                Spacer(Modifier.height(14.dp))
                // Qué sigue
                val next = when {
                    r.topicDone -> "Terminaste todo el tema. Puedes repetir lecciones, practicar con Brote o empezar otro tema."
                    r.nextTitle != null -> "Siguiente lección: «${r.nextTitle}»"
                    else -> null
                }
                if (next != null) {
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(c.light).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ArrowForward, null, tint = c.dark)
                        Spacer(Modifier.width(8.dp))
                        Text(next, style = PGType.BodyBold.copy(fontSize = 14.sp, color = PG.Ink))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Box(Modifier.padding(vertical = 16.dp)) { GameButton("Continuar") { nav.popBackStack() } }
        }
    }
    if (co2Info) Co2Sheet(vm.content.co2, r.kid, r.kgMes, onDismiss = { co2Info = false })
    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    LaunchedEffect(Unit) {
        val title = when { r.topicDone -> "¡Tema completado!"; r.practice -> "¡Práctica terminada!"; else -> "¡Lección completada!" }
        say("$title Respondiste ${r.correct} de ${r.total} bien. " + (if (r.kid) "Tu misión en casa: " else "Tu reto para esta semana: ") + r.habit + ". " + impactSentence(r.kid, r.pesosMes, r.kgMes))
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.stopVoice() } }
}

/** "Si lo haces cada mes ahorras unos $40 y evitas 4.5 kg de CO₂, como dejar de manejar 24 km." */
fun impactSentence(kid: Boolean, pesos: Int, kg: Double): String = when {
    kid && kg > 0 -> "¡Si lo haces, ayudas a que el aire esté más limpio! Evitas ${Footprint.formatKg(kg)} kg de CO₂ al mes, que ${Co2Words.forKids(kg)}."
    kid -> "¡Si lo haces, ayudas a cuidar el planeta todos los días!"
    pesos > 0 && kg > 0 -> "Si lo haces durante un mes ahorras unos $$pesos y evitas ${Footprint.formatKg(kg)} kg de CO₂, ${Co2Words.likeDriving(kg)} menos."
    kg > 0 -> "Si lo haces durante un mes evitas ${Footprint.formatKg(kg)} kg de CO₂, ${Co2Words.likeDriving(kg)} menos."
    pesos > 0 -> "Si lo haces durante un mes ahorras unos $$pesos."
    else -> "Es un paso pequeño que prepara a tu familia para ahorrar más."
}

@Composable
private fun Stat(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, value: String, label: String) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, style = PGType.Heading.copy(color = color, fontSize = 18.sp))
        Text(label, style = PGType.Caption.copy(fontSize = 12.sp), textAlign = TextAlign.Center)
    }
}

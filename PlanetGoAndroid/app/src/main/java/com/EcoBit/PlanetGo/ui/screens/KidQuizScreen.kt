package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.SpeechBubble
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

/** Primer juego de un peque: Brote se presenta y hace 3 preguntas sencillas para conocerlo. */
@Composable
fun KidQuizScreen(vm: AppViewModel, onExit: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return
    val quiz = vm.content.kidQuiz
    var step by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<String, String>() }

    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    LaunchedEffect(step) {
        if (step == 0) say("¡Hola, ${p.name}! Soy Brote. ¿Jugamos a cuidar el planeta?")
        if (step > quiz.size) {
            val av = vm.content.avatar(vm.kidAvatarFor(p.id, answers["k3"] ?: "energia"))
            say("¡Eres un Guardián del Planeta! " + (av?.let { "Tu compañero es ${it.name}. " } ?: "") + "Ganaste tus primeras 10 estrellas.")
        }
    }
    Column(Modifier.fillMaxSize().background(PG.AirLight).systemBarsPadding()) {
        TopBar(onBack = { if (step > 0) step-- else onExit() }, progress = (step + 1f) / (quiz.size + 2)) {
            androidx.compose.material3.TextButton(onClick = onExit) {
                Text("Cambiar perfil", style = PGType.BodyBold.copy(color = PG.InkSoft, fontSize = 14.sp))
            }
        }
        AnimatedContent(
            step, Modifier.weight(1f),
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) },
            label = "kidquiz",
        ) { s ->
            when {
                s == 0 -> Column(Modifier.fillMaxSize().padding(20.dp)) {
                    Spacer(Modifier.weight(1f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Brote(size = 130.dp, mood = BroteMood.Wave)
                        SpeechBubble("¡Hola, ${p.name}! Soy Brote 🌳 ¿Jugamos a cuidar el planeta?")
                    }
                    Spacer(Modifier.weight(1.3f))
                    GameButton("¡Sí, vamos!") { step++ }
                }
                s <= quiz.size -> QuizStep(quiz[s - 1], answers[quiz[s - 1].id], PG.AirDark, PG.AirLight.copy(alpha = 0.6f)) {
                    answers[quiz[s - 1].id] = it; step++
                }
                else -> Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    val fav = answers["k3"] ?: "energia"
                    val av = vm.content.avatar(vm.kidAvatarFor(p.id, fav))
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Brote(size = 150.dp, mood = BroteMood.Cheer)
                        if (av != null) com.EcoBit.PlanetGo.ui.components.AvatarArt(av, 96.dp, Modifier.offset(x = 46.dp).border(4.dp, Color.White, CircleShape))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("¡Eres un Guardián del Planeta!", style = PGType.Title, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    if (av != null) Text(
                        "Tu compañero es ${av.name}, porque te encanta ${vm.content.topic(fav).title.lowercase()}. ${av.blurb}",
                        style = PGType.Body, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Ganaste tus primeras 10 ⭐", style = PGType.Body.copy(color = PG.InkSoft))
                    Spacer(Modifier.weight(1.2f))
                    GameButton("Empezar") { vm.completeKidQuiz(p.id, answers.toMap()) }
                }
            }
        }
    }
}

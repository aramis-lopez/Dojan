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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
fun KidQuizScreen(vm: AppViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return
    val quiz = vm.content.kidQuiz
    var step by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<String, String>() }

    Column(Modifier.fillMaxSize().background(PG.AirLight).systemBarsPadding()) {
        TopBar(onBack = if (step > 0) ({ step-- }) else null, progress = (step + 1f) / (quiz.size + 2))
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
                    Brote(size = 170.dp, mood = BroteMood.Cheer)
                    Spacer(Modifier.height(16.dp))
                    Text("¡Eres un Guardián del Planeta!", style = PGType.Title)
                    Spacer(Modifier.height(8.dp))
                    Text("Ganaste tus primeras 10 ⭐", style = PGType.Body.copy(color = PG.InkSoft))
                    Spacer(Modifier.weight(1.2f))
                    GameButton("Empezar") { vm.completeKidQuiz(p.id, answers.toMap()) }
                }
            }
        }
    }
}

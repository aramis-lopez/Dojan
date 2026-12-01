package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.theme.topicColors

/** Camino de un tema (lo usan los peques desde su cuadrícula de temas). */
@Composable
fun PathScreen(vm: AppViewModel, nav: NavController, topic: String) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return
    val c = topicColors(topic)
    Column(Modifier.fillMaxSize().background(c.light).statusBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() }, title = vm.content.topic(topic).title)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            LearningPath(topic, vm.nodeTitles(topic, p.isKid), p, onPractice = { nav.navigate("lesson/$topic/-1") }) { i -> nav.navigate("lesson/$topic/$i") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

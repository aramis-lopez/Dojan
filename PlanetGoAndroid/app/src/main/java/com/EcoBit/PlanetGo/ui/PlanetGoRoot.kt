package com.EcoBit.PlanetGo.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.AuthState
import com.EcoBit.PlanetGo.ui.components.BottomBar
import com.EcoBit.PlanetGo.ui.components.Tab
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.ui.map.ClimateLinks
import com.EcoBit.PlanetGo.ui.map.Mexico3DMapScreen
import java.time.YearMonth
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.screens.AccountScreen
import com.EcoBit.PlanetGo.ui.screens.ChatScreen
import com.EcoBit.PlanetGo.ui.screens.ConsumptionScreen
import com.EcoBit.PlanetGo.ui.screens.CouponScreen
import com.EcoBit.PlanetGo.ui.screens.EventsScreen
import com.EcoBit.PlanetGo.ui.screens.HomeScreen
import com.EcoBit.PlanetGo.ui.screens.KidQuizScreen
import com.EcoBit.PlanetGo.ui.screens.LessonScreen
import com.EcoBit.PlanetGo.ui.screens.OnboardingScreen
import com.EcoBit.PlanetGo.ui.screens.PathScreen
import com.EcoBit.PlanetGo.ui.screens.PremiumScreen
import com.EcoBit.PlanetGo.ui.screens.RewardScreen
import com.EcoBit.PlanetGo.ui.screens.ScanResultScreen
import com.EcoBit.PlanetGo.ui.screens.ScannerScreen
import com.EcoBit.PlanetGo.ui.screens.WeekScreen
import com.EcoBit.PlanetGo.ui.screens.WelcomeScreen
import com.EcoBit.PlanetGo.ui.screens.WhoPlaysScreen
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

private enum class Stage { Splash, Welcome, Onboarding, WhoPlays, KidQuiz, App }

/** Decide la etapa (bienvenida, registro, quién juega, app) y aloja la navegación principal. */
@Composable
fun PlanetGoRoot(vm: AppViewModel) {
    val auth by vm.authState.collectAsStateWithLifecycle()
    val family by vm.family.collectAsStateWithLifecycle()
    val loaded by vm.familyLoaded.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var forceWho by remember { mutableStateOf(false) }

    val stage = when {
        auth is AuthState.Loading -> Stage.Splash
        auth is AuthState.SignedOut -> Stage.Welcome
        !loaded -> Stage.Splash
        family == null || family?.onboarded != true -> Stage.Onboarding
        profile == null || forceWho -> Stage.WhoPlays
        profile?.isKid == true && profile?.quizDone != true -> Stage.KidQuiz
        else -> Stage.App
    }

    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let { snackbar.showSnackbar(it); vm.clearMessage() }
    }

    val speaking by vm.speaking.collectAsStateWithLifecycle()
    androidx.compose.runtime.CompositionLocalProvider(com.EcoBit.PlanetGo.ui.components.LocalSay provides { t: String -> vm.say(t) }) {
    Box(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = stage,
            transitionSpec = { (fadeIn() + slideInHorizontally { it / 6 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 6 }) },
            label = "stage",
        ) { s ->
            when (s) {
                Stage.Splash -> Splash()
                Stage.Welcome -> WelcomeScreen(vm)
                Stage.Onboarding -> OnboardingScreen(vm)
                Stage.WhoPlays -> WhoPlaysScreen(vm, onPicked = { forceWho = false })
                Stage.KidQuiz -> KidQuizScreen(vm, onExit = { forceWho = true })
                Stage.App -> MainNav(vm, onSwitchProfile = { forceWho = true })
            }
        }
        val voiceWord by vm.voiceWord.collectAsStateWithLifecycle()
        com.EcoBit.PlanetGo.ui.components.VoiceBubble(speaking, voiceWord) {
            vm.muteVoiceToday()
            vm.toast("Brote no hablará hasta mañana. Puedes activarlo en Cuenta.")
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp)) {
            Snackbar(containerColor = PG.Ink, contentColor = androidx.compose.ui.graphics.Color.White) { Text(it.visuals.message, style = PGType.Body.copy(color = androidx.compose.ui.graphics.Color.White)) }
        }
    }
    }
}

@Composable
private fun Splash() {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Brote(size = 150.dp, mood = BroteMood.Wave)
            Text("PlanetGo", style = PGType.Display.copy(color = PG.LeafDark))
        }
    }
}

@Composable
private fun MainNav(vm: AppViewModel, onSwitchProfile: () -> Unit) {
    val nav = rememberNavController()
    var tab by rememberSaveable { mutableStateOf(Tab.Inicio) }

    NavHost(nav, startDestination = "tabs") {
        composable("tabs") {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.Inicio -> HomeScreen(vm, nav, onSwitchProfile)
                        Tab.Eventos -> EventsScreen(vm, nav)
                        Tab.Cuenta -> AccountScreen(vm, nav, onSwitchProfile)
                    }
                }
                BottomBar(tab) { tab = it }
            }
        }
        composable("path/{topic}", listOf(navArgument("topic") { type = NavType.StringType })) {
            PathScreen(vm, nav, it.arguments?.getString("topic") ?: "energia")
        }
        composable(
            "lesson/{topic}/{index}",
            listOf(navArgument("topic") { type = NavType.StringType }, navArgument("index") { type = NavType.IntType }),
        ) {
            LessonScreen(vm, nav, it.arguments?.getString("topic") ?: "energia", it.arguments?.getInt("index") ?: 0)
        }
        composable("reward") { RewardScreen(vm, nav) }
        composable("scanner") { ScannerScreen(vm, nav) }
        composable("scanresult") { ScanResultScreen(vm, nav) }
        composable("chat?q={q}", listOf(navArgument("q") { type = NavType.StringType; defaultValue = "" })) {
            ChatScreen(vm, nav, Uri.decode(it.arguments?.getString("q") ?: ""))
        }
        composable("consumos") { ConsumptionScreen(vm, nav) }
        composable("premium") { PremiumScreen(vm, nav) }
        composable("week") { WeekScreen(vm, nav) }
        composable("coupon") { CouponScreen(vm, nav) }
        composable("mapa") {
            val profile by vm.profile.collectAsStateWithLifecycle()
            val family by vm.family.collectAsStateWithLifecycle()
            val receipts by vm.receipts.collectAsStateWithLifecycle()
            val events by vm.events.collectAsStateWithLifecycle()
            val kid = profile?.isKid == true
            // Huella del hogar en t CO₂ por persona al año (misma cuenta que la pantalla de Consumos).
            val householdTons = family?.takeUnless { kid }?.let { f ->
                val month = Footprint.forMonth(YearMonth.now(), receipts, f.quiz, vm.content.factors)
                val persons = f.quiz["personas"]?.toIntOrNull()?.coerceAtLeast(1) ?: 3
                month.total * 12 / persons / 1000.0
            }
            Mexico3DMapScreen(
                onBack = { nav.popBackStack() },
                kid = kid,
                links = ClimateLinks(
                    tipsFor = { topic -> vm.content.tips.filter { it.topic == topic } },
                    householdTonsPerPerson = householdTons,
                    upcomingEvents = events.filter { it.date >= vm.today },
                    chatEnabled = !kid || family?.kidsChatEnabled != false,
                    onLearn = { topic -> nav.navigate("path/$topic") },
                    onAsk = { q -> nav.navigate("chat?q=" + Uri.encode(q)) },
                    onMyFootprint = if (kid) null else ({ nav.navigate("consumos") }),
                    onEvents = { nav.popBackStack() },
                ),
            )
        }
    }
}

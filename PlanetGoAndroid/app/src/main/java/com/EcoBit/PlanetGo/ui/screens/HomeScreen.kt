package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Profile
import com.EcoBit.PlanetGo.ui.components.Avatar
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.SpeechBubble
import com.EcoBit.PlanetGo.ui.components.StreakStars
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.topicColors

@Composable
fun HomeScreen(vm: AppViewModel, nav: NavController, onSwitchProfile: () -> Unit) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val p = profile ?: return
    if (p.isKid) KidHome(vm, nav, p, onSwitchProfile) else AdultHome(vm, nav, p, onSwitchProfile)
}

@Composable
private fun HomeHeader(p: Profile, onSwitch: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).clip(RoundedCornerShape(50)).clickable(onClick = onSwitch).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(p.name, p.colorIndex, 40.dp, avatar = p.avatar)
            Text(p.name, style = PGType.BodyBold, maxLines = 2, modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false))
            Icon(Icons.Rounded.SwapHoriz, "Cambiar de perfil", tint = PG.Muted, modifier = Modifier.padding(start = 4.dp).size(18.dp))
        }
        StreakStars(p.visibleStreak(), p.stars)
    }
}

@Composable
private fun Tool(label: String, icon: ImageVector?, tint: Color, bg: Color, onClick: () -> Unit, content: (@Composable () -> Unit)? = null) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(58.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            if (content != null) content() else if (icon != null) Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = PGType.Caption.copy(color = PG.InkSoft))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdultHome(vm: AppViewModel, nav: NavController, p: Profile, onSwitch: () -> Unit) {
    val family by vm.family.collectAsStateWithLifecycle()
    val order = remember(family?.quiz) { vm.topicOrder(p) }
    var topic by rememberSaveable { mutableStateOf(order.first()) }
    var picker by remember { mutableStateOf(false) }
    val colors = topicColors(topic)
    val titles = vm.nodeTitles(topic, false)
    val approvals = family?.approvals.orEmpty()

    Column(Modifier.fillMaxSize().background(PG.Background).statusBarsPadding().verticalScroll(rememberScrollState())) {
        HomeHeader(p, onSwitch)
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceAround) {
            Tool("Escanear", Icons.Rounded.QrCodeScanner, PG.LeafDark, PG.LeafLight, { nav.navigate("scanner") })
            Tool("Brote", null, PG.AirDark, PG.AirLight, { nav.navigate("chat") }) { Brote(size = 52.dp, mood = BroteMood.Idle) }
            Tool("Consumos", Icons.Rounded.BarChart, PG.WaterDark, PG.WaterLight, { nav.navigate("consumos") })
        }
        if (approvals.isNotEmpty()) {
            PGCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), color = PG.CoralLight, onClick = null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Celebration, null, tint = PG.Coral)
                    Spacer(Modifier.width(10.dp))
                    Text("${approvals.first().profileName} completó una misión. Revísala en Cuenta.", style = PGType.BodyBold.copy(fontSize = 14.sp), modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        // Banner del tema (toca para cambiar)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(RoundedCornerShape(16.dp)).background(colors.main)
                .clickable { picker = true }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(pgIcon(vm.content.topic(topic).icon), null, tint = PG.Ink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(vm.content.topic(topic).title, style = PGType.Heading.copy(fontSize = 19.sp))
                Text("${(p.progress[topic] ?: 0).coerceAtMost(titles.size)} de ${titles.size} lecciones" + if (topic == order.first()) " · Recomendado para ti" else "", style = PGType.Caption.copy(color = PG.Ink.copy(alpha = 0.7f)))
            }
            Icon(Icons.Rounded.ChevronRight, "Cambiar tema", tint = PG.Ink)
        }
        LearningPath(topic, titles, p, onPractice = { nav.navigate("lesson/$topic/-1") }) { i -> nav.navigate("lesson/$topic/$i") }
        Spacer(Modifier.height(24.dp))
    }

    if (picker) {
        ModalBottomSheet(onDismissRequest = { picker = false }, sheetState = rememberModalBottomSheetState(), containerColor = PG.Background) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                Text("Elige un tema", style = PGType.Heading)
                Spacer(Modifier.height(12.dp))
                TopicGrid(vm, p, order) { topic = it; picker = false }
            }
        }
    }
}

@Composable
private fun TopicGrid(vm: AppViewModel, p: Profile, order: List<String>, onPick: (String) -> Unit) {
    order.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { t ->
                val c = topicColors(t)
                val total = vm.nodeCount(t, p.isKid)
                val done = (p.progress[t] ?: 0).coerceAtMost(total)
                val prog by animateFloatAsState(done / total.toFloat(), label = "tp")
                PGCard(Modifier.weight(1f), onClick = { onPick(t) }) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(progress = { prog }, modifier = Modifier.size(64.dp), color = c.main, trackColor = c.light, strokeWidth = 5.dp, strokeCap = StrokeCap.Round)
                            IconBubble(pgIcon(vm.content.topic(t).icon), c.dark, c.light, 48.dp, 26.dp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(vm.content.topic(t).title, style = PGType.BodyBold, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Text("$done/$total", style = PGType.Caption, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

@Composable
private fun KidHome(vm: AppViewModel, nav: NavController, p: Profile, onSwitch: () -> Unit) {
    val family by vm.family.collectAsStateWithLifecycle()
    val mission = vm.missionOfDay()
    val pending = family?.approvals?.any { it.profileId == p.id } == true
    val doneToday = p.missionDay == vm.today
    val order = vm.topicOrder(p)
    val chatEnabled = family?.kidsChatEnabled != false
    // Brote saluda y lee la misión del día (una vez por sesión) para quien aún no lee
    LaunchedEffect(p.id) { vm.sayOnce("kidhome-${p.id}", "¡Hola, ${p.name}! Tu misión de hoy es: ${mission.text}. Cuando la hagas, toca ¡Lo hice!") }
    var greet by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().background(PG.AirLight).statusBarsPadding().verticalScroll(rememberScrollState())) {
        HomeHeader(p, onSwitch)
        Row(
            Modifier.padding(horizontal = 16.dp).clickable(remember { MutableInteractionSource() }, null) { greet = !greet },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Brote(size = 96.dp, mood = if (greet) BroteMood.Wave else BroteMood.Happy)
            AnimatedContent(greet, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "greet") { g ->
                if (g) Text("¡Hola, ${p.name}!", style = PGType.Title, modifier = Modifier.padding(start = 8.dp, end = 16.dp))
                else SpeechBubble("¡Hoy vamos a salvar el planeta juntos! 🌍")
            }
        }
        // Misión del día (la confirma un adulto)
        PGCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text("Misión de hoy", style = PGType.Caption, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.align(Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                val c = topicColors(mission.topic)
                IconBubble(pgIcon(mission.icon), c.dark, c.light, 40.dp, 22.dp)
                Spacer(Modifier.width(10.dp))
                Text(mission.text, style = PGType.Heading.copy(fontSize = 19.sp))
            }
            Spacer(Modifier.height(14.dp))
            when {
                pending -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PG.SunLight).padding(14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HourglassTop, null, tint = PG.SunDark); Spacer(Modifier.width(8.dp))
                    Text("¡Bien! Un adulto lo va a confirmar", style = PGType.BodyBold.copy(color = PG.SunDark, fontSize = 14.sp))
                }
                doneToday -> Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(PG.LeafLight).padding(14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = PG.LeafDark); Spacer(Modifier.width(8.dp))
                    Text("¡Misión cumplida! +${mission.xp} ⭐", style = PGType.BodyBold.copy(color = PG.LeafDark, fontSize = 14.sp))
                }
                else -> GameButton("¡Lo hice!") { vm.submitMission(); vm.toast("¡Genial! Le avisamos a tu familia 🎉") }
            }
        }
        // Herramientas para peques
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tool("Escanear", Icons.Rounded.QrCodeScanner, PG.LeafDark, Color.White, { nav.navigate("scanner") })
            if (chatEnabled) Tool("Brote", null, PG.AirDark, Color.White, { nav.navigate("chat") }) { Brote(size = 52.dp) }
        }
        Spacer(Modifier.height(4.dp))
        Column(Modifier.padding(horizontal = 20.dp)) {
            TopicGrid(vm, p, order) { nav.navigate("path/$it") }
        }
        Spacer(Modifier.height(16.dp))
    }
}

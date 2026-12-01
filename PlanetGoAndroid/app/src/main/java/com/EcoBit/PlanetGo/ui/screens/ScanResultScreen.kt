package com.EcoBit.PlanetGo.ui.screens

import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.Pill
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.binColors

@Composable
fun ScanResultScreen(vm: AppViewModel, nav: NavController) {
    val scan = vm.lastScan ?: run { nav.popBackStack(); return }
    val profile by vm.profile.collectAsStateWithLifecycle()
    val kid = profile?.isKid == true
    val top = scan.predictions.first()
    var chosen by rememberSaveable { mutableStateOf(top.label) }
    val unsure = top.confidence < 0.6f
    val info = vm.content.waste(chosen) ?: return
    val bin = vm.content.bin(info.bin)
    val c = binColors(info.bin)
    var rewarded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!rewarded) { vm.rewardScan(top.label); rewarded = true } }
    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    LaunchedEffect(chosen) {
        say(if (unsure && chosen == top.label) "No estoy muy seguro. Creo que es ${info.name}, pero toca la opción correcta."
            else "${info.name}. Va en ${if (kid) bin.kidTitle else bin.title}. ${if (kid) info.kidTip else info.tip}")
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.stopVoice() } }
    val pop = remember(chosen) { Animatable(0.5f) }
    LaunchedEffect(chosen) { pop.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }

    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() }, close = true)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }) {
                IconBubble(pgIcon(info.icon), c.dark, c.light, 120.dp, 60.dp)
            }
            Spacer(Modifier.height(16.dp))
            Text(info.name, style = PGType.Title.copy(fontSize = 28.sp))
            Spacer(Modifier.height(12.dp))
            Row(Modifier.clip(RoundedCornerShape(14.dp)).background(c.main).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(pgIcon(bin.icon), null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (kid) bin.kidTitle else bin.title, style = PGType.Subheading.copy(color = Color.White))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("+${info.points} puntos", PG.SunDark, PG.SunLight, Icons.Rounded.Star)
                if (!unsure) Pill("Seguro al ${(top.confidence * 100).toInt()}%", PG.LeafDark, PG.LeafLight)
            }

            if (unsure) {
                Spacer(Modifier.height(16.dp))
                PGCard(Modifier.fillMaxWidth(), color = PG.SunLight) {
                    Text("Solo estoy seguro al ${(top.confidence * 100).toInt()}%. ¿Es alguno de estos?", style = PGType.BodyBold.copy(fontSize = 14.sp))
                    Text("Toca el correcto y te digo en qué bote va. Una foto con mejor luz y un solo objeto me ayuda a acertar.", style = PGType.Caption)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        scan.predictions.take(3).forEach { p ->
                            val w = vm.content.waste(p.label)
                            val sel = p.label == chosen
                            Text(
                                w?.name ?: p.label,
                                style = PGType.Caption.copy(color = if (sel) Color.White else PG.Ink),
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) PG.SunDark else Color.White)
                                    .clickable { chosen = p.label }.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            PGCard(Modifier.fillMaxWidth()) {
                Text("¿Por qué va en «${if (kid) bin.kidTitle else bin.title}»?", style = PGType.Subheading)
                Spacer(Modifier.height(4.dp))
                Text(bin.desc, style = PGType.Body.copy(fontSize = 14.sp, color = PG.InkSoft))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Brote(size = 70.dp, mood = BroteMood.Talk)
                PGCard(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(if (kid) info.kidTip else info.tip, style = PGType.Body.copy(fontSize = 15.sp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Dale una segunda vida", style = PGType.Subheading, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                info.ideas.forEachIndexed { i, idea ->
                    val bg = if (i % 2 == 0) PG.LeafLight else PG.SunLight
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(bg)
                            .clickable { nav.navigate("chat?q=" + Uri.encode("¿Cómo hago ${idea.text.lowercase()} con ${info.name.lowercase()}?")) }
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(pgIcon(idea.icon), null, tint = PG.Ink)
                        Spacer(Modifier.height(6.dp))
                        Text(idea.text, style = PGType.BodyBold.copy(fontSize = 14.sp), textAlign = TextAlign.Center)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Column(Modifier.padding(20.dp)) {
            GameButton("Más ideas con Brote", style = ButtonStyle.Secondary) {
                nav.navigate("chat?q=" + Uri.encode("Dame ideas para reusar: ${info.name}"))
            }
            Spacer(Modifier.height(10.dp))
            GameButton("Escanear otro") { nav.popBackStack() }
        }
    }
}

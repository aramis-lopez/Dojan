package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Profile
import com.EcoBit.PlanetGo.ui.components.Avatar
import com.EcoBit.PlanetGo.ui.components.KidDialog
import com.EcoBit.PlanetGo.ui.components.PinDialog
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.delay

@Composable
fun WhoPlaysScreen(vm: AppViewModel, onPicked: () -> Unit) {
    val family by vm.family.collectAsStateWithLifecycle()
    val current by vm.profile.collectAsStateWithLifecycle()
    var pinFor by remember { mutableStateOf<Profile?>(null) }
    var pinForAdd by remember { mutableStateOf(false) }
    var adding by remember { mutableStateOf(false) }
    val fam = family ?: return

    fun pick(p: Profile) {
        // Un peque necesita el PIN para entrar al perfil de un adulto.
        if (!p.isKid && current?.isKid == true && vm.hasPin()) { pinFor = p; return }
        vm.selectProfile(p.id); onPicked()
    }

    Column(
        Modifier.fillMaxSize().background(PG.Background).systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(32.dp))
        Text("¿Quién juega?", style = PGType.Title)
        Spacer(Modifier.height(32.dp))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            val items: List<Profile?> = fam.profiles + listOf(null)
            items.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    pair.forEachIndexed { col, p ->
                        val idx = row * 2 + col
                        val scale = remember { Animatable(0f) }
                        LaunchedEffect(Unit) { delay(idx * 70L); scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)) }
                        Column(
                            Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                                .clip(CircleShape)
                                .clickable { if (p != null) pick(p) else if (vm.hasPin() && current?.isKid == true) pinForAdd = true else adding = true },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (p != null) {
                                Avatar(p.name, p.colorIndex, 96.dp, avatar = p.avatar)
                                Spacer(Modifier.height(8.dp))
                                Text(p.name, style = PGType.BodyBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 3, modifier = Modifier.widthIn(max = 150.dp))
                            } else {
                                Box(Modifier.size(96.dp).clip(CircleShape).background(Color.White).border(2.dp, PG.Line, CircleShape), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, "Añadir", tint = PG.Muted, modifier = Modifier.size(40.dp))
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Añadir", style = PGType.BodyBold.copy(color = PG.Muted))
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.size(96.dp))
                }
            }
        }
        Brote(size = 90.dp, mood = BroteMood.Wave)
    }

    pinFor?.let { target ->
        PinDialog("PIN de adulto", "Para entrar al perfil de ${target.name}", onDismiss = { pinFor = null }) { pin ->
            vm.checkPin(pin).also { ok -> if (ok) { pinFor = null; vm.selectProfile(target.id); onPicked() } }
        }
    }
    if (pinForAdd) {
        PinDialog("PIN de adulto", "Para añadir a alguien a la familia", onDismiss = { pinForAdd = false }) { pin ->
            vm.checkPin(pin).also { ok -> if (ok) { pinForAdd = false; adding = true } }
        }
    }
    if (adding) {
        KidDialog(onDismiss = { adding = false }) { name, age, _ -> vm.addKid(name, age); adding = false }
    }
}

package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.automirrored.rounded.Send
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.TypingDots
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

/** Brote, amigo virtual: dudas, segundos usos, campañas y puntos de acopio. */
@Composable
fun ChatScreen(vm: AppViewModel, nav: NavController, initialQuestion: String) {
    val messages by vm.chat.collectAsStateWithLifecycle()
    val typing by vm.typing.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val kid = profile?.isKid == true
    var input by remember { mutableStateOf("") }
    var askedInitial by rememberSaveable { mutableStateOf(false) }
    val list = rememberLazyListState()

    LaunchedEffect(Unit) {
        vm.greetIfEmpty()
        if (initialQuestion.isNotBlank() && !askedInitial) { askedInitial = true; vm.send(initialQuestion) }
    }
    LaunchedEffect(messages.size, typing) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.size + if (typing) 1 else 0) }

    val chips = if (kid) listOf("¿Dónde van las pilas?", "Ideas con una botella", "¿Cómo ahorro agua?", "Cuéntame algo del planeta")
    else listOf("Ideas de reciclaje", "Campañas cerca", "¿Dónde tiro las pilas?", "¿Cómo bajo mi recibo de luz?")

    Column(Modifier.fillMaxSize().background(PG.Background).statusBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { nav.popBackStack() }, contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Atrás", tint = PG.Muted)
            }
            Box(Modifier.size(52.dp).clip(CircleShape).background(PG.LeafLight), contentAlignment = Alignment.Center) {
                Brote(size = 48.dp, mood = if (typing) BroteMood.Talk else BroteMood.Idle)
            }
            Column(Modifier.padding(start = 10.dp)) {
                Text("Brote", style = PGType.Heading)
                Text(if (typing) "escribiendo…" else "Tu amigo del planeta", style = PGType.Caption.copy(color = if (typing) PG.LeafDark else PG.InkSoft))
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.fromUser) Arrangement.End else Arrangement.Start) {
                    Text(
                        m.text,
                        style = PGType.Body.copy(fontSize = 15.sp, color = if (m.fromUser) Color.White else PG.Ink),
                        modifier = Modifier.widthIn(max = 290.dp).animateContentSize()
                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = if (m.fromUser) 18.dp else 4.dp, bottomEnd = if (m.fromUser) 4.dp else 18.dp))
                            .background(if (m.fromUser) PG.Leaf else Color.White).padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
            if (typing) item {
                Box(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(horizontal = 16.dp, vertical = 14.dp)) { TypingDots() }
            }
        }
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(chips) { c ->
                Text(
                    c, style = PGType.Caption.copy(color = PG.LeafDark),
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(PG.LeafLight).clickable { vm.send(c) }.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = input, onValueChange = { input = it },
                textStyle = PGType.Body, cursorBrush = SolidColor(PG.Leaf),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { vm.send(input); input = "" }),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(24.dp)).background(Color.White).padding(horizontal = 18.dp, vertical = 14.dp),
                decorationBox = { inner -> if (input.isEmpty()) Text("Escribe tu duda", style = PGType.Body.copy(color = PG.Muted)); inner() },
            )
            Spacer(Modifier.size(10.dp))
            Box(
                Modifier.size(50.dp).clip(CircleShape).background(if (input.isBlank()) PG.Locked else PG.Leaf)
                    .clickable(enabled = input.isNotBlank()) { vm.send(input); input = "" },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Rounded.Send, "Enviar", tint = Color.White) }
        }
    }
}

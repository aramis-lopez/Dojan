package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.data.QuizQuestion
import com.EcoBit.PlanetGo.ui.components.Avatar
import com.EcoBit.PlanetGo.ui.components.FeedbackPanel
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.OptionTile
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.PGTextField
import com.EcoBit.PlanetGo.ui.components.SpeechBubble
import com.EcoBit.PlanetGo.ui.components.TileState
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.topicColors
import java.time.YearMonth

/**
 * Registro del padre/madre: presentación de Brote → nombre → familia → quiz de rutina y conciencia → plan.
 * La cuenta ya existe (Google); aquí se crea la "cuenta familiar".
 */
@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val quiz = vm.content.adultQuiz
    val totalSteps = 3 + quiz.size + 1
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(vm.displayNameHint()) }
    val kids = remember { mutableStateListOf<AppViewModel.NewKid>() }
    val answers = remember { mutableStateMapOf<String, String>() }

    var askCancel by remember { mutableStateOf(false) }
    fun back() { if (step > 0) step-- else askCancel = true }
    androidx.activity.compose.BackHandler { back() }

    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding().imePadding()) {
        TopBar(onBack = ::back, progress = (step + 1f) / totalSteps) {
            androidx.compose.material3.TextButton(onClick = { askCancel = true }) {
                Text("Salir", style = PGType.BodyBold.copy(color = PG.InkSoft, fontSize = 15.sp))
            }
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = { (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut()) },
            label = "onb",
            modifier = Modifier.weight(1f),
        ) { s ->
            when {
                s == 0 -> IntroStep { step++ }
                s == 1 -> NameStep(name, { name = it }) { step++ }
                s == 2 -> FamilyStep(name, kids) { step++ }
                s < 3 + quiz.size -> QuizStep(quiz[s - 3], answers[quiz[s - 3].id]) { answers[quiz[s - 3].id] = it; step++ }
                else -> PlanStep(vm, answers) { vm.createFamily(name, kids.toList(), answers.toMap()) }
            }
        }
    }
    if (askCancel) {
        com.EcoBit.PlanetGo.ui.components.ConfirmDialog(
            "¿Cancelar el registro?",
            "No se guardará nada y volverás a la pantalla de inicio. Puedes registrarte cuando quieras.",
            confirm = "Seguir con el registro", cancel = "Cancelar registro",
            onDismiss = { askCancel = false; vm.signOut() },
            onConfirm = { askCancel = false },
        )
    }
}

@Composable
private fun StepColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp), content = content)
}

@Composable
private fun IntroStep(onNext: () -> Unit) = StepColumn {
    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    LaunchedEffect(Unit) { say("¡Hola! Soy Brote. Voy a acompañar a tu familia a cuidar el planeta, ¡y a ahorrar! Te haré unas preguntas rápidas para armar un plan a tu medida.") }
    Spacer(Modifier.weight(1f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Brote(size = 130.dp, mood = BroteMood.Talk)
        SpeechBubble("¡Hola! Soy Brote 🌱 Voy a acompañar a tu familia a cuidar el planeta… ¡y a ahorrar!")
    }
    Spacer(Modifier.height(24.dp))
    Text("Te haré unas preguntas rápidas para armar un plan a tu medida. Toma menos de 1 minuto.", style = PGType.Body.copy(color = PG.InkSoft))
    Spacer(Modifier.weight(1.3f))
    GameButton("Continuar", onClick = onNext)
}

@Composable
private fun NameStep(name: String, onName: (String) -> Unit, onNext: () -> Unit) = StepColumn {
    Text("¿Cómo te llamas?", style = PGType.Title)
    Spacer(Modifier.height(16.dp))
    PGTextField(name, onName, "Tu nombre")
    Spacer(Modifier.height(10.dp))
    Text("Así te saludará Brote. Tú serás quien administre la familia.", style = PGType.Caption)
    Spacer(Modifier.weight(1f))
    GameButton("Continuar", enabled = name.isNotBlank(), onClick = onNext)
}

@Composable
private fun FamilyStep(parentName: String, kids: MutableList<AppViewModel.NewKid>, onNext: () -> Unit) = StepColumn {
    var adding by remember { mutableStateOf(false) }
    var kidName by remember { mutableStateOf("") }
    var kidAge by remember { mutableIntStateOf(7) }
    Text("Tu familia", style = PGType.Title)
    Text("Agrega a tus peques: cada quien tendrá su propio camino.", style = PGType.Caption, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FamilyRow(parentName.ifBlank { "Tú" }, 0, "Administra")
        kids.forEachIndexed { i, k ->
            FamilyRow(k.name, i + 1, "${k.age} años", onRemove = { kids.removeAt(i) })
        }
        if (adding) {
            PGCard {
                PGTextField(kidName, { kidName = it }, "Nombre del peque", container = PG.Background)
                Spacer(Modifier.height(12.dp))
                Text("Edad", style = PGType.Caption)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4, 7, 10, 13).forEach { a ->
                        val label = when (a) { 4 -> "3-5"; 7 -> "6-8"; 10 -> "9-11"; else -> "12+" }
                        val sel = kidAge == a
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(if (sel) PG.AirLight else PG.Background)
                                .clickable { kidAge = a }.padding(horizontal = 14.dp, vertical = 8.dp),
                        ) { Text(label, style = PGType.BodyBold.copy(color = if (sel) PG.AirDark else PG.InkSoft, fontSize = 14.sp)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                GameButton("Añadir", enabled = kidName.isNotBlank()) {
                    kids.add(AppViewModel.NewKid(kidName.trim(), kidAge)); kidName = ""; adding = false
                }
            }
        } else {
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { adding = true }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Add, null, tint = PG.LeafDark)
                Spacer(Modifier.width(6.dp))
                Text("Añadir peque", style = PGType.BodyBold.copy(color = PG.LeafDark))
            }
        }
    }
    GameButton(if (kids.isEmpty()) "Solo yo por ahora" else "Continuar", onClick = onNext)
}

@Composable
private fun FamilyRow(name: String, color: Int, subtitle: String, onRemove: (() -> Unit)? = null) {
    PGCard(padding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name, color, 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = PGType.BodyBold)
                Text(subtitle, style = PGType.Caption)
            }
            if (onRemove != null) Icon(Icons.Rounded.Close, "Quitar", tint = PG.Muted, modifier = Modifier.clickable(onClick = onRemove))
        }
    }
}

@Composable
fun QuizStep(q: QuizQuestion, initial: String?, accent: Color = PG.Water, accentLight: Color = PG.WaterLight, onAnswer: (String) -> Unit) {
    var selected by remember(q.id) { mutableStateOf(initial) }
    var checked by remember(q.id) { mutableStateOf(false) }
    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    LaunchedEffect(q.id) { say(q.prompt + " " + q.options.joinToString(", ", postfix = ".") { it.text }) }
    LaunchedEffect(checked) { if (checked) say((if (selected == q.answer) "¡Exacto! " else "¡Buen intento! ") + q.explain.orEmpty()) }
    Box(Modifier.fillMaxSize()) {
        StepColumn {
            Text(q.prompt, style = PGType.Title)
            Spacer(Modifier.height(20.dp))
            q.options.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { o ->
                        val state = when {
                            !checked || !q.knowledge -> TileState.Normal
                            o.id == q.answer -> TileState.Correct
                            o.id == selected -> TileState.Wrong
                            else -> TileState.Normal
                        }
                        OptionTile(o.text, pgIcon(o.icon), selected == o.id, Modifier.weight(1f), accent, accentLight, state) {
                            if (!checked) selected = o.id
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.weight(1f))
            if (!checked) {
                GameButton(if (q.knowledge) "Comprobar" else "Siguiente", enabled = selected != null) {
                    if (q.knowledge) checked = true else onAnswer(selected!!)
                }
            }
        }
        if (q.knowledge) {
            Box(Modifier.align(Alignment.BottomCenter)) {
                val ok = selected == q.answer
                FeedbackPanel(checked, ok, if (ok) "¡Exacto!" else "¡Buen intento!", q.explain.orEmpty()) { onAnswer(selected!!) }
            }
        }
    }
}

@Composable
private fun PlanStep(vm: AppViewModel, answers: Map<String, String>, onDone: () -> Unit) = StepColumn {
    val f = vm.content.factors
    val fp = Footprint.forMonth(YearMonth.now(), emptyList(), answers, f)
    val order = Footprint.topicPriority(answers, f)
    var co2Info by remember { mutableStateOf(false) }
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Brote(size = 110.dp, mood = BroteMood.Happy)
            Text("¡Tu plan está listo!", style = PGType.Title, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        PGCard(Modifier.fillMaxWidth()) {
            Text("Tu huella estimada", style = PGType.Caption)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Footprint.formatKg(fp.total), style = PGType.Display.copy(fontSize = 44.sp))
                Text(" kg de CO₂ al mes", style = PGType.BodyBold.copy(color = PG.InkSoft), modifier = Modifier.padding(bottom = 8.dp))
            }
            Text(
                "Son los kilos de CO₂ (el gas invisible que calienta el planeta) que generan al mes la luz, el transporte, el agua y la basura de tu casa. " +
                    "Es como manejar ${com.EcoBit.PlanetGo.ui.components.Co2Words.fmtInt(com.EcoBit.PlanetGo.ui.components.Co2Words.km(fp.total))} km en auto.",
                style = PGType.Body.copy(fontSize = 14.sp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Lo calculamos con tus respuestas; cuando subas recibos usaremos tu consumo real. Con pasos pequeños puedes bajarla y ahorrar dinero.",
                style = PGType.Caption,
            )
            com.EcoBit.PlanetGo.ui.components.Co2Link("¿Qué es el CO₂?") { co2Info = true }
        }
        if (co2Info) com.EcoBit.PlanetGo.ui.components.Co2Sheet(vm.content.co2, false, fp.total) { co2Info = false }
        Spacer(Modifier.height(16.dp))
        Text("Empezaremos por aquí", style = PGType.Heading)
        Spacer(Modifier.height(8.dp))
        order.forEachIndexed { i, t ->
            val c = topicColors(t)
            val topic = vm.content.topic(t)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBubble(pgIcon(topic.icon), c.dark, c.light, 40.dp, 22.dp)
                Spacer(Modifier.width(12.dp))
                Text(topic.title, style = PGType.BodyBold, modifier = Modifier.weight(1f))
                if (i == 0) Text("Recomendado", style = PGType.Caption.copy(color = c.dark))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Tu plan se ajusta solo cuando subes recibos o conectas los medidores.",
            style = PGType.Caption, textAlign = TextAlign.Start,
        )
        // Avatar según el perfil: el del tema con el que empieza su plan
        vm.content.avatar(vm.parentAvatarFor(answers))?.let { av ->
            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.EcoBit.PlanetGo.ui.components.AvatarArt(av, 72.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Tu avatar: ${av.name}", style = PGType.Heading.copy(fontSize = 18.sp))
                    Text("Te tocó porque tu plan empieza por ${vm.content.topic(order.first()).title}. ${av.blurb}", style = PGType.Body.copy(fontSize = 14.sp))
                    Text("Puedes cambiarlo cuando quieras en Cuenta.", style = PGType.Caption)
                }
            }
        }
        Spacer(Modifier.size(16.dp))
    }
    GameButton("¡Vamos!", onClick = onDone)
}

package com.EcoBit.PlanetGo.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Exercise
import com.EcoBit.PlanetGo.data.Lesson
import com.EcoBit.PlanetGo.ui.components.BroteCoach
import com.EcoBit.PlanetGo.ui.components.ConfirmDialog
import com.EcoBit.PlanetGo.ui.components.FeedbackPanel
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.components.TypingDots
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import com.EcoBit.PlanetGo.ui.theme.binColors
import com.EcoBit.PlanetGo.ui.theme.topicColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val cheers = listOf("¡Vas increíble! 🌟", "¡Así se hace! 💪", "¡Eres un crack del planeta! 🌍", "¡Brote está orgulloso! 🌳")
private val encourage = listOf("¡Tranqui! Se aprende intentando 💪", "¡Casi! La próxima te sale 🌱", "Equivocarse también es aprender ✨")

@Composable
fun LessonScreen(vm: AppViewModel, nav: NavController, topic: String, nodeIndex: Int) {
    var lesson by remember { mutableStateOf<Lesson?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    val practice = nodeIndex == AppViewModel.PRACTICE
    LaunchedEffect(topic, nodeIndex, attempt) {
        failed = false
        lesson = vm.prepareLesson(topic, nodeIndex)
        if (lesson == null) { if (practice) failed = true else nav.popBackStack() }
    }
    val l = lesson
    when {
        l != null -> LessonPlayer(vm, nav, l, nodeIndex)
        failed -> PracticeUnavailable(onRetry = { attempt++ }, onBack = { nav.popBackStack() })
        else -> LessonLoading(vm.nodeTitles(topic, vm.profile.value?.isKid == true).getOrNull(nodeIndex).orEmpty(), practice)
    }
}

/** La práctica con IA es opcional: si Brote no puede conectarse lo decimos claro (sin repetir otras lecciones). */
@Composable
private fun PracticeUnavailable(onRetry: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Brote(size = 150.dp, mood = BroteMood.Think)
        Spacer(Modifier.height(16.dp))
        Text("Brote no pudo preparar tu práctica", style = PGType.Title.copy(fontSize = 22.sp), textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            "La práctica personalizada necesita internet y la IA de Brote. Tus lecciones del camino siguen disponibles sin conexión.",
            style = PGType.Body.copy(color = PG.InkSoft), textAlign = TextAlign.Center,
        )
        Spacer(Modifier.weight(1.2f))
        GameButton("Intentar de nuevo", onClick = onRetry)
        Spacer(Modifier.height(10.dp))
        GameButton("Volver al camino", style = com.EcoBit.PlanetGo.ui.components.ButtonStyle.Secondary, onClick = onBack)
    }
}

@Composable
private fun LessonLoading(title: String, ai: Boolean) {
    Column(Modifier.fillMaxSize().background(PG.Background).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Brote(size = 150.dp, mood = BroteMood.Think)
        Spacer(Modifier.height(16.dp))
        Text(if (ai) "Brote está preparando una práctica solo para ti…" else title, style = PGType.Heading, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        TypingDots(PG.Leaf, 10.dp)
    }
}

@Composable
private fun LessonPlayer(vm: AppViewModel, nav: NavController, lesson: Lesson, nodeIndex: Int) {
    val haptics = LocalHapticFeedback.current
    val kid = lesson.audience == "kid"
    val exercises = lesson.exercises
    var index by remember { mutableIntStateOf(0) }
    var checked by remember { mutableStateOf(false) }
    var correct by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var answer by remember { mutableStateOf<Any?>(null) }
    var coach by remember { mutableStateOf<String?>(null) }
    var askExit by remember { mutableStateOf(false) }

    BackHandler { askExit = true }
    val say = com.EcoBit.PlanetGo.ui.components.LocalSay.current
    var feedbackTitle by remember { mutableStateOf("") }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.stopVoice() } }
    // Brote lee cada tarjeta (y su mensaje de ánimo si aparece)
    LaunchedEffect(index) { say(listOfNotNull(coach, speechFor(exercises[index], kid)).joinToString(". ")) }
    LaunchedEffect(checked) {
        if (checked) say(feedbackTitle + ". " + (if (correct) exercises[index].explain else correctAnswerText(exercises[index]) + exercises[index].explain))
    }
    LaunchedEffect(coach) { if (coach != null) { delay(2300); coach = null } }
    LaunchedEffect(Unit) { if (lesson.personalized) coach = if (kid) "¡Hice esta práctica para ti! ✨" else "Armé esta práctica con tu rutina ✨" }

    val ex = exercises[index]

    fun check(isCorrect: Boolean) {
        correct = isCorrect
        feedbackTitle = if (isCorrect) listOf("¡Excelente!", "¡Correcto!", "¡Muy bien!").random() else "¡Buen intento!"
        checked = true
        if (isCorrect) correctCount++
        haptics.performHapticFeedback(if (isCorrect) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
    }

    fun next() {
        val wasCorrect = correct || exercises[index] is Exercise.Info
        val wasInfo = exercises[index] is Exercise.Info
        checked = false; answer = null; correct = false
        if (index + 1 >= exercises.size) {
            vm.completeLesson(lesson, correctCount, lesson.graded, nodeIndex)
            nav.navigate("reward") { popUpTo("lesson/{topic}/{index}") { inclusive = true } }
        } else {
            index++
            if (wasInfo) Unit
            else if (!wasCorrect) coach = encourage.random()
            else if (index == exercises.size / 2 || (index == exercises.size - 1 && correctCount == index)) coach = cheers.random()
        }
    }

    Box(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(onBack = { askExit = true }, close = true, progress = (index + if (checked) 1f else 0f) / exercises.size)
            AnimatedContent(
                index, Modifier.weight(1f),
                transitionSpec = { (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut()) },
                label = "exercise",
            ) { i ->
                val e = exercises[i]
                Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                    if (e !is Exercise.Info) Text(e.prompt, style = PGType.Title.copy(fontSize = if (e is Exercise.TrueFalse) 22.sp else 26.sp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
                        textAlign = if (e is Exercise.Swipe) TextAlign.Center else TextAlign.Start)
                    when (e) {
                        is Exercise.Choice -> ChoiceView(e, answer as? Int, checked) { if (!checked) answer = it }
                        is Exercise.TrueFalse -> TrueFalseView(e, answer as? Boolean, checked, kid) { if (!checked) answer = it }
                        is Exercise.Swipe -> SwipeView(e, answer as? Boolean, checked) { left, auto ->
                            if (!checked) { answer = left; if (auto) check(left == e.answerLeft) }
                        }
                        is Exercise.Sort -> SortView(e, vm) { mistakes -> if (!checked) { answer = true; check(mistakes == 0) } }
                        is Exercise.Info -> InfoView(e, lesson.topic, kid)
                    }
                }
            }
            if (ex is Exercise.Info) {
                Box(Modifier.padding(20.dp)) { GameButton(if (kid) "¡Entendido!" else "Entendido, a practicar") { next() } }
            } else if (!checked && ex !is Exercise.Sort) {
                Box(Modifier.padding(20.dp)) {
                    GameButton("Comprobar", enabled = answer != null) {
                        when (ex) {
                            is Exercise.Choice -> check(answer == ex.answer)
                            is Exercise.TrueFalse -> check(answer == ex.answer)
                            is Exercise.Swipe -> check(answer == ex.answerLeft)
                            else -> Unit
                        }
                    }
                }
            }
        }
        BroteCoach(coach != null, coach.orEmpty(), Modifier.align(Alignment.BottomStart).padding(bottom = 96.dp))
        Box(Modifier.align(Alignment.BottomCenter)) {
            val explain = if (correct) ex.explain else correctAnswerText(ex) + ex.explain
            FeedbackPanel(checked, correct, feedbackTitle, explain, ::next)
        }
    }

    if (askExit) {
        ConfirmDialog(
            "¿Salir de la lección?", "Si sales ahora, esta lección no se guardará. ¡Te faltan poquitas preguntas!",
            confirm = "Seguir aprendiendo", cancel = "Salir",
            onDismiss = { askExit = false; nav.popBackStack() },
            onConfirm = { askExit = false },
        )
    }
}

/** Tarjeta didáctica: Brote explica el concepto antes de las preguntas. */
@Composable
private fun InfoView(e: Exercise.Info, topic: String, kid: Boolean) {
    val c = topicColors(topic)
    Column(Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState())) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Brote(size = 96.dp, mood = BroteMood.Talk)
            Text(if (kid) "¡Aprende con Brote!" else "Antes de practicar", style = PGType.Subheading.copy(color = PG.InkSoft), modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White).padding(20.dp)) {
            IconBubble(pgIcon(e.icon), c.dark, c.light, 60.dp, 32.dp)
            Spacer(Modifier.height(14.dp))
            Text(e.title, style = PGType.Title.copy(fontSize = 24.sp))
            Spacer(Modifier.height(10.dp))
            Text(e.text, style = PGType.Body.copy(fontSize = if (kid) 18.sp else 17.sp, lineHeight = if (kid) 26.sp else 25.sp))
        }
    }
}

/** Lo que Brote dice en voz alta para cada tipo de tarjeta (incluye las opciones para quien aún no lee). */
private fun speechFor(e: Exercise, kid: Boolean): String = when (e) {
    is Exercise.Info -> "${e.title}. ${e.text}"
    is Exercise.Choice -> e.prompt + " " + e.options.joinToString(", ", postfix = ".") { it.text }
    is Exercise.TrueFalse -> e.prompt + (if (kid) " ¿Es cierto?" else " ¿Verdadero o falso?")
    is Exercise.Swipe -> "${e.prompt} ${e.card.text}."
    is Exercise.Sort -> e.prompt + ": " + e.items.joinToString(", ") { it.text } + "."
}

private fun correctAnswerText(e: Exercise): String = when (e) {
    is Exercise.Choice -> "Respuesta: ${e.options.getOrNull(e.answer)?.text}. "
    is Exercise.TrueFalse -> if (e.answer) "Es verdadero. " else "Es falso. "
    is Exercise.Swipe -> "Era \"${if (e.answerLeft) e.left else e.right}\". "
    else -> ""
}

@Composable
private fun ChoiceView(e: Exercise.Choice, selected: Int?, checked: Boolean, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        e.options.forEachIndexed { i, o ->
            val isSel = selected == i
            val (bg, border) = when {
                checked && i == e.answer -> PG.LeafLight to PG.Leaf
                checked && isSel -> PG.CoralLight to PG.Coral
                isSel -> PG.WaterLight to PG.Water
                else -> Color.White to PG.Line
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg).border(2.dp, border, RoundedCornerShape(18.dp))
                    .clickable { onSelect(i) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBubble(pgIcon(o.icon), if (isSel) PG.WaterDark else PG.InkSoft, if (isSel) Color.White else PG.Background, 44.dp, 24.dp)
                Spacer(Modifier.width(14.dp))
                Text(o.text, style = PGType.BodyBold, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrueFalseView(e: Exercise.TrueFalse, selected: Boolean?, checked: Boolean, kid: Boolean, onSelect: (Boolean) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 24.dp)) {
            Brote(size = 90.dp, mood = BroteMood.Think)
            Text(if (kid) "¿Es cierto?" else "¿Verdadero o falso?", style = PGType.Subheading.copy(color = PG.InkSoft), modifier = Modifier.padding(start = 8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(true, false).forEach { v ->
                val isSel = selected == v
                val (bg, fg) = when {
                    checked && v == e.answer -> PG.LeafLight to PG.LeafDark
                    checked && isSel -> PG.CoralLight to PG.Coral
                    isSel -> (if (v) PG.LeafLight else PG.CoralLight) to (if (v) PG.LeafDark else PG.Coral)
                    else -> Color.White to PG.InkSoft
                }
                Column(
                    Modifier.weight(1f).height(140.dp).clip(RoundedCornerShape(20.dp)).background(bg)
                        .border(2.dp, if (isSel) fg else Color.Transparent, RoundedCornerShape(20.dp)).clickable { onSelect(v) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(if (v) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = if (isSel || checked) fg else (if (v) PG.Leaf else PG.Coral), modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(if (v) "Verdadero" else "Falso", style = PGType.Heading.copy(color = fg))
                }
            }
        }
    }
}

/** Tarjeta que se arrastra a la izquierda (Ahorra/Ayuda) o a la derecha (Gasta/Daña). */
@Composable
private fun SwipeView(e: Exercise.Swipe, selected: Boolean?, checked: Boolean, onSelect: (left: Boolean, auto: Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val dx = remember { Animatable(0f) }
    val c = topicColors("energia")
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(250.dp), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .size(210.dp)
                    .graphicsLayer { translationX = dx.value; rotationZ = 4f + dx.value / 25f }
                    .shadow(10.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
                    .pointerInput(checked) {
                        if (checked) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    if (abs(dx.value) > 160) {
                                        val left = dx.value < 0
                                        dx.animateTo(if (left) -900f else 900f, tween(220))
                                        onSelect(left, true)
                                        dx.snapTo(0f)
                                    } else dx.animateTo(0f, spring(Spring.DampingRatioMediumBouncy))
                                }
                            },
                        ) { _, amount -> scope.launch { dx.snapTo(dx.value + amount) } }
                    }
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                IconBubble(pgIcon(e.card.icon), c.dark, c.light, 76.dp, 40.dp)
                Spacer(Modifier.height(14.dp))
                Text(e.card.text, style = PGType.Subheading, textAlign = TextAlign.Center)
            }
        }
        Text("Desliza la tarjeta o elige una opción", style = PGType.Caption.copy(color = PG.Muted), modifier = Modifier.padding(bottom = 16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(true, false).forEach { left ->
                val isSel = selected == left
                val label = if (left) e.left else e.right
                val (bg, fg) = if (left) PG.LeafLight to PG.LeafDark else PG.CoralLight to PG.Coral
                Column(
                    Modifier.weight(1f).height(100.dp).clip(RoundedCornerShape(20.dp)).background(bg)
                        .border(3.dp, if (isSel) fg else Color.Transparent, RoundedCornerShape(20.dp))
                        .clickable(enabled = !checked) { onSelect(left, false) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Icon(if (left) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = fg)
                    Spacer(Modifier.height(6.dp))
                    Text(label, style = PGType.BodyBold.copy(color = fg))
                }
            }
        }
    }
}

/** Arrastra cada residuo a su bote (o toca el residuo y luego el bote). */
@Composable
private fun SortView(e: Exercise.Sort, vm: AppViewModel, onDone: (mistakes: Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val placed = remember { mutableStateMapOf<Int, String>() }
    val binRects = remember { mutableStateMapOf<String, Rect>() }
    var picked by remember { mutableStateOf<Int?>(null) }
    var mistakes by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf<String?>(null) }
    val shakes = remember { mutableStateListOf<Int>() }

    fun drop(item: Int, bin: String): Boolean {
        val ok = e.items[item].bin == bin
        if (ok) {
            placed[item] = bin; picked = null; hint = null
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (placed.size == e.items.size) onDone(mistakes)
        } else {
            mistakes++; hint = "Ese va en otro bote. ¡Intenta de nuevo!"; shakes.add(item)
        }
        return ok
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)) {
            e.items.forEachIndexed { i, item ->
                if (i !in placed) {
                    DraggableItem(item.text, item.icon, selected = picked == i, shake = i in shakes, onShaken = { shakes.remove(i) },
                        onTap = { picked = if (picked == i) null else i },
                        onDrop = { pos -> binRects.entries.firstOrNull { it.value.contains(pos) }?.let { drop(i, it.key) } ?: false })
                } else Spacer(Modifier.size(0.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(hint ?: if (placed.isEmpty()) "Arrastra cada cosa hasta su bote" else "¡Bien! Sigue así", style = PGType.Caption.copy(color = if (hint != null) PG.Coral else PG.Muted), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            e.bins.forEach { b ->
                val bin = vm.content.bin(b)
                val c = binColors(b)
                val count = placed.values.count { it == b }
                Column(
                    Modifier.weight(1f).height(150.dp).onGloballyPositioned { binRects[b] = it.boundsInRoot() }
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
                        .background(c.light).border(3.dp, c.main, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 22.dp, bottomEnd = 22.dp))
                        .clickable { picked?.let { drop(it, b) } }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    IconBubble(pgIcon(bin.icon), Color.White, c.main, 46.dp, 26.dp)
                    Spacer(Modifier.height(8.dp))
                    Text(bin.title, style = PGType.Caption.copy(color = c.dark, fontSize = 12.sp), textAlign = TextAlign.Center)
                    if (count > 0) Text("✓ $count", style = PGType.BodyBold.copy(color = c.dark))
                }
            }
        }
    }
}

@Composable
private fun DraggableItem(text: String, icon: String, selected: Boolean, shake: Boolean, onShaken: () -> Unit, onTap: () -> Unit, onDrop: (Offset) -> Boolean) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val shakeX = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(shake) {
        if (shake) {
            repeat(3) { shakeX.animateTo(12f, tween(50)); shakeX.animateTo(-12f, tween(50)) }
            shakeX.animateTo(0f, tween(50)); onShaken()
        }
    }
    Column(
        Modifier
            .onGloballyPositioned { origin = it.boundsInRoot().center }
            .graphicsLayer { scaleX = if (dragging || selected) 1.1f else 1f; scaleY = scaleX }
            .offsetPx(offset.value + Offset(shakeX.value, 0f))
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) PG.WaterLight else Color.White)
            .border(2.dp, if (selected) PG.Water else PG.Line, RoundedCornerShape(18.dp))
            .clickable(onClick = onTap)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        val ok = onDrop(origin + offset.value)
                        if (!ok) scope.launch { offset.animateTo(Offset.Zero, spring(Spring.DampingRatioMediumBouncy)) }
                    },
                    onDragCancel = { dragging = false; scope.launch { offset.animateTo(Offset.Zero) } },
                ) { change, amount -> change.consume(); scope.launch { offset.snapTo(offset.value + amount) } }
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(pgIcon(icon), null, tint = PG.Ink, modifier = Modifier.size(30.dp))
        Spacer(Modifier.height(4.dp))
        Text(text, style = PGType.Caption.copy(color = PG.Ink, fontSize = 12.sp), textAlign = TextAlign.Center)
    }
}

private fun Modifier.offsetPx(o: Offset) = this.then(Modifier.graphicsLayer { translationX = o.x; translationY = o.y })

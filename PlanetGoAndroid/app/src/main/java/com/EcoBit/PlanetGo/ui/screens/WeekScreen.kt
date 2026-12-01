package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ai.AiAnalysis
import com.EcoBit.PlanetGo.ai.AiTip
import com.EcoBit.PlanetGo.data.DayReading
import com.EcoBit.PlanetGo.data.Explain
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.data.Receipt
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.Co2Link
import com.EcoBit.PlanetGo.ui.components.Co2Sheet
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.Pill
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.components.TypingDots
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val dayLetters = mapOf(1 to "L", 2 to "M", 3 to "M", 4 to "J", 5 to "V", 6 to "S", 7 to "D")
private val es = Locale.forLanguageTag("es-MX")
private fun dayName(iso: String) = LocalDate.parse(iso).dayOfWeek.getDisplayName(TextStyle.FULL, es)

/** "Tu semana" Premium: medidores en vivo explicados, días atípicos y un plan de ahorro con el porqué de cada consejo. */
@Composable
fun WeekScreen(vm: AppViewModel, nav: NavController) {
    val family by vm.family.collectAsStateWithLifecycle()
    val sensors by vm.sensors.collectAsStateWithLifecycle()
    val receipts by vm.receipts.collectAsStateWithLifecycle()
    val f = family ?: return
    if (!f.premium) { LaunchedEffect(Unit) { nav.navigate("premium") { popUpTo("week") { inclusive = true } } }; return }
    val scope = rememberCoroutineScope()
    var showWater by remember { mutableStateOf(false) }
    var analysis by remember { mutableStateOf<AiAnalysis?>(null) }
    var analyzing by remember { mutableStateOf(false) }
    var co2Info by remember { mutableStateOf<Double?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(5000); tick++ } }
    val live = remember(sensors, tick) { sensors.live }
    val factors = vm.content.factors
    val days = remember(sensors) { lastSevenDays(sensors.history, sensors.waterTodayL, sensors.powerTodayKwh, sensors.connected) }

    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() }, title = "Tu semana") { Pill("Premium", PG.Ink, PG.Sun, Icons.Rounded.WorkspacePremium) }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(
                "Aquí ves lo que miden los sensores de agua y luz de tu casa, día por día, y qué puedes hacer con esa información.",
                style = PGType.Body.copy(fontSize = 14.sp, color = PG.InkSoft),
            )
            Spacer(Modifier.height(10.dp))
            if (!sensors.connected) {
                ConnectCard(f.deviceCode, f.sensorsRequested) { vm.requestSensors(); vm.toast("¡Listo! Tus medidores van en camino 📦") }
                Spacer(Modifier.height(12.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    LiveDot(live)
                    Spacer(Modifier.width(8.dp))
                    Text(if (live) "Medidores conectados · datos en vivo" else "Medidores conectados · esperando datos nuevos", style = PGType.BodyBold.copy(fontSize = 14.sp))
                }
                Spacer(Modifier.height(8.dp))
            }

            // Hoy, explicado (solo cuando hay medidores; sin datos los ceros no dicen nada)
            val kwh = sensors.powerTodayKwh; val liters = sensors.waterTodayL
            if (sensors.connected) {
            MeterCard(
                "bulb", PG.SunDark, PG.SunLight, "Luz de hoy", "${"%.1f".format(kwh)} kWh",
                "Cuesta unos ${Footprint.formatPesos(kwh * factors.pesosPerKwh)} y genera ${Footprint.formatKg(kwh * factors.kgPerKwh)} kg de CO₂.",
                if (live && sensors.watts > 1) "Ahora mismo tu casa usa ${sensors.watts.toInt()} W (${applianceHint(sensors.watts)})." else null,
            ) { co2Info = kwh * factors.kgPerKwh }
            Spacer(Modifier.height(10.dp))
            MeterCard(
                "drop", PG.WaterDark, PG.WaterLight, "Agua de hoy", "${liters.roundToInt()} litros",
                "Son unas ${(liters / 20).roundToInt()} cubetas de 20 L y cuestan unos ${Footprint.formatPesos(liters / 1000 * factors.pesosPerM3Water)}.",
                if (live && sensors.flowLpm > 0.1) "Ahora mismo corre agua: ${"%.1f".format(sensors.flowLpm)} litros por minuto${if (sensors.flowLpm < 1) " (¿una fuga?)" else ""}." else null,
                null,
            )
            Spacer(Modifier.height(12.dp))
            }

            // Gráfica con su lectura en palabras
            PGCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showWater) "Agua de los últimos 7 días" else "Luz de los últimos 7 días", style = PGType.Subheading, modifier = Modifier.weight(1f))
                    Row(Modifier.clip(RoundedCornerShape(50)).background(PG.Background).padding(3.dp)) {
                        listOf(false to "Luz", true to "Agua").forEach { (w, label) ->
                            Text(label, style = PGType.Caption.copy(color = if (showWater == w) Color.White else PG.InkSoft),
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (showWater == w) (if (w) PG.Water else PG.SunDark) else Color.Transparent)
                                    .clickable { showWater = w }.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                val values = days.map { if (showWater) it.liters else it.kwh }
                val nonZero = values.filter { it > 0 }
                val avg = if (nonZero.isNotEmpty()) nonZero.average() else 0.0
                val peakIndex = values.indices.maxByOrNull { values[it] } ?: -1
                val anomaly = peakIndex >= 0 && avg > 0 && values[peakIndex] > avg * 1.25
                BarChart(days.map { dayLetters[LocalDate.parse(it.day).dayOfWeek.value] ?: "" }, values, if (anomaly) peakIndex else -1, if (showWater) PG.Water else PG.Sun)
                Spacer(Modifier.height(12.dp))
                val unit = if (showWater) "litros" else "kWh"
                fun fmt(v: Double) = if (showWater) v.roundToInt().toString() else "%.1f".format(v)
                Text(
                    when {
                        nonZero.isEmpty() -> "Cuando conectes los medidores, aquí verás cuánto usa tu casa cada día."
                        anomaly -> {
                            val pct = ((values[peakIndex] / avg - 1) * 100).roundToInt()
                            "En promedio usas ${fmt(avg)} $unit al día. El ${dayName(days[peakIndex].day)} usaste ${fmt(values[peakIndex])} $unit, $pct% más de lo normal. " +
                                if (showWater) "¿Lavaron ropa, regaron o hubo una fuga ese día?" else "¿Ese día se usó lavadora, plancha, horno o aire acondicionado por más tiempo?"
                        }
                        else -> "En promedio usas ${fmt(avg)} $unit al día y ningún día se disparó. ¡Tu consumo es parejo!"
                    },
                    style = PGType.Body.copy(fontSize = 14.sp),
                )
                if (anomaly) {
                    Spacer(Modifier.height(6.dp))
                    Pill("Barra naranja = día fuera de lo normal", PG.Coral, PG.CoralLight)
                }
            }
            Spacer(Modifier.height(16.dp))

            // Plan de ahorro
            Text("Tu plan de ahorro", style = PGType.Heading)
            Text("Recomendaciones opcionales según tus datos. Elige las que se acomoden a tu rutina.", style = PGType.Caption)
            Spacer(Modifier.height(10.dp))
            when {
                analyzing -> PGCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Brote(size = 64.dp, mood = BroteMood.Think)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Brote está revisando tus recibos y medidores…", style = PGType.BodyBold)
                            Spacer(Modifier.height(6.dp)); TypingDots(PG.Leaf)
                        }
                    }
                }
                analysis != null -> {
                    val a = analysis!!
                    PGCard(Modifier.fillMaxWidth(), color = PG.AirLight) {
                        Row(verticalAlignment = Alignment.Top) {
                            Brote(size = 60.dp, mood = BroteMood.Talk)
                            Text(a.summary, style = PGType.Body.copy(fontSize = 15.sp), modifier = Modifier.padding(start = 8.dp))
                        }
                        if (a.highlights.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Lo que encontré", style = PGType.Caption.copy(color = PG.AirDark))
                            a.highlights.forEach { h ->
                                Row(Modifier.padding(top = 6.dp)) {
                                    Icon(Icons.Rounded.Search, null, tint = PG.AirDark, modifier = Modifier.size(16.dp).padding(top = 2.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(h, style = PGType.Body.copy(fontSize = 14.sp))
                                }
                            }
                        }
                    }
                    a.tips.forEach { Spacer(Modifier.height(10.dp)); TipCard(it) }
                }
                else -> defaultTips(vm, f.quiz, receipts).forEach { TipCard(it); Spacer(Modifier.height(10.dp)) }
            }
            Spacer(Modifier.height(16.dp))
        }
        Box(Modifier.padding(20.dp)) {
            GameButton(if (analysis == null) "Analizar mis datos con Brote" else "Analizar de nuevo", style = ButtonStyle.Premium, enabled = !analyzing, icon = Icons.Rounded.AutoAwesome) {
                analyzing = true
                scope.launch {
                    analysis = vm.analyzeMonth()
                    analyzing = false
                    if (analysis == null) vm.toast("Brote no pudo conectarse. Te dejamos el plan con tus datos actuales 🌱")
                }
            }
        }
    }
    co2Info?.let { kg -> Co2Sheet(vm.content.co2, false, kg, onDismiss = { co2Info = null }) }
}

/** Qué tipo de aparatos explican un consumo instantáneo. */
private fun applianceHint(w: Double) = when {
    w < 200 -> "como el refri y unos focos"
    w < 800 -> "como tele, refri y lavadora juntos"
    w < 1500 -> "algo grande está encendido: horno, plancha o aire acondicionado"
    else -> "varios aparatos grandes a la vez"
}

private fun lastSevenDays(history: List<DayReading>, todayL: Double, todayKwh: Double, connected: Boolean): List<DayReading> {
    val byDay = history.associateBy { it.day }
    val today = LocalDate.now()
    return (6 downTo 0).map { back ->
        val d = today.minusDays(back.toLong()).toString()
        if (back == 0 && connected) DayReading(d, todayKwh, todayL) else byDay[d] ?: DayReading(d, 0.0, 0.0)
    }
}

/** Consejos locales (sin IA) con el porqué basado en la huella de la casa. */
private fun defaultTips(vm: AppViewModel, quiz: Map<String, String>, receipts: List<Receipt>): List<AiTip> {
    val fp = Footprint.forMonth(YearMonth.now(), receipts, quiz, vm.content.factors)
    return fp.parts.sortedByDescending { it.kg }.flatMap { part ->
        val pct = if (fp.total > 0) (part.kg / fp.total * 100).roundToInt() else 0
        vm.content.tips.filter { it.trigger == Explain.triggerFor(part.key) }.map {
            AiTip(it.title, it.detail, it.pesosMes, it.kgMes, "${part.label} es el $pct% de tu huella (${Footprint.formatKg(part.kg)} kg al mes).")
        }
    }.distinctBy { it.title }.take(3)
}

@Composable
private fun TipCard(t: AiTip) {
    PGCard(Modifier.fillMaxWidth()) {
        Text(t.title, style = PGType.Subheading)
        if (t.why.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("Por qué a ti: ${t.why}", style = PGType.Body.copy(fontSize = 14.sp, color = PG.InkSoft))
        }
        if (t.detail.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("Cómo: ${t.detail}", style = PGType.Body.copy(fontSize = 14.sp))
        }
        Spacer(Modifier.height(8.dp))
        Text(impactSentence(false, t.pesosMes, t.kgMes), style = PGType.Caption.copy(color = PG.LeafDark))
    }
}

@Composable
private fun MeterCard(icon: String, fg: Color, bg: Color, title: String, value: String, meaning: String, live: String?, onCo2: (() -> Unit)?) {
    PGCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(pgIcon(icon), fg, bg, 40.dp, 22.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = PGType.Caption)
                Text(value, style = PGType.Title.copy(fontSize = 24.sp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(meaning, style = PGType.Body.copy(fontSize = 14.sp))
        if (live != null) Text(live, style = PGType.Caption.copy(color = fg), modifier = Modifier.padding(top = 4.dp))
        if (onCo2 != null) { Spacer(Modifier.height(2.dp)); Co2Link("¿Qué significa el CO₂?", onClick = onCo2) }
    }
}

@Composable
private fun LiveDot(live: Boolean) {
    val t = rememberInfiniteTransition(label = "live")
    val a by t.animateFloat(0.3f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "a")
    Box(Modifier.size(10.dp).alpha(if (live) a else 1f).clip(CircleShape).background(if (live) PG.Leaf else PG.Muted))
}

@Composable
private fun BarChart(labels: List<String>, values: List<Double>, highlight: Int, color: Color) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(0.001)
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            val h by animateFloatAsState((v / max).toFloat().coerceIn(0.04f, 1f), tween(600), label = "bar$i")
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier.width(26.dp).fillMaxHeight(h).clip(RoundedCornerShape(8.dp))
                            .background(if (i == highlight) PG.Coral else if (i == values.lastIndex) color else color.copy(alpha = 0.35f)),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(if (i == values.lastIndex) "Hoy" else labels[i], style = PGType.Caption.copy(fontSize = 12.sp))
            }
        }
    }
}

@Composable
private fun ConnectCard(code: String, requested: Boolean, onRequest: () -> Unit) {
    PGCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Rounded.LocalShipping, PG.WaterDark, PG.WaterLight, 44.dp, 24.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (requested) "Tus medidores van en camino" else "Pide tus medidores", style = PGType.Subheading)
                Text("Un sensor en la tubería mide el agua y otro en el centro de carga mide la luz.", style = PGType.Caption)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Código de tu casa", style = PGType.Caption)
        Text(code.ifBlank { "------" }, style = PGType.Display.copy(fontSize = 34.sp, letterSpacing = 6.sp, color = PG.WaterDark))
        Text("Para la demostración, escribe este código en el simulador web planetgo-sensores.vercel.app y verás aquí tu consumo en vivo.", style = PGType.Caption, textAlign = TextAlign.Start)
        if (!requested) {
            Spacer(Modifier.height(12.dp))
            GameButton("Pedir mis medidores", style = ButtonStyle.Water, onClick = onRequest)
        }
    }
}

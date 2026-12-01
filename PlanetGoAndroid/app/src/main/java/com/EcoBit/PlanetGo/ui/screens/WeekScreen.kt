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
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.data.Receipt
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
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

private val dayLetters = mapOf(1 to "L", 2 to "M", 3 to "M", 4 to "J", 5 to "V", 6 to "S", 7 to "D")
private val es = Locale.forLanguageTag("es-MX")

/** "Tu semana" Premium: medidores IoT en vivo, gráfica con días atípicos y recomendaciones con doble resultado. */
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
    // Refresca el estado "en vivo" aunque no lleguen datos
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(5000); tick++ } }
    val live = remember(sensors, tick) { sensors.live }

    val days = remember(sensors) { lastSevenDays(sensors.history, sensors.waterTodayL, sensors.powerTodayKwh, sensors.connected) }

    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() }, title = "Tu semana") {
            Pill("Premium", PG.Ink, PG.Sun, Icons.Rounded.WorkspacePremium)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (!sensors.connected) {
                ConnectCard(f.deviceCode, f.sensorsRequested) { vm.requestSensors(); vm.toast("¡Listo! Tus medidores van en camino 📦") }
                Spacer(Modifier.height(12.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    LiveDot(live)
                    Spacer(Modifier.width(8.dp))
                    Text(if (live) "Tus medidores funcionan bien · en vivo" else "Esperando datos de tus medidores…", style = PGType.BodyBold.copy(fontSize = 14.sp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MeterCard(Modifier.weight(1f), "drop", PG.WaterDark, sensors.waterTodayL.toInt().toString(), "Litros de agua hoy",
                    if (live && sensors.flowLpm > 0.1) "Corriendo ${"%.1f".format(sensors.flowLpm)} L/min" else null)
                MeterCard(Modifier.weight(1f), "bulb", PG.SunDark, "%.1f".format(sensors.powerTodayKwh), "kWh de luz hoy",
                    if (live && sensors.watts > 1) "Usando ${sensors.watts.toInt()} W" else null)
            }
            Spacer(Modifier.height(12.dp))
            PGCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (showWater) "Agua que usaste cada día" else "Luz que usaste cada día", style = PGType.Subheading, modifier = Modifier.weight(1f))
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
                val peakIsAnomaly = peakIndex >= 0 && avg > 0 && values[peakIndex] > avg * 1.25
                BarChart(days.map { dayLetters[LocalDate.parse(it.day).dayOfWeek.value] ?: "" }, values, if (peakIsAnomaly) peakIndex else -1, if (showWater) PG.Water else PG.Sun)
                Spacer(Modifier.height(10.dp))
                if (peakIsAnomaly) {
                    val dayName = LocalDate.parse(days[peakIndex].day).dayOfWeek.getDisplayName(TextStyle.FULL, es)
                    Pill("El $dayName usaste más ${if (showWater) "agua" else "luz"} de lo normal", PG.Coral, PG.CoralLight)
                } else if (nonZero.isEmpty()) {
                    Text("Aquí verás tu consumo cuando conectes los medidores.", style = PGType.Caption)
                } else {
                    Pill("¡Semana pareja! Sin días raros", PG.LeafDark, PG.LeafLight)
                }
            }
            Spacer(Modifier.height(12.dp))
            // Análisis inteligente con Brote
            when {
                analyzing -> PGCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Brote(size = 64.dp, mood = BroteMood.Think)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("Brote está revisando tu rutina…", style = PGType.BodyBold)
                            Spacer(Modifier.height(6.dp)); TypingDots(PG.Leaf)
                        }
                    }
                }
                analysis != null -> {
                    PGCard(Modifier.fillMaxWidth(), color = PG.AirLight) {
                        Row(verticalAlignment = Alignment.Top) {
                            Brote(size = 60.dp, mood = BroteMood.Talk)
                            Text(analysis!!.summary, style = PGType.Body.copy(fontSize = 15.sp), modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                    analysis!!.tips.forEach { Spacer(Modifier.height(10.dp)); TipCard(it) }
                }
                else -> {
                    defaultTips(vm, f.quiz, receipts).forEach { TipCard(it); Spacer(Modifier.height(10.dp)) }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Las recomendaciones son opcionales: adáptalas a tu rutina como mejor te funcione.",
                style = PGType.Caption.copy(color = PG.Muted), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
        }
        Box(Modifier.padding(20.dp)) {
            GameButton(if (analysis == null) "Analizar mi mes con Brote" else "Analizar de nuevo", style = ButtonStyle.Premium, enabled = !analyzing, icon = Icons.Rounded.AutoAwesome) {
                analyzing = true
                scope.launch {
                    analysis = vm.analyzeMonth()
                    analyzing = false
                    if (analysis == null) vm.toast("Brote no pudo conectarse. Te dejamos consejos generales 🌱")
                }
            }
        }
    }
}

private fun lastSevenDays(history: List<DayReading>, todayL: Double, todayKwh: Double, connected: Boolean): List<DayReading> {
    val byDay = history.associateBy { it.day }
    val today = LocalDate.now()
    return (6 downTo 0).map { back ->
        val d = today.minusDays(back.toLong()).toString()
        if (back == 0 && connected) DayReading(d, todayKwh, todayL) else byDay[d] ?: DayReading(d, 0.0, 0.0)
    }
}

private fun defaultTips(vm: AppViewModel, quiz: Map<String, String>, receipts: List<Receipt>): List<AiTip> {
    val fp = Footprint.forMonth(YearMonth.now(), receipts, quiz, vm.content.factors)
    val top = fp.parts.sortedByDescending { it.kg }.map {
        when (it.key) { Receipt.LUZ -> "luz"; Receipt.AGUA -> "agua"; Receipt.TRANSPORTE -> "auto"; else -> "basura" }
    }
    return top.flatMap { trig -> vm.content.tips.filter { it.trigger == trig } }.distinctBy { it.id }.take(3)
        .map { AiTip(it.title, it.detail, it.pesosMes, it.kgMes) }
}

@Composable
private fun TipCard(t: AiTip) {
    PGCard(Modifier.fillMaxWidth()) {
        Text("Consejo: ${t.title}", style = PGType.Subheading)
        if (t.detail.isNotBlank()) Text(t.detail, style = PGType.Caption, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (t.pesosMes > 0) Pill("Ahorras $${t.pesosMes}/mes", PG.LeafDark, PG.LeafLight, Icons.Rounded.AttachMoney)
            if (t.kgMes > 0) Pill("Evitas ${Footprint.formatKg(t.kgMes)} kg CO₂", PG.WaterDark, PG.WaterLight, Icons.Rounded.Cloud)
        }
    }
}

@Composable
private fun MeterCard(modifier: Modifier, icon: String, color: Color, value: String, label: String, live: String?) {
    PGCard(modifier) {
        Icon(pgIcon(icon), null, tint = color, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(value, style = PGType.Title.copy(fontSize = 28.sp))
        Text(label, style = PGType.Caption)
        if (live != null) Text(live, style = PGType.Caption.copy(color = color, fontSize = 12.sp), modifier = Modifier.padding(top = 4.dp))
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
                Text(labels[i], style = PGType.Caption.copy(fontSize = 12.sp))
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
                Text(if (requested) "Mientras llegan, conéctate al simulador" else "Incluidos en tu plan Premium", style = PGType.Caption)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Código de tu casa", style = PGType.Caption)
        Text(code.ifBlank { "------" }, style = PGType.Display.copy(fontSize = 34.sp, letterSpacing = 6.sp, color = PG.WaterDark))
        Text("Escríbelo en el simulador web de PlanetGo para ver tu consumo en vivo.", style = PGType.Caption)
        if (!requested) {
            Spacer(Modifier.height(12.dp))
            GameButton("Pedir mis medidores", style = ButtonStyle.Water, onClick = onRequest)
        }
    }
}

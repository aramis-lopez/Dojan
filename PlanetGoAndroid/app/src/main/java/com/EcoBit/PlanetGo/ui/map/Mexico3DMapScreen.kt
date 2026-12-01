package com.EcoBit.PlanetGo.ui.map

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.EcoBit.PlanetGo.data.EcoEvent
import com.EcoBit.PlanetGo.data.Tip
import com.EcoBit.PlanetGo.data.environment.MexicoStates
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** Lo que el mapa usa del resto de la app para convertir datos en acciones. */
class ClimateLinks(
    /** Consejos de la app (con kg de CO₂ que se evitan) para un tema de lecciones. */
    val tipsFor: (topic: String) -> List<Tip>,
    /** Huella del hogar en t de CO₂ por persona al año (null si no aplica, p. ej. peques). */
    val householdTonsPerPerson: Double?,
    val upcomingEvents: List<EcoEvent>,
    val chatEnabled: Boolean,
    val onLearn: (topic: String) -> Unit,
    val onAsk: (question: String) -> Unit,
    val onMyFootprint: (() -> Unit)?,
    val onEvents: () -> Unit,
)

private val es = Locale.forLanguageTag("es-MX")

/** Mapa 3D de México para la acción climática: calentamiento, emisiones, riesgos y aire. */
@Composable
fun Mexico3DMapScreen(
    onBack: () -> Unit,
    kid: Boolean,
    links: ClimateLinks,
    vm: MapViewModel = viewModel(),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    // Se leen solo en la fase de layout de las etiquetas: moverlas no recompone la pantalla.
    var anchors by remember { mutableStateOf(MapAnchors(null, null)) }
    var resetCamera by remember { mutableIntStateOf(0) }
    val home = remember { MexicoStates.byId(MexicoStates.HOME_STATE_ID) }

    Box(Modifier.fillMaxSize().background(Color(0xFFEFE6D2))) {
        MexicoMap3D(
            states = ui.states,
            metric = ui.metric,
            selectedId = ui.selectedId,
            onStateTap = vm::select,
            onAnchors = { anchors = it },
            resetCameraSignal = resetCamera,
            modifier = Modifier.fillMaxSize(),
        )

        // Pin de "nuestro estado", siempre visible.
        if (home != null) {
            AnchoredLabel(anchor = { anchors.home }) {
                Row(
                    Modifier
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .background(Color(0xFFC8322F), RoundedCornerShape(8.dp))
                        .border(1.5.dp, Color(0xFFF6D2C9), RoundedCornerShape(8.dp))
                        .padding(start = 6.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Place, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${home.capital}, ${home.name}",
                        style = PGType.Caption.copy(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                    )
                }
            }
        }

        // Globo con el estado tocado y su dato.
        ui.selected?.let { s ->
            AnchoredLabel(anchor = { anchors.selected }, gap = 6.dp) {
                Text(
                    ClimateScale.tooltip(s, ui.metric),
                    style = PGType.Caption.copy(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .background(Color(0xF0171A1F), RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
        }

        Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Regresar", tint = PG.Ink)
                }
                Spacer(Modifier.width(8.dp))
                StateSearch(
                    query = ui.query,
                    suggestions = ui.suggestions,
                    onQueryChange = vm::onQueryChange,
                    onPick = vm::pickFromSearch,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetricSelector(ui.metric, vm::setMetric, Modifier.weight(1f))
                Spacer(Modifier.width(8.dp))
                RoundIconButton(onClick = { resetCamera++ }) {
                    Icon(Icons.Rounded.CenterFocusStrong, "Ver todo el mapa", tint = PG.LeafDark)
                }
            }
        }

        if (ui.loading) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = PG.Leaf)
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(12.dp)) {
            ui.error?.let {
                Text(
                    it, style = PGType.Caption.copy(color = Color.White),
                    modifier = Modifier.padding(bottom = 8.dp).background(PG.Ink, RoundedCornerShape(12.dp)).padding(10.dp),
                )
            }
            AnimatedVisibility(visible = ui.selected == null, enter = fadeIn(), exit = fadeOut()) {
                Legend(ui.metric, kid, warmingPeriod = ui.states.firstOrNull { it.warmingIsReal }?.let(ClimateScale::warmingPeriod))
            }
            AnimatedVisibility(
                visible = ui.selected != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                // Se guarda el último estado para que la tarjeta no quede vacía mientras se cierra.
                var last by remember { mutableStateOf<StateEnvironmentalData?>(null) }
                ui.selected?.let { last = it }
                last?.let {
                    ClimateCard(
                        s = it, metric = ui.metric, kid = kid, nationalCo2 = ui.nationalCo2, links = links,
                        onMetric = vm::setMetric, onClose = { vm.select(null) },
                    )
                }
            }
        }
    }
}

/** Coloca [content] centrado horizontalmente justo encima del punto [anchor] (px de pantalla). */
@Composable
private fun BoxScope.AnchoredLabel(anchor: () -> Offset?, gap: Dp = 4.dp, content: @Composable () -> Unit) {
    Box(
        Modifier
            .align(Alignment.TopStart)
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(p.width, p.height) {
                    val a = anchor()
                    if (a != null) p.place(a.x.roundToInt() - p.width / 2, a.y.roundToInt() - p.height - gap.roundToPx())
                }
            }
            .widthIn(max = 260.dp),
    ) { content() }
}

@Composable
private fun RoundIconButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(shape = CircleShape, color = PG.Card, shadowElevation = 4.dp, modifier = Modifier.size(48.dp)) {
        IconButton(onClick = onClick) { content() }
    }
}

@Composable
private fun StateSearch(
    query: String,
    suggestions: List<StateEnvironmentalData>,
    onQueryChange: (String) -> Unit,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    Column(modifier) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("Buscar estado o ciudad", style = PGType.Body.copy(color = PG.Muted)) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = PG.InkSoft) },
            trailingIcon = if (query.isNotEmpty()) {
                { IconButton(onClick = { onQueryChange("") }) { Icon(Icons.Rounded.Close, "Borrar", tint = PG.InkSoft) } }
            } else null,
            textStyle = PGType.Body,
            shape = RoundedCornerShape(24.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = PG.Card, unfocusedContainerColor = PG.Card,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                cursorColor = PG.Leaf,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = {
                suggestions.firstOrNull()?.let { onPick(it.id); focus.clearFocus() }
            }),
            modifier = Modifier.fillMaxWidth().height(52.dp).shadow(4.dp, RoundedCornerShape(24.dp)),
        )
        if (suggestions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp), color = PG.Card, shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            ) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    suggestions.forEach { s ->
                        Column(
                            Modifier.fillMaxWidth()
                                .clickable { onPick(s.id); focus.clearFocus() }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Text(s.name, style = PGType.BodyBold)
                            Text("Capital: ${s.capital}", style = PGType.Caption)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetricSelector(metric: MapMetric, onChange: (MapMetric) -> Unit, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(24.dp), color = PG.Card, shadowElevation = 4.dp, modifier = modifier) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(4.dp)) {
            MapMetric.entries.forEachIndexed { i, m ->
                SegmentedButton(
                    selected = metric == m,
                    onClick = { onChange(m) },
                    shape = SegmentedButtonDefaults.itemShape(i, MapMetric.entries.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = PG.LeafLight, activeContentColor = PG.LeafDark,
                        activeBorderColor = PG.Leaf, inactiveBorderColor = PG.Line,
                    ),
                    icon = {},
                ) {
                    Text(m.short, style = PGType.Caption.copy(fontSize = 14.sp), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Legend(metric: MapMetric, kid: Boolean, warmingPeriod: String?) {
    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xF2FFFDF8), shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(ClimateScale.title(metric), style = PGType.Caption.copy(color = PG.Ink))
            ClimateScale.legend(metric).chunked(2).forEach { pair ->
                Row(Modifier.width(310.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { band ->
                        Row(if (pair.size == 2) Modifier.weight(1f) else Modifier, verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).background(band.color, RoundedCornerShape(3.dp)))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                band.label, style = PGType.Caption.copy(fontSize = 12.sp, color = PG.Ink),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            Text(
                when {
                    metric == MapMetric.WARMING && warmingPeriod != null ->
                        "Datos reales ERA5 (Open-Meteo) en cada capital · $warmingPeriod"
                    kid -> "Toca un estado para ver cómo puedes ayudar"
                    else -> "Toca un estado para ver qué hacer · Datos de ejemplo"
                },
                style = PGType.Caption.copy(fontSize = 11.sp, color = PG.Muted),
            )
        }
    }
}

/** Tarjeta del estado: el problema en palabras sencillas y qué puede hacer la familia. */
@Composable
private fun ClimateCard(
    s: StateEnvironmentalData,
    metric: MapMetric,
    kid: Boolean,
    nationalCo2: Double,
    links: ClimateLinks,
    onMetric: (MapMetric) -> Unit,
    onClose: () -> Unit,
) {
    val color = ClimateScale.color(s, metric) ?: PG.Leaf
    val ink = if (color.luminance() > 0.55f) PG.Ink else Color.White
    val topic = ClimateScale.topic(s, metric)
    val isHome = s.id == MexicoStates.HOME_STATE_ID
    val tips = links.tipsFor(topic).sortedByDescending { it.kgMes }.take(2)
    val (value, caption) = ClimateScale.headline(s, metric)

    Surface(shape = RoundedCornerShape(24.dp), color = PG.Card, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = PGType.Heading)
                    Text(
                        "Capital: ${s.capital} · Hoy ${ClimateScale.formatTemp(s.temperatureC)}",
                        style = PGType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Cerrar", tint = PG.InkSoft) }
            }
            Spacer(Modifier.height(10.dp))

            // El dato del modo activo.
            Column(Modifier.fillMaxWidth().background(color, RoundedCornerShape(16.dp)).padding(14.dp)) {
                Text(value, style = PGType.Title.copy(color = ink, fontSize = 26.sp))
                Text(caption, style = PGType.Caption.copy(color = ink.copy(alpha = 0.85f)))
            }
            Spacer(Modifier.height(10.dp))
            Text(ClimateScale.meaning(s, metric, kid, nationalCo2), style = PGType.Body.copy(fontSize = 14.sp, lineHeight = 19.sp))
            Spacer(Modifier.height(10.dp))

            // Los otros indicadores, para saltar entre ellos.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapMetric.entries.filter { it != metric }.forEach { m ->
                    MiniMetric(
                        label = m.short,
                        value = when (m) {
                            MapMetric.WARMING -> ClimateScale.formatAnomaly(s.tempAnomalyC)
                            MapMetric.EMISSIONS -> ClimateScale.formatTons(s.co2PerCapitaT)
                            MapMetric.RISK -> s.mainRisk.label
                            MapMetric.AIR_QUALITY -> "ICA ${s.aqi}"
                        },
                        color = ClimateScale.color(s, m) ?: PG.Gray,
                        modifier = Modifier.weight(1f),
                        onClick = { onMetric(m) },
                    )
                }
            }

            // Acciones concretas de la app, con lo que se evita.
            Spacer(Modifier.height(14.dp))
            Text(if (kid) "¿Cómo ayudo?" else "Acciones que ayudan", style = PGType.Subheading)
            Spacer(Modifier.height(6.dp))
            if (tips.isEmpty()) {
                ActionRow(if (kid) "Apaga la luz al salir de un cuarto" else "Apaga aparatos que no uses y desconecta cargadores", null)
            } else tips.forEach { t ->
                val impact = buildString {
                    append("−${formatKg(t.kgMes)} kg CO₂ al mes")
                    if (!kid && t.pesosMes > 0) append(" · ahorras $${t.pesosMes}")
                }
                ActionRow(t.title, impact)
            }

            // En "nuestro estado": la huella de la familia y eventos para actuar juntos.
            if (isHome) {
                links.householdTonsPerPerson?.let { tons ->
                    Spacer(Modifier.height(10.dp))
                    HomeRow(
                        icon = Icons.Rounded.Home,
                        text = "Tu hogar emite ${ClimateScale.formatTons(tons)} de CO₂ por persona al año (luz, gas, agua y transporte).",
                        action = "Ver mi huella",
                        onAction = links.onMyFootprint,
                    )
                }
                links.upcomingEvents.firstOrNull()?.let { e ->
                    Spacer(Modifier.height(8.dp))
                    HomeRow(
                        icon = Icons.Rounded.Event,
                        text = "Únete: ${e.title} · ${eventDate(e)}",
                        action = "Ver eventos",
                        onAction = links.onEvents,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameButton("Aprender", Modifier.weight(1f), icon = Icons.Rounded.School) { links.onLearn(topic) }
                if (links.chatEnabled) {
                    GameButton("Brote", Modifier.weight(1f), style = ButtonStyle.Secondary) {
                        links.onAsk(ClimateScale.question(s, metric))
                    }
                }
            }
            if (links.chatEnabled) {
                Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Brote(size = 26.dp, mood = BroteMood.Idle)
                    Spacer(Modifier.width(6.dp))
                    Text("Pregúntale a Brote: “${ClimateScale.question(s, metric)}”", style = PGType.Caption.copy(fontSize = 11.sp))
                }
            }
        }
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PG.GrayLight)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(color, CircleShape))
            Spacer(Modifier.width(4.dp))
            Text(label, style = PGType.Caption.copy(fontSize = 11.sp))
        }
        Text(value, style = PGType.BodyBold.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ActionRow(title: String, impact: String?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
        Icon(Icons.Rounded.CheckCircle, null, tint = PG.Leaf, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = PGType.BodyBold.copy(fontSize = 14.sp))
            impact?.let { Text(it, style = PGType.Caption.copy(color = PG.LeafDark)) }
        }
    }
}

@Composable
private fun HomeRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, action: String, onAction: (() -> Unit)?) {
    Row(
        Modifier.fillMaxWidth().background(PG.SunLight, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = PG.SunDark, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = PGType.Caption.copy(color = PG.Ink), modifier = Modifier.weight(1f))
        if (onAction != null) {
            Spacer(Modifier.width(8.dp))
            Text(action, style = PGType.Caption.copy(color = PG.LeafDark, fontWeight = FontWeight.ExtraBold), modifier = Modifier.clickable(onClick = onAction))
        }
    }
}

private fun formatKg(kg: Double) = if (kg >= 10 || kg % 1.0 == 0.0) kg.roundToInt().toString() else String.format(es, "%.1f", kg)

private fun eventDate(e: EcoEvent): String {
    val d = runCatching { LocalDate.parse(e.date) }.getOrNull() ?: return e.date
    return "${d.dayOfWeek.getDisplayName(TextStyle.SHORT, es)} ${d.dayOfMonth} ${d.month.getDisplayName(TextStyle.SHORT, es)}"
}

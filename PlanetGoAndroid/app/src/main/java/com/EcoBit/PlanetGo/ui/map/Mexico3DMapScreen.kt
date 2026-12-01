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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Thermostat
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.EcoBit.PlanetGo.data.environment.MexicoStates
import com.EcoBit.PlanetGo.data.environment.Pollutant
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlin.math.roundToInt

/** Mapa 3D de México: regiones, temperatura y calidad del aire por estado. */
@Composable
fun Mexico3DMapScreen(
    onBack: () -> Unit,
    kid: Boolean,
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

        // Globo con el nombre del estado tocado.
        ui.selected?.let { s ->
            val text = when (ui.metric) {
                MapMetric.REGIONS -> s.name
                MapMetric.TEMPERATURE -> "${s.name} · ${HeatScale.formatTemp(s.temperatureC)}"
                MapMetric.AIR_QUALITY -> "${s.name} · ICA ${s.aqi}"
            }
            AnchoredLabel(anchor = { anchors.selected }, gap = 6.dp) {
                Text(
                    text,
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

        if (ui.loading && ui.metric != MapMetric.REGIONS) {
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
                Legend(ui.metric)
            }
            AnimatedVisibility(
                visible = ui.selected != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                // Se guarda el último estado para que la tarjeta no quede vacía mientras se cierra.
                var last by remember { mutableStateOf<StateEnvironmentalData?>(null) }
                ui.selected?.let { last = it }
                last?.let { StateDetailCard(it, ui.metric, kid, onClose = { vm.select(null) }) }
            }
        }
    }
}

/** Coloca [content] centrado horizontalmente justo encima del punto [anchor] (px de pantalla). */
@Composable
private fun BoxScope.AnchoredLabel(
    anchor: () -> Offset?,
    gap: androidx.compose.ui.unit.Dp = 4.dp,
    content: @Composable () -> Unit,
) {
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
                    icon = {
                        Icon(
                            when (m) {
                                MapMetric.REGIONS -> Icons.Rounded.Map
                                MapMetric.TEMPERATURE -> Icons.Rounded.Thermostat
                                MapMetric.AIR_QUALITY -> Icons.Rounded.Air
                            },
                            null, modifier = Modifier.size(16.dp),
                        )
                    },
                ) {
                    Text(
                        when (m) {
                            MapMetric.REGIONS -> "Regiones"
                            MapMetric.TEMPERATURE -> "Temp."
                            MapMetric.AIR_QUALITY -> "Aire"
                        },
                        style = PGType.Caption.copy(fontSize = 13.sp), maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun Legend(metric: MapMetric) {
    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xF2FFFDF8), shadowElevation = 4.dp) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (metric != MapMetric.REGIONS) {
                Text(
                    if (metric == MapMetric.TEMPERATURE) "Temperatura actual" else "Calidad del aire (ICA)",
                    style = PGType.Caption.copy(color = PG.Ink),
                )
            }
            // Dos columnas para que la leyenda no tape el mapa.
            HeatScale.legend(metric).chunked(2).forEach { pair ->
                Row(Modifier.width(300.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
            if (metric != MapMetric.REGIONS) {
                Text("Datos de prueba", style = PGType.Caption.copy(fontSize = 11.sp, color = PG.Muted))
            }
        }
    }
}

@Composable
private fun StateDetailCard(s: StateEnvironmentalData, metric: MapMetric, kid: Boolean, onClose: () -> Unit) {
    val aqiColor = HeatScale.aqiColor(s.aqi)
    val region = MexicoStates.byId(s.id)?.region?.label
    Surface(shape = RoundedCornerShape(24.dp), color = PG.Card, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.name, style = PGType.Heading)
                    Text(
                        "Capital: ${s.capital}" + (region?.let { " · Región $it" } ?: ""),
                        style = PGType.Caption, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Cerrar", tint = PG.InkSoft) }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric("Temperatura", HeatScale.formatTemp(s.temperatureC), HeatScale.temperatureColor(s.temperatureC), metric == MapMetric.TEMPERATURE, Modifier.weight(1f))
                Metric("Sensación", HeatScale.formatTemp(s.feelsLikeC), PG.InkSoft, false, Modifier.weight(1f))
                Metric("Humedad", "${s.humidity}%", PG.WaterDark, false, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric("ICA · ${HeatScale.aqiCategory(s.aqi)}", s.aqi.toString(), aqiColor, metric == MapMetric.AIR_QUALITY, Modifier.weight(1f))
                Metric("Principal", s.mainPollutant.label, PG.AirDark, false, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "PM2.5 ${fmt(s.pm25)} · PM10 ${fmt(s.pm10)} · O₃ ${fmt(s.o3)} ${Pollutant.PM25.unit}",
                style = PGType.Caption,
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().background(aqiColor.copy(alpha = 0.14f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                Text(HeatScale.recommendation(s, kid), style = PGType.Body.copy(fontSize = 14.sp, lineHeight = 19.sp))
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, color: Color, highlighted: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(if (highlighted) color.copy(alpha = 0.16f) else PG.GrayLight, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = PGType.Caption.copy(fontSize = 11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = PGType.Heading.copy(fontSize = 19.sp, color = if (highlighted) color else PG.Ink))
    }
}

private fun fmt(v: Double) = if (v >= 100) v.roundToInt().toString() else "%.1f".format(v)

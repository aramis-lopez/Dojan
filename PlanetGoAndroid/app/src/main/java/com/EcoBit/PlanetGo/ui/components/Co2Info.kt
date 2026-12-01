package com.EcoBit.PlanetGo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.EcoBit.PlanetGo.data.Co2Info
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlin.math.roundToInt

/** Traduce kilos de CO₂ a cosas que se entienden. */
object Co2Words {
    fun km(kg: Double) = (kg / 0.19).roundToInt()
    /** Árboles que necesitarías durante un año para absorber [kgPerMonth] cada mes. */
    fun trees(kgPerMonth: Double) = (kgPerMonth * 12 / 22).roundToInt().coerceAtLeast(1)
    fun garrafones(kg: Double) = (kg * 500 / 20).roundToInt()
    fun fmtInt(n: Int) = String.format("%,d", n)

    /** Frase corta: "como manejar 130 km en auto". */
    fun likeDriving(kg: Double) = "como manejar ${fmtInt(km(kg))} km en auto"
    fun forKids(kg: Double) = "llenaría unos ${fmtInt(garrafones(kg))} garrafones de humo invisible"
}

/** Botón pequeño "¿Qué es el CO₂?" */
@Composable
fun Co2Link(text: String = "¿Qué significa?", color: Color = PG.WaterDark, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Info, null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = PGType.Caption.copy(color = color))
    }
}

/** Explicación completa del CO₂ y de cómo calcula PlanetGo la huella. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Co2Sheet(info: Co2Info, kid: Boolean, kgExample: Double?, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = PG.Background) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Brote(size = 72.dp, mood = BroteMood.Talk)
                Text("¿Qué es el CO₂?", style = PGType.Title, modifier = Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(if (kid) info.kidWhat else info.what, style = PGType.Body)
            if (!kid) {
                Spacer(Modifier.height(10.dp))
                Text(info.footprint, style = PGType.Body.copy(color = PG.InkSoft))
            }
            if (kgExample != null && kgExample > 0) {
                Spacer(Modifier.height(16.dp))
                Text("${Footprint.formatKg(kgExample)} kg de CO₂ equivalen a…", style = PGType.Heading)
                Spacer(Modifier.height(8.dp))
                Equivalence("car", PG.WaterDark, PG.WaterLight, "Manejar ${Co2Words.fmtInt(Co2Words.km(kgExample))} km en un auto de gasolina")
                Equivalence("tree", PG.LeafDark, PG.LeafLight, "Lo que absorben ${Co2Words.fmtInt(Co2Words.trees(kgExample))} árboles en un año, si esto se repite cada mes")
                Equivalence("cloud", PG.AirDark, PG.AirLight, "Gas suficiente para llenar unos ${Co2Words.fmtInt(Co2Words.garrafones(kgExample))} garrafones de 20 litros")
            }
            if (!kid) {
                Spacer(Modifier.height(16.dp))
                Text("Cómo lo calculamos", style = PGType.Heading)
                Spacer(Modifier.height(8.dp))
                info.sources.forEach { s ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(pgIcon(s.icon), PG.InkSoft, Color.White, 36.dp, 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(s.label, style = PGType.BodyBold.copy(fontSize = 14.sp))
                            Text(s.text, style = PGType.Caption)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Si no has subido recibos, usamos tus respuestas del registro para estimar. Con recibos o medidores el cálculo usa tu consumo real.",
                    style = PGType.Caption,
                )
            }
        }
    }
}

@Composable
private fun Equivalence(icon: String, fg: Color, bg: Color, text: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBubble(pgIcon(icon), fg, bg, 38.dp, 20.dp)
        Text(text, style = PGType.Body.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
    }
}

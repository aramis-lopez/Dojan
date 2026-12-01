package com.EcoBit.PlanetGo.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.ConfirmDialog
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.mascot.Brote
import com.EcoBit.PlanetGo.ui.mascot.BroteMood
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType

/** Plan Premium ($143.03/mes). En la demo se activa sin cobro. */
@Composable
fun PremiumScreen(vm: AppViewModel, nav: NavController) {
    val family by vm.family.collectAsStateWithLifecycle()
    val premium = family?.premium == true
    var confirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(PG.SunLight).systemBarsPadding().padding(20.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.Close, "Cerrar", tint = PG.Muted, modifier = Modifier.size(30.dp).clickable { nav.popBackStack() })
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Brote(size = 150.dp, mood = if (premium) BroteMood.Cheer else BroteMood.Happy, crown = true)
            Spacer(Modifier.height(12.dp))
            Text(if (premium) "¡Ya eres Premium!" else "Ahorra más con Premium", style = PGType.Title.copy(fontSize = 30.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            Benefit(Icons.Rounded.AutoAwesome, "Brote analiza tu rutina", "Lee tus recibos y te dice cómo ahorrar cada mes")
            Benefit(Icons.Rounded.Sensors, "Medidores de agua y luz", "Te enviamos 2 sensores para ver tu consumo en vivo")
            Benefit(Icons.Rounded.BarChart, "Tu semana en gráficas", "Detecta días raros y fugas antes de que lleguen al recibo")
            Benefit(Icons.Rounded.ConfirmationNumber, "Descuentos en tiendas cercanas", "Canjea tus estrellas por cupones de comercios aliados")
        }
        if (!premium) {
            Row(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
                Text("$143.03", style = PGType.Title)
                Text(" / al mes", style = PGType.Body.copy(color = PG.InkSoft), modifier = Modifier.padding(bottom = 3.dp))
            }
            GameButton("Quiero Premium", style = ButtonStyle.Premium) { confirm = true }
            Text(
                "Ahora no, gracias",
                style = PGType.BodyBold.copy(color = PG.InkSoft),
                modifier = Modifier.align(Alignment.CenterHorizontally).clickable { nav.popBackStack() }.padding(14.dp),
            )
        } else {
            GameButton("Ver mi semana", style = ButtonStyle.Premium) { nav.navigate("week") { popUpTo("premium") { inclusive = true } } }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (confirm) {
        ConfirmDialog(
            "Activar Premium",
            "Esta es una demostración: activaremos Premium sin ningún cargo para que pruebes todo.",
            confirm = "Activar", style = ButtonStyle.Premium,
            onDismiss = { confirm = false },
            onConfirm = {
                confirm = false
                vm.activatePremium()
                vm.toast("¡Bienvenido a Premium! 👑")
                nav.navigate("week") { popUpTo("premium") { inclusive = true } }
            },
        )
    }
}

@Composable
private fun Benefit(icon: ImageVector, title: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = PG.SunDark)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, style = PGType.Subheading)
            Text(text, style = PGType.Caption)
        }
    }
}

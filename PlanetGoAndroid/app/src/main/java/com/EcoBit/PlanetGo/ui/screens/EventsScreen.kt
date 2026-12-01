package com.EcoBit.PlanetGo.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Coupon
import com.EcoBit.PlanetGo.data.EcoEvent
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.ConfirmDialog
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.Pill
import com.EcoBit.PlanetGo.ui.components.SectionTitle
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val es = Locale.forLanguageTag("es-MX")

private fun eventColors(type: String) = when (type) {
    "acopio" -> PG.WaterDark to PG.WaterLight
    "reforestacion" -> PG.LeafDark to PG.LeafLight
    "taller" -> PG.SoilDark to PG.SoilLight
    else -> PG.AirDark to PG.AirLight
}

private fun eventIcon(type: String) = when (type) {
    "acopio" -> "recycle"; "reforestacion" -> "tree"; "taller" -> "plant"; else -> "trash"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsScreen(vm: AppViewModel, nav: NavController) {
    val events by vm.events.collectAsStateWithLifecycle()
    val family by vm.family.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val f = family ?: return
    val kid = profile?.isKid == true
    val upcoming = events.filter { it.date >= vm.today }
    var open by remember { mutableStateOf<EcoEvent?>(null) }
    var redeem by remember { mutableStateOf<Coupon?>(null) }
    val activeCoupons = f.coupons.filter { it.expiresAt > System.currentTimeMillis() }

    Column(Modifier.fillMaxSize().background(PG.Background).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Text("Eventos", style = PGType.Title.copy(fontSize = 30.sp), modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        PGCard(Modifier.fillMaxWidth().padding(bottom = 14.dp), color = PG.WaterLight, onClick = { nav.navigate("mapa") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(Icons.Rounded.Public, PG.WaterDark, Color.White, 48.dp, 28.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Mapa del clima en México", style = PGType.Subheading)
                    Text(
                        if (kid) "Descubre cómo cambia el clima en cada estado y cómo ayudar"
                        else "Calentamiento, emisiones y riesgos por estado, y qué hacer en casa",
                        style = PGType.Caption,
                    )
                }
            }
        }
        if (upcoming.isEmpty()) Text("Pronto habrá nuevos eventos cerca de ti 🌱", style = PGType.Body.copy(color = PG.InkSoft))
        upcoming.forEach { e ->
            val date = runCatching { LocalDate.parse(e.date) }.getOrNull()
            val (fg, bg) = eventColors(e.type)
            PGCard(Modifier.fillMaxWidth().padding(bottom = 10.dp), onClick = { open = e }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(bg), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(date?.dayOfMonth?.toString()?.padStart(2, '0') ?: "--", style = PGType.Heading.copy(color = fg, fontSize = 20.sp))
                        Text(date?.month?.getDisplayName(TextStyle.SHORT, es)?.uppercase()?.take(3) ?: "", style = PGType.Caption.copy(color = fg, fontSize = 11.sp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.title, style = PGType.Subheading)
                        Text("${date?.dayOfWeek?.getDisplayName(TextStyle.SHORT, es)?.replaceFirstChar { it.uppercase() } ?: ""} · ${e.time} · ${e.place}", style = PGType.Caption)
                    }
                    if (e.id in f.rsvp) Icon(Icons.Rounded.CheckCircle, "Asistiré", tint = PG.Leaf)
                }
            }
        }

        if (!kid) {
            Spacer(Modifier.height(10.dp))
            SectionTitle("Cupones") { Pill("Premium", PG.Ink, PG.Sun, Icons.Rounded.WorkspacePremium) }
            Text(
                if (f.premium) "Incluidos en tu plan: activa cualquiera, uno de cada tipo a la vez" else "Incluidos con Premium: descuentos en comercios aliados",
                style = PGType.Caption, modifier = Modifier.padding(bottom = 10.dp),
            )
            vm.content.coupons.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { c ->
                                                PGCard(Modifier.weight(1f), color = PG.SunLight, onClick = {
                            when {
                                !f.premium -> nav.navigate("premium")
                                else -> redeem = c
                            }
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(pgIcon(c.icon), null, tint = PG.SunDark, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(c.title, style = PGType.Subheading, modifier = Modifier.weight(1f))
                                if (!f.premium) Icon(Icons.Rounded.Lock, null, tint = PG.SunDark, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.height(10.dp))
                            Pill(if (f.premium) "Incluido" else "Premium", PG.SunDark, Color.White, Icons.Rounded.Star)
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (activeCoupons.isNotEmpty()) {
                SectionTitle("Mis cupones")
                activeCoupons.forEach { r ->
                    val c = vm.content.coupons.firstOrNull { it.id == r.couponId } ?: return@forEach
                    PGCard(Modifier.fillMaxWidth().padding(bottom = 8.dp), onClick = { vm.openedCoupon = r; nav.navigate("coupon") }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.QrCode2, null, tint = PG.Ink)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.longTitle, style = PGType.BodyBold)
                                Text(c.partner, style = PGType.Caption)
                            }
                            Text("Ver QR", style = PGType.Caption.copy(color = PG.LeafDark))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    open?.let { e ->
        val ctx = LocalContext.current
        val (fg, bg) = eventColors(e.type)
        val date = runCatching { LocalDate.parse(e.date) }.getOrNull()
        ModalBottomSheet(onDismissRequest = { open = null }, containerColor = PG.Background) {
            Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
                IconBubble(pgIcon(eventIcon(e.type)), fg, bg, 56.dp, 30.dp)
                Spacer(Modifier.height(10.dp))
                Text(e.title, style = PGType.Title)
                Text(
                    "${date?.dayOfWeek?.getDisplayName(TextStyle.FULL, es)?.replaceFirstChar { it.uppercase() }} ${date?.dayOfMonth} de ${date?.month?.getDisplayName(TextStyle.FULL, es)} · ${e.time}",
                    style = PGType.BodyBold.copy(color = fg),
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Place, null, tint = PG.InkSoft, modifier = Modifier.size(18.dp))
                    Text(" ${e.place}", style = PGType.Body.copy(color = PG.InkSoft))
                }
                Spacer(Modifier.height(12.dp))
                Text(e.description, style = PGType.Body)
                Spacer(Modifier.height(20.dp))
                val going = e.id in f.rsvp
                GameButton(if (going) "Ya no podré ir" else "¡Asistiré!", style = if (going) ButtonStyle.Secondary else ButtonStyle.Primary) {
                    vm.toggleRsvp(e.id)
                    if (!going) vm.toast("¡Te esperamos! 🎉")
                    open = null
                }
                Spacer(Modifier.height(10.dp))
                GameButton("Cómo llegar", style = ButtonStyle.Secondary, icon = Icons.Rounded.Place) {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(e.place)))) }
                        .onFailure { vm.toast("No encontré una app de mapas") }
                }
            }
        }
    }

    redeem?.let { c ->
        ConfirmDialog(
            "Canjear ${c.longTitle}", "Está incluido en tu plan Premium. Muestra el código QR en ${c.partner.lowercase()} antes de que venza.",
            confirm = "Activar cupón", style = ButtonStyle.Premium,
            onDismiss = { redeem = null },
            onConfirm = {
                redeem = null
                if (vm.redeemCoupon(c) != null) nav.navigate("coupon")
            },
        )
    }
}


package com.EcoBit.PlanetGo.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.data.Explain
import com.EcoBit.PlanetGo.ui.components.Co2Link
import com.EcoBit.PlanetGo.ui.components.Co2Sheet
import com.EcoBit.PlanetGo.ui.components.Co2Words
import com.EcoBit.PlanetGo.data.Receipt
import com.EcoBit.PlanetGo.ui.components.ButtonStyle
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.IconBubble
import com.EcoBit.PlanetGo.ui.components.PGCard
import com.EcoBit.PlanetGo.ui.components.PGTextField
import com.EcoBit.PlanetGo.ui.components.Pill
import com.EcoBit.PlanetGo.ui.components.TopBar
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

private val es = Locale.forLanguageTag("es-MX")
fun monthName(m: YearMonth): String = m.month.getDisplayName(TextStyle.FULL, es)

private fun categoryColors(key: String) = when (key) {
    Receipt.LUZ -> PG.SunDark to PG.SunLight
    Receipt.AGUA -> PG.WaterDark to PG.WaterLight
    Receipt.TRANSPORTE -> PG.WaterDark to PG.WaterLight
    Receipt.GAS -> PG.Coral to PG.CoralLight
    else -> PG.SoilDark to PG.SoilLight
}

/** Nivel de consumo (clasificación disponible también en la cuenta gratuita). */
fun consumptionLevel(r: Receipt): Pair<String, Color> {
    val kg = r.kg
    val (low, high) = when (r.type) {
        Receipt.LUZ -> 45.0 to 110.0
        Receipt.AGUA -> 4.0 to 10.0
        Receipt.GAS -> 30.0 to 70.0
        else -> 40.0 to 120.0
    }
    return when {
        kg < low -> "Bajo" to PG.LeafDark
        kg < high -> "Medio" to PG.SunDark
        else -> "Alto" to PG.Coral
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsumptionScreen(vm: AppViewModel, nav: NavController) {
    val family by vm.family.collectAsStateWithLifecycle()
    val receipts by vm.receipts.collectAsStateWithLifecycle()
    val f = family ?: return
    var adding by remember { mutableStateOf(false) }
    var co2Info by remember { mutableStateOf(false) }
    val now = YearMonth.now()
    val fp = Footprint.forMonth(now, receipts, f.quiz, vm.content.factors)
    val prevReal = Footprint.forMonth(now.minusMonths(1), receipts, f.quiz, vm.content.factors, estimateMissing = false)
    val change = if (prevReal.parts.isNotEmpty() && fp.hasReal) {
        val keys = prevReal.parts.map { it.key }.toSet()
        val cur = fp.parts.filter { it.key in keys && !it.estimated }.sumOf { it.kg }
        val prev = prevReal.total
        if (prev > 0 && cur > 0) ((cur - prev) / prev * 100).roundToInt() else null
    } else null
    val realCount = fp.parts.count { !it.estimated }
    val top = fp.parts.maxByOrNull { it.kg }

    Column(Modifier.fillMaxSize().background(PG.Background).systemBarsPadding()) {
        TopBar(onBack = { nav.popBackStack() }, title = "Tu casa este mes")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            // 1. El número principal, en palabras
            PGCard(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Text("En ${monthName(now)}, tu casa genera unos", style = PGType.Body.copy(color = PG.InkSoft))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(Footprint.formatKg(fp.total), style = PGType.Display.copy(fontSize = 48.sp))
                    Text(" kg de CO₂", style = PGType.Heading.copy(color = PG.InkSoft), modifier = Modifier.padding(bottom = 8.dp))
                }
                Text(
                    "Es como manejar ${Co2Words.fmtInt(Co2Words.km(fp.total))} km en auto. Para absorberlo se necesitarían ${Co2Words.fmtInt(Co2Words.trees(fp.total))} árboles creciendo todo un año.",
                    style = PGType.Body.copy(fontSize = 15.sp),
                )
                Spacer(Modifier.height(8.dp))
                Co2Link("¿Qué es el CO₂ y cómo lo calculan?") { co2Info = true }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (realCount > 0) PG.LeafLight else PG.GrayLight).padding(10.dp)) {
                    Text(
                        when {
                            realCount == 0 -> "Por ahora es una estimación con tus respuestas del registro. Sube tus recibos para usar tu consumo real."
                            realCount < fp.parts.size -> "Usa tus recibos en $realCount de ${fp.parts.size} categorías; el resto lo estimamos con tus respuestas."
                            else -> "Calculado con tus recibos reales."
                        },
                        style = PGType.Caption.copy(color = if (realCount > 0) PG.LeafDark else PG.InkSoft),
                    )
                }
            }

            // 2. Comparación con el mes anterior
            Spacer(Modifier.height(12.dp))
            val prevName = monthName(now.minusMonths(1))
            val compare = when {
                change == null && prevReal.parts.isEmpty() -> "Todavía no hay recibos de $prevName para comparar. Cuando subas recibos de dos meses te diremos si vas mejorando."
                change == null -> "Sube los recibos de este mes para compararlos con $prevName."
                change <= -3 -> "¡Bajaste ${-change}% respecto a $prevName! Lo que estás haciendo funciona."
                change < 3 -> "Estás igual que en $prevName. Un hábito nuevo de tus lecciones puede hacer la diferencia."
                else -> "Subiste $change% respecto a $prevName. Suele pasar por calor, visitas o un aparato nuevo; revisa abajo qué pesa más."
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if ((change ?: 0) <= 0) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp, null,
                    tint = if (change == null) PG.Muted else if (change <= 0) PG.LeafDark else PG.SunDark)
                Spacer(Modifier.width(10.dp))
                Text(compare, style = PGType.Body.copy(fontSize = 14.sp))
            }

            // 3. De dónde viene, con explicación de cada número
            Spacer(Modifier.height(18.dp))
            Text("¿De dónde viene?", style = PGType.Heading)
            Spacer(Modifier.height(8.dp))
            fp.parts.sortedByDescending { it.kg }.forEach { part ->
                val (fg, bg) = categoryColors(part.key)
                val pct = if (fp.total > 0) (part.kg / fp.total * 100).roundToInt() else 0
                Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBubble(pgIcon(part.icon), fg, bg, 36.dp, 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(part.label, style = PGType.BodyBold, modifier = Modifier.weight(1f))
                        Text("${Footprint.formatKg(part.kg)} kg · $pct%", style = PGType.BodyBold.copy(color = fg))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(PG.Line)) {
                        Box(Modifier.fillMaxWidth(pct / 100f).height(8.dp).clip(RoundedCornerShape(50)).background(fg))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(Explain.partWhy(part, f.quiz, receipts, now.toString(), vm.content.factors), style = PGType.Caption)
                }
            }

            // 4. Qué hacer primero
            if (top != null) {
                val tip = vm.content.tips.firstOrNull { it.trigger == Explain.triggerFor(top.key) }
                val topicTitle = vm.content.topic(Explain.topicFor(top.key)).title
                Spacer(Modifier.height(10.dp))
                PGCard(Modifier.fillMaxWidth(), color = PG.SunLight) {
                    Text("Por dónde empezar", style = PGType.Caption.copy(color = PG.SunDark))
                    Spacer(Modifier.height(4.dp))
                    Text("${top.label} es lo que más pesa en tu casa (${(top.kg / fp.total * 100).roundToInt()}%).", style = PGType.Subheading)
                    if (tip != null) {
                        Spacer(Modifier.height(6.dp))
                        Text("Prueba: ${tip.title}. ${tip.detail}", style = PGType.Body.copy(fontSize = 14.sp))
                        Spacer(Modifier.height(4.dp))
                        Text(impactSentence(false, tip.pesosMes, tip.kgMes), style = PGType.Caption.copy(color = PG.Ink))
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("En Inicio, el tema «$topicTitle» te enseña cómo bajarlo.", style = PGType.Caption)
                }
            }

            if (f.premium) {
                Spacer(Modifier.height(12.dp))
                PGCard(Modifier.fillMaxWidth(), color = PG.AirLight, onClick = { nav.navigate("week") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = PG.AirDark)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Tu semana con medidores", style = PGType.Subheading)
                            Text("Agua y luz de cada día, días raros y un plan de ahorro de Brote", style = PGType.Caption)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = PG.AirDark)
                    }
                }
            }

            // 5. Recibos con el significado de su nivel
            if (receipts.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text("Tus recibos", style = PGType.Heading)
                Spacer(Modifier.height(8.dp))
                receipts.take(12).forEach { r ->
                    val (fg, bg) = categoryColors(r.type)
                    val (level, levelColor) = consumptionLevel(r)
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(Color.White).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(pgIcon(Receipt.icon(r.type)), fg, bg, 38.dp, 20.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${Receipt.label(r.type)} · ${monthName(YearMonth.parse(r.month))}${if (r.bimonthly) " (bimestral)" else ""}", style = PGType.BodyBold.copy(fontSize = 14.sp))
                            Text("Pagaste ${Footprint.formatPesos(r.amount)} → ${Footprint.formatKg(r.kg)} kg de CO₂ al mes", style = PGType.Caption)
                            Text("Consumo $level: ${Explain.levelMeaning(level).replaceFirstChar { it.lowercase() }}", style = PGType.Caption.copy(color = levelColor))
                        }
                        Icon(Icons.Rounded.DeleteOutline, "Borrar", tint = PG.Muted, modifier = Modifier.padding(start = 8.dp).clickable { vm.deleteReceipt(r) })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Column(Modifier.padding(20.dp)) {
            GameButton("Subir mi recibo") { adding = true }
            if (!f.premium) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clickable { nav.navigate("premium") },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = PG.SunDark, modifier = Modifier.size(16.dp))
                    Text("  Premium: medidores, lectura de recibos y plan de ahorro", style = PGType.Caption.copy(color = PG.SunDark))
                }
            }
        }
    }

    if (adding) {
        ModalBottomSheet(onDismissRequest = { adding = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = PG.Background) {
            AddReceiptSheet(vm, f.premium, onPremium = { adding = false; nav.navigate("premium") }) { adding = false }
        }
    }
    if (co2Info) Co2Sheet(vm.content.co2, false, fp.total, onDismiss = { co2Info = false })
}

@Composable
private fun AddReceiptSheet(vm: AppViewModel, premium: Boolean, onPremium: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(Receipt.LUZ) }
    var amount by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var bimonthly by remember { mutableStateOf(true) }
    var prevMonth by remember { mutableStateOf(false) }
    var reading by remember { mutableStateOf(false) }
    var fromAi by remember { mutableStateOf(false) }

    fun applyAi(bmp: Bitmap) {
        reading = true
        scope.launch {
            val r = vm.readReceiptWithAi(bmp)
            reading = false
            if (r == null) { vm.toast("No pude leer el recibo. Escríbelo a mano 🙂"); return@launch }
            type = r.type.takeIf { it in Receipt.types } ?: Receipt.LUZ
            amount = if (r.amount > 0) r.amount.roundToInt().toString() else amount
            quantity = if (r.quantity > 0) r.quantity.roundToInt().toString() else quantity
            bimonthly = r.bimonthly
            r.month?.let { prevMonth = it == YearMonth.now().minusMonths(1).toString() }
            fromAi = true
            vm.toast("¡Listo! Revisa que los datos estén bien")
        }
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { it?.let(::applyAi) }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { runCatching { ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, it)) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE } }.onSuccess(::applyAi) }
    }

    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding().imePadding().padding(bottom = 16.dp)) {
        Text("Nuevo recibo", style = PGType.Title.copy(fontSize = 22.sp))
        Spacer(Modifier.height(12.dp))
        // Lectura con IA (Premium)
        PGCard(Modifier.fillMaxWidth(), color = if (premium) PG.AirLight else Color.White, onClick = if (premium) null else onPremium) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (premium) Icons.Rounded.AutoAwesome else Icons.Rounded.Lock, null, tint = if (premium) PG.AirDark else PG.SunDark)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Brote lee tu recibo", style = PGType.Subheading)
                    Text(if (premium) "Toma una foto y llenamos todo por ti" else "Disponible con Premium", style = PGType.Caption)
                }
                if (reading) CircularProgressIndicator(Modifier.size(24.dp), color = PG.AirDark, strokeWidth = 3.dp)
            }
            if (premium && !reading) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Tomar foto", PG.AirDark, Color.White, Icons.Rounded.PhotoCamera, Modifier.clickable { camera.launch(null) })
                    Pill("Elegir foto", PG.AirDark, Color.White, null, Modifier.clickable { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("¿De qué es?", style = PGType.Caption)
        Row(Modifier.padding(top = 6.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Receipt.types.forEach { t ->
                val sel = t == type
                val (fg, bg) = categoryColors(t)
                Row(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) bg else Color.White).clickable { type = t; bimonthly = t == Receipt.LUZ || t == Receipt.AGUA }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(pgIcon(Receipt.icon(t)), null, tint = if (sel) fg else PG.InkSoft, modifier = Modifier.size(18.dp))
                    Text(" ${Receipt.label(t)}", style = PGType.BodyBold.copy(color = if (sel) fg else PG.InkSoft, fontSize = 14.sp))
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PGTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' } }, if (type == Receipt.TRANSPORTE) "¿Cuánto gastaste en gasolina? ($)" else "Total a pagar ($)", keyboard = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        PGTextField(quantity, { quantity = it.filter { c -> c.isDigit() || c == '.' } }, "Consumo en ${Receipt.unit(type)} (opcional)", keyboard = KeyboardType.Decimal)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Es bimestral", style = PGType.Body, modifier = Modifier.weight(1f))
            Switch(bimonthly, { bimonthly = it }, colors = SwitchDefaults.colors(checkedTrackColor = PG.Leaf))
        }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to monthName(YearMonth.now()), true to monthName(YearMonth.now().minusMonths(1))).forEach { (prev, label) ->
                val sel = prevMonth == prev
                Text(
                    label.replaceFirstChar { it.uppercase() },
                    style = PGType.BodyBold.copy(color = if (sel) PG.LeafDark else PG.InkSoft, fontSize = 14.sp),
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(if (sel) PG.LeafLight else Color.White).clickable { prevMonth = prev }.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        GameButton("Guardar", enabled = (amount.toDoubleOrNull() ?: 0.0) > 0 || (quantity.toDoubleOrNull() ?: 0.0) > 0) {
            val r = Receipt(
                type = type,
                month = (if (prevMonth) YearMonth.now().minusMonths(1) else YearMonth.now()).toString(),
                amount = amount.toDoubleOrNull() ?: 0.0,
                quantity = quantity.toDoubleOrNull() ?: 0.0,
                bimonthly = bimonthly,
                fromAi = fromAi,
            )
            vm.addReceipt(r)
            val kg = Footprint.receiptKg(r, vm.content.factors)
            vm.toast("Guardado: ${Footprint.formatKg(kg)} kg de CO₂ al mes")
            onDone()
        }
        Spacer(Modifier.height(8.dp))
        GameButton("Cancelar", style = ButtonStyle.Secondary, onClick = onDone)
    }
}

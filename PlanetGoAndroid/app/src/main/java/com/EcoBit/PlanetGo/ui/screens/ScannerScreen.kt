package com.EcoBit.PlanetGo.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.EcoBit.PlanetGo.AppViewModel
import com.EcoBit.PlanetGo.ScanResult
import com.EcoBit.PlanetGo.ui.components.GameButton
import com.EcoBit.PlanetGo.ui.components.pgIcon
import com.EcoBit.PlanetGo.ui.theme.PG
import com.EcoBit.PlanetGo.ui.theme.PGType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(vm: AppViewModel, nav: NavController) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { hasPermission = it }
    LaunchedEffect(Unit) { if (!hasPermission) permission.launch(Manifest.permission.CAMERA) }

    var busy by remember { mutableStateOf(false) }
    val prefs = remember { context.getSharedPreferences("planetgo", android.content.Context.MODE_PRIVATE) }
    var showHelp by remember { mutableStateOf(!prefs.getBoolean("scanHelpSeen", false)) }
    var liveGuess by remember { mutableStateOf<String?>(null) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val controller = remember { LifecycleCameraController(context) }

    DisposableEffect(hasPermission) {
        if (hasPermission) {
            controller.bindToLifecycle(lifecycle)
            previewView.controller = controller
        }
        onDispose { controller.unbind() }
    }

    fun analyze(bitmap: Bitmap) {
        if (busy) return
        busy = true
        scope.launch {
            val preds = vm.classify(bitmap)
            busy = false
            if (preds.isEmpty()) { vm.toast("No pude ver bien. Intenta con más luz."); return@launch }
            vm.lastScan = ScanResult(preds, bitmap)
            nav.navigate("scanresult")
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) runCatching {
            val src = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(src) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
        }.onSuccess { analyze(it) }.onFailure { vm.toast("No pude abrir esa foto") }
    }

    // Vista previa en vivo: cada segundo, una pista de lo que ve el modelo
    LaunchedEffect(hasPermission) {
        while (hasPermission) {
            delay(1200)
            if (!busy) previewView.bitmap?.let { bmp ->
                val top = vm.classify(bmp).firstOrNull()
                liveGuess = top?.takeIf { it.confidence > 0.7f }?.let { vm.content.waste(it.label)?.name }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(PG.ScannerBg)) {
        if (hasPermission) {
            AndroidView({ previewView }, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(PG.ScannerBg.copy(alpha = 0.25f)))
        }
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.Close, "Cerrar", tint = Color.White, modifier = Modifier.size(32.dp).clickable { nav.popBackStack() })
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Rounded.HelpOutline, "Cómo usar el escáner", tint = Color.White, modifier = Modifier.size(30.dp).clickable { showHelp = true })
            }
            Spacer(Modifier.height(40.dp))
            ScanFrame(Modifier.fillMaxWidth(0.8f).aspectRatio(1f)) {
                if (!hasPermission) Icon(pgIcon("bottle"), null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(110.dp))
                if (busy) CircularProgressIndicator(color = PG.Leaf)
            }
            Spacer(Modifier.height(24.dp))
            Text("Apunta al residuo", style = PGType.Heading.copy(color = Color.White))
            Text("Un solo objeto dentro del recuadro, con buena luz", style = PGType.Caption.copy(color = Color.White.copy(alpha = 0.75f)), modifier = Modifier.padding(top = 4.dp))
            AnimatedVisibility(liveGuess != null, enter = fadeIn(), exit = fadeOut()) {
                Text("Parece: ${liveGuess.orEmpty()}", style = PGType.BodyBold.copy(color = PG.LeafLight), modifier = Modifier.padding(top = 6.dp))
            }
            if (!hasPermission) {
                Spacer(Modifier.height(12.dp))
                Text("Necesito la cámara para ver tu residuo. También puedes elegir una foto.", style = PGType.Body.copy(color = Color.White.copy(alpha = 0.8f)), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                GameButton("Permitir cámara") { permission.launch(Manifest.permission.CAMERA) }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f))
                        .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.PhotoLibrary, "Elegir foto", tint = Color.White) }
                Box(
                    Modifier.size(84.dp).clip(CircleShape).border(5.dp, PG.Leaf, CircleShape).padding(8.dp).clip(CircleShape).background(Color.White)
                        .clickable(enabled = hasPermission && !busy) { previewView.bitmap?.let(::analyze) },
                )
                Spacer(Modifier.width(52.dp))
            }
        }
    }
    if (showHelp) ScanHelpSheet(vm) { showHelp = false; prefs.edit().putBoolean("scanHelpSeen", true).apply() }
}

@Composable
private fun ScanFrame(modifier: Modifier, content: @Composable () -> Unit) {
    val t = rememberInfiniteTransition(label = "frame")
    val pulse by t.animateFloat(0.96f, 1.02f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "p")
    val scan by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "s")
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width * pulse; val h = size.height * pulse
            val l = (size.width - w) / 2; val tp = (size.height - h) / 2
            val len = w * 0.18f; val sw = 10f
            val c = PG.Leaf
            fun corner(x: Float, y: Float, dx: Float, dy: Float) {
                drawLine(c, Offset(x, y), Offset(x + dx * len, y), sw, StrokeCap.Round)
                drawLine(c, Offset(x, y), Offset(x, y + dy * len), sw, StrokeCap.Round)
            }
            corner(l, tp, 1f, 1f); corner(l + w, tp, -1f, 1f); corner(l, tp + h, 1f, -1f); corner(l + w, tp + h, -1f, -1f)
            val y = tp + h * (0.1f + scan * 0.8f)
            drawLine(c.copy(alpha = 0.6f), Offset(l + 24f, y), Offset(l + w - 24f, y), 4f, StrokeCap.Round)
            drawRoundRect(Color.Transparent, style = Stroke(1f))
        }
        content()
    }
}

/** Guía del escáner: cómo tomar la foto, qué reconoce y qué pasa con la imagen. */
@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun ScanHelpSheet(vm: AppViewModel, onDismiss: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onDismiss, containerColor = PG.Background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.EcoBit.PlanetGo.ui.mascot.Brote(size = 70.dp, mood = com.EcoBit.PlanetGo.ui.mascot.BroteMood.Talk)
                Text("Cómo usar el escáner", style = PGType.Title.copy(fontSize = 22.sp), modifier = Modifier.padding(start = 8.dp))
            }
            Spacer(Modifier.height(10.dp))
            listOf(
                "1" to "Pon un solo residuo a la vez, de preferencia sobre un fondo liso.",
                "2" to "Acércate para que llene el recuadro verde y que tenga buena luz.",
                "3" to "Toca el botón blanco, o elige una foto de tu galería con el botón de la izquierda.",
                "4" to "Te digo en qué bote va, por qué, cuántos puntos ganas y cómo darle una segunda vida.",
            ).forEach { (n, t) ->
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.size(26.dp).clip(CircleShape).background(PG.Leaf), contentAlignment = Alignment.Center) {
                        Text(n, style = PGType.BodyBold.copy(color = Color.White, fontSize = 14.sp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(t, style = PGType.Body.copy(fontSize = 15.sp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Reconoce 10 tipos de residuos:", style = PGType.BodyBold)
            Spacer(Modifier.height(6.dp))
            Text(vm.content.waste.joinToString(" · ") { it.name }, style = PGType.Caption)
            Spacer(Modifier.height(12.dp))
            Text("Si no está seguro, te muestra las opciones más probables para que elijas. La foto se analiza dentro de tu teléfono: no se sube a internet.", style = PGType.Caption)
            Spacer(Modifier.height(16.dp))
            GameButton("¡Entendido!", onClick = onDismiss)
        }
    }
}

package com.EcoBit.PlanetGo.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/** Estados de ánimo de Brote. Ninguno es triste: Brote siempre anima. */
enum class BroteMood { Idle, Happy, Wave, Talk, Think, Cheer }

/** Trazos de la ilustración original (viewBox 200x200), separados por partes para animarlas. */
private object BrotePaths {
    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()

    val trunk = p("M87.5 120.833C90 140.833 89.1667 158.333 82.5 172.5C80.8333 176.389 82.5 178.611 87.5 179.167H112.5C117.5 178.611 118.889 176.389 116.667 172.5C110 158.333 110 140 112.5 120.833H87.5Z")
    val trunkLight = p("M94.1667 135.833H100.833C100 150 100 162.5 103.333 173.333H92.5C95.8333 160.833 95.8333 148.333 94.1667 135.833Z")
    val trunkLine = p("M107.5 154.167C105.278 157.5 105 161.389 106.667 165.833")

    val armL = p("M46.6665 110.833C33.3332 113.056 25.8332 106.111 24.1665 90")
    val leafL = p("M24.1667 94.1666C10.8334 90 10 73.3333 15 61.6666C27.5 65.8333 37.5 81.6666 24.1667 94.1666Z")
    val veinL = p("M24.1667 90C21.3889 83.3333 19.1667 77.5 17.5 72.5")
    val armR = p("M152.5 110.833C166.944 113.055 175 105.555 176.667 88.3333")
    val leafR = p("M175.833 93.3333C163.333 81.6666 172.5 66.6666 185.833 61.6666C190.833 74.1666 189.166 88.3333 175.833 93.3333Z")
    val veinR = p("M176.667 89.1667C178.889 83.0556 181.111 77.5 183.333 72.5")

    val canopyBack = p("M58.3333 36.6667C65 20.8334 85 15.8334 100 23.3334C115.833 15 136.667 21.6667 143.333 36.6667C161.667 40 172.5 57.5 168.333 74.1667C178.333 89.1667 170 110.833 157.5 118.333C153.333 135.833 133.333 145 116.667 140C105.833 150 85 149.167 73.3333 139.167C55 144.167 35.8333 131.667 35 115C21.6666 104.167 22.5 85 30.8333 73.3334C25.8333 55.8334 39.1666 39.1667 58.3333 36.6667Z")
    val canopyFront = p("M58.3334 36.6667C65 20.8334 85 15.8334 100 23.3334C115.833 15 136.667 21.6667 143.333 36.6667C161.667 40 172.5 57.5 168.333 74.1667C172.5 85 165 102.5 154.167 105.833C150 122.5 132.5 130 117.5 125.833C105 136.667 88.3334 135 76.6667 126.667C59.1667 131.667 42.5 120 41.6667 105.833C29.1667 96.6667 28.3334 83.3334 35 71.6667C30 56.6667 42.5 40.8334 58.3334 36.6667Z")
    val shine1 = p("M50.8335 56.6667C52.5002 45 65.0002 38.3334 76.6668 40C81.6668 40.8334 80.8335 45 75.8335 46.6667C66.6668 49.1667 60.8335 52.5 57.5002 59.1667C54.1668 64.1667 49.1668 62.5 50.8335 56.6667Z")
    val shine2 = p("M84.9997 36.6667C88.3331 33.3334 94.1664 33.3334 95.8331 36.6667C97.4997 40.0001 93.3331 42.5001 89.1664 41.6667C85.8331 41.6667 83.3331 39.1667 84.9997 36.6667Z")

    val eyeL = p("M74.167 100.833C82.4513 100.833 89.167 92.2521 89.167 81.6667C89.167 71.0812 82.4513 62.5 74.167 62.5C65.8827 62.5 59.167 71.0812 59.167 81.6667C59.167 92.2521 65.8827 100.833 74.167 100.833Z")
    val pupilL = p("M76.6668 95.8333C81.2692 95.8333 85.0002 90.61 85.0002 84.1667C85.0002 77.7233 81.2692 72.5 76.6668 72.5C72.0645 72.5 68.3335 77.7233 68.3335 84.1667C68.3335 90.61 72.0645 95.8333 76.6668 95.8333Z")
    val glintL1 = p("M73.7503 83.3333C75.5913 83.3333 77.0837 81.4679 77.0837 79.1667C77.0837 76.8655 75.5913 75 73.7503 75C71.9094 75 70.417 76.8655 70.417 79.1667C70.417 81.4679 71.9094 83.3333 73.7503 83.3333Z")
    val glintL2 = p("M80.0002 90.8333C80.9206 90.8333 81.6668 90.0871 81.6668 89.1667C81.6668 88.2462 80.9206 87.5 80.0002 87.5C79.0797 87.5 78.3335 88.2462 78.3335 89.1667C78.3335 90.0871 79.0797 90.8333 80.0002 90.8333Z")
    val eyeR = p("M125.833 100.833C134.118 100.833 140.833 92.2521 140.833 81.6667C140.833 71.0812 134.118 62.5 125.833 62.5C117.549 62.5 110.833 71.0812 110.833 81.6667C110.833 92.2521 117.549 100.833 125.833 100.833Z")
    val pupilR = p("M123.333 95.8333C127.936 95.8333 131.667 90.61 131.667 84.1667C131.667 77.7233 127.936 72.5 123.333 72.5C118.731 72.5 115 77.7233 115 84.1667C115 90.61 118.731 95.8333 123.333 95.8333Z")
    val glintR1 = p("M120.417 83.3333C122.258 83.3333 123.75 81.4679 123.75 79.1667C123.75 76.8655 122.258 75 120.417 75C118.576 75 117.083 76.8655 117.083 79.1667C117.083 81.4679 118.576 83.3333 120.417 83.3333Z")
    val glintR2 = p("M126.667 90.8333C127.587 90.8333 128.333 90.0871 128.333 89.1667C128.333 88.2462 127.587 87.5 126.667 87.5C125.746 87.5 125 88.2462 125 89.1667C125 90.0871 125.746 90.8333 126.667 90.8333Z")

    val cheekL = p("M56.6668 106.667C61.2692 106.667 65.0002 104.428 65.0002 101.667C65.0002 98.9052 61.2692 96.6666 56.6668 96.6666C52.0645 96.6666 48.3335 98.9052 48.3335 101.667C48.3335 104.428 52.0645 106.667 56.6668 106.667Z")
    val cheekR = p("M143.333 106.667C147.936 106.667 151.667 104.428 151.667 101.667C151.667 98.9052 147.936 96.6666 143.333 96.6666C138.731 96.6666 135 98.9052 135 101.667C135 104.428 138.731 106.667 143.333 106.667Z")
    val mouth = p("M85 105.833C95 110.278 105 110.278 115 105.833C113.333 125.833 87.5 125.833 85 105.833Z")
    val tongue = p("M91.667 116.667C97.2225 112.778 102.778 112.778 108.334 116.667C102.778 121.111 97.2225 121.111 91.667 116.667Z")

    val crown = p("M78 30 L84 6 L94 20 L100 2 L106 20 L116 6 L122 30 Z")
}

private val TrunkFill = Color(0xFFA86D33)
private val TrunkStroke = Color(0xFF885326)
private val TrunkLight = Color(0xFFC78A48)
private val LeafDark = Color(0xFF23964F)
private val LeafMid = Color(0xFF34C26B)
private val LeafShine = Color(0xFF70DD91)
private val EyeLine = Color(0xFF18783F)
private val Pupil = Color(0xFF244C36)
private val Cheek = Color(0xFF91E5A2)
private val Tongue = Color(0xFFF38C94)
private val CrownFill = Color(0xFFFFC23D)
private val CrownStroke = Color(0xFFDFA21D)

/**
 * Brote animado. Respira, parpadea, mueve sus ramitas y reacciona según [mood].
 * @param lookX/lookY hacia dónde mira (-1..1).
 */
@Composable
fun Brote(
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    mood: BroteMood = BroteMood.Idle,
    crown: Boolean = false,
    lookX: Float = 0f,
    lookY: Float = 0f,
    /** Apertura de la boca (0 cerrada … 1 abierta) para sincronizarla con la voz; null = según el ánimo. */
    mouth: Float? = null,
) {
    val paths = remember { BrotePaths }
    val t = rememberInfiniteTransition(label = "brote")

    val breath by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "breath")
    val fast by t.animateFloat(0f, 1f, infiniteRepeatable(tween(560, easing = LinearEasing)), label = "fast")
    val talk by t.animateFloat(0.45f, 1.15f, infiniteRepeatable(tween(170, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "talk")

    // Parpadeo aleatorio
    val blink = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(Random.nextLong(2200, 4200))
            blink.animateTo(0.08f, tween(70))
            blink.animateTo(1f, tween(110))
            if (Random.nextInt(5) == 0) { // doble parpadeo ocasional
                delay(120); blink.animateTo(0.08f, tween(70)); blink.animateTo(1f, tween(110))
            }
        }
    }

    val lx by animateFloatAsState(if (mood == BroteMood.Think) -0.7f else lookX, tween(400), label = "lx")
    val ly by animateFloatAsState(if (mood == BroteMood.Think) -0.8f else lookY, tween(400), label = "ly")
    val tilt by animateFloatAsState(if (mood == BroteMood.Think) -5f else 0f, tween(500), label = "tilt")

    Canvas(modifier.size(size)) {
        // Margen interno: la ilustración mide 200 unidades, pero con saltos, corona y ramitas abiertas
        // necesita ~240; así nunca se recorta dentro de su cuadro.
        val s = this.size.minDimension / 240f
        val wave = sin(breath * 2 * PI).toFloat()
        val fastWave = sin(fast * 2 * PI).toFloat()

        val jump = when (mood) {
            BroteMood.Happy, BroteMood.Cheer -> -abs(sin(fast * PI).toFloat()) * 22f
            else -> 0f
        }
        // Aplastamiento al tocar el piso
        val squash = when (mood) {
            BroteMood.Happy, BroteMood.Cheer -> { val k = 1f - abs(sin(fast * PI).toFloat()); 1f + k * 0.07f }
            else -> 1f + wave * 0.012f
        }
        val bob = wave * 2.4f

        // Ángulos negativos (izq.) y positivos (der.) abren las ramitas hacia afuera para que siempre se vean.
        val armLAngle = when (mood) {
            BroteMood.Happy -> -12f - abs(fastWave) * 18f
            BroteMood.Cheer -> -4f - fastWave * 16f
            BroteMood.Talk -> -4f + wave * 6f
            else -> wave * 5f
        }
        val armRAngle = when (mood) {
            BroteMood.Wave -> 8f + fastWave * 18f
            BroteMood.Happy -> 12f + abs(fastWave) * 18f
            BroteMood.Cheer -> 4f + fastWave * 16f
            BroteMood.Talk -> 4f - wave * 6f
            else -> -wave * 5f
        }
        val mouthOpen = if (mouth != null) 0.3f + mouth * 0.95f else when (mood) {
            BroteMood.Talk -> talk
            BroteMood.Happy, BroteMood.Cheer -> 1.2f
            BroteMood.Think -> 0.55f
            else -> 1f
        }

        scale(s, s, pivot = Offset.Zero) {
            translate(20f, 32f + jump) {
                rotate(tilt, pivot = Offset(100f, 178f)) {
                    // Sombra / tronco
                    scale(1f / squash, squash, pivot = Offset(100f, 179f)) {
                        drawPath(paths.trunk, TrunkFill)
                        drawPath(paths.trunk, TrunkStroke, style = Stroke(3.33f, join = StrokeJoin.Round))
                        drawPath(paths.trunkLight, TrunkLight)
                        drawPath(paths.trunkLine, TrunkStroke, style = Stroke(2.5f, cap = StrokeCap.Round))
                    }
                    translate(0f, bob) {
                        // Ramitas (detrás de la copa)
                        rotate(armLAngle, pivot = Offset(47f, 111f)) { drawArm(paths.armL, paths.leafL, paths.veinL) }
                        rotate(armRAngle, pivot = Offset(152f, 111f)) { drawArm(paths.armR, paths.leafR, paths.veinR) }

                        scale(1f / squash, squash, pivot = Offset(100f, 140f)) {
                            // Copa
                            drawPath(paths.canopyBack, LeafDark)
                            drawPath(paths.canopyBack, LeafDark, style = Stroke(3.33f, join = StrokeJoin.Round))
                            drawPath(paths.canopyFront, LeafMid)
                            drawPath(paths.shine1, LeafShine)
                            drawPath(paths.shine2, LeafShine)
                            if (crown) drawCrown(paths.crown, fastWave)

                            // Ojos
                            drawEye(paths.eyeL, paths.pupilL, paths.glintL1, paths.glintL2, Offset(74.2f, 81.7f), blink.value, lx, ly)
                            drawEye(paths.eyeR, paths.pupilR, paths.glintR1, paths.glintR2, Offset(125.8f, 81.7f), blink.value, lx, ly)

                            drawPath(paths.cheekL, Cheek)
                            drawPath(paths.cheekR, Cheek)

                            // Boca
                            scale(1f, mouthOpen, pivot = Offset(100f, 107f)) {
                                drawPath(paths.mouth, Pupil)
                                drawPath(paths.mouth, Pupil, style = Stroke(2.5f, join = StrokeJoin.Round))
                                drawPath(paths.tongue, Tongue)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawArm(arm: Path, leaf: Path, vein: Path) {
    drawPath(arm, LeafDark, style = Stroke(5.83f, cap = StrokeCap.Round))
    drawPath(leaf, LeafMid)
    drawPath(leaf, LeafDark, style = Stroke(2.92f, join = StrokeJoin.Round))
    drawPath(vein, LeafDark, style = Stroke(2.08f, cap = StrokeCap.Round))
}

private fun DrawScope.drawEye(eye: Path, pupil: Path, g1: Path, g2: Path, center: Offset, blink: Float, lx: Float, ly: Float) {
    withTransform({ scale(1f, blink, pivot = center) }) {
        drawPath(eye, Color.White)
        drawPath(eye, EyeLine, style = Stroke(2.5f))
        translate(lx * 4f, ly * 4f) {
            drawPath(pupil, Pupil)
            drawPath(g1, Color.White)
            drawPath(g2, Color.White)
        }
    }
}

private fun DrawScope.drawCrown(crown: Path, wave: Float) {
    rotate(wave * 3f, pivot = Offset(100f, 30f)) {
        translate(0f, -10f) {
            drawPath(crown, CrownFill)
            drawPath(crown, CrownStroke, style = Stroke(3f, join = StrokeJoin.Round))
        }
    }
}

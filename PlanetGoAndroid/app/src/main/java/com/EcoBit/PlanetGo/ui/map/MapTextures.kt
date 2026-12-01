package com.EcoBit.PlanetGo.ui.map

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Texturas dibujadas en código (sin archivos de imagen): el tablero con su cuadrícula
 * de meridianos/paralelos, el mantel bordado y el bordado del estado seleccionado.
 */
object MapTextures {

    /** Motivos en punto de cruz. Cada letra es un color de la paleta; "." = vacío. */
    private val Flower = listOf(
        "....p....",
        "..p.p.p..",
        "...ppp...",
        "pppyyyppp",
        "...ppp...",
        "..p.p.p..",
        "....p....",
        "....g....",
        "...ggg...",
    )
    private val Sprig = listOf(
        "..g..",
        "g.g.g",
        ".ggg.",
        "..g..",
        ".g.g.",
    )
    private val Bird = listOf(
        ".....vv.",
        "....vvvo",
        "vv.vvvv.",
        ".vvvvv..",
        "..vvv...",
        "...g....",
    )
    private val Star = listOf(
        "..m..",
        ".mmm.",
        "mmymm",
        ".mmm.",
        "..m..",
    )

    private val ClothPalette = mapOf(
        'p' to 0xFFE69AB0.toInt(), 'y' to 0xFFF2C14E.toInt(), 'g' to 0xFF86C49A.toInt(),
        'v' to 0xFFA98ED6.toInt(), 'o' to 0xFFF29A55.toInt(), 'm' to 0xFF7FB7E0.toInt(),
    )

    /** Dibuja un motivo como "X" de hilo, celda por celda. */
    private fun Canvas.stitch(motif: List<String>, left: Float, top: Float, cell: Float, palette: Map<Char, Int>, paint: Paint) {
        paint.strokeWidth = cell * 0.28f
        paint.strokeCap = Paint.Cap.ROUND
        motif.forEachIndexed { row, line ->
            line.forEachIndexed { col, ch ->
                val c = palette[ch] ?: return@forEachIndexed
                paint.color = c
                val x = left + col * cell; val y = top + row * cell
                val m = cell * 0.18f
                drawLine(x + m, y + m, x + cell - m, y + cell - m, paint)
                drawLine(x + cell - m, y + m, x + m, y + cell - m, paint)
            }
        }
    }

    /** Mantel color crudo con flores, aves y ramitas bordadas (se repite sin cortes). */
    fun cloth(size: Int = 512): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFF1E8D5.toInt())
        // Trama de la tela.
        val weave = Paint().apply { color = 0x14A08560; strokeWidth = 1f }
        var i = 0f
        while (i < size) { c.drawLine(i, 0f, i, size.toFloat(), weave); c.drawLine(0f, i, size.toFloat(), i, weave); i += 4f }
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cell = size / 64f
        c.stitch(Flower, size * 0.08f, size * 0.10f, cell, ClothPalette, p)
        c.stitch(Bird, size * 0.58f, size * 0.14f, cell, ClothPalette, p)
        c.stitch(Sprig, size * 0.36f, size * 0.40f, cell, ClothPalette, p)
        c.stitch(Star, size * 0.82f, size * 0.46f, cell, ClothPalette, p)
        c.stitch(Flower, size * 0.60f, size * 0.62f, cell, ClothPalette, p)
        c.stitch(Bird, size * 0.10f, size * 0.66f, cell, ClothPalette, p)
        c.stitch(Sprig, size * 0.84f, size * 0.86f, cell, ClothPalette, p)
        c.stitch(Star, size * 0.38f, size * 0.86f, cell, ClothPalette, p)
        return bmp
    }

    /** Bordado claro para la tapa del estado seleccionado (estilo tenango). */
    fun embroidery(size: Int = 256): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(0xFFF6F1E7.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cell = size / 36f
        val palette = mapOf(
            'p' to 0xFFE58FA8.toInt(), 'y' to 0xFFE9B949.toInt(), 'g' to 0xFF7DBB8F.toInt(),
            'v' to 0xFF9B83D1.toInt(), 'o' to 0xFFEE9150.toInt(), 'm' to 0xFF6FA9D8.toInt(),
        )
        c.stitch(Flower, size * 0.06f, size * 0.06f, cell, palette, p)
        c.stitch(Flower, size * 0.56f, size * 0.56f, cell, palette, p)
        c.stitch(Star, size * 0.64f, size * 0.12f, cell, palette, p)
        c.stitch(Star, size * 0.14f, size * 0.66f, cell, palette, p)
        // Greca en zigzag.
        p.color = 0xFFC9768F.toInt(); p.strokeWidth = cell * 0.35f
        val y = size * 0.47f
        var x = 0f
        while (x < size) {
            c.drawLine(x, y, x + cell, y - cell, p)
            c.drawLine(x + cell, y - cell, x + 2 * cell, y, p)
            x += 2 * cell
        }
        return bmp
    }

    /**
     * Tablero azul pizarra con meridianos y paralelos cada 4° y sus etiquetas.
     * [x0]..[z1] son los límites del tablero en unidades de escena.
     */
    fun board(projection: MapProjection, x0: Float, x1: Float, z0: Float, z1: Float, width: Int = 2048): Bitmap {
        val height = (width * (z1 - z0) / (x1 - x0)).roundToInt()
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        fun px(x: Float) = (x - x0) / (x1 - x0) * width
        fun py(z: Float) = (z - z0) / (z1 - z0) * height

        // Fondo con un brillo suave al centro.
        val bg = Paint().apply {
            shader = RadialGradient(width * 0.45f, height * 0.42f, width * 0.75f,
                0xFF93A4B8.toInt(), 0xFF76889D.toInt(), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x40DCE6F0; strokeWidth = width / 1000f }
        val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x99E6EDF4.toInt(); textSize = width / 46f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val minLon = projection.lon(x0); val maxLon = projection.lon(x1)
        val minLat = projection.lat(z1); val maxLat = projection.lat(z0)
        var lon = ceil(minLon / 4.0) * 4.0
        while (lon <= maxLon) {
            val x = px(projection.x(lon))
            c.drawLine(x, 0f, x, height.toFloat(), grid)
            c.drawText("${abs(lon).roundToInt()}°O", x + width * 0.006f, height - height * 0.03f, label)
            lon += 4.0
        }
        var lat = floor(maxLat / 4.0) * 4.0
        while (lat >= minLat) {
            val y = py(projection.z(lat))
            c.drawLine(0f, y, width.toFloat(), y, grid)
            c.drawText("${lat.roundToInt()}°N", width * 0.012f, y - height * 0.008f, label)
            lat -= 4.0
        }

        // Rosa de los vientos en la esquina noreste.
        val cx = width * 0.9f; val cy = height * 0.13f; val r = width * 0.035f
        val star = Path().apply {
            moveTo(cx, cy - r); lineTo(cx + r * 0.18f, cy - r * 0.18f); lineTo(cx + r, cy)
            lineTo(cx + r * 0.18f, cy + r * 0.18f); lineTo(cx, cy + r); lineTo(cx - r * 0.18f, cy + r * 0.18f)
            lineTo(cx - r, cy); lineTo(cx - r * 0.18f, cy - r * 0.18f); close()
        }
        c.drawPath(star, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCEFF4F8.toInt() })
        c.drawText("N", cx - label.textSize * 0.3f, cy - r * 1.25f, label)

        // Viñeta en los bordes.
        val edge = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(),
                intArrayOf(0x22000000, Color.TRANSPARENT, Color.TRANSPARENT, 0x22000000),
                floatArrayOf(0f, 0.08f, 0.92f, 1f), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), edge)
        return bmp
    }
}

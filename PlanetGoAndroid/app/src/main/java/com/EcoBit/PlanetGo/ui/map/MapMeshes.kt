package com.EcoBit.PlanetGo.ui.map

import android.content.Context
import com.google.android.filament.Engine
import com.google.android.filament.RenderableManager.PrimitiveType
import dev.romainguy.kotlin.math.Float2
import io.github.sceneview.geometries.Geometry
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.triangulation.Earcut
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sqrt

/** Contornos simplificados de los 32 estados (Natural Earth 1:10m, dominio público). */
const val MEXICO_SHAPES_ASSET = "mexico_states.json"

/** Contorno de un estado: polígonos → anillos (el primero es el exterior) con lon/lat intercalados. */
class StateShape(
    val id: String,
    val centroidLon: Double,
    val centroidLat: Double,
    val polygons: List<List<DoubleArray>>,
)

class MexicoGeo(val bbox: DoubleArray, val states: List<StateShape>) {
    companion object {
        fun load(context: Context): MexicoGeo {
            val root = JSONObject(context.assets.open(MEXICO_SHAPES_ASSET).bufferedReader().use { it.readText() })
            val b = root.getJSONArray("bbox")
            val arr = root.getJSONArray("states")
            val states = (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                val c = s.getJSONArray("c")
                val polys = s.getJSONArray("polys")
                StateShape(
                    id = s.getString("id"),
                    centroidLon = c.getDouble(0),
                    centroidLat = c.getDouble(1),
                    polygons = (0 until polys.length()).map { p ->
                        val rings = polys.getJSONArray(p)
                        (0 until rings.length()).map { r ->
                            val ring = rings.getJSONArray(r)
                            DoubleArray(ring.length()) { ring.getDouble(it) }
                        }
                    },
                )
            }
            return MexicoGeo(DoubleArray(4) { b.getDouble(it) }, states)
        }
    }
}

/**
 * Proyección equirectangular centrada en México: x = este, z = sur, y = arriba.
 * Una unidad de escena ≈ 2° de latitud.
 */
class MapProjection(bbox: DoubleArray) {
    private val lon0 = (bbox[0] + bbox[2]) / 2.0
    private val lat0 = (bbox[1] + bbox[3]) / 2.0
    private val kx = UNITS_PER_DEGREE * cos(Math.toRadians(lat0))

    fun x(lon: Double) = ((lon - lon0) * kx).toFloat()
    fun z(lat: Double) = (-(lat - lat0) * UNITS_PER_DEGREE).toFloat()
    fun lon(x: Float) = x / kx + lon0
    fun lat(z: Float) = -z / UNITS_PER_DEGREE + lat0

    val minX = x(bbox[0])
    val maxX = x(bbox[2])
    val minZ = z(bbox[3])
    val maxZ = z(bbox[1])

    companion object {
        const val UNITS_PER_DEGREE = 0.5
    }
}

/** Anillo proyectado (x, z intercalados), con el sentido corregido: exterior antihorario visto desde arriba. */
private fun projectRing(ring: DoubleArray, p: MapProjection, outer: Boolean): FloatArray {
    val n = ring.size / 2
    val out = FloatArray(n * 2) { i -> if (i % 2 == 0) p.x(ring[i]) else p.z(ring[i]) }
    // Área con signo en (x, norte); norte = -z.
    var a = 0f
    for (i in 0 until n) {
        val j = (i + 1) % n
        a += out[2 * i] * -out[2 * j + 1] - out[2 * j] * -out[2 * i + 1]
    }
    val ccw = a > 0
    if (ccw == outer) return out
    return FloatArray(n * 2) { i -> val k = n - 1 - i / 2; if (i % 2 == 0) out[2 * k] else out[2 * k + 1] }
}

private val Up = Direction(0f, 1f, 0f)

/**
 * Estado extruido de y = 0 a y = 1 (la altura real se da con scale.y).
 * Primitiva 0 = tapa (con UV para el bordado), primitiva 1 = paredes.
 */
fun buildExtrusion(engine: Engine, shape: StateShape, p: MapProjection, uvScale: Float): Geometry {
    val verts = ArrayList<Geometry.Vertex>()
    val top = ArrayList<Int>()
    val sides = ArrayList<Int>()

    for (poly in shape.polygons) {
        val rings = poly.mapIndexed { i, r -> projectRing(r, p, outer = i == 0) }

        // Tapa: triangulación con huecos.
        val base = verts.size
        val flat = DoubleArray(rings.sumOf { it.size })
        val holes = ArrayList<Int>()
        var k = 0
        rings.forEachIndexed { ri, r ->
            if (ri > 0) holes += k / 2
            for (i in 0 until r.size / 2) {
                val x = r[2 * i]; val z = r[2 * i + 1]
                flat[k++] = x.toDouble(); flat[k++] = z.toDouble()
                verts += Geometry.Vertex(Position(x, 1f, z), Up, Float2(x * uvScale, z * uvScale))
            }
        }
        val tris = Earcut.triangulate(flat, holes.toIntArray())
        for (t in tris.indices step 3) {
            val a = tris[t]; var b = tris[t + 1]; var c = tris[t + 2]
            // Que la cara mire hacia arriba (si no, Filament la descarta).
            val e1x = flat[2 * b] - flat[2 * a]; val e1z = flat[2 * b + 1] - flat[2 * a + 1]
            val e2x = flat[2 * c] - flat[2 * a]; val e2z = flat[2 * c + 1] - flat[2 * a + 1]
            if (e1z * e2x - e1x * e2z < 0) { val tmp = b; b = c; c = tmp }
            top += base + a; top += base + b; top += base + c
        }

        // Paredes: un quad por arista con normal hacia afuera (sombreado plano).
        rings.forEach { r ->
            val n = r.size / 2
            for (i in 0 until n) {
                val j = (i + 1) % n
                val ax = r[2 * i]; val az = r[2 * i + 1]
                val bx = r[2 * j]; val bz = r[2 * j + 1]
                val dx = bx - ax; val dz = bz - az
                val len = sqrt(dx * dx + dz * dz)
                if (len < 1e-5f) continue
                val normal = Direction(-dz / len, 0f, dx / len)
                val s = verts.size
                verts += Geometry.Vertex(Position(ax, 0f, az), normal, Float2(0f, 0f))
                verts += Geometry.Vertex(Position(bx, 0f, bz), normal, Float2(len, 0f))
                verts += Geometry.Vertex(Position(bx, 1f, bz), normal, Float2(len, 1f))
                verts += Geometry.Vertex(Position(ax, 1f, az), normal, Float2(0f, 1f))
                sides += s; sides += s + 1; sides += s + 2
                sides += s; sides += s + 2; sides += s + 3
            }
        }
    }
    return Geometry.Builder()
        .vertices(verts)
        .primitivesIndices(listOf(top, sides))
        .build(engine)
}

/** Bordes del estado como líneas (se colocan encima de la tapa). */
fun buildOutline(engine: Engine, shape: StateShape, p: MapProjection): Geometry {
    val verts = ArrayList<Geometry.Vertex>()
    val idx = ArrayList<Int>()
    for (poly in shape.polygons) for ((ri, ring) in poly.withIndex()) {
        val r = projectRing(ring, p, outer = ri == 0)
        val n = r.size / 2
        val base = verts.size
        for (i in 0 until n) verts += Geometry.Vertex(Position(r[2 * i], 0f, r[2 * i + 1]), Up, Float2(0f, 0f))
        for (i in 0 until n) { idx += base + i; idx += base + (i + 1) % n }
    }
    return Geometry.Builder(PrimitiveType.LINES).vertices(verts).indices(idx).build(engine)
}

/**
 * Tablero: caja de [x0,x1]×[z0,z1] con la tapa en y = 0 y grosor [thickness].
 * Primitiva 0 = tapa (UV 0..1 para la textura con la cuadrícula), primitiva 1 = cantos.
 */
fun buildBoard(engine: Engine, x0: Float, x1: Float, z0: Float, z1: Float, thickness: Float): Geometry {
    val verts = ArrayList<Geometry.Vertex>()
    // Filament toma v = 0 en la última fila del bitmap: el norte (z0) va en v = 1.
    verts += Geometry.Vertex(Position(x0, 0f, z0), Up, Float2(0f, 1f))
    verts += Geometry.Vertex(Position(x1, 0f, z0), Up, Float2(1f, 1f))
    verts += Geometry.Vertex(Position(x1, 0f, z1), Up, Float2(1f, 0f))
    verts += Geometry.Vertex(Position(x0, 0f, z1), Up, Float2(0f, 0f))
    // Orden visto desde arriba: noroeste → noreste → sureste → suroeste.
    val top = listOf(0, 2, 1, 0, 3, 2)

    val sides = ArrayList<Int>()
    val corners = listOf(x0 to z0, x1 to z0, x1 to z1, x0 to z1)
    for (i in 0 until 4) {
        val (ax, az) = corners[i]
        val (bx, bz) = corners[(i + 1) % 4]
        // Este recorrido es horario visto desde arriba, así que la normal exterior es (dz, 0, -dx).
        val dx = bx - ax; val dz = bz - az
        val len = sqrt(dx * dx + dz * dz)
        val normal = Direction(dz / len, 0f, -dx / len)
        val s = verts.size
        verts += Geometry.Vertex(Position(ax, -thickness, az), normal, Float2(0f, 0f))
        verts += Geometry.Vertex(Position(bx, -thickness, bz), normal, Float2(1f, 0f))
        verts += Geometry.Vertex(Position(bx, 0f, bz), normal, Float2(1f, 1f))
        verts += Geometry.Vertex(Position(ax, 0f, az), normal, Float2(0f, 1f))
        sides += s; sides += s + 2; sides += s + 1
        sides += s; sides += s + 3; sides += s + 2
    }
    return Geometry.Builder().vertices(verts).primitivesIndices(listOf(top, sides)).build(engine)
}

/** Plano grande para el mantel bordado, con la textura repetida cada [tile] unidades. */
fun buildCloth(engine: Engine, halfSize: Float, y: Float, tile: Float): Geometry {
    val t = halfSize * 2 / tile
    val verts = listOf(
        Geometry.Vertex(Position(-halfSize, y, -halfSize), Up, Float2(0f, 0f)),
        Geometry.Vertex(Position(halfSize, y, -halfSize), Up, Float2(t, 0f)),
        Geometry.Vertex(Position(halfSize, y, halfSize), Up, Float2(t, t)),
        Geometry.Vertex(Position(-halfSize, y, halfSize), Up, Float2(0f, t)),
    )
    return Geometry.Builder().vertices(verts).indices(listOf(0, 2, 1, 0, 3, 2)).build(engine)
}

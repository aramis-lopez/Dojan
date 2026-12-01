package com.EcoBit.PlanetGo.ui.map

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import com.EcoBit.PlanetGo.data.environment.MexicoStates
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Skybox
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import io.github.sceneview.Scene
import io.github.sceneview.SceneView
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.material.setColor
import io.github.sceneview.math.Direction
import io.github.sceneview.math.Position
import io.github.sceneview.math.Scale
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.CylinderNode
import io.github.sceneview.node.GeometryNode
import io.github.sceneview.node.Node
import io.github.sceneview.node.SphereNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.rememberView
import io.github.sceneview.texture.ImageTexture
import io.github.sceneview.utils.worldToScreen
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/** Dónde dibujar las etiquetas 2D (px de pantalla): el pin de "nuestro estado" y el estado elegido. */
data class MapAnchors(val home: Offset?, val selected: Offset?)

/**
 * Mapa 3D de México: cada estado es su contorno real extruido sobre un tablero con
 * cuadrícula, encima de un mantel bordado. Solo recibe datos ya listos y avisa los toques.
 */
@Composable
fun MexicoMap3D(
    states: List<StateEnvironmentalData>,
    metric: MapMetric,
    selectedId: String?,
    onStateTap: (String?) -> Unit,
    onAnchors: (MapAnchors) -> Unit,
    resetCameraSignal: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val view = rememberView(engine)
    val cameraNode = rememberCameraNode(engine)

    val controller = remember(engine) { MexicoSceneController(context, engine, materialLoader) }
    val childNodes = rememberNodes { addAll(controller.nodes) }
    // Compose libera en orden inverso: este efecto corre antes que el del MaterialLoader.
    DisposableEffect(controller) { onDispose { controller.destroyDetachedNodes() } }

    // Colores fieles (sin el tono "película"), sombras suaves, oclusión ambiental y bordes nítidos.
    remember(view) {
        view.setColorGrading(ColorGrading.Builder().toneMapper(ToneMapper.PBRNeutralToneMapper()).build(engine))
        view.setShadowType(View.ShadowType.DPCF)
        view.setAmbientOcclusionOptions(view.ambientOcclusionOptions.apply { enabled = true })
        view.setMultiSampleAntiAliasingOptions(View.MultiSampleAntiAliasingOptions().apply { enabled = true; sampleCount = 4 })
        true
    }

    // Luz desde el noroeste: las sombras caen hacia el sureste, como en una mesa con lámpara.
    val mainLight = remember(engine) {
        SceneView.createMainLightNode(engine).apply {
            lightDirection = Direction(0.45f, -1.0f, 0.35f)
            intensity = 95_000f
        }
    }
    DisposableEffect(mainLight) { onDispose { mainLight.destroy() } }

    val environment = remember(environmentLoader) {
        val base = SceneView.createEnvironment(environmentLoader, isOpaque = true)
        base.skybox?.let { engine.destroySkybox(it) }
        base.copy(skybox = Skybox.Builder().color(0.86f, 0.81f, 0.70f, 1.0f).build(engine))
    }
    DisposableEffect(environment) { onDispose { environmentLoader.destroyEnvironment(environment) } }

    val tap by rememberUpdatedState(onStateTap)
    val anchors by rememberUpdatedState(onAnchors)

    SideEffect { controller.setTargets(states, metric, selectedId) }
    LaunchedEffect(resetCameraSignal) { if (resetCameraSignal > 0) controller.rig.reset() }

    val gestures = rememberOnGestureListener(
        onSingleTapConfirmed = { e, _ -> controller.pick(view, e.x, e.y) { id -> tap(id) } },
        onScroll = { _, e2, _, distance ->
            if (e2.pointerCount == 1 && !controller.scaling) {
                controller.rig.pan(distance.x, distance.y, view.viewport.height.toFloat())
            }
        },
        onScaleBegin = { _, _, _ -> controller.scaling = true },
        onScale = { detector, _, _ -> controller.rig.zoom(detector.scaleFactor) },
        onScaleEnd = { _, _, _ -> controller.scaling = false },
        onRotate = { detector, _, _ -> controller.rig.rotate(detector.rotation) },
    )

    Scene(
        modifier = modifier,
        engine = engine,
        modelLoader = modelLoader,
        materialLoader = materialLoader,
        environmentLoader = environmentLoader,
        view = view,
        environment = environment,
        mainLightNode = mainLight,
        cameraNode = cameraNode,
        childNodes = childNodes,
        cameraManipulator = null,
        onGestureListener = gestures,
        onFrame = { frameTimeNanos -> anchors(controller.onFrame(frameTimeNanos, view, cameraNode)) },
    )
}

/** Un estado en escena: su malla extruida, su contorno y los valores animados. */
private class StateVisual(
    val id: String,
    val node: GeometryNode,
    val outline: GeometryNode,
    private val topMaterial: MaterialInstance,
    private val sideMaterial: MaterialInstance,
    private val patternMaterial: MaterialInstance,
    val centerX: Float,
    val centerZ: Float,
) {
    var level = 0f
    var levelGoal = 0f
    var color = Color.Unspecified
    var colorGoal = Color.Unspecified
    var patterned = false
    private var appliedPattern: Boolean? = null
    var settled = false

    val height get() = BASE_HEIGHT + level * HEIGHT_RANGE

    fun step(a: Float) {
        if (appliedPattern != patterned) {
            node.setMaterialInstanceAt(0, if (patterned) patternMaterial else topMaterial)
            appliedPattern = patterned
            settled = false
        }
        if (settled || colorGoal == Color.Unspecified) return
        if (color == Color.Unspecified) color = colorGoal
        level += (levelGoal - level) * a
        color = lerp(color, colorGoal, a)
        if (abs(levelGoal - level) < 0.0008f && color.closeTo(colorGoal)) {
            level = levelGoal; color = colorGoal; settled = true
        }
        val h = height
        node.scale = Scale(1f, h, 1f)
        outline.position = Position(0f, h + 0.004f, 0f)
        topMaterial.setColor(color)
        sideMaterial.setColor(if (patterned) Color(0xFFE6DDCB) else lerp(color, Color.Black, 0.22f))
    }

    companion object {
        const val BASE_HEIGHT = 0.06f
        const val HEIGHT_RANGE = 1.35f
        private fun Color.closeTo(o: Color) =
            abs(red - o.red) < 0.004f && abs(green - o.green) < 0.004f && abs(blue - o.blue) < 0.004f
    }
}

/** Cámara inclinada (~40°) que encuadra todo el país y limita giro, zoom y paneo. */
private class CameraRig(
    private val minX: Float, private val maxX: Float,
    private val minZ: Float, private val maxZ: Float,
) {
    private val centerX = (minX + maxX) / 2f
    private val centerZ = (minZ + maxZ) / 2f
    private var fitDistance = 20f

    private var yaw = 0f
    private var distance = fitDistance * 1.4f
    private var tx = centerX
    private var tz = centerZ
    private var yawGoal = 0f
    private var distanceGoal = fitDistance
    private var txGoal = tx
    private var tzGoal = tz
    private var fitted = false

    /** Calcula la distancia para que quepa todo el mapa con el campo de visión actual. */
    fun fit(tanHalfH: Double, tanHalfV: Double) {
        val pitch = Math.toRadians(PITCH_DEG.toDouble())
        // En pantallas verticales el ancho manda: se ajusta casi a la orilla (las islas lejanas pueden quedar fuera).
        val halfW = (maxX - minX) / 2f * 1.1f
        val halfD = (maxZ - minZ) / 2f * 1.1f
        val byWidth = halfW / tanHalfH
        val byDepth = (halfD * sin(pitch)) / tanHalfV
        val d = max(byWidth, byDepth).toFloat()
        if (!fitted || abs(d - fitDistance) > 0.01f) {
            val wasOverview = !fitted || abs(distanceGoal - fitDistance) < 0.01f
            fitDistance = d
            if (wasOverview) distanceGoal = d
            fitted = true
        }
    }

    fun pan(dxPx: Float, dyPx: Float, viewHeightPx: Float) {
        if (viewHeightPx <= 0f) return
        val k = distance / viewHeightPx * 1.15f
        val r = Math.toRadians(yaw.toDouble())
        val rightX = cos(r).toFloat(); val rightZ = -sin(r).toFloat()
        val backX = sin(r).toFloat(); val backZ = cos(r).toFloat()
        txGoal = (txGoal + (rightX * dxPx + backX * dyPx) * k).coerceIn(minX, maxX)
        tzGoal = (tzGoal + (rightZ * dxPx + backZ * dyPx) * k).coerceIn(minZ, maxZ)
    }

    fun zoom(scaleFactor: Float) {
        if (scaleFactor <= 0f) return
        distanceGoal = (distanceGoal / scaleFactor).coerceIn(MIN_DISTANCE, fitDistance * 1.5f)
    }

    fun rotate(degrees: Float) {
        yawGoal = (yawGoal + degrees).coerceIn(-MAX_YAW, MAX_YAW)
    }

    fun focus(x: Float, z: Float) {
        distanceGoal = (fitDistance * 0.55f).coerceAtLeast(MIN_DISTANCE)
        // El objetivo va un poco al sur del estado: así queda en la mitad de arriba y la tarjeta no lo tapa.
        val r = Math.toRadians(yawGoal.toDouble())
        val shift = distanceGoal * 0.16f
        txGoal = (x + sin(r).toFloat() * shift).coerceIn(minX, maxX)
        tzGoal = (z + cos(r).toFloat() * shift).coerceIn(minZ, maxZ)
    }

    fun reset() {
        yawGoal = 0f; distanceGoal = fitDistance; txGoal = centerX; tzGoal = centerZ
    }

    fun update(dt: Float, camera: CameraNode) {
        val a = 1f - exp(-dt * 6f)
        yaw += (yawGoal - yaw) * a
        distance += (distanceGoal - distance) * a
        tx += (txGoal - tx) * a
        tz += (tzGoal - tz) * a
        val pitch = Math.toRadians(PITCH_DEG.toDouble())
        val r = Math.toRadians(yaw.toDouble())
        val horizontal = (cos(pitch) * distance).toFloat()
        camera.position = Position(
            tx + sin(r).toFloat() * horizontal,
            TARGET_Y + (sin(pitch) * distance).toFloat(),
            tz + cos(r).toFloat() * horizontal,
        )
        camera.lookAt(Position(tx, TARGET_Y, tz))
    }

    companion object {
        const val PITCH_DEG = 48f
        const val TARGET_Y = 0.2f
        const val MIN_DISTANCE = 3.5f
        const val MAX_YAW = 60f
    }
}

/** Arma la escena, anima los estados y resuelve qué se tocó. */
private class MexicoSceneController(
    context: Context,
    private val engine: Engine,
    private val materialLoader: MaterialLoader,
) {
    val nodes = mutableListOf<Node>()
    private val visuals = LinkedHashMap<String, StateVisual>()
    private val entityToState = HashMap<Int, String>()
    private val pickHandler = Handler(Looper.getMainLooper())
    private val projection: MapProjection
    private val pin = Node(engine)
    /** Hijos del pin: Node.destroy() de SceneView no destruye hijos, así que se destruyen a mano. */
    private val pinParts = mutableListOf<Node>()
    private val pinX: Float
    private val pinZ: Float
    val rig: CameraRig
    var scaling = false

    private var selectedId: String? = null
    private var lastFrameNanos = 0L
    private var lastViewport = 0L

    init {
        val geo = MexicoGeo.load(context)
        projection = MapProjection(geo.bbox)
        val p = projection

        // Mantel y tablero.
        val pad = 1.4f
        val bx0 = p.minX - pad; val bx1 = p.maxX + pad
        val bz0 = p.minZ - pad; val bz1 = p.maxZ + pad
        val thickness = 0.22f
        nodes += GeometryNode(
            engine = engine,
            geometry = buildCloth(engine, halfSize = 70f, y = -thickness - 0.01f, tile = 3.2f),
            materialInstance = texturedMaterial(MapTextures.cloth(), roughness = 1f),
        ).apply { isShadowReceiver = true; isShadowCaster = false }
        nodes += GeometryNode(
            engine = engine,
            geometry = buildBoard(engine, bx0, bx1, bz0, bz1, thickness),
            materialInstances = listOf(
                texturedMaterial(MapTextures.board(p, bx0, bx1, bz0, bz1), roughness = 0.85f),
                materialLoader.createColorInstance(color = Color(0xFF5D6E83), metallic = 0f, roughness = 0.8f, reflectance = 0.3f),
            ),
        ).apply { isShadowReceiver = true; isShadowCaster = true }

        // Estados.
        val pattern = texturedMaterial(MapTextures.embroidery(), roughness = 0.9f)
        val lineMaterial = materialLoader.createColorInstance(color = Color(0xFF2B3039), metallic = 0f, roughness = 1f, reflectance = 0f)
        geo.states.forEach { shape ->
            val top = colorMaterial()
            val side = colorMaterial()
            val node = GeometryNode(
                engine = engine,
                geometry = buildExtrusion(engine, shape, p, uvScale = 0.9f),
                materialInstances = listOf(top, side),
            ).apply { name = shape.id; isShadowCaster = true; isShadowReceiver = true }
            val outline = GeometryNode(engine = engine, geometry = buildOutline(engine, shape, p), materialInstance = lineMaterial)
                .apply { isShadowCaster = false; isShadowReceiver = false }
            visuals[shape.id] = StateVisual(
                shape.id, node, outline, top, side, pattern,
                centerX = p.x(shape.centroidLon), centerZ = p.z(shape.centroidLat),
            )
            entityToState[node.entity] = shape.id
            entityToState[outline.entity] = shape.id
            nodes += node
            nodes += outline
        }

        // Pin dorado en la capital de "nuestro estado".
        val home = MexicoStates.byId(MexicoStates.HOME_STATE_ID)
        pinX = p.x(home?.longitude ?: 0.0)
        pinZ = p.z(home?.latitude ?: 0.0)
        val gold = materialLoader.createColorInstance(color = Color(0xFFF2B630), metallic = 0.2f, roughness = 0.35f, reflectance = 0.5f)
        pinParts += CylinderNode(engine, radius = 0.018f, height = PIN_HEIGHT, center = Position(0f, PIN_HEIGHT / 2f, 0f), materialInstance = gold)
            .apply { isShadowCaster = true; parent = pin }
        pinParts += SphereNode(engine, radius = 0.09f, center = Position(0f, PIN_HEIGHT, 0f), materialInstance = gold)
            .apply { isShadowCaster = true; parent = pin }
        nodes += pin

        // La cámara encuadra el territorio continental: Isla Guadalupe (−118.3°) correría el centro al oeste.
        rig = CameraRig(maxOf(p.minX, p.x(MAINLAND_WEST_LON)), p.maxX, p.minZ, p.maxZ)
    }

    /**
     * Debe correr antes de que el MaterialLoader destruya los materiales: si un renderable
     * sigue usando uno, Filament aborta la app.
     */
    fun destroyDetachedNodes() {
        pinParts.forEach { runCatching { it.destroy() } }
        pinParts.clear()
    }

    private fun colorMaterial() = materialLoader.createColorInstance(
        color = Color.LightGray, metallic = 0f, roughness = 0.7f, reflectance = 0.3f,
    )

    private fun texturedMaterial(bitmap: android.graphics.Bitmap, roughness: Float): MaterialInstance {
        // Filament lee el bitmap de forma asíncrona: no se recicla aquí.
        val texture = ImageTexture.Builder().bitmap(bitmap).build(engine)
        return materialLoader.createTextureInstance(texture, isOpaque = true, metallic = 0f, roughness = roughness, reflectance = 0.2f)
    }

    fun setTargets(states: List<StateEnvironmentalData>, metric: MapMetric, selected: String?) {
        val byId = states.associateBy { it.id }
        visuals.forEach { (id, v) ->
            val d = byId[id]
            val isSelected = id == selected
            val level = ClimateScale.height(d, metric) + if (isSelected) SELECTED_EXTRA else 0f
            val color = ClimateScale.color(d, metric) ?: Color(0xFFCFD6DD)
            if (level != v.levelGoal || color != v.colorGoal || isSelected != v.patterned) {
                v.levelGoal = level; v.colorGoal = color; v.patterned = isSelected; v.settled = false
            }
        }
        if (selected != selectedId) {
            selectedId = selected
            val v = selected?.let { visuals[it] }
            if (v != null) rig.focus(v.centerX, v.centerZ) else rig.reset()
        }
    }

    fun onFrame(frameTimeNanos: Long, view: View, camera: CameraNode): MapAnchors {
        val dt = if (lastFrameNanos == 0L) 0.016f else ((frameTimeNanos - lastFrameNanos) / 1e9f).coerceIn(0f, 0.1f)
        lastFrameNanos = frameTimeNanos

        val cam = view.camera
        val vp = view.viewport
        val vpKey = vp.width.toLong() shl 32 or vp.height.toLong()
        if (cam != null && vp.width > 0 && vpKey != lastViewport) {
            lastViewport = vpKey
            // m[0] = 1/tan(fovH/2), m[5] = 1/tan(fovV/2) en una proyección en perspectiva.
            val m = cam.getProjectionMatrix(DoubleArray(16))
            if (m[0] > 0 && m[5] > 0) rig.fit(tanHalfH = 1.0 / m[0], tanHalfV = 1.0 / m[5])
        }
        rig.update(dt, camera)

        val a = 1f - exp(-dt * 5f)
        visuals.values.forEach { it.step(a) }
        val homeHeight = visuals[MexicoStates.HOME_STATE_ID]?.height ?: 0f
        pin.position = Position(pinX, homeHeight, pinZ)

        if (cam == null || vp.width == 0) return MapAnchors(null, null)
        val home = view.worldToScreen(Position(pinX, homeHeight + PIN_HEIGHT + 0.12f, pinZ)).let { Offset(it.x, it.y) }
        val selected = selectedId?.let { visuals[it] }?.let { v ->
            view.worldToScreen(Position(v.centerX, v.height + 0.05f, v.centerZ)).let { Offset(it.x, it.y) }
        }
        return MapAnchors(home, selected)
    }

    /** Picking por píxel de Filament: exacto aunque los estados sean cóncavos o vecinos. */
    fun pick(view: View, x: Float, y: Float, onResult: (String?) -> Unit) {
        val h = view.viewport.height
        if (h == 0) return
        view.pick(x.toInt(), h - y.toInt(), pickHandler) { result -> onResult(entityToState[result.renderable]) }
    }

    companion object {
        const val PIN_HEIGHT = 1.1f
        const val MAINLAND_WEST_LON = -117.3
        const val SELECTED_EXTRA = 0.25f
    }
}

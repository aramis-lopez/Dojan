package com.EcoBit.PlanetGo.data.environment

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlin.math.roundToInt

/** Promedio 1991–2020 de cada capital, calculado con ERA5 (Open-Meteo) y guardado en la app. */
const val CLIMATE_BASELINE_ASSET = "climate_baseline.json"

/** Calentamiento real: los últimos 12 meses frente al promedio 1991–2020. */
data class WarmingData(
    /** °C por estado (id del catálogo). */
    val anomalies: Map<String, Double>,
    val from: LocalDate,
    val to: LocalDate,
)

/**
 * Pide a Open-Meteo (reanálisis ERA5, sin API key) la temperatura media diaria de los últimos
 * 12 meses en la capital de cada estado y le resta su promedio 1991–2020.
 *
 * - Una sola petición para los 32 estados.
 * - Se guarda el resultado y se vuelve a pedir una vez al día; sin internet usa lo último guardado.
 * - Si la petición falla, no se reintenta en 15 minutos (la API gratuita tiene límite por minuto).
 *
 * Datos: Open-Meteo.com, ERA5 de Copernicus (CC BY 4.0).
 */
class OpenMeteoWarmingSource(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("climate_warming", Context.MODE_PRIVATE)
    private var lastFailureAt = 0L

    private data class Baseline(val id: String, val lat: Double, val lon: Double, val mean: Double)

    private val baseline: List<Baseline> by lazy {
        val root = JSONObject(appContext.assets.open(CLIMATE_BASELINE_ASSET).bufferedReader().use { it.readText() })
        val states = root.getJSONObject("states")
        states.keys().asSequence().map { id ->
            val s = states.getJSONObject(id)
            Baseline(id, s.getDouble("lat"), s.getDouble("lon"), s.getDouble("mean"))
        }.toList()
    }

    suspend fun warming(today: LocalDate = LocalDate.now()): WarmingData? = withContext(Dispatchers.IO) {
        val cached = readCache()
        if (cached != null && cached.first == today) return@withContext cached.second
        if (System.currentTimeMillis() - lastFailureAt < RETRY_AFTER_MS) return@withContext cached?.second
        runCatching { fetch(today) }
            .onSuccess { writeCache(today, it) }
            .onFailure { lastFailureAt = System.currentTimeMillis(); Log.w(TAG, "No pude leer Open-Meteo", it) }
            .getOrNull() ?: cached?.second
    }

    private fun fetch(today: LocalDate): WarmingData {
        // ERA5 llega con unos días de retraso: se toma una ventana de 365 días que termina hace una semana.
        val to = today.minusDays(7)
        val from = to.minusDays(364)
        val url = buildString {
            append("https://archive-api.open-meteo.com/v1/archive")
            append("?latitude=").append(baseline.joinToString(",") { it.lat.toString() })
            append("&longitude=").append(baseline.joinToString(",") { it.lon.toString() })
            append("&start_date=").append(from).append("&end_date=").append(to)
            append("&daily=temperature_2m_mean&timezone=GMT")
        }
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "PlanetGo-Android")
        }
        try {
            if (conn.responseCode != 200) error("Open-Meteo respondió ${conn.responseCode}")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val arr = if (body.trimStart().startsWith("[")) JSONArray(body) else JSONArray().put(JSONObject(body))
            val anomalies = HashMap<String, Double>()
            baseline.forEachIndexed { i, b ->
                val temps = arr.optJSONObject(i)?.optJSONObject("daily")?.optJSONArray("temperature_2m_mean") ?: return@forEachIndexed
                var sum = 0.0; var n = 0
                for (k in 0 until temps.length()) if (!temps.isNull(k)) { sum += temps.getDouble(k); n++ }
                // Con menos de ~10 meses de datos, la comparación no sería justa.
                if (n >= MIN_DAYS) anomalies[b.id] = round2(sum / n - b.mean)
            }
            if (anomalies.isEmpty()) error("Respuesta sin datos")
            return WarmingData(anomalies, from, to)
        } finally {
            conn.disconnect()
        }
    }

    private fun readCache(): Pair<LocalDate, WarmingData>? = runCatching {
        val raw = prefs.getString(KEY, null) ?: return null
        val o = JSONObject(raw)
        val a = o.getJSONObject("a")
        LocalDate.parse(o.getString("day")) to WarmingData(
            anomalies = a.keys().asSequence().associateWith { a.getDouble(it) },
            from = LocalDate.parse(o.getString("from")),
            to = LocalDate.parse(o.getString("to")),
        )
    }.getOrNull()

    private fun writeCache(day: LocalDate, w: WarmingData) {
        val o = JSONObject()
            .put("day", day.toString())
            .put("from", w.from.toString())
            .put("to", w.to.toString())
            .put("a", JSONObject(w.anomalies as Map<*, *>))
        prefs.edit().putString(KEY, o.toString()).apply()
    }

    private fun round2(v: Double) = (v * 100).roundToInt() / 100.0

    companion object {
        private const val TAG = "OpenMeteoWarming"
        private const val KEY = "warming_v1"
        private const val MIN_DAYS = 300
        private const val RETRY_AFTER_MS = 15 * 60 * 1000L
    }
}

/**
 * Datos del mapa: toma la fuente base y reemplaza el calentamiento por el real cuando se puede.
 * Si Open-Meteo no responde y no hay nada guardado, se quedan los datos de ejemplo (y se marcan así).
 */
class LiveClimateRepository(
    private val base: EnvironmentalRepository,
    private val warming: OpenMeteoWarmingSource,
) : EnvironmentalRepository {
    override suspend fun fetchAll(): List<StateEnvironmentalData> {
        val list = base.fetchAll()
        val w = warming.warming() ?: return list
        return list.map { d ->
            w.anomalies[d.id]?.let { d.copy(tempAnomalyC = it, warmingFrom = w.from, warmingTo = w.to) } ?: d
        }
    }
}

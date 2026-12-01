package com.EcoBit.PlanetGo.ui.map

import androidx.compose.ui.graphics.Color
import com.EcoBit.PlanetGo.data.environment.ClimateRisk
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Lo que muestra el mapa. Cuenta una historia de acción climática:
 * el problema (calentamiento), la causa (emisiones), el impacto (riesgos) y un beneficio extra (aire).
 */
enum class MapMetric(val label: String, val short: String) {
    WARMING("Calentamiento", "Calor"),
    EMISSIONS("Emisiones", "CO₂"),
    RISK("Riesgos", "Riesgo"),
    AIR_QUALITY("Calidad del aire", "Aire"),
}

data class LegendBand(val label: String, val color: Color)

/** Colores, alturas y textos de cada indicador. */
object ClimateScale {

    private val es = Locale.forLanguageTag("es-MX")

    private val Warm1 = Color(0xFFFCD38D)
    private val Cooler = Color(0xFF8EC3EC)
    private val Warm2 = Color(0xFFF79A4E)
    private val Warm3 = Color(0xFFE5533A)
    private val Warm4 = Color(0xFFA81E2D)

    private val Co2Low = Color(0xFFD8D1C1)
    private val Co2Mid = Color(0xFFAFA290)
    private val Co2High = Color(0xFF7D6D5B)
    private val Co2VeryHigh = Color(0xFF473A30)

    private val AqiGood = Color(0xFF35C46B)
    private val AqiModerate = Color(0xFFFFD23F)
    private val AqiBad = Color(0xFFFF8A3D)
    private val AqiVeryBad = Color(0xFF8E3FB5)

    fun riskColor(r: ClimateRisk): Color = when (r) {
        ClimateRisk.SEQUIA -> Color(0xFFC98A4B)
        ClimateRisk.CALOR -> Color(0xFFE5484D)
        ClimateRisk.INUNDACION -> Color(0xFF3DA8F5)
        ClimateRisk.HURACANES -> Color(0xFF7B69E3)
        ClimateRisk.INCENDIOS -> Color(0xFFFF8A3D)
    }

    /** Pregunta que responde cada modo (título de la leyenda). */
    fun title(metric: MapMetric) = when (metric) {
        MapMetric.WARMING -> "¿Cuánto se calentó cada estado? (vs. 1991–2020)"
        MapMetric.EMISSIONS -> "CO₂ por persona al año"
        MapMetric.RISK -> "Mayor riesgo por el cambio climático"
        MapMetric.AIR_QUALITY -> "Calidad del aire hoy (ICA)"
    }

    fun legend(metric: MapMetric): List<LegendBand> = when (metric) {
        MapMetric.WARMING -> listOf(
            LegendBand("más fresco", Cooler), LegendBand("0 a +0.5°", Warm1),
            LegendBand("+0.5 a +1°", Warm2), LegendBand("+1 a +1.5°", Warm3),
            LegendBand("más de +1.5°", Warm4),
        )
        MapMetric.EMISSIONS -> listOf(
            LegendBand("menos de 2.5 t", Co2Low), LegendBand("2.5 a 4 t", Co2Mid),
            LegendBand("4 a 6 t", Co2High), LegendBand("más de 6 t", Co2VeryHigh),
        )
        MapMetric.RISK -> ClimateRisk.entries.map { LegendBand(it.label, riskColor(it)) }
        MapMetric.AIR_QUALITY -> listOf(
            LegendBand("0–50 buena", AqiGood), LegendBand("51–100 regular", AqiModerate),
            LegendBand("101–150 mala", AqiBad), LegendBand("> 150 muy mala", AqiVeryBad),
        )
    }

    // Rangos pensados para los datos reales (ERA5): de −0.7 °C a +2.3 °C en las capitales.
    fun warmingColor(a: Double) = when {
        a < 0.0 -> Cooler
        a < 0.5 -> Warm1
        a < 1.0 -> Warm2
        a <= 1.5 -> Warm3
        else -> Warm4
    }

    fun emissionsColor(t: Double) = when {
        t < 2.5 -> Co2Low
        t < 4.0 -> Co2Mid
        t <= 6.0 -> Co2High
        else -> Co2VeryHigh
    }

    fun aqiColor(aqi: Int): Color = when {
        aqi <= 50 -> AqiGood
        aqi <= 100 -> AqiModerate
        aqi <= 150 -> AqiBad
        else -> AqiVeryBad
    }

    fun aqiCategory(aqi: Int): String = when {
        aqi <= 50 -> "Buena"
        aqi <= 100 -> "Regular"
        aqi <= 150 -> "Mala"
        else -> "Muy mala"
    }

    fun riskLevelLabel(level: Int) = when (level) {
        1 -> "bajo"; 2 -> "medio"; 3 -> "alto"; else -> "muy alto"
    }

    /** Color del estado en el mapa; null mientras no hay datos. */
    fun color(d: StateEnvironmentalData?, metric: MapMetric): Color? = d?.let {
        when (metric) {
            MapMetric.WARMING -> warmingColor(it.tempAnomalyC)
            MapMetric.EMISSIONS -> emissionsColor(it.co2PerCapitaT)
            MapMetric.RISK -> riskColor(it.mainRisk)
            MapMetric.AIR_QUALITY -> aqiColor(it.aqi)
        }
    }

    /** Altura normalizada 0..1: más alto = peor. */
    fun height(d: StateEnvironmentalData?, metric: MapMetric): Float {
        if (d == null) return 0.03f
        return when (metric) {
            // −0.75 °C queda casi plano y +2.5 °C llega arriba.
            MapMetric.WARMING -> (d.tempAnomalyC + 0.75) / 3.25
            MapMetric.EMISSIONS -> d.co2PerCapitaT / 10.0
            MapMetric.RISK -> d.riskLevel / 4.0 * 0.8
            MapMetric.AIR_QUALITY -> d.aqi / 200.0
        }.toFloat().coerceIn(0f, 1f)
    }

    fun formatTemp(t: Double) = "${t.roundToInt()}°C"
    fun formatAnomaly(a: Double) = String.format(es, "%+.1f °C", a)

    private fun warmerWord(a: Double) = if (a >= 0) "más caliente" else "más fresco"

    /** "dic 2025 – nov 2026" para los datos reales de calentamiento. */
    fun warmingPeriod(d: StateEnvironmentalData): String? {
        val from = d.warmingFrom ?: return null
        val to = d.warmingTo ?: return null
        fun m(x: java.time.LocalDate) = "${x.month.getDisplayName(java.time.format.TextStyle.SHORT, es).trimEnd('.')} ${x.year}"
        return "${m(from)} – ${m(to)}"
    }
    fun formatTons(t: Double) = String.format(es, "%.1f t", t)

    /** Texto del globo sobre el estado tocado. */
    fun tooltip(d: StateEnvironmentalData, metric: MapMetric) = when (metric) {
        MapMetric.WARMING -> "${d.name} · ${formatAnomaly(d.tempAnomalyC)}"
        MapMetric.EMISSIONS -> "${d.name} · ${formatTons(d.co2PerCapitaT)} CO₂"
        MapMetric.RISK -> "${d.name} · ${d.mainRisk.label}"
        MapMetric.AIR_QUALITY -> "${d.name} · ICA ${d.aqi}"
    }

    /** Dato principal de la tarjeta según el modo. */
    fun headline(d: StateEnvironmentalData, metric: MapMetric): Pair<String, String> = when (metric) {
        MapMetric.WARMING -> formatAnomaly(d.tempAnomalyC) to (
            "${warmerWord(d.tempAnomalyC)} que el promedio 1991–2020 · " +
                (warmingPeriod(d)?.let { "en ${d.capital}, $it" } ?: "dato de ejemplo")
            )
        MapMetric.EMISSIONS -> formatTons(d.co2PerCapitaT) to "de CO₂ por persona al año · sobre todo ${d.mainEmissionSource.label.lowercase(es)}"
        MapMetric.RISK -> d.mainRisk.label to "riesgo ${riskLevelLabel(d.riskLevel)} con el cambio climático"
        MapMetric.AIR_QUALITY -> "ICA ${d.aqi}" to "calidad del aire ${aqiCategory(d.aqi).lowercase(es)} · ${d.mainPollutant.label}"
    }

    /** Qué significa para la familia, en palabras sencillas. */
    fun meaning(d: StateEnvironmentalData, metric: MapMetric, kid: Boolean, nationalCo2: Double): String = when (metric) {
        MapMetric.WARMING -> {
            val a = d.tempAnomalyC
            when {
                kid && a >= 0.3 -> "¡${d.name} está más calientito que cuando tus papás eran niños! Apagar luces y ahorrar agua ayuda a enfriar el planeta."
                kid -> "Este año ${d.name} estuvo parecido a como era antes, pero el planeta sí se está calentando. ¡Apagar luces ayuda!"
                a >= 0 -> "En los últimos 12 meses, ${d.capital} estuvo ${formatAnomaly(a)} ${warmerWord(a)} que su promedio de 1991–2020. " +
                    "Eso trae más sequías, calor extremo y lluvias fuertes. Bajar el CO₂ de tu casa ayuda a frenarlo."
                else -> "En los últimos 12 meses, ${d.capital} estuvo ${formatAnomaly(a)} respecto a su promedio de 1991–2020. " +
                    "Un año fresco no cambia la tendencia: México y el planeta se siguen calentando."
            }
        }
        MapMetric.EMISSIONS -> {
            val vs = if (d.co2PerCapitaT > nationalCo2) "más" else "menos"
            if (kid) "En ${d.name} se suelta mucho gas invisible que calienta el planeta, sobre todo por ${d.mainEmissionSource.label.lowercase(es)}. ¡Caminar, usar bici y apagar aparatos lo reduce!"
            else "Cada persona en ${d.name} emite ${formatTons(d.co2PerCapitaT)} de CO₂ al año, $vs que el promedio nacional (${formatTons(nationalCo2)}). La fuente principal es ${d.mainEmissionSource.label.lowercase(es)}."
        }
        MapMetric.RISK -> riskMeaning(d, kid)
        MapMetric.AIR_QUALITY -> airRecommendation(d, kid)
    }

    private fun riskMeaning(d: StateEnvironmentalData, kid: Boolean) = when (d.mainRisk) {
        ClimateRisk.SEQUIA ->
            if (kid) "Cada vez llueve menos aquí. ¡Cierra la llave mientras te lavas los dientes!"
            else "El calentamiento alarga las sequías. Cuidar el agua en casa y captar lluvia ayuda a que alcance para todos."
        ClimateRisk.CALOR ->
            if (kid) "Hay días de muchísimo calor. Toma agua, busca la sombra y ayuda a plantar árboles."
            else "Las ondas de calor serán más frecuentes. Árboles, sombra y no desperdiciar energía en horas pico protegen a tu familia."
        ClimateRisk.INUNDACION ->
            if (kid) "Llueve muy fuerte y el agua se junta. ¡Tira la basura en su lugar para que no tape las coladeras!"
            else "Las lluvias intensas aumentan. La basura tapa drenajes y causa inundaciones: sepárala y llévala a su lugar."
        ClimateRisk.HURACANES ->
            if (kid) "Con el mar más caliente, los huracanes son más fuertes. Pregunta en casa cuál es su plan si llega uno."
            else "Mares más calientes hacen huracanes más fuertes. Ten un plan familiar de emergencia y apoya el cuidado de manglares."
        ClimateRisk.INCENDIOS ->
            if (kid) "Con calor y sequía el pasto se quema fácil. Nunca juegues con fuego y avisa si ves humo."
            else "Más calor y sequía significan más incendios. No quemes basura ni pasto y reporta el humo al 911."
    }

    /** Recomendación de salud por calidad del aire, con versión para peques. */
    fun airRecommendation(d: StateEnvironmentalData, kid: Boolean): String = when {
        d.aqi <= 50 ->
            if (kid) "¡El aire está limpio! Sal a jugar y respira profundo."
            else "Buen momento para moverte sin auto: caminar o usar la bici mejora el aire y no suelta CO₂."
        d.aqi <= 100 ->
            if (kid) "El aire está regular. Puedes jugar afuera, pero toma descansos."
            else "Aire regular. Si tienes asma o eres adulto mayor, evita el ejercicio intenso afuera. No quemes basura u hojas."
        d.aqi <= 150 ->
            if (kid) "El aire no está bien hoy. Mejor juega adentro un rato."
            else "Aire malo para grupos sensibles. Comparte el auto o usa transporte público: mejora el aire y baja tus emisiones."
        else ->
            if (kid) "¡El aire está muy sucio! Quédate adentro con tu familia."
            else "Aire muy malo. Evita estar afuera, cierra ventanas y deja el auto en casa si puedes."
    }

    /** Tema de lecciones de la app que ayuda con lo que muestra el modo. */
    fun topic(d: StateEnvironmentalData, metric: MapMetric): String = when (metric) {
        MapMetric.WARMING -> "energia"
        MapMetric.EMISSIONS -> d.mainEmissionSource.topic
        MapMetric.RISK -> d.mainRisk.topic
        MapMetric.AIR_QUALITY -> "aire"
    }

    /** Pregunta lista para Brote. */
    fun question(d: StateEnvironmentalData, metric: MapMetric): String = when (metric) {
        MapMetric.WARMING -> "¿Qué puede hacer mi familia para frenar el calentamiento en ${d.name}?"
        MapMetric.EMISSIONS -> "¿Cómo podemos reducir las emisiones de ${d.mainEmissionSource.label.lowercase(es)} en ${d.name}?"
        MapMetric.RISK -> "¿Cómo se prepara mi familia para ${d.mainRisk.label.lowercase(es)} en ${d.name}?"
        MapMetric.AIR_QUALITY -> "La calidad del aire en ${d.name} es ${aqiCategory(d.aqi).lowercase(es)}. ¿Qué podemos hacer hoy?"
    }
}

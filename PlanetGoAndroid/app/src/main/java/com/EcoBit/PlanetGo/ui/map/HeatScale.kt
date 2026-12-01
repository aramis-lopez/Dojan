package com.EcoBit.PlanetGo.ui.map

import androidx.compose.ui.graphics.Color
import com.EcoBit.PlanetGo.data.environment.MexRegion
import com.EcoBit.PlanetGo.data.environment.MexicoStates
import com.EcoBit.PlanetGo.data.environment.StateEnvironmentalData
import kotlin.math.roundToInt

/** Indicador que se ve en el mapa. */
enum class MapMetric(val label: String) {
    REGIONS("Regiones"),
    TEMPERATURE("Temperatura"),
    AIR_QUALITY("Aire (ICA)"),
}

data class LegendBand(val label: String, val color: Color)

/** Colores, alturas y recomendaciones según el valor de cada estado. */
object HeatScale {

    private val Cold = Color(0xFF2F86E0)
    private val Mild = Color(0xFF35C46B)
    private val Warm = Color(0xFFFF9A2E)
    private val Hot = Color(0xFFE5484D)

    private val AqiGood = Color(0xFF35C46B)
    private val AqiModerate = Color(0xFFFFD23F)
    private val AqiBad = Color(0xFFFF8A3D)
    private val AqiVeryBad = Color(0xFF8E3FB5)

    /** Color de "nuestro estado" (Hidalgo) en el modo Regiones. */
    val HomeColor = Color(0xFFF2B630)

    fun regionColor(r: MexRegion): Color = when (r) {
        MexRegion.NOROESTE -> Color(0xFFD9884A)
        MexRegion.NORTE -> Color(0xFFCDA64C)
        MexRegion.NORESTE -> Color(0xFFA8B653)
        MexRegion.OCCIDENTE -> Color(0xFF5EAB7A)
        MexRegion.CENTRO -> Color(0xFF4AA2B8)
        MexRegion.SUR -> Color(0xFF6378C6)
        MexRegion.GOLFO -> Color(0xFF9064D0)
        MexRegion.PENINSULA -> Color(0xFFCC5DA4)
    }

    fun legend(metric: MapMetric): List<LegendBand> = when (metric) {
        MapMetric.REGIONS ->
            MexRegion.entries.map { LegendBand(it.label, regionColor(it)) } +
                LegendBand("Hidalgo (nuestro estado)", HomeColor)
        MapMetric.TEMPERATURE -> listOf(
            LegendBand("< 15°", Cold), LegendBand("15–24°", Mild), LegendBand("25–32°", Warm), LegendBand("> 32°", Hot),
        )
        MapMetric.AIR_QUALITY -> listOf(
            LegendBand("0–50", AqiGood), LegendBand("51–100", AqiModerate), LegendBand("101–150", AqiBad), LegendBand("> 150", AqiVeryBad),
        )
    }

    fun temperatureColor(t: Double): Color = when {
        t < 15.0 -> Cold
        t < 25.0 -> Mild
        t <= 32.0 -> Warm
        else -> Hot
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

    /** Color de un estado; [d] puede faltar mientras cargan los datos (solo afecta Temperatura/ICA). */
    fun color(id: String, d: StateEnvironmentalData?, metric: MapMetric): Color? = when (metric) {
        MapMetric.REGIONS ->
            if (id == MexicoStates.HOME_STATE_ID) HomeColor
            else MexicoStates.byId(id)?.region?.let(::regionColor)
        MapMetric.TEMPERATURE -> d?.let { temperatureColor(it.temperatureC) }
        MapMetric.AIR_QUALITY -> d?.let { aqiColor(it.aqi) }
    }

    fun color(d: StateEnvironmentalData, metric: MapMetric): Color = color(d.id, d, metric) ?: Color.Gray

    /**
     * Altura normalizada 0..1. En Regiones todos miden lo mismo (Hidalgo sobresale);
     * en Temperatura/ICA, más calor o peor aire = estado más alto.
     */
    fun height(id: String, d: StateEnvironmentalData?, metric: MapMetric): Float = when (metric) {
        MapMetric.REGIONS -> if (id == MexicoStates.HOME_STATE_ID) 0.35 else 0.12
        MapMetric.TEMPERATURE -> d?.let { (it.temperatureC + 5.0) / 45.0 } ?: 0.05
        MapMetric.AIR_QUALITY -> d?.let { it.aqi / 200.0 } ?: 0.05
    }.toFloat().coerceIn(0f, 1f)

    fun formatTemp(t: Double) = "${t.roundToInt()}°C"

    /** Texto corto para la etiqueta flotante: "Pachuca, Hidalgo • 15°C | ICA: 96". */
    fun label(d: StateEnvironmentalData) = "${d.capital}, ${d.name} • ${formatTemp(d.temperatureC)} | ICA: ${d.aqi}"

    /** Recomendación de salud según el aire y la temperatura, con versión para peques. */
    fun recommendation(d: StateEnvironmentalData, kid: Boolean): String {
        val air = when {
            d.aqi <= 50 ->
                if (kid) "¡El aire está limpio! Sal a jugar y respira profundo."
                else "Buen momento para actividades al aire libre: camina o usa la bici en lugar del auto."
            d.aqi <= 100 ->
                if (kid) "El aire está regular. Puedes jugar afuera, pero toma descansos."
                else "Aire regular. Si tienes asma o eres adulto mayor, reduce el ejercicio intenso afuera. Evita quemar basura u hojas."
            d.aqi <= 150 ->
                if (kid) "El aire no está bien hoy. Mejor juega adentro un rato."
                else "Aire malo para grupos sensibles. Limita el ejercicio al aire libre y comparte el auto o usa transporte público."
            else ->
                if (kid) "¡El aire está muy sucio! Quédate adentro con tu familia."
                else "Aire muy malo. Evita estar al aire libre, cierra ventanas y no quemes residuos."
        }
        val heat = when {
            d.temperatureC > 32 -> if (kid) " Hace mucho calor: toma agua seguido." else " Hace mucho calor: hidrátate y evita el sol de 12 a 16 h."
            d.temperatureC < 10 -> if (kid) " Hace frío: ¡abrígate bien!" else " Hace frío: abrígate antes de prender el calentador."
            else -> ""
        }
        return air + heat
    }
}

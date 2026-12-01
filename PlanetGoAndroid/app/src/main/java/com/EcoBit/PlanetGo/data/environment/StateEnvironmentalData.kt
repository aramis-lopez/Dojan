package com.EcoBit.PlanetGo.data.environment

import java.text.Normalizer

/** Contaminante que más pesa en el índice de calidad del aire. */
enum class Pollutant(val label: String, val unit: String) {
    PM25("PM2.5", "µg/m³"),
    PM10("PM10", "µg/m³"),
    O3("O₃", "µg/m³"),
}

/**
 * De dónde sale la mayor parte del CO₂ del estado.
 * [topic] es el tema de lecciones de la app que enseña a reducirlo.
 */
enum class EmissionSource(val label: String, val topic: String) {
    TRANSPORTE("Transporte", "aire"),
    ELECTRICIDAD("Electricidad", "energia"),
    INDUSTRIA("Industria", "energia"),
    PETROLEO("Petróleo y gas", "energia"),
    CAMPO("Campo y ganado", "suelo"),
}

/** Impacto del cambio climático que más amenaza al estado; [topic] = lección para adaptarse. */
enum class ClimateRisk(val label: String, val topic: String) {
    SEQUIA("Sequía", "agua"),
    CALOR("Ondas de calor", "energia"),
    INUNDACION("Inundaciones", "suelo"),
    HURACANES("Huracanes", "agua"),
    INCENDIOS("Incendios forestales", "aire"),
}

/**
 * Estado de la República (catálogo fijo).
 *
 * [id] coincide con el contorno en `assets/mexico_states.json` (p. ej. "Nuevo_Leon").
 * [aliases] son otros nombres aceptados para el mismo estado.
 * [latitude]/[longitude] son los de la capital: sirven para pedir los datos a una API.
 */
data class MexicanState(
    val id: String,
    val name: String,
    val capital: String,
    val latitude: Double,
    val longitude: Double,
    val aliases: List<String> = emptyList(),
)

/** Lectura ambiental de un estado en un momento dado. */
data class StateEnvironmentalData(
    val id: String,
    val name: String,
    val capital: String,
    val latitude: Double,
    val longitude: Double,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidity: Int,
    /** Índice de calidad del aire (escala AQI de EE. UU., 0–500). */
    val aqi: Int,
    val pm25: Double,
    val pm10: Double,
    val o3: Double,
    val mainPollutant: Pollutant,
    /** Cuánto más caliente está el último año que el promedio 1991–2020 (°C). */
    val tempAnomalyC: Double,
    /** Toneladas de CO₂ equivalente por habitante al año. */
    val co2PerCapitaT: Double,
    val mainEmissionSource: EmissionSource,
    val mainRisk: ClimateRisk,
    /** Nivel del riesgo principal: 1 bajo · 2 medio · 3 alto · 4 muy alto. */
    val riskLevel: Int,
    val updatedAt: Long,
    /** Periodo real usado para [tempAnomalyC] (ERA5 vía Open-Meteo); null = dato de ejemplo. */
    val warmingFrom: java.time.LocalDate? = null,
    val warmingTo: java.time.LocalDate? = null,
) {
    val warmingIsReal: Boolean get() = warmingFrom != null && warmingTo != null
}

object MexicoStates {

    /** "Nuestro estado": se marca con un pin y su propio color en el mapa. */
    const val HOME_STATE_ID = "Hidalgo"

    val all: List<MexicanState> = listOf(
        MexicanState("Aguascalientes", "Aguascalientes", "Aguascalientes", 21.88, -102.29),
        MexicanState("Baja_California", "Baja California", "Mexicali", 32.62, -115.45),
        MexicanState("Baja_California_Sur", "Baja California Sur", "La Paz", 24.14, -110.31),
        MexicanState("Campeche", "Campeche", "San Francisco de Campeche", 19.85, -90.53),
        MexicanState("Coahuila", "Coahuila", "Saltillo", 25.42, -101.00, listOf("Coahuila_de_Zaragoza")),
        MexicanState("Colima", "Colima", "Colima", 19.24, -103.72),
        MexicanState("Chiapas", "Chiapas", "Tuxtla Gutiérrez", 16.75, -93.12),
        MexicanState("Chihuahua", "Chihuahua", "Chihuahua", 28.63, -106.07),
        MexicanState("CDMX", "Ciudad de México", "Ciudad de México", 19.43, -99.13, listOf("Ciudad_de_Mexico", "Distrito_Federal")),
        MexicanState("Durango", "Durango", "Victoria de Durango", 24.02, -104.66),
        MexicanState("Guanajuato", "Guanajuato", "Guanajuato", 21.02, -101.26),
        MexicanState("Guerrero", "Guerrero", "Chilpancingo", 17.55, -99.50),
        MexicanState("Hidalgo", "Hidalgo", "Pachuca", 20.12, -98.73),
        MexicanState("Jalisco", "Jalisco", "Guadalajara", 20.67, -103.35),
        MexicanState("Estado_de_Mexico", "Estado de México", "Toluca", 19.29, -99.66, listOf("Mexico", "EdoMex")),
        MexicanState("Michoacan", "Michoacán", "Morelia", 19.70, -101.19, listOf("Michoacan_de_Ocampo")),
        MexicanState("Morelos", "Morelos", "Cuernavaca", 18.92, -99.23),
        MexicanState("Nayarit", "Nayarit", "Tepic", 21.50, -104.89),
        MexicanState("Nuevo_Leon", "Nuevo León", "Monterrey", 25.69, -100.32),
        MexicanState("Oaxaca", "Oaxaca", "Oaxaca de Juárez", 17.07, -96.73),
        MexicanState("Puebla", "Puebla", "Puebla de Zaragoza", 19.04, -98.21),
        MexicanState("Queretaro", "Querétaro", "Santiago de Querétaro", 20.59, -100.39),
        MexicanState("Quintana_Roo", "Quintana Roo", "Chetumal", 18.50, -88.30),
        MexicanState("San_Luis_Potosi", "San Luis Potosí", "San Luis Potosí", 22.15, -100.98),
        MexicanState("Sinaloa", "Sinaloa", "Culiacán", 24.81, -107.39),
        MexicanState("Sonora", "Sonora", "Hermosillo", 29.07, -110.96),
        MexicanState("Tabasco", "Tabasco", "Villahermosa", 17.99, -92.93),
        MexicanState("Tamaulipas", "Tamaulipas", "Ciudad Victoria", 23.74, -99.15),
        MexicanState("Tlaxcala", "Tlaxcala", "Tlaxcala", 19.32, -98.24),
        MexicanState("Veracruz", "Veracruz", "Xalapa", 19.54, -96.91, listOf("Veracruz_de_Ignacio_de_la_Llave")),
        MexicanState("Yucatan", "Yucatán", "Mérida", 20.97, -89.62),
        MexicanState("Zacatecas", "Zacatecas", "Zacatecas", 22.77, -102.58),
    )

    fun byId(id: String?): MexicanState? = all.firstOrNull { it.id == id }

    private val byKey: Map<String, MexicanState> = buildMap {
        all.forEach { s -> (listOf(s.id, s.name) + s.aliases).forEach { put(normalize(it), s) } }
    }

    /** Busca un estado por nombre de nodo, nombre o alias (sin importar acentos, mayúsculas o "_"). */
    fun find(nodeOrName: String?): MexicanState? = nodeOrName?.let { byKey[normalize(it)] }

    /** "Nuevo_León " → "nuevoleon". */
    fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]"), "")
}

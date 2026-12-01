package com.EcoBit.PlanetGo.data.environment

import java.text.Normalizer

/** Contaminante que más pesa en el índice de calidad del aire. */
enum class Pollutant(val label: String, val unit: String) {
    PM25("PM2.5", "µg/m³"),
    PM10("PM10", "µg/m³"),
    O3("O₃", "µg/m³"),
}

/** Regiones del mapa (modo "Regiones"). */
enum class MexRegion(val label: String) {
    NOROESTE("Noroeste"),
    NORTE("Norte"),
    NORESTE("Noreste"),
    OCCIDENTE("Occidente"),
    CENTRO("Centro"),
    SUR("Sur"),
    GOLFO("Golfo"),
    PENINSULA("Península de Yucatán"),
}

/**
 * Estado de la República (catálogo fijo).
 *
 * [id] es exactamente el nombre del nodo en `assets/mexico.glb` (p. ej. "Nuevo_Leon").
 * [aliases] son otros nombres de nodo aceptados para el mismo estado.
 * [latitude]/[longitude] son los de la capital: sirven para pedir los datos a una API
 * y para acomodar el mapa 3D de respaldo cuando no hay modelo.
 */
data class MexicanState(
    val id: String,
    val name: String,
    val capital: String,
    val latitude: Double,
    val longitude: Double,
    val region: MexRegion,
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
    val updatedAt: Long,
)

object MexicoStates {

    /** "Nuestro estado": se marca con un pin y su propio color en el mapa. */
    const val HOME_STATE_ID = "Hidalgo"

    val all: List<MexicanState> = listOf(
        MexicanState("Aguascalientes", "Aguascalientes", "Aguascalientes", 21.88, -102.29, MexRegion.CENTRO),
        MexicanState("Baja_California", "Baja California", "Mexicali", 32.62, -115.45, MexRegion.NOROESTE),
        MexicanState("Baja_California_Sur", "Baja California Sur", "La Paz", 24.14, -110.31, MexRegion.NOROESTE),
        MexicanState("Campeche", "Campeche", "San Francisco de Campeche", 19.85, -90.53, MexRegion.PENINSULA),
        MexicanState("Coahuila", "Coahuila", "Saltillo", 25.42, -101.00, MexRegion.NORESTE, listOf("Coahuila_de_Zaragoza")),
        MexicanState("Colima", "Colima", "Colima", 19.24, -103.72, MexRegion.OCCIDENTE),
        MexicanState("Chiapas", "Chiapas", "Tuxtla Gutiérrez", 16.75, -93.12, MexRegion.SUR),
        MexicanState("Chihuahua", "Chihuahua", "Chihuahua", 28.63, -106.07, MexRegion.NORTE),
        MexicanState("CDMX", "Ciudad de México", "Ciudad de México", 19.43, -99.13, MexRegion.CENTRO, listOf("Ciudad_de_Mexico", "Distrito_Federal")),
        MexicanState("Durango", "Durango", "Victoria de Durango", 24.02, -104.66, MexRegion.NORTE),
        MexicanState("Guanajuato", "Guanajuato", "Guanajuato", 21.02, -101.26, MexRegion.CENTRO),
        MexicanState("Guerrero", "Guerrero", "Chilpancingo", 17.55, -99.50, MexRegion.SUR),
        MexicanState("Hidalgo", "Hidalgo", "Pachuca", 20.12, -98.73, MexRegion.CENTRO),
        MexicanState("Jalisco", "Jalisco", "Guadalajara", 20.67, -103.35, MexRegion.OCCIDENTE),
        MexicanState("Estado_de_Mexico", "Estado de México", "Toluca", 19.29, -99.66, MexRegion.CENTRO, listOf("Mexico", "EdoMex")),
        MexicanState("Michoacan", "Michoacán", "Morelia", 19.70, -101.19, MexRegion.OCCIDENTE, listOf("Michoacan_de_Ocampo")),
        MexicanState("Morelos", "Morelos", "Cuernavaca", 18.92, -99.23, MexRegion.CENTRO),
        MexicanState("Nayarit", "Nayarit", "Tepic", 21.50, -104.89, MexRegion.OCCIDENTE),
        MexicanState("Nuevo_Leon", "Nuevo León", "Monterrey", 25.69, -100.32, MexRegion.NORESTE),
        MexicanState("Oaxaca", "Oaxaca", "Oaxaca de Juárez", 17.07, -96.73, MexRegion.SUR),
        MexicanState("Puebla", "Puebla", "Puebla de Zaragoza", 19.04, -98.21, MexRegion.CENTRO),
        MexicanState("Queretaro", "Querétaro", "Santiago de Querétaro", 20.59, -100.39, MexRegion.CENTRO),
        MexicanState("Quintana_Roo", "Quintana Roo", "Chetumal", 18.50, -88.30, MexRegion.PENINSULA),
        MexicanState("San_Luis_Potosi", "San Luis Potosí", "San Luis Potosí", 22.15, -100.98, MexRegion.CENTRO),
        MexicanState("Sinaloa", "Sinaloa", "Culiacán", 24.81, -107.39, MexRegion.NOROESTE),
        MexicanState("Sonora", "Sonora", "Hermosillo", 29.07, -110.96, MexRegion.NOROESTE),
        MexicanState("Tabasco", "Tabasco", "Villahermosa", 17.99, -92.93, MexRegion.GOLFO),
        MexicanState("Tamaulipas", "Tamaulipas", "Ciudad Victoria", 23.74, -99.15, MexRegion.NORESTE),
        MexicanState("Tlaxcala", "Tlaxcala", "Tlaxcala", 19.32, -98.24, MexRegion.CENTRO),
        MexicanState("Veracruz", "Veracruz", "Xalapa", 19.54, -96.91, MexRegion.GOLFO, listOf("Veracruz_de_Ignacio_de_la_Llave")),
        MexicanState("Yucatan", "Yucatán", "Mérida", 20.97, -89.62, MexRegion.PENINSULA),
        MexicanState("Zacatecas", "Zacatecas", "Zacatecas", 22.77, -102.58, MexRegion.CENTRO),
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

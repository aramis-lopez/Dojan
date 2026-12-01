package com.EcoBit.PlanetGo.data.environment

import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Fuente de datos ambientales por estado.
 *
 * La pantalla y la capa 3D solo conocen esta interfaz: para usar una API real basta con
 * otra implementación (por ejemplo `OpenMeteoEnvironmentalRepository`) y pasarla al MapViewModel.
 */
interface EnvironmentalRepository {
    /** Devuelve una lectura por cada uno de los 32 estados. Puede lanzar excepción si falla la red. */
    suspend fun fetchAll(): List<StateEnvironmentalData>
}

/**
 * Datos de prueba realistas (primeros días de diciembre, mediodía).
 * Cada llamada mueve un poco los valores para simular lecturas en tiempo real.
 */
class MockEnvironmentalRepository(
    private val random: Random = Random.Default,
    private val simulatedLatencyMs: Long = 350,
) : EnvironmentalRepository {

    private data class Reading(
        val temp: Double, val feels: Double, val humidity: Int,
        val aqi: Int, val pm25: Double, val pm10: Double, val o3: Double, val main: Pollutant,
    )

    private val base: Map<String, Reading> = mapOf(
        "Aguascalientes" to Reading(19.0, 18.0, 34, 58, 17.2, 38.0, 61.0, Pollutant.PM25),
        "Baja_California" to Reading(16.0, 15.0, 41, 112, 39.8, 96.0, 44.0, Pollutant.PM25),
        "Baja_California_Sur" to Reading(24.0, 24.0, 58, 28, 6.5, 21.0, 52.0, Pollutant.O3),
        "Campeche" to Reading(28.0, 31.0, 72, 31, 7.8, 24.0, 48.0, Pollutant.O3),
        "Coahuila" to Reading(12.0, 10.0, 38, 74, 23.1, 61.0, 55.0, Pollutant.PM10),
        "Colima" to Reading(27.0, 29.0, 63, 35, 9.1, 27.0, 50.0, Pollutant.O3),
        "Chiapas" to Reading(26.0, 27.0, 66, 47, 12.4, 33.0, 58.0, Pollutant.PM25),
        "Chihuahua" to Reading(8.0, 5.0, 29, 81, 26.0, 72.0, 40.0, Pollutant.PM10),
        "CDMX" to Reading(17.0, 17.0, 45, 132, 48.5, 88.0, 118.0, Pollutant.O3),
        "Durango" to Reading(13.0, 12.0, 33, 52, 15.0, 40.0, 57.0, Pollutant.PM25),
        "Guanajuato" to Reading(18.0, 17.0, 37, 89, 30.2, 70.0, 66.0, Pollutant.PM25),
        "Guerrero" to Reading(24.0, 25.0, 55, 44, 11.8, 30.0, 49.0, Pollutant.PM25),
        "Hidalgo" to Reading(15.0, 13.0, 52, 96, 33.4, 79.0, 71.0, Pollutant.PM25),
        "Jalisco" to Reading(21.0, 21.0, 44, 104, 37.0, 82.0, 75.0, Pollutant.PM25),
        "Estado_de_Mexico" to Reading(13.0, 11.0, 50, 118, 42.1, 91.0, 84.0, Pollutant.PM25),
        "Michoacan" to Reading(19.0, 19.0, 46, 63, 19.0, 45.0, 60.0, Pollutant.PM25),
        "Morelos" to Reading(23.0, 23.0, 48, 71, 21.9, 50.0, 88.0, Pollutant.O3),
        "Nayarit" to Reading(23.0, 24.0, 60, 38, 10.2, 26.0, 47.0, Pollutant.PM25),
        "Nuevo_Leon" to Reading(18.0, 17.0, 55, 147, 52.3, 141.0, 62.0, Pollutant.PM10),
        "Oaxaca" to Reading(22.0, 22.0, 47, 41, 11.0, 29.0, 54.0, Pollutant.PM25),
        "Puebla" to Reading(16.0, 15.0, 49, 93, 31.8, 74.0, 79.0, Pollutant.PM25),
        "Queretaro" to Reading(17.0, 16.0, 39, 79, 24.6, 63.0, 70.0, Pollutant.PM10),
        "Quintana_Roo" to Reading(28.0, 32.0, 76, 24, 5.2, 18.0, 42.0, Pollutant.O3),
        "San_Luis_Potosi" to Reading(16.0, 15.0, 36, 67, 20.3, 55.0, 58.0, Pollutant.PM10),
        "Sinaloa" to Reading(26.0, 27.0, 61, 46, 12.9, 34.0, 51.0, Pollutant.PM25),
        "Sonora" to Reading(20.0, 19.0, 32, 55, 15.6, 48.0, 60.0, Pollutant.PM10),
        "Tabasco" to Reading(29.0, 34.0, 79, 49, 13.5, 36.0, 45.0, Pollutant.PM25),
        "Tamaulipas" to Reading(21.0, 21.0, 64, 61, 18.4, 49.0, 53.0, Pollutant.PM25),
        "Tlaxcala" to Reading(14.0, 12.0, 51, 76, 23.7, 58.0, 73.0, Pollutant.PM25),
        "Veracruz" to Reading(20.0, 20.0, 82, 42, 11.5, 31.0, 46.0, Pollutant.PM25),
        "Yucatan" to Reading(29.0, 33.0, 70, 36, 9.4, 28.0, 55.0, Pollutant.O3),
        "Zacatecas" to Reading(11.0, 9.0, 31, 48, 13.6, 39.0, 59.0, Pollutant.PM25),
    )

    override suspend fun fetchAll(): List<StateEnvironmentalData> {
        delay(simulatedLatencyMs)
        val now = System.currentTimeMillis()
        return MexicoStates.all.map { s ->
            val r = base.getValue(s.id)
            val dT = random.nextDouble(-0.8, 0.8)
            val aqi = (r.aqi + random.nextInt(-5, 6)).coerceIn(0, 500)
            val factor = aqi / r.aqi.toDouble()
            StateEnvironmentalData(
                id = s.id, name = s.name, capital = s.capital, latitude = s.latitude, longitude = s.longitude,
                temperatureC = (r.temp + dT).round1(),
                feelsLikeC = (r.feels + dT).round1(),
                humidity = (r.humidity + random.nextInt(-2, 3)).coerceIn(0, 100),
                aqi = aqi,
                pm25 = (r.pm25 * factor).round1(),
                pm10 = (r.pm10 * factor).round1(),
                o3 = (r.o3 * factor).round1(),
                mainPollutant = r.main,
                updatedAt = now,
            )
        }
    }

    private fun Double.round1() = (this * 10).roundToInt() / 10.0
}

package com.EcoBit.PlanetGo.data

import kotlin.math.roundToInt

/**
 * Frases en lenguaje sencillo para que cada número de la app diga algo:
 * de dónde sale, qué significa y qué hacer con él.
 */
object Explain {

    private fun personas(q: Map<String, String>) = when (q["personas"]) { "2" -> "1 a 2 personas"; "6" -> "5 o más personas"; else -> "3 a 4 personas" }
    private fun luzRango(q: Map<String, String>) = when (q["luz"]) {
        "300" -> "menos de $300"; "800" -> "entre $300 y $800"; "1500" -> "entre $800 y $1,500"; "2500" -> "más de $1,500"; else -> "unos $800"
    }

    /** Explica de dónde sale el número de cada categoría de la huella. */
    fun partWhy(part: FootprintPart, quiz: Map<String, String>, receipts: List<Receipt>, month: String, f: Factors): String {
        val rs = Footprint.receiptsFor(part.key, java.time.YearMonth.parse(month), receipts)
        if (!part.estimated && rs.isNotEmpty()) {
            val r = rs.first()
            val per = if (r.bimonthly) " (tu recibo es bimestral, lo dividimos entre 2)" else ""
            return when (part.key) {
                Receipt.LUZ -> {
                    val kwh = (if (r.quantity > 0) r.quantity else r.amount / f.pesosPerKwh) * (if (r.bimonthly) 0.5 else 1.0)
                    "De tu recibo de ${Footprint.formatPesos(r.amount)}: unos ${kwh.roundToInt()} kWh al mes × 0.44 kg por kWh$per."
                }
                Receipt.TRANSPORTE -> "De tu gasto en gasolina de ${Footprint.formatPesos(r.amount)}: cada litro quemado suelta unos 2.3 kg de CO₂$per."
                Receipt.AGUA -> "De tu recibo de agua de ${Footprint.formatPesos(r.amount)}: la energía para bombearla y tratarla$per."
                Receipt.GAS -> "De tu gas LP de ${Footprint.formatPesos(r.amount)}: cada litro quemado suelta unos 1.6 kg de CO₂$per."
                else -> "Calculado con tus recibos."
            }
        }
        return when (part.key) {
            Receipt.LUZ -> "Estimado: dijiste que pagas ${luzRango(quiz)} de luz al bimestre. Sube tu recibo para usar tus kWh reales."
            Receipt.TRANSPORTE -> when (quiz["transporte"]) {
                "auto" -> "Estimado: te mueves casi siempre en auto (calculamos unos 20 km al día). Sube tus tickets de gasolina para afinarlo."
                "camion" -> "Estimado: te mueves en camión o metro; al ir muchas personas juntas, tu parte es pequeña."
                else -> "Te mueves en bici o a pie: casi no generas CO₂ al transportarte. ¡Excelente!"
            }
            Receipt.AGUA -> "Estimado: duchas de unos ${quiz["ducha"] ?: "10"} minutos para ${personas(quiz)}, más el agua de cocina y escusado."
            "basura" -> when (quiz["basura"]) {
                "siempre" -> "Estimado: separan siempre, así que poca comida llega al relleno sanitario. ¡Bien hecho!"
                "aveces" -> "Estimado: separan a veces. Los restos de comida en el relleno sueltan metano, que calienta mucho."
                else -> "Estimado: aún no separan. Los restos de comida en el relleno sueltan metano; compostarlos baja este número."
            }
            else -> "Estimado con tus respuestas del registro."
        }
    }

    /** Tema de lecciones que ayuda a bajar cada categoría. */
    fun topicFor(key: String) = when (key) { Receipt.LUZ, Receipt.GAS -> "energia"; Receipt.TRANSPORTE -> "aire"; Receipt.AGUA -> "agua"; else -> "suelo" }

    fun levelMeaning(level: String) = when (level) {
        "Bajo" -> "Menos que una casa típica"
        "Medio" -> "Parecido a una casa típica"
        else -> "Más que una casa típica: aquí hay buen ahorro posible"
    }

    /** Disparador de consejos según la categoría. */
    fun triggerFor(key: String) = when (key) { Receipt.LUZ, Receipt.GAS -> "luz"; Receipt.AGUA -> "agua"; Receipt.TRANSPORTE -> "auto"; else -> "basura" }
}

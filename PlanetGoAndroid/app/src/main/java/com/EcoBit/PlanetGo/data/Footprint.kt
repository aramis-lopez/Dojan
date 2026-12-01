package com.EcoBit.PlanetGo.data

import java.time.YearMonth
import kotlin.math.roundToInt

/** Una categoría de la huella mensual (kg de CO₂). */
data class FootprintPart(val key: String, val label: String, val icon: String, val kg: Double, val estimated: Boolean)

data class MonthFootprint(val month: YearMonth, val parts: List<FootprintPart>) {
    val total get() = parts.sumOf { it.kg }
    val hasReal get() = parts.any { !it.estimated }
    val trees get() = total * 12 / 22.0
}

/**
 * Cálculo de la huella de carbono del hogar.
 * Usa los recibos capturados; si falta alguno, lo estima con las respuestas del quiz inicial.
 * Factores: CRE 2023 (0.438 kg CO₂/kWh), gasolina y gas LP aproximados por peso gastado.
 */
object Footprint {

    fun receiptKg(r: Receipt, f: Factors): Double {
        val monthly = if (r.bimonthly) 0.5 else 1.0
        val kg = when (r.type) {
            Receipt.LUZ -> {
                val kwh = if (r.quantity > 0) r.quantity else r.amount / f.pesosPerKwh
                kwh * f.kgPerKwh
            }
            Receipt.AGUA -> {
                val m3 = if (r.quantity > 0) r.quantity else r.amount / f.pesosPerM3Water
                m3 * 1000 * f.kgPerLiterWater
            }
            Receipt.GAS -> if (r.quantity > 0) r.quantity * 1.6 else r.amount * f.kgPerPesoGasLP
            Receipt.TRANSPORTE -> if (r.quantity > 0) r.quantity * 2.31 else r.amount * f.kgPerPesoGasoline
            else -> 0.0
        }
        return kg * monthly
    }

    private fun persons(quiz: Map<String, String>) = quiz["personas"]?.toIntOrNull() ?: 3

    /** Estimaciones desde el quiz (kg/mes). */
    fun estimate(key: String, quiz: Map<String, String>, f: Factors): Double = when (key) {
        Receipt.LUZ -> {
            val bimestral = quiz["luz"]?.toDoubleOrNull() ?: 800.0
            val pesosMes = bimestral * 0.55 / 2
            pesosMes / f.pesosPerKwh * f.kgPerKwh
        }
        Receipt.TRANSPORTE -> when (quiz["transporte"]) {
            "auto" -> f.kgCarPerMonth
            "camion" -> f.kgBusPerMonth
            else -> 0.0
        }
        Receipt.AGUA -> {
            val min = quiz["ducha"]?.toDoubleOrNull() ?: 10.0
            val liters = (min * 10 + 60) * 30 * persons(quiz)
            liters * f.kgPerLiterWater
        }
        "basura" -> {
            val factor = when (quiz["basura"]) { "siempre" -> 0.25; "aveces" -> 0.4; else -> 0.6 }
            persons(quiz) * 0.9 * 30 * factor / 2.5
        }
        else -> 0.0
    }

    /**
     * Recibos de un tipo que cuentan para [month]: los del propio mes; si no hay, el recibo bimestral del mes anterior
     * (un recibo de CFE cubre dos meses). Así nunca se suman dos recibos para el mismo periodo.
     */
    fun receiptsFor(type: String, month: YearMonth, receipts: List<Receipt>): List<Receipt> {
        val own = receipts.filter { it.type == type && it.month == month.toString() }
        if (own.isNotEmpty()) return own
        return receipts.filter { it.type == type && it.bimonthly && it.month == month.minusMonths(1).toString() }
    }

    fun forMonth(month: YearMonth, receipts: List<Receipt>, quiz: Map<String, String>, f: Factors, estimateMissing: Boolean = true): MonthFootprint {
        val hasGas = receiptsFor(Receipt.GAS, month, receipts).isNotEmpty()
        fun part(key: String, label: String, icon: String): FootprintPart? {
            val rs = receiptsFor(key, month, receipts)
            return when {
                rs.isNotEmpty() -> FootprintPart(key, label, icon, rs.sumOf { receiptKg(it, f) }, estimated = false)
                estimateMissing -> FootprintPart(key, label, icon, estimate(key, quiz, f), estimated = true)
                else -> null
            }
        }
        val parts = listOfNotNull(
            part(Receipt.LUZ, "Luz", "bulb"),
            part(Receipt.TRANSPORTE, "Coche", "car"),
            part(Receipt.AGUA, "Agua", "drop"),
            if (hasGas) part(Receipt.GAS, "Gas", "fire") else null,
            if (estimateMissing) FootprintPart("basura", "Basura", "trash", estimate("basura", quiz, f), estimated = true) else null,
        ).filter { it.kg > 0.05 || !it.estimated }
        return MonthFootprint(month, parts)
    }

    /** Orden recomendado de temas según lo que más pesa en su huella. */
    fun topicPriority(quiz: Map<String, String>, f: Factors): List<String> {
        val scores = mapOf(
            "energia" to estimate(Receipt.LUZ, quiz, f) + 5,
            "aire" to estimate(Receipt.TRANSPORTE, quiz, f),
            "agua" to estimate(Receipt.AGUA, quiz, f) * 8,
            "suelo" to estimate("basura", quiz, f),
        )
        return scores.entries.sortedByDescending { it.value }.map { it.key }
    }

    fun formatKg(kg: Double): String = if (kg >= 10) kg.roundToInt().toString() else String.format("%.1f", kg)
    fun formatPesos(p: Double): String = "$" + String.format("%,d", p.roundToInt())
}

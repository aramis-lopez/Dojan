package com.EcoBit.PlanetGo.data

import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

/**
 * Modelo de datos en Firestore:
 *  families/{uid}                 -> Family (perfiles, ajustes, aprobaciones, cupones)
 *  families/{uid}/receipts/{id}   -> Receipt (recibos de luz, agua, gas y transporte)
 *  devices/{deviceCode}           -> lecturas de los medidores (escritas por el simulador web)
 *  events/{id}                    -> eventos públicos (opcional, si no hay se usan los de content.json)
 */
data class Profile(
    val id: String = UUID.randomUUID().toString().take(8),
    val name: String,
    val role: String = ROLE_KID,
    val colorIndex: Int = 0,
    val age: Int = 0,
    val xp: Int = 0,
    val stars: Int = 0,
    val streak: Int = 0,
    val lastActiveDay: String = "",
    val progress: Map<String, Int> = emptyMap(),
    val quizDone: Boolean = false,
    val favoriteTopic: String = "",
    val lessonsDone: Int = 0,
    val scans: Int = 0,
    val missionDay: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** Id del avatar (ver "avatars" en content.json); vacío = inicial con color. */
    val avatar: String = "",
) {
    val isKid get() = role == ROLE_KID
    val initial get() = name.trim().firstOrNull()?.uppercase() ?: "?"

    /** Racha visible: si no jugó ayer ni hoy, la racha se muestra en 0 (sin castigos ni mensajes negativos). */
    fun visibleStreak(today: LocalDate = LocalDate.now()): Int {
        val last = runCatching { LocalDate.parse(lastActiveDay) }.getOrNull() ?: return 0
        return if (last == today || last == today.minusDays(1)) streak else 0
    }

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id, "name" to name, "role" to role, "colorIndex" to colorIndex, "age" to age,
        "xp" to xp, "stars" to stars, "streak" to streak, "lastActiveDay" to lastActiveDay,
        "progress" to progress, "quizDone" to quizDone, "favoriteTopic" to favoriteTopic,
        "lessonsDone" to lessonsDone, "scans" to scans, "missionDay" to missionDay, "createdAt" to createdAt, "avatar" to avatar,
    )

    companion object {
        const val ROLE_PARENT = "parent"
        const val ROLE_KID = "kid"

        @Suppress("UNCHECKED_CAST")
        fun from(m: Map<String, Any?>): Profile = Profile(
            id = m["id"] as? String ?: UUID.randomUUID().toString().take(8),
            name = m["name"] as? String ?: "",
            role = m["role"] as? String ?: ROLE_KID,
            colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
            age = (m["age"] as? Number)?.toInt() ?: 0,
            xp = (m["xp"] as? Number)?.toInt() ?: 0,
            stars = (m["stars"] as? Number)?.toInt() ?: 0,
            streak = (m["streak"] as? Number)?.toInt() ?: 0,
            lastActiveDay = m["lastActiveDay"] as? String ?: "",
            progress = (m["progress"] as? Map<String, Any?>)?.mapValues { (it.value as? Number)?.toInt() ?: 0 } ?: emptyMap(),
            quizDone = m["quizDone"] as? Boolean ?: false,
            favoriteTopic = m["favoriteTopic"] as? String ?: "",
            lessonsDone = (m["lessonsDone"] as? Number)?.toInt() ?: 0,
            scans = (m["scans"] as? Number)?.toInt() ?: 0,
            missionDay = m["missionDay"] as? String ?: "",
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
            avatar = m["avatar"] as? String ?: "",
        )
    }
}

data class Approval(
    val id: String = UUID.randomUUID().toString().take(8),
    val profileId: String,
    val profileName: String,
    val text: String,
    val xp: Int,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toMap(): Map<String, Any> = mapOf("id" to id, "profileId" to profileId, "profileName" to profileName, "text" to text, "xp" to xp, "createdAt" to createdAt)

    companion object {
        fun from(m: Map<String, Any?>) = Approval(
            m["id"] as? String ?: "", m["profileId"] as? String ?: "", m["profileName"] as? String ?: "",
            m["text"] as? String ?: "", (m["xp"] as? Number)?.toInt() ?: 10, (m["createdAt"] as? Number)?.toLong() ?: 0L,
        )
    }
}

data class RedeemedCoupon(
    val id: String = UUID.randomUUID().toString().take(8),
    val couponId: String,
    val code: String,
    val redeemedAt: Long,
    val expiresAt: Long,
) {
    fun toMap(): Map<String, Any> = mapOf("id" to id, "couponId" to couponId, "code" to code, "redeemedAt" to redeemedAt, "expiresAt" to expiresAt)

    companion object {
        fun from(m: Map<String, Any?>) = RedeemedCoupon(
            m["id"] as? String ?: "", m["couponId"] as? String ?: "", m["code"] as? String ?: "",
            (m["redeemedAt"] as? Number)?.toLong() ?: 0L, (m["expiresAt"] as? Number)?.toLong() ?: 0L,
        )
    }
}

data class Family(
    val id: String,
    val name: String = "",
    val profiles: List<Profile> = emptyList(),
    val quiz: Map<String, String> = emptyMap(),
    val onboarded: Boolean = false,
    val premium: Boolean = false,
    val premiumSince: Long = 0,
    val deviceCode: String = "",
    val sensorsRequested: Boolean = false,
    val kidsChatEnabled: Boolean = true,
    val pinHash: String = "",
    val approvals: List<Approval> = emptyList(),
    val coupons: List<RedeemedCoupon> = emptyList(),
    val spentStars: Int = 0,
    val rsvp: List<String> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val parent get() = profiles.firstOrNull { !it.isKid }
    val kids get() = profiles.filter { it.isKid }
    val familyStars get() = (profiles.sumOf { it.stars } - spentStars).coerceAtLeast(0)
    fun profile(id: String?) = profiles.firstOrNull { it.id == id }

    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "profiles" to profiles.associate { it.id to it.toMap() },
        "quiz" to quiz,
        "onboarded" to onboarded,
        "premium" to premium,
        "premiumSince" to premiumSince,
        "deviceCode" to deviceCode,
        "sensorsRequested" to sensorsRequested,
        "kidsChatEnabled" to kidsChatEnabled,
        "pinHash" to pinHash,
        "approvals" to approvals.map { it.toMap() },
        "coupons" to coupons.map { it.toMap() },
        "spentStars" to spentStars,
        "rsvp" to rsvp,
        "updatedAt" to System.currentTimeMillis(),
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun from(id: String, m: Map<String, Any?>): Family = Family(
            id = id,
            name = m["name"] as? String ?: "",
            profiles = ((m["profiles"] as? Map<String, Any?>)?.values ?: emptyList())
                .mapNotNull { (it as? Map<String, Any?>)?.let(Profile::from) }
                .sortedWith(compareBy({ it.isKid }, { it.createdAt })),
            quiz = (m["quiz"] as? Map<String, Any?>)?.mapValues { it.value.toString() } ?: emptyMap(),
            onboarded = m["onboarded"] as? Boolean ?: false,
            premium = m["premium"] as? Boolean ?: false,
            premiumSince = (m["premiumSince"] as? Number)?.toLong() ?: 0L,
            deviceCode = m["deviceCode"] as? String ?: "",
            sensorsRequested = m["sensorsRequested"] as? Boolean ?: false,
            kidsChatEnabled = m["kidsChatEnabled"] as? Boolean ?: true,
            pinHash = m["pinHash"] as? String ?: "",
            approvals = (m["approvals"] as? List<Any?>)?.mapNotNull { (it as? Map<String, Any?>)?.let(Approval::from) } ?: emptyList(),
            coupons = (m["coupons"] as? List<Any?>)?.mapNotNull { (it as? Map<String, Any?>)?.let(RedeemedCoupon::from) } ?: emptyList(),
            spentStars = (m["spentStars"] as? Number)?.toInt() ?: 0,
            rsvp = (m["rsvp"] as? List<Any?>)?.mapNotNull { it as? String } ?: emptyList(),
            updatedAt = (m["updatedAt"] as? Number)?.toLong() ?: 0L,
        )
    }
}

/** Recibo capturado: luz, agua, gas o transporte. */
data class Receipt(
    val id: String = UUID.randomUUID().toString().take(10),
    val type: String,
    val month: String = YearMonth.now().toString(),
    val amount: Double = 0.0,
    val quantity: Double = 0.0,
    val bimonthly: Boolean = false,
    val kg: Double = 0.0,
    val note: String = "",
    val fromAi: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id, "type" to type, "month" to month, "amount" to amount, "quantity" to quantity,
        "bimonthly" to bimonthly, "kg" to kg, "note" to note, "fromAi" to fromAi, "createdAt" to createdAt,
    )

    companion object {
        const val LUZ = "luz"; const val AGUA = "agua"; const val GAS = "gas"; const val TRANSPORTE = "transporte"
        val types = listOf(LUZ, AGUA, GAS, TRANSPORTE)

        fun from(m: Map<String, Any?>) = Receipt(
            id = m["id"] as? String ?: "",
            type = m["type"] as? String ?: LUZ,
            month = m["month"] as? String ?: YearMonth.now().toString(),
            amount = (m["amount"] as? Number)?.toDouble() ?: 0.0,
            quantity = (m["quantity"] as? Number)?.toDouble() ?: 0.0,
            bimonthly = m["bimonthly"] as? Boolean ?: false,
            kg = (m["kg"] as? Number)?.toDouble() ?: 0.0,
            note = m["note"] as? String ?: "",
            fromAi = m["fromAi"] as? Boolean ?: false,
            createdAt = (m["createdAt"] as? Number)?.toLong() ?: 0L,
        )

        fun label(type: String) = when (type) {
            LUZ -> "Luz"; AGUA -> "Agua"; GAS -> "Gas"; TRANSPORTE -> "Transporte"; else -> type
        }
        fun icon(type: String) = when (type) {
            LUZ -> "bulb"; AGUA -> "drop"; GAS -> "fire"; TRANSPORTE -> "car"; else -> "leaf"
        }
        fun unit(type: String) = when (type) {
            LUZ -> "kWh"; AGUA -> "m³"; GAS -> "litros"; TRANSPORTE -> "litros"; else -> ""
        }
    }
}

/** Lecturas de los medidores IoT (simulador web en Vercel). */
data class DayReading(val day: String, val kwh: Double, val liters: Double)

data class SensorState(
    val connected: Boolean = false,
    val waterTodayL: Double = 0.0,
    val flowLpm: Double = 0.0,
    val powerTodayKwh: Double = 0.0,
    val watts: Double = 0.0,
    val history: List<DayReading> = emptyList(),
    val updatedAt: Long = 0,
) {
    /** El simulador manda latidos cada pocos segundos. */
    val live get() = connected && System.currentTimeMillis() - updatedAt < 30_000

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun from(m: Map<String, Any?>?): SensorState {
            if (m == null) return SensorState()
            val water = m["water"] as? Map<String, Any?> ?: emptyMap()
            val power = m["power"] as? Map<String, Any?> ?: emptyMap()
            val hist = (m["history"] as? Map<String, Any?> ?: emptyMap()).mapNotNull { (day, v) ->
                val d = v as? Map<String, Any?> ?: return@mapNotNull null
                DayReading(day, (d["kwh"] as? Number)?.toDouble() ?: 0.0, (d["liters"] as? Number)?.toDouble() ?: 0.0)
            }.sortedBy { it.day }
            return SensorState(
                connected = true,
                waterTodayL = (water["todayLiters"] as? Number)?.toDouble() ?: 0.0,
                flowLpm = (water["flowLpm"] as? Number)?.toDouble() ?: 0.0,
                powerTodayKwh = (power["todayKwh"] as? Number)?.toDouble() ?: 0.0,
                watts = (power["watts"] as? Number)?.toDouble() ?: 0.0,
                history = hist,
                updatedAt = (m["updatedAt"] as? Number)?.toLong() ?: 0L,
            )
        }
    }
}

data class ChatMessage(val fromUser: Boolean, val text: String, val id: String = UUID.randomUUID().toString())

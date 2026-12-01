package com.EcoBit.PlanetGo.ai

import android.graphics.Bitmap
import com.EcoBit.PlanetGo.data.ChatMessage
import com.EcoBit.PlanetGo.data.Content
import com.EcoBit.PlanetGo.data.EcoEvent
import com.EcoBit.PlanetGo.data.Lesson
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import org.json.JSONObject

/** Contexto que Brote recibe en cada conversación para responder de forma personal. */
data class BroteContext(
    val profileName: String,
    val kid: Boolean,
    val familyName: String,
    val quiz: Map<String, String>,
    val footprintSummary: String,
    val events: List<EcoEvent>,
    val premium: Boolean,
)

/** Recomendación: qué hacer, por qué aplica a esta casa y cómo hacerlo. */
data class AiTip(val title: String, val detail: String, val pesosMes: Int, val kgMes: Double, val why: String = "")
data class AiAnalysis(val summary: String, val tips: List<AiTip>, val highlights: List<String> = emptyList())
data class AiReceipt(val type: String, val amount: Double, val quantity: Double, val bimonthly: Boolean, val month: String?)

/**
 * Brote, el amigo virtual. Usa Gemini a través de Firebase AI Logic (no hay API keys en la app).
 * Activa "Firebase AI Logic" con la Gemini Developer API en la consola de Firebase.
 * Si la IA no está disponible, responde con conocimiento local para que la demo nunca se quede muda.
 */
object BroteAI {

    private val es = java.util.Locale.forLanguageTag("es-MX")

    /** "2026-12-05" -> "sábado 5 de diciembre". */
    fun prettyDate(iso: String): String = runCatching {
        val d = java.time.LocalDate.parse(iso)
        "${d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, es)} ${d.dayOfMonth} de ${d.month.getDisplayName(java.time.format.TextStyle.FULL, es)}"
    }.getOrDefault(iso)

    /** Se prueban en orden; el primero que responda se recuerda. */
    private val MODELS = listOf("gemini-3.6-flash", "gemini-3.5-flash", "gemini-2.5-flash")
    @Volatile private var workingModel: String? = null

    private fun persona(ctx: BroteContext): String = buildString {
        append("Eres Brote, un arbolito verde, alegre y amable, mascota de la app PlanetGo (ODS 13: Acción por el clima). ")
        append("Hablas español de México, con frases cortas y cálidas. Nunca asustas ni culpas: motivas con pasos pequeños y positivos. ")
        if (ctx.kid) {
            append("Hablas con ${ctx.profileName}, un niño o niña. Usa palabras muy sencillas, máximo 3 frases, ejemplos de juego y algún emoji. ")
            append("No pidas datos personales, no menciones dinero ni temas de adultos. Si preguntan algo fuera de cuidar el planeta, redirige con cariño. ")
        } else {
            append("Hablas con ${ctx.profileName}, adulto de la familia ${ctx.familyName}. Da consejos prácticos con ahorro en pesos y CO₂ evitado. Máximo 5 frases. ")
        }
        append("Temas: separar residuos (botes: orgánicos verde, reciclables azul, no reciclables gris, manejo especial naranja), segundos usos de residuos, ")
        append("ahorro de luz, agua y gas, transporte, campañas de reciclaje y puntos de acopio. ")
        if (ctx.quiz.isNotEmpty()) append("Rutina de la familia: ${ctx.quiz.entries.joinToString { "${it.key}=${it.value}" }}. ")
        if (ctx.footprintSummary.isNotBlank()) append("Huella del hogar: ${ctx.footprintSummary}. ")
        if (ctx.events.isNotEmpty()) {
            append("Eventos y campañas cercanas en PlanetGo: ")
            append(ctx.events.take(6).joinToString("; ") { "${it.title} el ${prettyDate(it.date)} a las ${it.time} en ${it.place}" })
            append(". Si preguntan dónde llevar residuos, recomienda estos eventos o centros de acopio de su municipio. ")
        }
        append("No inventes direcciones exactas.")
    }

    private fun model(system: String, json: Boolean, name: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = name,
            generationConfig = generationConfig {
                temperature = 0.7f
                if (json) responseMimeType = "application/json"
            },
            systemInstruction = content { text(system) },
        )

    private suspend fun <T> withModel(system: String, json: Boolean, block: suspend (GenerativeModel) -> T): T {
        val candidates = workingModel?.let { listOf(it) + (MODELS - it) } ?: MODELS
        var last: Throwable? = null
        for (name in candidates) {
            try {
                return block(model(system, json, name)).also { workingModel = name }
            } catch (t: Throwable) {
                last = t
            }
        }
        throw last ?: IllegalStateException("IA no disponible")
    }

    suspend fun reply(ctx: BroteContext, history: List<ChatMessage>, message: String): String = runCatching {
        withModel(persona(ctx), json = false) { m ->
            val chat = m.startChat(history.takeLast(12).map { msg ->
                content(role = if (msg.fromUser) "user" else "model") { text(msg.text) }
            })
            chat.sendMessage(message).text?.trim().orEmpty().ifBlank { error("vacío") }
        }
    }.getOrElse { fallbackReply(message, ctx) }

    /** Lección hecha a la medida (mismo esquema JSON que content.json). */
    suspend fun personalLesson(ctx: BroteContext, topic: String, topicTitle: String): Lesson? = runCatching {
        val audience = if (ctx.kid) "kid" else "adult"
        val prompt = """
            Crea una micro-lección de 1 a 2 minutos sobre "$topicTitle" para ${if (ctx.kid) "un niño de primaria (lenguaje muy sencillo)" else "un adulto en México (incluye ahorro en pesos)"}.
            Personalízala con su rutina. Empieza con una tarjeta que enseñe un concepto nuevo (no repitas lo obvio) y luego 4 ejercicios para practicarlo.
            Responde SOLO JSON con este esquema:
            {"id":"ai-$topic","topic":"$topic","audience":"$audience","title":"(máx 4 palabras)","icon":"leaf",
             "habit":{"text":"hábito concreto","pesosMes":entero,"kgMes":número},
             "exercises":[ {"type":"info","title":"(máx 5 palabras)","text":"explicación clara de 2 o 3 frases con un dato concreto","icon":"..."},
               y después 4 ejercicios mezclando estos tipos:
               {"type":"choice","prompt":"...","options":[{"text":"...","icon":"..."},{"text":"...","icon":"..."},{"text":"...","icon":"..."}],"answer":0,"explain":"..."},
               {"type":"truefalse","prompt":"...","answer":true,"explain":"..."},
               {"type":"swipe","prompt":"¿Ahorra o gasta?","card":{"text":"...","icon":"..."},"left":"Ahorra","right":"Gasta","answer":"left","explain":"..."}
             ]}
            Íconos permitidos: plug,bulb,sun,tv,fridge,washer,fan,bolt,drop,shower,faucet,toilet,bucket,car,bus,bike,walk,tree,leaf,wind,smoke,cloud,fire,factory,trash,recycle,battery,bottle,box,paper,apple,can,glass,shirt,shoe,bag,cup,seed,worm,fish,money,clock,home,plant,earth,heart,tools,store,phone.
            Varía la posición de la respuesta correcta. Explicaciones positivas de máximo 15 palabras.
        """.trimIndent()
        val text = withModel(persona(ctx), json = true) { it.generateContent(prompt).text.orEmpty() }
        Content.parseLesson(JSONObject(cleanJson(text))).copy(id = "ai-$topic-${System.currentTimeMillis()}", topic = topic, audience = audience, personalized = true)
            .takeIf { it.graded >= 3 }
    }.getOrNull()

    /** Premium: lee la foto de un recibo y extrae los datos. */
    suspend fun readReceipt(ctx: BroteContext, photo: Bitmap): AiReceipt? = runCatching {
        val prompt = """
            Analiza esta foto de un recibo mexicano (CFE luz, agua, gas LP o ticket de gasolina).
            Responde SOLO JSON: {"type":"luz|agua|gas|transporte","amount":total en pesos,"quantity":consumo (kWh, m3 o litros, 0 si no aparece),"bimonthly":true si el periodo es bimestral,"month":"AAAA-MM del fin del periodo o null"}
        """.trimIndent()
        val text = withModel(persona(ctx), json = true) { m -> m.generateContent(content { image(photo); text(prompt) }).text.orEmpty() }
        val o = JSONObject(cleanJson(text))
        AiReceipt(
            o.optString("type", "luz"), o.optDouble("amount", 0.0), o.optDouble("quantity", 0.0),
            o.optBoolean("bimonthly", false), o.optString("month").takeIf { it.matches(Regex("\\d{4}-\\d{2}")) },
        )
    }.getOrNull()

    /** Premium: análisis de rutina y consumo con recomendaciones de doble resultado ($ y CO₂). */
    suspend fun analyzeMonth(ctx: BroteContext, dataSummary: String): AiAnalysis? = runCatching {
        val prompt = """
            Datos reales de este hogar: $dataSummary
            Haz un análisis CONCRETO y fácil de entender para una familia sin conocimientos técnicos:
            - "summary": 2 frases que digan cuál es su mayor fuente de CO₂ y qué significa, usando sus números (kg, pesos, días). Tono positivo, sin culpas.
            - "highlights": 3 hallazgos cortos y específicos con números (ej. "El martes usaron 11.8 kWh, casi el doble de su promedio de 6.4").
            - "tips": 3 recomendaciones opcionales; cada una con "title" (acción concreta, máx 7 palabras), "why" (por qué aplica a ESTE hogar citando sus datos),
              "detail" (cómo hacerlo paso a paso, máx 25 palabras), "pesosMes" (ahorro mensual estimado, entero) y "kgMes" (CO₂ evitado al mes).
            No inventes datos que no estén arriba; si faltan, dilo y sugiere subir recibos o conectar medidores.
            Responde SOLO JSON: {"summary":"...","highlights":["..."],"tips":[{"title":"...","why":"...","detail":"...","pesosMes":0,"kgMes":0}]}
        """.trimIndent()
        val text = withModel(persona(ctx), json = true) { it.generateContent(prompt).text.orEmpty() }
        val o = JSONObject(cleanJson(text))
        val tips = o.optJSONArray("tips")
        AiAnalysis(
            o.optString("summary"),
            (0 until (tips?.length() ?: 0)).map { i ->
                val t = tips!!.getJSONObject(i)
                AiTip(t.optString("title"), t.optString("detail"), t.optInt("pesosMes"), t.optDouble("kgMes", 0.0), t.optString("why"))
            },
            o.optJSONArray("highlights")?.let { h -> (0 until h.length()).map { h.getString(it) } } ?: emptyList(),
        ).takeIf { it.summary.isNotBlank() }
    }.getOrNull()

    private fun cleanJson(s: String): String {
        val start = s.indexOf('{'); val end = s.lastIndexOf('}')
        return if (start >= 0 && end > start) s.substring(start, end + 1) else s
    }

    /** Respuestas locales cuando no hay conexión con la IA. */
    fun fallbackReply(message: String, ctx: BroteContext): String {
        val m = message.lowercase()
        val nextEvent = ctx.events.firstOrNull()
        return when {
            "pila" in m || "bater" in m ->
                if (ctx.kid) "¡Las pilas nunca van a la basura! 🔋 Pídele a un adulto que las guarde en un frasco y las lleven a un punto de acopio."
                else "Nunca a la basura: guárdalas en un frasco con tapa y llévalas a un punto de acopio.${nextEvent?.let { " Por cierto, hay \"${it.title}\" el ${prettyDate(it.date)} en ${it.place}." } ?: ""}"
            "campa" in m || "evento" in m || "dónde" in m || "donde" in m || "acopio" in m ->
                if (nextEvent != null) "¡Hay campañas cerca! La próxima es \"${nextEvent.title}\" el ${prettyDate(nextEvent.date)} a las ${nextEvent.time} en ${nextEvent.place}. Revisa la pestaña Eventos para ver todas. 🌱"
                else "Revisa la pestaña Eventos: ahí aparecen las campañas de reciclaje y acopio cercanas."
            "botella" in m || "pet" in m || "plást" in m || "plast" in m ->
                "Con una botella PET puedes hacer una maceta, un comedero para aves o un regador. Si no la vas a reusar: vacía, aplastada y al bote de reciclables. ♻️"
            "cart" in m || "caja" in m -> "El cartón sirve para organizadores, casitas o semilleros. Si lo reciclas, aplánalo y que esté seco. 📦"
            "ropa" in m || "zapato" in m -> "Si aún sirve, dónala o intercámbiala. Si no, conviértela en trapos o bolsas de tela. 👕"
            "vidrio" in m || "frasco" in m -> "Los frascos son geniales para guardar semillas, especias o hacer floreros. El vidrio se recicla infinitas veces. 🫙"
            "lata" in m || "metal" in m -> "Las latas pueden ser portalápices o macetas. Para reciclarlas, enjuágalas y aplástalas. 🥫"
            "idea" in m || "reus" in m || "recicl" in m ->
                "Algunas ideas: botellas → macetas, frascos → organizadores, cartón → juguetes, cáscaras → composta. ¿Qué residuo tienes a la mano? Escanéalo y te digo más. 🌿"
            "luz" in m || "energ" in m || "cfe" in m ->
                if (ctx.kid) "¡Apaga la luz al salir y desconecta cargadores! Así cazas fantasmas de energía. 👻💡"
                else "Tres pasos rápidos: focos LED, multicontacto apagado de noche y lavadora con carga completa. Pueden ahorrarte más de $150 al mes."
            "agua" in m || "ducha" in m || "fuga" in m ->
                if (ctx.kid) "Cierra la llave al cepillarte y báñate lo que dura una canción. 🎵💧"
                else "Duchas de 5 minutos y revisar fugas del escusado pueden ahorrarte unos $90 al mes y miles de litros."
            "compost" in m || "orgán" in m || "organ" in m ->
                "Para empezar una composta: un bote con tapa, capas de cáscaras y hojas secas, y moverla cada semana. Nada de carne ni lácteos. 🪱"
            "hola" in m || "hey" in m -> "¡Hola, ${ctx.profileName}! 🌳 Pregúntame sobre reciclaje, ahorro o campañas cerca de ti."
            else -> if (ctx.kid) "¡Qué buena pregunta! 🌱 Te puedo ayudar a separar basura, ahorrar agua y luz. ¿Probamos con el escáner?"
            else "Te puedo ayudar con reciclaje, segundos usos, ahorro de luz y agua, o campañas cercanas. ¿Sobre qué quieres saber?"
        }
    }
}

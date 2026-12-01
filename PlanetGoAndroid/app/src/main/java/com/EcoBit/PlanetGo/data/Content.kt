package com.EcoBit.PlanetGo.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Contenido educativo compartido con iOS (assets/content.json).
 * Mantener ambos archivos idénticos: ../shared/content.json es la fuente.
 */
data class Topic(val id: String, val title: String, val icon: String)
data class Bin(val id: String, val title: String, val kidTitle: String, val icon: String, val desc: String = "")
data class Habit(val text: String, val pesosMes: Int, val kgMes: Double)
data class CardItem(val text: String, val icon: String)
data class Option(val id: String, val text: String, val icon: String)
data class SortItem(val text: String, val icon: String, val bin: String)

sealed class Exercise {
    abstract val prompt: String
    abstract val explain: String

    data class Choice(override val prompt: String, val options: List<Option>, val answer: Int, override val explain: String) : Exercise()
    data class TrueFalse(override val prompt: String, val answer: Boolean, override val explain: String) : Exercise()
    data class Swipe(
        override val prompt: String, val card: CardItem, val left: String, val right: String,
        val answerLeft: Boolean, override val explain: String,
    ) : Exercise()
    data class Sort(override val prompt: String, val bins: List<String>, val items: List<SortItem>, override val explain: String) : Exercise()
    /** Tarjeta didáctica: Brote explica el concepto antes de practicar (no se califica). */
    data class Info(val title: String, val text: String, val icon: String) : Exercise() {
        override val prompt get() = title
        override val explain get() = ""
    }
}

data class Lesson(
    val id: String,
    val topic: String,
    val audience: String,
    val title: String,
    val icon: String,
    val habit: Habit,
    val exercises: List<Exercise>,
    val personalized: Boolean = false,
    val checkpoint: Boolean = false,
) {
    /** Ejercicios que sí se califican (sin tarjetas didácticas). */
    val graded get() = exercises.count { it !is Exercise.Info }
}

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<Option>,
    val knowledge: Boolean,
    val answer: String?,
    val explain: String?,
)

data class Mission(val id: String, val text: String, val icon: String, val topic: String, val xp: Int)
data class WasteInfo(
    val label: String, val name: String, val icon: String, val bin: String, val points: Int,
    val tip: String, val kidTip: String, val ideas: List<CardItem>,
)
data class Coupon(val id: String, val title: String, val longTitle: String, val partner: String, val icon: String, val validDays: Int)
data class EcoEvent(
    val id: String, val title: String, val date: String, val time: String, val place: String,
    val type: String, val description: String,
)
data class Tip(val id: String, val topic: String, val trigger: String, val title: String, val detail: String, val pesosMes: Int, val kgMes: Double)

data class Factors(
    val kgPerKwh: Double, val pesosPerKwh: Double, val kgPerLiterWater: Double, val pesosPerM3Water: Double,
    val kgPerPesoGasoline: Double, val kgPerPesoGasLP: Double, val kgPerTreeYear: Double,
    val kgCarPerMonth: Double, val kgBusPerMonth: Double,
)

data class Co2Source(val icon: String, val label: String, val text: String)
data class Co2Info(val what: String, val kidWhat: String, val footprint: String, val sources: List<Co2Source>, val kgPerKmCar: Double, val litersPerKg: Double)

/** Capa de un avatar: trazo SVG (viewBox 100x100) con relleno o contorno. */
data class AvatarLayer(val d: String, val fill: String?, val stroke: String?, val width: Float, val alpha: Float)
/** Avatar de perfil. Cada tema tiene dos: uno pensado para adultos y otro para peques (cualquiera puede elegir cualquiera). */
data class AvatarDef(val id: String, val name: String, val topic: String, val kid: Boolean, val bg: String, val blurb: String, val layers: List<AvatarLayer>)

class Content(
    val topics: List<Topic>,
    val bins: List<Bin>,
    val lessons: List<Lesson>,
    val adultQuiz: List<QuizQuestion>,
    val kidQuiz: List<QuizQuestion>,
    val missions: List<Mission>,
    val waste: List<WasteInfo>,
    val coupons: List<Coupon>,
    val events: List<EcoEvent>,
    val tips: List<Tip>,
    val factors: Factors,
    val co2: Co2Info,
    val avatars: List<AvatarDef> = emptyList(),
) {
    fun avatar(id: String): AvatarDef? = avatars.firstOrNull { it.id == id }

    /**
     * Avatar según el perfil que salió del registro: el tema con el que empieza su plan (adultos) o su tema favorito (peques).
     * Prefiere el del mismo tipo (adulto/peque) y evita repetir uno que ya use alguien de la familia.
     */
    fun pickAvatar(topic: String, kid: Boolean, taken: Collection<String> = emptyList()): String {
        val sameTopic = avatars.filter { it.topic == topic }.sortedBy { if (it.kid == kid) 0 else 1 }
        return (sameTopic.firstOrNull { it.id !in taken } ?: sameTopic.firstOrNull()
            ?: avatars.firstOrNull { it.id !in taken } ?: avatars.firstOrNull())?.id.orEmpty()
    }

    fun lessonsFor(topic: String, kid: Boolean): List<Lesson> =
        lessons.filter { it.topic == topic && it.audience == (if (kid) "kid" else "adult") }

    fun bin(id: String): Bin = bins.firstOrNull { it.id == id } ?: bins.first()
    fun waste(label: String): WasteInfo? = waste.firstOrNull { it.label.equals(label, ignoreCase = true) }
    fun topic(id: String): Topic = topics.firstOrNull { it.id == id } ?: topics.first()

    companion object {
        @Volatile private var cached: Content? = null

        fun load(context: Context): Content = cached ?: synchronized(this) {
            cached ?: parse(context.assets.open("content.json").bufferedReader().use { it.readText() }).also { cached = it }
        }

        fun parse(text: String): Content {
            val root = JSONObject(text)
            val f = root.getJSONObject("factors")
            return Content(
                topics = root.getJSONArray("topics").map { Topic(it.getString("id"), it.getString("title"), it.getString("icon")) },
                bins = root.getJSONArray("bins").map { Bin(it.getString("id"), it.getString("title"), it.getString("kidTitle"), it.getString("icon"), it.optString("desc")) },
                lessons = root.getJSONArray("lessons").map { parseLesson(it) },
                adultQuiz = root.getJSONArray("adultQuiz").map { parseQuiz(it) },
                kidQuiz = root.getJSONArray("kidQuiz").map { parseQuiz(it) },
                missions = root.getJSONArray("missions").map {
                    Mission(it.getString("id"), it.getString("text"), it.getString("icon"), it.getString("topic"), it.getInt("xp"))
                },
                waste = root.getJSONArray("waste").map {
                    WasteInfo(
                        it.getString("label"), it.getString("name"), it.getString("icon"), it.getString("bin"), it.getInt("points"),
                        it.getString("tip"), it.getString("kidTip"),
                        it.getJSONArray("ideas").map { i -> CardItem(i.getString("title"), i.getString("icon")) },
                    )
                },
                coupons = root.getJSONArray("coupons").map {
                    Coupon(it.getString("id"), it.getString("title"), it.getString("longTitle"), it.getString("partner"), it.getString("icon"), it.getInt("validDays"))
                },
                events = root.getJSONArray("events").map { parseEvent(it) },
                tips = root.getJSONArray("tips").map {
                    Tip(it.getString("id"), it.getString("topic"), it.getString("trigger"), it.getString("title"), it.getString("detail"), it.getInt("pesosMes"), it.getDouble("kgMes"))
                },
                factors = Factors(
                    f.getDouble("kgPerKwh"), f.getDouble("pesosPerKwh"), f.getDouble("kgPerLiterWater"), f.getDouble("pesosPerM3Water"),
                    f.getDouble("kgPerPesoGasoline"), f.getDouble("kgPerPesoGasLP"), f.getDouble("kgPerTreeYear"),
                    f.getDouble("kgCarPerMonth"), f.getDouble("kgBusPerMonth"),
                ),
                avatars = root.optJSONArray("avatars")?.map { a ->
                    AvatarDef(
                        a.getString("id"), a.getString("name"), a.getString("topic"), a.optBoolean("kid"), a.getString("bg"), a.optString("blurb"),
                        a.getJSONArray("layers").map { l ->
                            AvatarLayer(
                                l.getString("d"), l.optString("fill").ifBlank { null }, l.optString("stroke").ifBlank { null },
                                l.optDouble("w", 3.0).toFloat(), l.optDouble("a", 1.0).toFloat(),
                            )
                        },
                    )
                } ?: emptyList(),
                co2 = root.getJSONObject("co2").let { c ->
                    Co2Info(
                        c.getString("what"), c.getString("kidWhat"), c.getString("footprint"),
                        c.getJSONArray("sources").map { Co2Source(it.getString("icon"), it.getString("label"), it.getString("text")) },
                        c.optDouble("kgPerKmCar", 0.19), c.optDouble("litersPerKg", 500.0),
                    )
                },
            )
        }

        fun parseEvent(o: JSONObject) = EcoEvent(
            o.getString("id"), o.getString("title"), o.getString("date"), o.optString("time"),
            o.optString("place"), o.optString("type", "acopio"), o.optString("description"),
        )

        fun parseLesson(o: JSONObject): Lesson {
            val h = o.optJSONObject("habit")
            return Lesson(
                id = o.getString("id"),
                topic = o.getString("topic"),
                audience = o.optString("audience", "adult"),
                title = o.getString("title"),
                icon = o.optString("icon", "leaf"),
                habit = Habit(h?.optString("text") ?: "", h?.optInt("pesosMes") ?: 0, h?.optDouble("kgMes", 0.0) ?: 0.0),
                exercises = o.getJSONArray("exercises").map { parseExercise(it) }.filterNotNull(),
                checkpoint = o.optBoolean("checkpoint", false),
            )
        }

        fun parseExercise(o: JSONObject): Exercise? = runCatching {
            val explain = o.optString("explain")
            when (o.getString("type")) {
                "choice" -> {
                    // Se barajan las opciones para que la respuesta correcta no esté siempre en el mismo lugar.
                    val opts = o.getJSONArray("options").mapIndexed { i, it -> Option(i.toString(), it.getString("text"), it.optString("icon", "leaf")) }
                    val correct = opts.getOrNull(o.getInt("answer")) ?: opts.first()
                    val shuffled = opts.shuffled()
                    Exercise.Choice(o.getString("prompt"), shuffled, shuffled.indexOf(correct), explain)
                }
                "info" -> Exercise.Info(o.getString("title"), o.getString("text"), o.optString("icon", "leaf"))
                "truefalse" -> Exercise.TrueFalse(o.getString("prompt"), o.getBoolean("answer"), explain)
                "swipe" -> {
                    val c = o.getJSONObject("card")
                    Exercise.Swipe(
                        o.getString("prompt"), CardItem(c.getString("text"), c.optString("icon", "leaf")),
                        o.optString("left", "Ahorra"), o.optString("right", "Gasta"),
                        o.getString("answer") == "left", explain,
                    )
                }
                "sort" -> Exercise.Sort(
                    o.getString("prompt"),
                    o.getJSONArray("bins").let { a -> (0 until a.length()).map { a.getString(it) } },
                    o.getJSONArray("items").map { SortItem(it.getString("text"), it.optString("icon", "trash"), it.getString("bin")) },
                    explain,
                )
                else -> null
            }
        }.getOrNull()

        private fun parseQuiz(o: JSONObject) = QuizQuestion(
            o.getString("id"), o.getString("prompt"),
            o.getJSONArray("options").map { Option(it.getString("id"), it.getString("text"), it.optString("icon", "leaf")) },
            o.optBoolean("knowledge", false),
            if (o.has("answer")) o.getString("answer") else null,
            if (o.has("explain")) o.getString("explain") else null,
        )
    }
}

inline fun <T> JSONArray.map(block: (JSONObject) -> T): List<T> = (0 until length()).map { block(getJSONObject(it)) }
inline fun <T> JSONArray.mapIndexed(block: (Int, JSONObject) -> T): List<T> = (0 until length()).map { block(it, getJSONObject(it)) }

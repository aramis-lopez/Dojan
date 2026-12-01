package com.EcoBit.PlanetGo

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.EcoBit.PlanetGo.ai.AiAnalysis
import com.EcoBit.PlanetGo.ai.AiReceipt
import com.EcoBit.PlanetGo.ai.BroteAI
import com.EcoBit.PlanetGo.ai.BroteContext
import com.EcoBit.PlanetGo.data.Approval
import com.EcoBit.PlanetGo.data.AuthState
import com.EcoBit.PlanetGo.data.ChatMessage
import com.EcoBit.PlanetGo.data.Content
import com.EcoBit.PlanetGo.data.Coupon
import com.EcoBit.PlanetGo.data.Family
import com.EcoBit.PlanetGo.data.Footprint
import com.EcoBit.PlanetGo.data.MonthFootprint
import com.EcoBit.PlanetGo.data.Lesson
import com.EcoBit.PlanetGo.data.Profile
import com.EcoBit.PlanetGo.data.Receipt
import com.EcoBit.PlanetGo.data.RedeemedCoupon
import com.EcoBit.PlanetGo.data.Repository
import com.EcoBit.PlanetGo.ml.Prediction
import com.EcoBit.PlanetGo.ml.WasteClassifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** Resultado al terminar una lección (pantalla "¡Bien hecho!"). */
data class LessonReward(
    val xp: Int, val pesosMes: Int, val kgMes: Double, val streak: Int, val streakUp: Boolean, val topicDone: Boolean, val kid: Boolean,
    val lessonTitle: String = "", val topic: String = "", val habit: String = "", val correct: Int = 0, val total: Int = 0,
    val checkpoint: Boolean = false, val practice: Boolean = false, val nextTitle: String? = null,
)

data class ScanResult(val predictions: List<Prediction>, val photo: Bitmap?)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    companion object { const val PRACTICE = -1 }

    val content: Content = Content.load(app)
    val repo = Repository(app, content)

    val authState = repo.authState
    val family = repo.family
    val familyLoaded = repo.familyLoaded
    val receipts = repo.receipts
    val sensors = repo.sensors
    val events = repo.events

    private val _profileId = MutableStateFlow(repo.savedProfileId)
    val profileId: StateFlow<String?> = _profileId.asStateFlow()

    val profile: StateFlow<Profile?> = combine(family, _profileId) { f, id -> f?.profile(id) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _chat = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chat: StateFlow<List<ChatMessage>> = _chat.asStateFlow()
    private val _typing = MutableStateFlow(false)
    val typing: StateFlow<Boolean> = _typing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()
    fun toast(text: String) { _message.value = text }
    fun clearMessage() { _message.value = null }

    // Estado transitorio de pantallas
    var activeLesson: Lesson? = null
    var lastReward: LessonReward? = null
    var lastScan: ScanResult? = null
    var openedCoupon: RedeemedCoupon? = null

    /** La voz de Brote (lee tarjetas y mensajes). */
    val voice = com.EcoBit.PlanetGo.ai.BroteVoice(app)
    val speaking = voice.speaking
    val voiceActive = voice.active
    val voiceWord = voice.word

    /** Brote dice [text] en voz alta (más lento para peques). */
    fun say(text: String) = voice.speak(text, kid = profile.value?.isKid == true)
    fun stopVoice() = voice.stop()
    private val spokenOnce = mutableSetOf<String>()
    /** Habla solo la primera vez por sesión (por ejemplo, el saludo de la misión del día). */
    fun sayOnce(key: String, text: String) { if (spokenOnce.add(key)) say(text) }
    fun muteVoiceToday() = voice.muteToday()
    fun setVoiceEnabled(on: Boolean) = voice.setEnabled(on)

    private val classifierDelegate = lazy { WasteClassifier(app) }
    private val classifier by classifierDelegate

    val today: String get() = LocalDate.now().toString()

    // region Sesión

    suspend fun signInWithGoogle(activity: Context): Result<Unit> = repo.signInWithGoogle(activity)
    fun startDemo() = repo.startDemo()
    fun signOut() { _profileId.value = null; _chat.value = emptyList(); repo.signOut() }

    fun selectProfile(id: String) {
        _profileId.value = id
        repo.savedProfileId = id
        _chat.value = emptyList()
    }

    fun displayNameHint(): String = (authState.value as? AuthState.SignedIn)?.displayName?.substringBefore(' ').orEmpty()

    // endregion

    // region Registro

    data class NewKid(val name: String, val age: Int)

    /** Avatar para quien termina el registro de adulto: el del tema con el que empieza su plan. */
    fun parentAvatarFor(quiz: Map<String, String>): String =
        content.pickAvatar(com.EcoBit.PlanetGo.data.Footprint.topicPriority(quiz, content.factors).firstOrNull() ?: "energia", kid = false)

    /** Avatar para un peque al terminar su juego de bienvenida: el de su tema favorito, sin repetir el de otro integrante. */
    fun kidAvatarFor(profileId: String, favoriteTopic: String): String {
        val f = family.value
        f?.profile(profileId)?.avatar?.takeIf { it.isNotBlank() }?.let { return it }
        val taken = f?.profiles?.filter { it.id != profileId }?.map { it.avatar }.orEmpty()
        return content.pickAvatar(favoriteTopic, kid = true, taken)
    }

    fun setAvatar(profileId: String, avatar: String) = repo.updateProfile(profileId) { it.copy(avatar = avatar) }

    fun createFamily(parentName: String, kids: List<NewKid>, quiz: Map<String, String>) {
        val uid = (authState.value as? AuthState.SignedIn)?.uid ?: return
        val now = System.currentTimeMillis()
        val parent = Profile(name = parentName.trim().ifBlank { "Yo" }, role = Profile.ROLE_PARENT, colorIndex = 0, quizDone = true, createdAt = now, avatar = parentAvatarFor(quiz))
        val kidProfiles = kids.filter { it.name.isNotBlank() }.mapIndexed { i, k ->
            Profile(name = k.name.trim(), role = Profile.ROLE_KID, colorIndex = i + 1, age = k.age, createdAt = now + i + 1)
        }
        val fam = Family(
            id = uid,
            name = "Familia de ${parent.name}",
            profiles = listOf(parent) + kidProfiles,
            quiz = quiz,
            onboarded = true,
        )
        repo.saveFamily(fam)
        selectProfile(parent.id)
    }

    fun addKid(name: String, age: Int) = repo.updateFamily { f ->
        val idx = (f.profiles.maxOfOrNull { it.colorIndex } ?: 0) + 1
        f.copy(profiles = f.profiles + Profile(name = name.trim(), role = Profile.ROLE_KID, colorIndex = idx, age = age))
    }

    fun renameProfile(id: String, name: String) = repo.updateProfile(id) { it.copy(name = name.trim()) }

    fun removeKid(id: String) = repo.updateFamily { f ->
        f.copy(profiles = f.profiles.filter { it.id != id }, approvals = f.approvals.filter { it.profileId != id })
    }

    fun completeKidQuiz(profileId: String, answers: Map<String, String>) {
        val fav = answers["k3"] ?: "energia"
        val avatar = kidAvatarFor(profileId, fav)
        repo.updateProfile(profileId) {
            it.copy(quizDone = true, favoriteTopic = fav, stars = it.stars + 10, xp = it.xp + 10, avatar = avatar)
        }
    }

    // endregion

    // region Aprendizaje

    /** Orden de temas: adulto según su huella; peque empieza por su tema favorito. */
    fun topicOrder(p: Profile?): List<String> {
        val base = content.topics.map { it.id }
        val f = family.value ?: return base
        return if (p?.isKid == true) {
            val fav = p.favoriteTopic.takeIf { it in base }
            if (fav != null) listOf(fav) + (base - fav) else base
        } else Footprint.topicPriority(f.quiz, content.factors)
    }

    /** El camino de cada tema son sus lecciones escritas a mano: 6 lecciones + un reto final. */
    fun nodeTitles(topic: String, kid: Boolean): List<String> = content.lessonsFor(topic, kid).map { it.title }
    fun nodeCount(topic: String, kid: Boolean) = content.lessonsFor(topic, kid).size
    fun isCheckpoint(topic: String, kid: Boolean, index: Int) = content.lessonsFor(topic, kid).getOrNull(index)?.checkpoint == true

    /**
     * Prepara la lección del nodo [index]. El índice [PRACTICE] es la práctica opcional creada por la IA:
     * si la IA no responde regresa null (nunca se repiten preguntas de otras lecciones).
     */
    suspend fun prepareLesson(topic: String, index: Int): Lesson? {
        val kid = profile.value?.isKid == true
        val lesson = if (index == PRACTICE) {
            BroteAI.personalLesson(broteContext(), topic, content.topic(topic).title)
        } else content.lessonsFor(topic, kid).getOrNull(index)
        activeLesson = lesson
        return lesson
    }

    fun completeLesson(lesson: Lesson, correct: Int, total: Int, nodeIndex: Int): LessonReward {
        val p = profile.value ?: return LessonReward(0, 0, 0.0, 0, false, false, false)
        val xp = 10 + correct * 2
        val todayDate = LocalDate.now()
        val last = runCatching { LocalDate.parse(p.lastActiveDay) }.getOrNull()
        val newStreak = when {
            last == todayDate -> p.streak.coerceAtLeast(1)
            last != null && ChronoUnit.DAYS.between(last, todayDate) == 1L -> p.streak + 1
            else -> 1
        }
        val count = nodeCount(lesson.topic, p.isKid)
        val prevProgress = p.progress[lesson.topic] ?: 0
        val newProgress = if (nodeIndex >= prevProgress) (nodeIndex + 1).coerceAtMost(count) else prevProgress
        repo.updateProfile(p.id) {
            it.copy(
                xp = it.xp + xp, stars = it.stars + xp, streak = newStreak, lastActiveDay = todayDate.toString(),
                progress = it.progress + (lesson.topic to newProgress), lessonsDone = it.lessonsDone + 1,
            )
        }
        val reward = LessonReward(
            xp, lesson.habit.pesosMes, lesson.habit.kgMes, newStreak,
            streakUp = last != todayDate, topicDone = newProgress == count && prevProgress < count, kid = p.isKid,
            lessonTitle = lesson.title, topic = lesson.topic, habit = lesson.habit.text, correct = correct, total = total,
            checkpoint = lesson.checkpoint, practice = nodeIndex == PRACTICE,
            nextTitle = if (nodeIndex >= 0) content.lessonsFor(lesson.topic, p.isKid).getOrNull(nodeIndex + 1)?.title else null,
        )
        lastReward = reward
        return reward
    }

    fun missionOfDay(): com.EcoBit.PlanetGo.data.Mission {
        val day = LocalDate.now().dayOfYear
        return content.missions[day % content.missions.size]
    }

    fun missionPending(p: Profile): Boolean = family.value?.approvals?.any { it.profileId == p.id } == true

    fun submitMission() {
        val p = profile.value ?: return
        val m = missionOfDay()
        repo.updateFamily { f ->
            f.copy(
                approvals = f.approvals + Approval(profileId = p.id, profileName = p.name, text = "${p.name}: ${m.text.replaceFirstChar { it.lowercase() }}", xp = m.xp),
                profiles = f.profiles.map { if (it.id == p.id) it.copy(missionDay = today) else it },
            )
        }
    }

    fun resolveApproval(a: Approval, accept: Boolean) = repo.updateFamily { f ->
        f.copy(
            approvals = f.approvals.filter { it.id != a.id },
            profiles = f.profiles.map {
                if (accept && it.id == a.profileId) it.copy(xp = it.xp + a.xp, stars = it.stars + a.xp, lastActiveDay = today,
                    streak = if (it.lastActiveDay == today) it.streak else if (it.lastActiveDay == LocalDate.now().minusDays(1).toString()) it.streak + 1 else 1)
                else it
            },
        )
    }

    // endregion

    // region Escáner

    suspend fun classify(bitmap: Bitmap, rotation: Int = 0): List<Prediction> = withContext(Dispatchers.Default) {
        runCatching { classifier.classify(bitmap, rotation) }.getOrElse { emptyList() }
    }

    fun rewardScan(label: String) {
        val p = profile.value ?: return
        val pts = content.waste(label)?.points ?: 5
        repo.updateProfile(p.id) { it.copy(stars = it.stars + pts, xp = it.xp + pts, scans = it.scans + 1) }
    }

    // endregion

    // region Brote (chat)

    fun broteContext(): BroteContext {
        val f = family.value
        val p = profile.value
        val fp = f?.let { Footprint.forMonth(YearMonth.now(), receipts.value, it.quiz, content.factors) }
        return BroteContext(
            profileName = p?.name ?: "amigo",
            kid = p?.isKid == true,
            familyName = f?.name.orEmpty(),
            quiz = if (p?.isKid == true) emptyMap() else f?.quiz.orEmpty(),
            footprintSummary = fp?.let { m -> "total ${Footprint.formatKg(m.total)} kg CO₂ este mes (" + m.parts.joinToString { "${it.label} ${Footprint.formatKg(it.kg)} kg" } + ")" }.orEmpty(),
            events = events.value.filter { it.date >= today },
            premium = f?.premium == true,
        )
    }

    fun greetIfEmpty() {
        if (_chat.value.isNotEmpty()) return
        val p = profile.value
        val hello = if (p?.isKid == true) "¡Hola, ${p.name}! 🌳 Soy Brote. Pregúntame lo que quieras sobre cuidar el planeta."
        else "¡Hola${p?.name?.let { ", $it" } ?: ""}! Soy Brote 🌳. Puedo darte ideas para reusar tus residuos, decirte dónde llevarlos o ayudarte a ahorrar."
        _chat.value = listOf(ChatMessage(false, hello))
        say(hello)
    }

    fun send(text: String) {
        val msg = text.trim()
        if (msg.isEmpty() || _typing.value) return
        val history = _chat.value
        _chat.value = history + ChatMessage(true, msg)
        _typing.value = true
        viewModelScope.launch {
            val reply = BroteAI.reply(broteContext(), history.drop(1), msg)
            _chat.value = _chat.value + ChatMessage(false, reply)
            say(reply)
            _typing.value = false
        }
    }

    // endregion

    // region Consumos y Premium

    fun addReceipt(r: Receipt) = repo.addReceipt(r)
    fun deleteReceipt(r: Receipt) = repo.deleteReceipt(r)

    suspend fun readReceiptWithAi(photo: Bitmap): AiReceipt? = BroteAI.readReceipt(broteContext(), photo)

    suspend fun analyzeMonth(): AiAnalysis? {
        val f = family.value ?: return null
        val now = Footprint.forMonth(YearMonth.now(), receipts.value, f.quiz, content.factors)
        val prev = Footprint.forMonth(YearMonth.now().minusMonths(1), receipts.value, f.quiz, content.factors, estimateMissing = false)
        return BroteAI.analyzeMonth(broteContext(), householdDataSummary(f, now, prev))
    }

    /** Resumen de datos reales del hogar en texto (para que la IA dé respuestas concretas). */
    private fun householdDataSummary(f: Family, now: MonthFootprint, prev: MonthFootprint): String = buildString {
        val s = sensors.value
        val top = now.parts.maxByOrNull { it.kg }
        append("Huella de este mes: ${Footprint.formatKg(now.total)} kg CO2. ")
        append("Desglose: " + now.parts.joinToString { "${it.label} ${Footprint.formatKg(it.kg)} kg (${(it.kg / now.total * 100).toInt()}%, " + (if (it.estimated) "estimado con el quiz" else "de recibos reales") + ")" } + ". ")
        top?.let { append("La mayor fuente es ${it.label}. ") }
        if (prev.parts.isNotEmpty()) append("Mes anterior con recibos: ${Footprint.formatKg(prev.total)} kg. ")
        receipts.value.take(6).forEach { r ->
            val qty = if (r.quantity > 0) ", ${r.quantity} ${Receipt.unit(r.type)}" else ""
            append("Recibo ${Receipt.label(r.type)} ${r.month}: ${Footprint.formatPesos(r.amount)}$qty" + (if (r.bimonthly) " (bimestral)" else "") + ". ")
        }
        val days = s.history.takeLast(7)
        if (days.isNotEmpty()) {
            val avgK = days.map { it.kwh }.average(); val maxK = days.maxBy { it.kwh }
            val avgL = days.map { it.liters }.average(); val maxL = days.maxBy { it.liters }
            append("Medidores (últimos ${days.size} días): luz promedio ${"%.1f".format(avgK)} kWh por día, máximo ${"%.1f".format(maxK.kwh)} kWh el ${maxK.day}; ")
            append("agua promedio ${avgL.toInt()} litros por día, máximo ${maxL.liters.toInt()} litros el ${maxL.day}. ")
        }
        append("Rutina declarada: transporte=${f.quiz["transporte"]}, personas=${f.quiz["personas"]}, recibo de luz bimestral aprox. ${f.quiz["luz"]} pesos, ducha=${f.quiz["ducha"]} min, separa basura=${f.quiz["basura"]}.")
    }

    /** Modo demostración: activa Premium sin cobro y genera el código de los medidores. */
    fun activatePremium() {
        val code = family.value?.deviceCode?.takeIf { it.isNotBlank() } ?: newDeviceCode()
        repo.updateFamily { it.copy(premium = true, premiumSince = System.currentTimeMillis(), deviceCode = code) }
        repo.registerDevice(code)
    }

    fun cancelPremium() = repo.updateFamily { it.copy(premium = false) }
    fun requestSensors() = repo.updateFamily { it.copy(sensorsRequested = true) }

    private fun newDeviceCode(): String {
        val chars = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    /** Los cupones vienen incluidos con Premium: uno activo por cupón; si ya hay uno vigente se reabre. */
    fun redeemCoupon(c: Coupon): RedeemedCoupon? {
        val f = family.value ?: return null
        if (!f.premium) return null
        val now = System.currentTimeMillis()
        f.coupons.firstOrNull { it.couponId == c.id && it.expiresAt > now }?.let { openedCoupon = it; return it }
        val code = "PG-" + (1..8).map { "0123456789ABCDEF"[Random.nextInt(16)] }.joinToString("")
        val r = RedeemedCoupon(couponId = c.id, code = code, redeemedAt = now, expiresAt = now + c.validDays * 86_400_000L)
        repo.updateFamily { it.copy(coupons = it.coupons + r) }
        openedCoupon = r
        return r
    }

    fun toggleRsvp(eventId: String) = repo.updateFamily { f ->
        f.copy(rsvp = if (eventId in f.rsvp) f.rsvp - eventId else f.rsvp + eventId)
    }

    // endregion

    // region Cuenta

    private fun hash(pin: String, fam: String) =
        MessageDigest.getInstance("SHA-256").digest("$fam:$pin".toByteArray()).joinToString("") { "%02x".format(it) }

    fun setPin(pin: String) = repo.updateFamily { it.copy(pinHash = if (pin.isBlank()) "" else hash(pin, it.id)) }
    fun checkPin(pin: String): Boolean = family.value?.let { it.pinHash.isBlank() || it.pinHash == hash(pin, it.id) } ?: true
    fun hasPin(): Boolean = family.value?.pinHash?.isNotBlank() == true
    fun setKidsChat(enabled: Boolean) = repo.updateFamily { it.copy(kidsChatEnabled = enabled) }

    fun deleteAllData(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAllData()
            _profileId.value = null
            onDone()
        }
    }

    // endregion

    override fun onCleared() {
        if (classifierDelegate.isInitialized()) runCatching { classifier.close() }
        voice.shutdown()
        super.onCleared()
    }
}

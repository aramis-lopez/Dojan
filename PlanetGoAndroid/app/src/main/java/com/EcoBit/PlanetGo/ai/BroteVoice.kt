package com.EcoBit.PlanetGo.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.Locale

/**
 * La voz de Brote: lee en voz alta tarjetas, preguntas y mensajes con el motor de voz del sistema (es-MX).
 * Se puede silenciar por el resto del día o apagar desde Cuenta.
 */
class BroteVoice(context: Context) : TextToSpeech.OnInitListener {

    private val prefs = context.getSharedPreferences("planetgo", Context.MODE_PRIVATE)
    private val tts = TextToSpeech(context.applicationContext, this)
    private var ready = false
    private var pending: Pair<String, Boolean>? = null
    /** El aviso de "Silenciar hoy" se queda un momento después de hablar para que dé tiempo de tocarlo. */
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val hide = Runnable { if (!tts.isSpeaking) _speaking.value = false }
    private fun hideSoon(ms: Long = 2500) { main.removeCallbacks(hide); main.postDelayed(hide, ms) }

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    /** Cada palabra que dice Brote (para mover la boca al ritmo de la voz). */
    data class WordTick(val seq: Long, val syllables: Int, val syllableMs: Long)
    private val _word = MutableStateFlow<WordTick?>(null)
    val word: StateFlow<WordTick?> = _word.asStateFlow()
    @Volatile private var currentText = ""
    @Volatile private var syllableMs = 170L
    @Volatile private var gotRange = false
    private var seq = 0L
    private fun tick(syllables: Int) { _word.value = WordTick(++seq, syllables.coerceIn(1, 5), syllableMs) }
    /** Algunos motores de voz no avisan palabra por palabra: entonces la boca se mueve a un ritmo genérico. */
    private val fallback = object : Runnable {
        override fun run() {
            if (gotRange || !tts.isSpeaking) return
            tick(2); main.postDelayed(this, syllableMs * 2)
        }
    }

    private val _enabled = MutableStateFlow(prefs.getBoolean(KEY_ENABLED, true))
    /** Voz encendida en ajustes y no silenciada hoy. */
    private val _active = MutableStateFlow(computeActive())
    val active: StateFlow<Boolean> = _active.asStateFlow()

    private fun today() = LocalDate.now().toString()
    private fun computeActive() = prefs.getBoolean(KEY_ENABLED, true) && prefs.getString(KEY_MUTED_DAY, "") != today()
    val mutedToday get() = prefs.getString(KEY_MUTED_DAY, "") == today()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val mx = Locale.forLanguageTag("es-MX")
        if (tts.setLanguage(mx) < TextToSpeech.LANG_AVAILABLE) tts.setLanguage(Locale.forLanguageTag("es"))
        tts.setPitch(1.2f)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {
                main.removeCallbacks(hide); _speaking.value = true
                gotRange = false; main.removeCallbacks(fallback); main.postDelayed(fallback, 450)
            }
            override fun onRangeStart(id: String?, start: Int, end: Int, frame: Int) {
                gotRange = true
                val w = currentText.substring(start.coerceIn(0, currentText.length), end.coerceIn(0, currentText.length))
                tick(syllables(w))
            }
            override fun onDone(id: String?) { hideSoon() }
            @Deprecated("Deprecated in Java") override fun onError(id: String?) { hideSoon() }
            override fun onStop(id: String?, interrupted: Boolean) { hideSoon() }
        })
        ready = true
        pending?.let { (t, kid) -> speak(t, kid) }
        pending = null
    }

    /** Lee [text] (interrumpe lo anterior). Para peques habla un poco más lento. */
    fun speak(text: String, kid: Boolean = false) {
        _active.value = computeActive()
        if (!_active.value) return
        val clean = normalize(text)
        if (clean.isBlank()) return
        if (!ready) { pending = text to kid; return }
        tts.setSpeechRate(if (kid) 0.85f else 0.98f)
        currentText = clean
        syllableMs = if (kid) 200L else 170L
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "brote-${System.nanoTime()}")
        // El aviso aparece de inmediato; si el motor de voz no llega a arrancar, se oculta solo.
        _speaking.value = true
        hideSoon(5000)
    }

    fun stop() {
        pending = null
        if (ready) tts.stop()
        main.removeCallbacks(hide); main.removeCallbacks(fallback)
        _speaking.value = false
    }

    /** Silencia a Brote hasta mañana. */
    fun muteToday() {
        prefs.edit().putString(KEY_MUTED_DAY, today()).apply()
        _active.value = false
        stop()
    }

    /** Interruptor de Cuenta: encender también quita el silencio de hoy. */
    fun setEnabled(on: Boolean) {
        prefs.edit().putBoolean(KEY_ENABLED, on).apply { if (on) remove(KEY_MUTED_DAY) }.apply()
        _enabled.value = on
        _active.value = computeActive()
        if (!on) stop()
    }

    fun shutdown() { tts.stop(); tts.shutdown() }

    companion object {
        private const val KEY_ENABLED = "voiceEnabled"
        private const val KEY_MUTED_DAY = "voiceMutedDay"

        /** Sílabas aproximadas de una palabra en español (grupos de vocales). */
        fun syllables(word: String): Int = Regex("[aeiouáéíóúüAEIOUÁÉÍÓÚÜ]+").findAll(word).count().coerceAtLeast(1)

        /** Quita emojis y convierte abreviaturas para que se lean de forma natural. */
        fun normalize(text: String): String = text
            .replace(Regex("[\\p{So}\\p{Sk}\\uFE0F\\u200D]|[\\uD83C-\\uDBFF][\\uDC00-\\uDFFF]"), "")
            .replace("CO₂", "CO dos").replace("CO2", "CO dos")
            .replace(Regex("\\$\\s?([0-9][0-9,.]*)"), "$1 pesos")
            .replace(Regex("(\\d)\\s?kWh"), "$1 kilowatts hora")
            .replace(Regex("(\\d)\\s?kg"), "$1 kilos")
            .replace(Regex("(\\d)\\s?km"), "$1 kilómetros")
            .replace(Regex("(\\d)\\s?L/min"), "$1 litros por minuto")
            .replace(Regex("(\\d)\\s?°C"), "$1 grados")
            .replace("«", "").replace("»", "")
            .replace(Regex("\\s+"), " ").trim()
    }
}

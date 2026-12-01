import Foundation
import AVFoundation

/// La voz de Brote: lee en voz alta tarjetas, preguntas y mensajes con la voz del sistema (es-MX).
/// Se puede silenciar por el resto del día o apagar desde Cuenta.
@Observable
final class BroteVoice: NSObject, AVSpeechSynthesizerDelegate {
    private(set) var speaking = false
    private(set) var active = true

    @ObservationIgnored private let synth = AVSpeechSynthesizer()
    /// El aviso de "Silenciar hoy" se queda un momento después de hablar para que dé tiempo de tocarlo.
    @ObservationIgnored private var hideGeneration = 0
    // Ritmo de la boca: cada palabra abre la boca una vez por sílaba.
    @ObservationIgnored private var wordStart = 0.0
    @ObservationIgnored private var wordSyllables = 0
    @ObservationIgnored private var syllableDur = 0.17
    @ObservationIgnored private var startedAt = 0.0
    @ObservationIgnored private var gotRange = false
    @ObservationIgnored private let defaults = UserDefaults.standard
    @ObservationIgnored private lazy var voice: AVSpeechSynthesisVoice? =
        AVSpeechSynthesisVoice(language: "es-MX") ?? AVSpeechSynthesisVoice(language: "es-ES")

    var mutedToday: Bool { defaults.string(forKey: "voiceMutedDay") == Day.today }
    private var enabled: Bool { defaults.object(forKey: "voiceEnabled") as? Bool ?? true }

    override init() {
        super.init()
        synth.delegate = self
        active = enabled && !mutedToday
    }

    /// Lee `text` (interrumpe lo anterior). Para peques habla un poco más lento.
    func speak(_ text: String, kid: Bool = false) {
        active = enabled && !mutedToday
        guard active else { return }
        let clean = BroteVoice.normalize(text)
        guard !clean.isEmpty else { return }
        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .spokenAudio, options: [.duckOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
        if synth.isSpeaking { synth.stopSpeaking(at: .immediate) }
        let u = AVSpeechUtterance(string: clean)
        u.voice = voice
        u.pitchMultiplier = 1.2
        u.rate = AVSpeechUtteranceDefaultSpeechRate * (kid ? 0.88 : 0.98)
        syllableDur = kid ? 0.2 : 0.17
        gotRange = false; startedAt = 0
        synth.speak(u)
        // El aviso aparece de inmediato; si el motor de voz no llega a arrancar, se oculta solo.
        speaking = true
        hideSoon(after: 5)
    }

    func stop() {
        if synth.isSpeaking { synth.stopSpeaking(at: .immediate) }
        speaking = false
    }

    /// Silencia a Brote hasta mañana.
    func muteToday() {
        defaults.set(Day.today, forKey: "voiceMutedDay")
        active = false
        stop()
    }

    /// Interruptor de Cuenta: encender también quita el silencio de hoy.
    func setEnabled(_ on: Bool) {
        defaults.set(on, forKey: "voiceEnabled")
        if on { defaults.removeObject(forKey: "voiceMutedDay") }
        active = enabled && !mutedToday
        if !on { stop() }
    }

    nonisolated func speechSynthesizer(_ s: AVSpeechSynthesizer, didStart u: AVSpeechUtterance) {
        Task { @MainActor in
            self.hideGeneration += 1; self.speaking = true
            self.startedAt = Date.timeIntervalSinceReferenceDate
        }
    }
    nonisolated func speechSynthesizer(_ s: AVSpeechSynthesizer, didFinish u: AVSpeechUtterance) {
        Task { @MainActor in self.hideSoon() }
    }
    nonisolated func speechSynthesizer(_ s: AVSpeechSynthesizer, didCancel u: AVSpeechUtterance) {
        Task { @MainActor in self.hideSoon() }
    }

    nonisolated func speechSynthesizer(_ s: AVSpeechSynthesizer, willSpeakRangeOfSpeechString range: NSRange, utterance u: AVSpeechUtterance) {
        let word = (u.speechString as NSString).substring(with: range)
        let n = BroteVoice.syllables(word)
        Task { @MainActor in
            self.gotRange = true
            self.wordSyllables = n
            self.wordStart = Date.timeIntervalSinceReferenceDate
        }
    }

    /// Qué tan abierta va la boca de Brote en el instante `now` (0 … 1).
    func mouth(at now: Double) -> Double {
        let closed = 0.15
        guard speaking, synth.isSpeaking else { return closed }
        let elapsed: Double
        if gotRange {
            elapsed = now - wordStart
            guard elapsed >= 0, elapsed < Double(wordSyllables) * syllableDur else { return closed }
        } else {
            // Si el motor aún no avisa palabras, ritmo genérico
            guard startedAt > 0, now - startedAt > 0.45 else { return closed }
            elapsed = now - startedAt
        }
        let phase = (elapsed / syllableDur).truncatingRemainder(dividingBy: 1)
        return closed + (1 - closed) * sin(phase * .pi)
    }

    /// Sílabas aproximadas de una palabra en español (grupos de vocales).
    static func syllables(_ word: String) -> Int {
        let vowels = Set("aeiouáéíóúüAEIOUÁÉÍÓÚÜ")
        var count = 0, inVowel = false
        for ch in word { let v = vowels.contains(ch); if v && !inVowel { count += 1 }; inVowel = v }
        return min(max(count, 1), 5)
    }

    private func hideSoon(after seconds: Double = 2.5) {
        hideGeneration += 1
        let gen = hideGeneration
        Task {
            try? await Task.sleep(for: .seconds(seconds))
            if gen == hideGeneration && !synth.isSpeaking { speaking = false }
        }
    }

    /// Quita emojis y convierte abreviaturas para que se lean de forma natural.
    static func normalize(_ text: String) -> String {
        var s = String(String.UnicodeScalarView(text.unicodeScalars.filter { !($0.properties.isEmojiPresentation || ($0.properties.isEmoji && $0.value > 0x238C)) && $0.value != 0xFE0F && $0.value != 0x200D }))
        s = s.replacingOccurrences(of: "CO₂", with: "CO dos").replacingOccurrences(of: "CO2", with: "CO dos")
        let rules: [(String, String)] = [
            (#"\$\s?([0-9][0-9,.]*)"#, "$1 pesos"), (#"(\d)\s?kWh"#, "$1 kilowatts hora"), (#"(\d)\s?kg"#, "$1 kilos"),
            (#"(\d)\s?km"#, "$1 kilómetros"), (#"(\d)\s?L/min"#, "$1 litros por minuto"), (#"(\d)\s?°C"#, "$1 grados"),
            ("[«»]", ""), (#"\s+"#, " "),
        ]
        for (pattern, template) in rules {
            s = s.replacingOccurrences(of: pattern, with: template, options: .regularExpression)
        }
        return s.trimmingCharacters(in: .whitespaces)
    }
}

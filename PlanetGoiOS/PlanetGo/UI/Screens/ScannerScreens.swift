import SwiftUI
import AVFoundation
import PhotosUI

/// Cámara: guarda el último cuadro para clasificarlo al tocar el obturador.
final class CameraModel: NSObject, AVCaptureVideoDataOutputSampleBufferDelegate, @unchecked Sendable {
    let session = AVCaptureSession()
    private let queue = DispatchQueue(label: "planetgo.camera")
    private let lock = NSLock()
    private var latest: CIImage?
    private let ciContext = CIContext()

    nonisolated func start() async -> Bool {
        let status = AVCaptureDevice.authorizationStatus(for: .video)
        let granted = status == .authorized ? true : (status == .notDetermined ? await AVCaptureDevice.requestAccess(for: .video) : false)
        guard granted, let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back),
              let input = try? AVCaptureDeviceInput(device: device) else { return false }
        queue.sync {
            session.beginConfiguration()
            session.sessionPreset = .high
            if session.canAddInput(input) { session.addInput(input) }
            let output = AVCaptureVideoDataOutput()
            output.setSampleBufferDelegate(self, queue: queue)
            if session.canAddOutput(output) { session.addOutput(output) }
            output.connection(with: .video)?.videoRotationAngle = 90
            session.commitConfiguration()
            session.startRunning()
        }
        return true
    }

    nonisolated func stop() { queue.async { self.session.stopRunning() } }

    nonisolated func captureOutput(_ output: AVCaptureOutput, didOutput sampleBuffer: CMSampleBuffer, from connection: AVCaptureConnection) {
        guard let px = CMSampleBufferGetImageBuffer(sampleBuffer) else { return }
        lock.lock(); latest = CIImage(cvPixelBuffer: px); lock.unlock()
    }

    nonisolated func snapshot() -> UIImage? {
        lock.lock(); let img = latest; lock.unlock()
        guard let img, let cg = ciContext.createCGImage(img, from: img.extent) else { return nil }
        return UIImage(cgImage: cg)
    }
}

struct CameraPreview: UIViewRepresentable {
    let session: AVCaptureSession
    func makeUIView(context: Context) -> PreviewView {
        let v = PreviewView()
        v.previewLayer.session = session
        v.previewLayer.videoGravity = .resizeAspectFill
        return v
    }
    func updateUIView(_ uiView: PreviewView, context: Context) {}
    final class PreviewView: UIView {
        override class var layerClass: AnyClass { AVCaptureVideoPreviewLayer.self }
        var previewLayer: AVCaptureVideoPreviewLayer { layer as! AVCaptureVideoPreviewLayer }
    }
}

struct ScannerScreen: View {
    @Environment(AppModel.self) private var model
    @State private var camera = CameraModel()
    @State private var cameraReady = false
    @State private var busy = false
    @State private var liveGuess: String?
    @State private var pickerItem: PhotosPickerItem?
    @State private var scanY: CGFloat = 0.1
    @AppStorage("scanHelpSeen") private var helpSeen = false
    @State private var showHelp = false

    var body: some View {
        ZStack {
            PG.scannerBg.ignoresSafeArea()
            if cameraReady {
                CameraPreview(session: camera.session).ignoresSafeArea()
                PG.scannerBg.opacity(0.25).ignoresSafeArea()
            }
            VStack(spacing: 0) {
                HStack {
                    Button { model.path.removeLast() } label: { Image(systemName: "xmark").font(.system(size: 26, weight: .semibold)).foregroundStyle(.white) }
                        .accessibilityLabel("Cerrar")
                    Spacer()
                    Button { showHelp = true } label: { Image(systemName: "questionmark.circle").font(.system(size: 26, weight: .semibold)).foregroundStyle(.white) }
                        .accessibilityLabel("Cómo usar el escáner")
                }
                Spacer().frame(height: 40)
                ZStack {
                    ScanFrame(scanY: scanY)
                    if !cameraReady { Image(systemName: "waterbottle").font(.system(size: 100)).foregroundStyle(.white.opacity(0.6)) }
                    if busy { ProgressView().tint(PG.leaf).scaleEffect(1.5) }
                }
                .frame(width: 290, height: 290)
                Text("Apunta al residuo").pgTitle(20, color: .white).padding(.top, 24)
                Text("Un solo objeto dentro del recuadro, con buena luz").pgCaption(13, color: .white.opacity(0.75)).padding(.top, 4)
                if let liveGuess { Text("Parece: \(liveGuess)").pgBold(16, color: PG.leafLight).padding(.top, 6).transition(.opacity) }
                if !cameraReady {
                    Text("Si no hay cámara (o no diste permiso), elige una foto de tu galería.").pgBody(15, color: .white.opacity(0.8))
                        .multilineTextAlignment(.center).padding(.top, 12)
                }
                Spacer()
                HStack {
                    PhotosPicker(selection: $pickerItem, matching: .images) {
                        Image(systemName: "photo.on.rectangle").font(.system(size: 20)).foregroundStyle(.white)
                            .frame(width: 52, height: 52).background(Circle().fill(.white.opacity(0.15)))
                    }
                    .accessibilityLabel("Elegir foto")
                    Spacer()
                    Button { if let img = camera.snapshot() { analyze(img) } } label: {
                        Circle().fill(.white).frame(width: 68, height: 68).padding(8).overlay(Circle().stroke(PG.leaf, lineWidth: 5))
                    }
                    .disabled(!cameraReady || busy)
                    .accessibilityLabel("Tomar foto")
                    Spacer()
                    Color.clear.frame(width: 52, height: 52)
                }
                .padding(.horizontal, 30)
            }
            .padding(20)
        }
        .task {
            cameraReady = await camera.start()
            withAnimation(.easeInOut(duration: 1.8).repeatForever(autoreverses: true)) { scanY = 0.9 }
            // Pista en vivo cada ~1.2 s
            while !Task.isCancelled && cameraReady {
                try? await Task.sleep(for: .seconds(1.2))
                guard !busy, let img = camera.snapshot() else { continue }
                let top = await model.classify(img).first
                withAnimation { liveGuess = top.flatMap { $0.confidence > 0.7 ? model.content.waste($0.label)?.name : nil } }
            }
        }
        .onDisappear { camera.stop() }
        .onAppear { if !helpSeen { showHelp = true } }
        .sheet(isPresented: $showHelp, onDismiss: { helpSeen = true }) { ScanHelpSheet() }
        .onChange(of: pickerItem) { _, item in
            guard let item else { return }
            Task {
                if let data = try? await item.loadTransferable(type: Data.self), let img = UIImage(data: data) { analyze(img) }
                else { model.show("No pude abrir esa foto") }
                pickerItem = nil
            }
        }
    }

    private func analyze(_ img: UIImage) {
        guard !busy else { return }
        busy = true
        Task {
            let preds = await model.classify(img)
            busy = false
            guard !preds.isEmpty else { model.show("No pude ver bien. Intenta con más luz."); return }
            model.lastScan = ScanResult(predictions: preds, photo: img)
            model.path.append(.scanResult)
        }
    }
}

private struct ScanFrame: View {
    let scanY: CGFloat
    var body: some View {
        Canvas { ctx, size in
            let len = size.width * 0.18
            let style = StrokeStyle(lineWidth: 10, lineCap: .round)
            for (x, y, dx, dy) in [(0.0, 0.0, 1.0, 1.0), (size.width, 0, -1, 1), (0, size.height, 1, -1), (size.width, size.height, -1, -1)] {
                var p = Path()
                p.move(to: CGPoint(x: x + dx * len, y: y)); p.addLine(to: CGPoint(x: x, y: y)); p.addLine(to: CGPoint(x: x, y: y + dy * len))
                ctx.stroke(p, with: .color(PG.leaf), style: style)
            }
            var line = Path()
            line.move(to: CGPoint(x: 24, y: size.height * scanY)); line.addLine(to: CGPoint(x: size.width - 24, y: size.height * scanY))
            ctx.stroke(line, with: .color(PG.leaf.opacity(0.6)), style: StrokeStyle(lineWidth: 4, lineCap: .round))
        }
    }
}

struct ScanResultScreen: View {
    @Environment(AppModel.self) private var model
    @State private var chosen: String?
    @State private var rewarded = false
    @State private var pop = false

    var body: some View {
        if let scan = model.lastScan, let top = scan.predictions.first {
            let label = chosen ?? top.label
            let kid = model.profile?.isKid == true
            if let info = model.content.waste(label) {
                let bin = model.content.bin(info.bin)
                let c = binColors(info.bin)
                VStack(spacing: 0) {
                    TopBar(onBack: { model.path.removeLast() }, close: true)
                    ScrollView {
                        VStack(spacing: 12) {
                            IconBubble(symbol: pgSymbol(info.icon), tint: c.dark, bg: c.light, size: 120, iconSize: 56)
                                .scaleEffect(pop ? 1 : 0.5)
                            Text(info.name).pgTitle(28)
                            Label(kid ? bin.kidTitle : bin.title, systemImage: pgSymbol(bin.icon))
                                .font(PGFont.semi(17)).foregroundStyle(.white)
                                .padding(.horizontal, 16).padding(.vertical, 10)
                                .background(RoundedRectangle(cornerRadius: 14).fill(c.main))
                            HStack(spacing: 8) {
                                Pill(text: "+\(info.points) puntos", color: PG.sunDark, bg: PG.sunLight, icon: "star.fill")
                                if top.confidence >= 0.6 { Pill(text: "Seguro al \(Int(top.confidence * 100))%", color: PG.leafDark, bg: PG.leafLight) }
                            }
                            if top.confidence < 0.6 {
                                PGCard(color: PG.sunLight) {
                                    Text("Solo estoy seguro al \(Int(top.confidence * 100))%. ¿Es alguno de estos?").pgBold(14)
                                    Text("Toca el correcto y te digo en qué bote va. Una foto con mejor luz y un solo objeto me ayuda a acertar.").pgCaption()
                                    HStack(spacing: 8) {
                                        ForEach(scan.predictions.prefix(3), id: \.label) { p in
                                            let sel = p.label == label
                                            Button { chosen = p.label } label: {
                                                Text(model.content.waste(p.label)?.name ?? p.label).pgCaption(13, color: sel ? .white : PG.ink)
                                                    .padding(.horizontal, 12).padding(.vertical, 8)
                                                    .background(Capsule().fill(sel ? PG.sunDark : .white))
                                            }
                                        }
                                    }
                                    .padding(.top, 8)
                                }
                            }
                            PGCard {
                                Text("¿Por qué va en «\(kid ? bin.kidTitle : bin.title)»?").font(PGFont.semi(17)).foregroundStyle(PG.ink)
                                Text(bin.desc).pgBody(14, color: PG.inkSoft).padding(.top, 4)
                            }
                            HStack(alignment: .top, spacing: 6) {
                                Brote(size: 70, mood: .talk)
                                PGCard { Text(kid ? info.kidTip : info.tip).pgBody(15) }
                            }
                            Text("Dale una segunda vida").font(PGFont.semi(17)).foregroundStyle(PG.ink).frame(maxWidth: .infinity, alignment: .leading)
                            HStack(spacing: 10) {
                                ForEach(Array(info.ideas.enumerated()), id: \.offset) { i, idea in
                                    Button { model.path.append(.chat("¿Cómo hago \(idea.text.lowercased()) con \(info.name.lowercased())?")) } label: {
                                        VStack(spacing: 6) {
                                            Image(systemName: pgSymbol(idea.icon)).foregroundStyle(PG.ink)
                                            Text(idea.text).pgBold(14).multilineTextAlignment(.center)
                                        }
                                        .frame(maxWidth: .infinity).padding(14)
                                        .background(RoundedRectangle(cornerRadius: 18).fill(i % 2 == 0 ? PG.leafLight : PG.sunLight))
                                    }
                                    .buttonStyle(PressableStyle())
                                }
                            }
                        }
                        .padding(.horizontal, 20)
                    }
                    VStack(spacing: 10) {
                        GameButton("Más ideas con Brote", style: .secondary) { model.path.append(.chat("Dame ideas para reusar: \(info.name)")) }
                        GameButton("Escanear otro") { model.path.removeLast() }
                    }
                    .padding(20)
                }
                .background(PG.background)
                .onAppear {
                    if !rewarded { model.rewardScan(top.label); rewarded = true }
                    model.say(top.confidence < 0.6 ? "No estoy muy seguro. Creo que es \(info.name), pero toca la opción correcta."
                              : "\(info.name). Va en \(kid ? bin.kidTitle : bin.title). \(kid ? info.kidTip : info.tip)")
                    withAnimation(.spring(response: 0.5, dampingFraction: 0.5)) { pop = true }
                }
                .onChange(of: chosen) { _, c in
                    guard let c, let w = model.content.waste(c) else { return }
                    let b = model.content.bin(w.bin)
                    model.say("\(w.name). Va en \(kid ? b.kidTitle : b.title). \(kid ? w.kidTip : w.tip)")
                }
                .onDisappear { model.voice.stop() }
            }
        }
    }
}

/// Brote, amigo virtual: dudas, segundos usos, campañas y puntos de acopio.
struct ChatScreen: View {
    @Environment(AppModel.self) private var model
    let initialQuestion: String
    @State private var input = ""
    @State private var askedInitial = false
    @FocusState private var focused: Bool

    var body: some View {
        let kid = model.profile?.isKid == true
        let chips = kid ? ["¿Dónde van las pilas?", "Ideas con una botella", "¿Cómo ahorro agua?", "Cuéntame algo del planeta"]
            : ["Ideas de reciclaje", "Campañas cerca", "¿Dónde tiro las pilas?", "¿Cómo bajo mi recibo de luz?"]
        VStack(spacing: 0) {
            HStack(spacing: 10) {
                Button { model.path.removeLast() } label: { Image(systemName: "chevron.left").font(.system(size: 20, weight: .semibold)).foregroundStyle(PG.muted).frame(width: 44, height: 44) }
                Brote(size: 48, mood: model.typing ? .talk : .idle).frame(width: 52, height: 52).background(Circle().fill(PG.leafLight))
                VStack(alignment: .leading, spacing: 0) {
                    Text("Brote").pgTitle(20)
                    Text(model.typing ? "escribiendo…" : "Tu amigo del planeta").pgCaption(13, color: model.typing ? PG.leafDark : PG.inkSoft)
                }
                Spacer()
            }
            .padding(.horizontal, 12).padding(.vertical, 6)
            ScrollViewReader { proxy in
                ScrollView {
                    LazyVStack(spacing: 10) {
                        ForEach(model.chat) { m in
                            HStack {
                                if m.fromUser { Spacer(minLength: 60) }
                                Text(m.text).pgBody(15, color: m.fromUser ? .white : PG.ink)
                                    .padding(.horizontal, 14).padding(.vertical, 10)
                                    .background(UnevenRoundedRectangle(topLeadingRadius: 18, bottomLeadingRadius: m.fromUser ? 18 : 4, bottomTrailingRadius: m.fromUser ? 4 : 18, topTrailingRadius: 18)
                                        .fill(m.fromUser ? PG.leaf : .white))
                                if !m.fromUser { Spacer(minLength: 60) }
                            }
                            .id(m.id)
                            .transition(.move(edge: .bottom).combined(with: .opacity))
                        }
                        if model.typing {
                            HStack { TypingDots().padding(.horizontal, 16).padding(.vertical, 14).background(RoundedRectangle(cornerRadius: 18).fill(.white)); Spacer() }.id("typing")
                        }
                    }
                    .padding(16)
                }
                .onChange(of: model.chat.count) { withAnimation { proxy.scrollTo(model.chat.last?.id, anchor: .bottom) } }
                .onChange(of: model.typing) { if model.typing { withAnimation { proxy.scrollTo("typing", anchor: .bottom) } } }
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(chips, id: \.self) { c in
                        Button { model.send(c) } label: {
                            Text(c).pgCaption(13, color: PG.leafDark).padding(.horizontal, 14).padding(.vertical, 9).background(Capsule().fill(PG.leafLight))
                        }
                    }
                }
                .padding(.horizontal, 16)
            }
            HStack(spacing: 10) {
                TextField("", text: $input, prompt: Text("Escribe tu duda").foregroundStyle(PG.muted))
                    .font(PGFont.body()).foregroundStyle(PG.ink).focused($focused).submitLabel(.send)
                    .onSubmit { model.send(input); input = "" }
                    .padding(.horizontal, 18).frame(height: 50)
                    .background(Capsule().fill(.white))
                Button { model.send(input); input = "" } label: {
                    Image(systemName: "paperplane.fill").foregroundStyle(.white).frame(width: 50, height: 50)
                        .background(Circle().fill(input.trimmingCharacters(in: .whitespaces).isEmpty ? PG.locked : PG.leaf))
                }
                .disabled(input.trimmingCharacters(in: .whitespaces).isEmpty)
                .accessibilityLabel("Enviar")
            }
            .padding(16)
        }
        .background(PG.background)
        .animation(.spring(response: 0.35), value: model.chat.count)
        .onAppear {
            model.greetIfEmpty()
            if !initialQuestion.isEmpty && !askedInitial { askedInitial = true; model.send(initialQuestion) }
        }
    }
}

/// Guía del escáner: cómo tomar la foto, qué reconoce y qué pasa con la imagen.
struct ScanHelpSheet: View {
    @Environment(AppModel.self) private var model
    @Environment(\.dismiss) private var dismiss
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack { Brote(size: 70, mood: .talk); Text("Cómo usar el escáner").pgTitle(22) }
                ForEach(Array([
                    "Pon un solo residuo a la vez, de preferencia sobre un fondo liso.",
                    "Acércate para que llene el recuadro verde y que tenga buena luz.",
                    "Toca el botón blanco, o elige una foto de tu galería con el botón de la izquierda.",
                    "Te digo en qué bote va, por qué, cuántos puntos ganas y cómo darle una segunda vida.",
                ].enumerated()), id: \.offset) { i, t in
                    HStack(alignment: .top, spacing: 10) {
                        Text("\(i + 1)").pgBold(14, color: .white).frame(width: 26, height: 26).background(Circle().fill(PG.leaf))
                        Text(t).pgBody(15)
                    }
                }
                Text("Reconoce 10 tipos de residuos:").pgBold().padding(.top, 6)
                Text(model.content.waste.map(\.name).joined(separator: " · ")).pgCaption()
                Text("Si no está seguro, te muestra las opciones más probables para que elijas. La foto se analiza dentro de tu teléfono: no se sube a internet.").pgCaption().padding(.top, 6)
                GameButton("¡Entendido!") { dismiss() }.padding(.top, 10)
            }
            .padding(20)
        }
        .background(PG.background)
        .presentationDetents([.large])
    }
}

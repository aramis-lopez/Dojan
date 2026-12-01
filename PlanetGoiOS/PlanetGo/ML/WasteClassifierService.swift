import UIKit
import Vision
import CoreML

struct Prediction: Hashable { let label: String; let confidence: Float }

/// Clasificador de residuos. Es el mismo modelo Teachable Machine (MobileNetV2, 10 clases) de Android,
/// convertido de .tflite a Core ML (WasteClassifier.mlpackage) con la normalización [-1, 1] incluida.
final class WasteClassifierService {
    static let shared = WasteClassifierService()

    private lazy var vnModel: VNCoreMLModel? = {
        let config = MLModelConfiguration()
        config.computeUnits = .all
        guard let model = try? WasteClassifier(configuration: config).model else { return nil }
        return try? VNCoreMLModel(for: model)
    }()

    func classify(_ image: UIImage) async -> [Prediction] {
        guard let cg = image.cgImage, let vnModel else { return [] }
        let orientation = CGImagePropertyOrientation(image.imageOrientation)
        return await withCheckedContinuation { cont in
            let request = VNCoreMLRequest(model: vnModel) { req, _ in
                let results = (req.results as? [VNClassificationObservation]) ?? []
                cont.resume(returning: results.map { Prediction(label: $0.identifier, confidence: $0.confidence) }.sorted { $0.confidence > $1.confidence })
            }
            request.imageCropAndScaleOption = .centerCrop
            DispatchQueue.global(qos: .userInitiated).async {
                do { try VNImageRequestHandler(cgImage: cg, orientation: orientation).perform([request]) } catch { cont.resume(returning: []) }
            }
        }
    }
}

extension CGImagePropertyOrientation {
    init(_ o: UIImage.Orientation) {
        switch o {
        case .up: self = .up
        case .down: self = .down
        case .left: self = .left
        case .right: self = .right
        case .upMirrored: self = .upMirrored
        case .downMirrored: self = .downMirrored
        case .leftMirrored: self = .leftMirrored
        case .rightMirrored: self = .rightMirrored
        @unknown default: self = .up
        }
    }
}

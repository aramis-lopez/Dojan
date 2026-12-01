package com.EcoBit.PlanetGo.ml

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

data class Prediction(val label: String, val confidence: Float)

/**
 * Clasificador de residuos (modelo Teachable Machine, MobileNetV2, 224x224, 10 clases).
 * Entrada float32 normalizada a [-1, 1]; salida softmax.
 */
class WasteClassifier(context: Context) : AutoCloseable {

    private val labels: List<String> = context.assets.open("labels.txt").bufferedReader().readLines()
        .filter { it.isNotBlank() }
        .map { line -> line.trim().substringAfter(' ', line.trim()) }

    private val interpreter: Interpreter = context.assets.openFd("model_unquant.tflite").use { fd ->
        FileInputStream(fd.fileDescriptor).channel.use { ch ->
            Interpreter(ch.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength), Interpreter.Options().setNumThreads(2))
        }
    }

    private val input = ByteBuffer.allocateDirect(4 * SIZE * SIZE * 3).order(ByteOrder.nativeOrder())
    private val pixels = IntArray(SIZE * SIZE)

    @Synchronized
    fun classify(source: Bitmap, rotationDegrees: Int = 0): List<Prediction> {
        val square = centerSquare(source, rotationDegrees)
        square.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        input.rewind()
        for (p in pixels) {
            input.putFloat(((p shr 16) and 0xFF) / 127.5f - 1f)
            input.putFloat(((p shr 8) and 0xFF) / 127.5f - 1f)
            input.putFloat((p and 0xFF) / 127.5f - 1f)
        }
        val output = Array(1) { FloatArray(labels.size) }
        interpreter.run(input, output)
        return output[0].mapIndexed { i, c -> Prediction(labels[i], c) }.sortedByDescending { it.confidence }
    }

    /** Recorta el centro (como el visor de la cámara) y escala a 224x224. */
    private fun centerSquare(src: Bitmap, rotation: Int): Bitmap {
        val side = minOf(src.width, src.height)
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val m = Matrix().apply {
            postTranslate(-(src.width - side) / 2f, -(src.height - side) / 2f)
            postScale(SIZE.toFloat() / side, SIZE.toFloat() / side)
            if (rotation != 0) postRotate(rotation.toFloat(), SIZE / 2f, SIZE / 2f)
        }
        canvas.drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG))
        return out
    }

    override fun close() = interpreter.close()

    companion object { const val SIZE = 224 }
}

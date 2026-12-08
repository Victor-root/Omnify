package com.looker.droidify.compose.qrScan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader

/**
 * Reads QR codes off the camera's frames with ZXing, handing each one it reads to [onCode] (on the
 * analysis thread). Only the brightness of a frame is read, which is all a QR code is made of, and a
 * code printed light on dark, as a page in a dark theme may show one, is read too.
 */
internal class QrCodeAnalyzer(private val onCode: (String) -> Unit) : ImageAnalysis.Analyzer {

    private val reader = QRCodeReader()

    override fun analyze(image: ImageProxy) {
        image.use { frame ->
            val plane = frame.planes[0]
            val bytes = ByteArray(plane.buffer.remaining()).also { plane.buffer.get(it) }
            val source = PlanarYUVLuminanceSource(
                bytes,
                plane.rowStride,
                frame.height,
                0,
                0,
                frame.width,
                frame.height,
                false,
            )
            (decode(source) ?: decode(source.invert()))?.let(onCode)
        }
    }

    private fun decode(source: LuminanceSource): String? = try {
        reader.decode(BinaryBitmap(HybridBinarizer(source)), HINTS).text
    } catch (_: ReaderException) {
        null
    } finally {
        reader.reset()
    }
}

private val HINTS = mapOf(DecodeHintType.TRY_HARDER to true)

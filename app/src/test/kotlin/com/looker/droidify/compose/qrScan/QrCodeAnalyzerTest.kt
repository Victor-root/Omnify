package com.looker.droidify.compose.qrScan

import android.graphics.Rect
import android.media.Image
import androidx.camera.core.ImageInfo
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** [QrCodeAnalyzer] fed frames the way the camera hands them over: the brightness plane first, its rows
 *  padded past the picture's width. */
class QrCodeAnalyzerTest {

    @Test
    fun `reads a code from a padded frame`() {
        assertEquals(listOf(LINK), read(frameOf(LINK, inverted = false)))
    }

    @Test
    fun `reads a code printed light on dark`() {
        assertEquals(listOf(LINK), read(frameOf(LINK, inverted = true)))
    }

    @Test
    fun `reports nothing for a frame with no code`() {
        val blank = FakeFrame(ByteArray(STRIDE * SIZE) { 0x80.toByte() }, SIZE, SIZE, STRIDE)
        assertTrue(read(blank).isEmpty())
    }

    @Test
    fun `closes every frame it is given`() {
        val frame = frameOf(LINK, inverted = false)
        read(frame)
        assertTrue(frame.closed)
    }

    private fun read(frame: FakeFrame): List<String> {
        val codes = mutableListOf<String>()
        QrCodeAnalyzer { codes += it }.analyze(frame)
        return codes
    }

    private fun frameOf(text: String, inverted: Boolean): FakeFrame {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, SIZE, SIZE)
        val dark: Byte = if (inverted) 0xF0.toByte() else 0x10
        val light: Byte = if (inverted) 0x10 else 0xF0.toByte()
        val bytes = ByteArray(STRIDE * SIZE) { 0x55 }
        for (y in 0 until SIZE) for (x in 0 until SIZE) bytes[y * STRIDE + x] = if (matrix[x, y]) dark else light
        return FakeFrame(bytes, SIZE, SIZE, STRIDE)
    }

    /** One frame's brightness plane, the only one [QrCodeAnalyzer] reads. */
    private class FakeFrame(
        bytes: ByteArray,
        private val width: Int,
        private val height: Int,
        private val stride: Int,
    ) : ImageProxy {
        var closed = false
        private val plane = object : ImageProxy.PlaneProxy {
            private val buffer = ByteBuffer.wrap(bytes)
            override fun getRowStride() = stride
            override fun getPixelStride() = 1
            override fun getBuffer(): ByteBuffer = buffer
        }

        override fun close() {
            closed = true
        }

        override fun getCropRect(): Rect = error("not read")
        override fun setCropRect(rect: Rect?) = Unit
        override fun getFormat() = 35
        override fun getHeight() = height
        override fun getWidth() = width
        override fun getPlanes(): Array<ImageProxy.PlaneProxy> = arrayOf(plane)
        override fun getImageInfo(): ImageInfo = error("not read")
        override fun getImage(): Image? = null
    }

    private companion object {
        const val LINK = "https://github.com/Victor-root/Melyxar"
        const val SIZE = 400
        const val STRIDE = 448
    }
}

package com.looker.droidify.compose.components

import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlin.test.Test
import kotlin.test.assertEquals

/** The code the receiving screen draws is one a scanner reads back. */
class QrCodeTest {

    @Test
    fun `a transfer link survives being drawn and read`() {
        val link = "omnify://transfer?code=12345678"
        val matrix = qrMatrix(link)
        val margin = 4
        val side = matrix.width + 2 * margin
        val scale = 8
        val size = side * scale
        val pixels = IntArray(size * size) { index ->
            val x = index % size / scale - margin
            val y = index / size / scale - margin
            val dark = x in 0 until matrix.width && y in 0 until matrix.height && matrix[x, y]
            if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val read = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(size, size, pixels))))
        assertEquals(link, read.text)
    }
}

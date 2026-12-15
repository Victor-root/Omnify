package com.looker.droidify.compose.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** [content] as a QR code's squares, with no margin: the drawing adds the quiet zone readers need. */
internal fun qrMatrix(content: String): BitMatrix = QRCodeWriter().encode(
    content,
    BarcodeFormat.QR_CODE,
    0,
    0,
    mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
)

/** Squares of quiet zone around a code, the width the QR standard asks readers for. */
private const val QUIET_ZONE_MODULES = 4

/**
 * A QR code of [content], dark on a light ground whatever the theme: readers expect that, and a code
 * drawn light on dark is turned away by many of them.
 */
@Composable
fun QrCode(content: String, size: Dp, modifier: Modifier = Modifier) {
    val matrix = remember(content) { qrMatrix(content) }
    Canvas(modifier = modifier.size(size)) {
        val modules = matrix.width + 2 * QUIET_ZONE_MODULES
        val module = this.size.width / modules
        drawRect(Color.White)
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((x + QUIET_ZONE_MODULES) * module, (y + QUIET_ZONE_MODULES) * module),
                        size = Size(module, module),
                    )
                }
            }
        }
    }
}

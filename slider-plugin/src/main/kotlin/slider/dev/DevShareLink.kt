package slider.dev

import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Share link and QR code generation for the local dev server: builds the live
 * URL (optionally selecting a deck) and renders a deterministic SVG QR code
 * through ZXing core.
 */
public object DevShareLink {
    public fun deckUrl(
        host: String,
        port: Int,
        deck: String? = null,
    ): String {
        val base = "http://$host:$port/"
        val clean = deck?.trim()?.takeIf { it.isNotEmpty() } ?: return base
        return base + "?deck=" + URLEncoder.encode(clean, StandardCharsets.UTF_8)
    }

    public fun qrSvg(
        text: String,
        size: Int = 256,
    ): String {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        val scale = 4
        val width = matrix.width * scale
        val height = matrix.height * scale
        return buildString {
            append("<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"$width\" height=\"$height\" ")
            append("viewBox=\"0 0 $width $height\" shape-rendering=\"crispEdges\">")
            append("<rect width=\"100%\" height=\"100%\" fill=\"#ffffff\"/>")
            for (y in 0 until matrix.height) {
                for (x in 0 until matrix.width) {
                    if (matrix[x, y]) {
                        append("<rect x=\"${x * scale}\" y=\"${y * scale}\" width=\"$scale\" height=\"$scale\" fill=\"#000000\"/>")
                    }
                }
            }
            append("</svg>")
        }
    }
}

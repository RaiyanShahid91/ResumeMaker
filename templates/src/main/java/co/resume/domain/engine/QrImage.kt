package co.resume.domain.engine

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a link as a black-on-white QR PNG and returns its file path (or null when [link] is
 * blank or can't be encoded). The white quiet zone is baked into the PNG, so the code stays
 * scannable even when it lands on a colored header band. Files are cached by link under the
 * app's temp dir, since the layout engine runs for every preview/export.
 */
object QrImage {
    private const val MODULE_PX = 8
    private const val QUIET_ZONE_MODULES = 2

    fun render(link: String): String? {
        val text = link.trim()
        if (text.isEmpty()) return null
        return runCatching {
            val dir = File(System.getProperty("java.io.tmpdir") ?: return null)
            val file = File(dir, "resume_qr_${text.hashCode().toUInt()}.png")
            if (file.exists() && file.length() > 0) return file.absolutePath

            val hints = mapOf(
                EncodeHintType.MARGIN to QUIET_ZONE_MODULES,
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            // Ask for the smallest matrix (0x0) and scale it ourselves for crisp square modules.
            val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, hints)
            val w = matrix.width * MODULE_PX
            val h = matrix.height * MODULE_PX
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                for (x in 0 until w) {
                    pixels[y * w + x] = if (matrix.get(x / MODULE_PX, y / MODULE_PX)) Color.BLACK else Color.WHITE
                }
            }
            val bitmap = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            file.absolutePath
        }.getOrNull()
    }
}

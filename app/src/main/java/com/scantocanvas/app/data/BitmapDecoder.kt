package com.scantocanvas.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.scantocanvas.app.domain.OperationException
import java.io.File
import kotlin.math.max

object BitmapDecoder {
    fun decode(file: File, maxEdge: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw OperationException("Could not read one of the scanned pages.")
        }
        var sample = 1
        while (bounds.outWidth / sample > maxEdge * 2 || bounds.outHeight / sample > maxEdge * 2) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: throw OperationException("Could not read one of the scanned pages.")
        val longest = max(decoded.width, decoded.height)
        if (longest <= maxEdge) return decoded
        val scale = maxEdge.toFloat() / longest
        val width = (decoded.width * scale).toInt().coerceAtLeast(1)
        val height = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, width, height, true)
        if (scaled != decoded) decoded.recycle()
        return scaled
    }
}

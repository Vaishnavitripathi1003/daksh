package com.daksh.ml

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class BlurDetector(
    val minBlurThresholdScore: Float = 35.0f
) {
    data class BlurResult(
        val score: Float,        // 0 to 100
        val isPass: Boolean,
        val rawVariance: Double
    )

    /**
     * Calculates image sharpness using Laplacian Variance algorithm on image pixels.
     * High variance indicates sharp edges (crisp fingerprint ridges).
     * Low variance indicates blur / out of focus.
     */
    fun detectBlur(bitmap: Bitmap): BlurResult {
        val width = bitmap.width
        val height = bitmap.height

        // Downsample if bitmap is large to keep real-time processing fast (100-300 fps compatible)
        val targetWidth = 160
        val targetHeight = (height.toFloat() / width * targetWidth).toInt()
        val resized = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, false)

        val w = resized.width
        val h = resized.height
        val pixels = IntArray(w * h)
        resized.getPixels(pixels, 0, w, 0, 0, w, h)

        // Convert to luminance array
        val gray = DoubleArray(w * h)
        for (i in pixels.indices) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            gray[i] = 0.299 * r + 0.587 * g + 0.114 * b
        }

        // Apply 3x3 Laplacian filter kernel:
        // [  0,  1,  0 ]
        // [  1, -4,  1 ]
        // [  0,  1,  0 ]
        var sum = 0.0
        var sumSq = 0.0
        var count = 0

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val center = gray[y * w + x]
                val up = gray[(y - 1) * w + x]
                val down = gray[(y + 1) * w + x]
                val left = gray[y * w + (x - 1)]
                val right = gray[y * w + (x + 1)]

                val laplacian = up + down + left + right - (4.0 * center)
                sum += laplacian
                sumSq += laplacian * laplacian
                count++
            }
        }

        if (count == 0) return BlurResult(0f, false, 0.0)

        val mean = sum / count
        val variance = (sumSq / count) - (mean * mean)

        // Map variance (typically 0.0 to 1500.0 for mobile cameras) to a 0-100 scale score
        // Score = min(100, variance / 5.0)
        val normalizedScore = min(100.0, max(0.0, variance / 5.0)).toFloat()
        val isPass = normalizedScore >= minBlurThresholdScore

        if (resized != bitmap) {
            resized.recycle()
        }

        return BlurResult(
            score = normalizedScore,
            isPass = isPass,
            rawVariance = variance
        )
    }
}

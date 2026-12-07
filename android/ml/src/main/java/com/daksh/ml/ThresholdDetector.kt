package com.daksh.ml

import android.graphics.Bitmap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class ThresholdDetector(
    val minThresholdScore: Float = 40.0f
) {
    data class ThresholdResult(
        val score: Float,              // 0 to 100 (Threshold / Contrast & Ridge quality score)
        val optimalThreshold: Int,     // Otsu calculated threshold value (0-255)
        val isPass: Boolean,
        val contrastRatio: Float,
        val ridgeDensityRatio: Float
    )

    /**
     * Analyzes image binarization threshold, Otsu dynamic threshold level,
     * contrast ratio between fingerprint ridges and background, and ridge detail quality.
     */
    fun detectThreshold(bitmap: Bitmap): ThresholdResult {
        val width = bitmap.width
        val height = bitmap.height

        val targetWidth = 160
        val targetHeight = (height.toFloat() / width * targetWidth).toInt()
        val resized = Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, false)

        val w = resized.width
        val h = resized.height
        val pixels = IntArray(w * h)
        resized.getPixels(pixels, 0, w, 0, 0, w, h)

        // 1. Calculate Histogram (256 bins)
        val histogram = IntArray(256)
        val grays = IntArray(w * h)

        for (i in pixels.indices) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            val gray = ((0.299 * r) + (0.587 * g) + (0.114 * b)).toInt().coerceIn(0, 255)
            grays[i] = gray
            histogram[gray]++
        }

        val totalPixels = w * h

        // 2. Otsu's Binarization Threshold calculation
        var sum = 0.0
        for (t in 0..255) {
            sum += t * histogram[t]
        }

        var sumB = 0.0
        var wB = 0
        var varMax = 0.0
        var otsuThreshold = 128

        for (t in 0..255) {
            wB += histogram[t]
            if (wB == 0) continue
            val wF = totalPixels - wB
            if (wF == 0) break

            sumB += (t * histogram[t]).toDouble()
            val mB = sumB / wB
            val mF = (sum - sumB) / wF

            val betweenVar = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)
            if (betweenVar > varMax) {
                varMax = betweenVar
                otsuThreshold = t
            }
        }

        // 3. Ridge vs Valley Contrast & Density Evaluation
        var ridgeCount = 0
        var valleyCount = 0
        var ridgeIntensitySum = 0.0
        var valleyIntensitySum = 0.0

        for (g in grays) {
            if (g < otsuThreshold) {
                ridgeCount++
                ridgeIntensitySum += g
            } else {
                valleyCount++
                valleyIntensitySum += g
            }
        }

        val avgRidgeIntensity = if (ridgeCount > 0) ridgeIntensitySum / ridgeCount else 0.0
        val avgValleyIntensity = if (valleyCount > 0) valleyIntensitySum / valleyCount else 255.0

        val contrastRatio = (avgValleyIntensity - avgRidgeIntensity).toFloat() / 255f
        val ridgeDensityRatio = ridgeCount.toFloat() / totalPixels.toFloat()

        // Optimal fingerprint ridge density is between 25% and 65% of capture zone
        val isDensityOptimal = ridgeDensityRatio in 0.20f..0.75f

        // Calculate final threshold & contrast score (0 to 100)
        // Score factors:
        // - Otsu separation variance (varMax)
        // - Contrast ratio (difference between ridge & valley)
        // - Ridge density range check
        val contrastScore = (contrastRatio * 100f).coerceIn(0f, 100f)
        val densityPenalty = if (isDensityOptimal) 1.0f else 0.5f

        val finalScore = (contrastScore * densityPenalty).coerceIn(0f, 100f)
        val isPass = finalScore >= minThresholdScore

        if (resized != bitmap) {
            resized.recycle()
        }

        return ThresholdResult(
            score = finalScore,
            optimalThreshold = otsuThreshold,
            isPass = isPass,
            contrastRatio = contrastRatio,
            ridgeDensityRatio = ridgeDensityRatio
        )
    }
}

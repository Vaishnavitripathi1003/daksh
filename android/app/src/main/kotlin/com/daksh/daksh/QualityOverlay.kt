package com.daksh.daksh

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.daksh.daksh.model.ScanStep
import com.daksh.ml.BlurDetector
import com.daksh.ml.ThresholdDetector

data class QualityRejectionData(
    val step: ScanStep,
    val reason: String,
    val attempts: Int
)

data class GalleryFallbackData(
    val step: ScanStep,
    val attempts: Int
)

data class QualityEvaluationResult(
    val isPassed: Boolean,
    val blurScore: Float,
    val thresholdScore: Float,
    val rejectionReason: String
)

/**
 * Runs BlurDetector & ThresholdDetector algorithms on the captured bitmap.
 * Returns quality score and boolean pass/fail status.
 */
fun evaluateCapturedImageQuality(bitmap: Bitmap): QualityEvaluationResult {
    val blurDetector = BlurDetector(minBlurThresholdScore = 35.0f)
    val thresholdDetector = ThresholdDetector(minThresholdScore = 40.0f)

    val blurRes = blurDetector.detectBlur(bitmap)
    val threshRes = thresholdDetector.detectThreshold(bitmap)

    val isPassed = blurRes.isPass && threshRes.isPass

    android.util.Log.i(
        "CAMERA_CLICK_QUALITY",
        "📸 CAMERA CAPTURE EVALUATION -> Blur: ${blurRes.score.toInt()}/100 (Pass: ${blurRes.isPass}, Variance: ${"%.2f".format(blurRes.rawVariance)}), " +
                "Threshold: ${threshRes.score.toInt()}/100 (Pass: ${threshRes.isPass}, Otsu: ${threshRes.optimalThreshold}, Contrast: ${"%.2f".format(threshRes.contrastRatio * 100)}%)"
    )

    val reason = when {
        !blurRes.isPass && !threshRes.isPass ->
            "Image failed quality check: Excessive Blur (${blurRes.score.toInt()}/100) and Low Ridge Contrast (${threshRes.score.toInt()}/100). Please hold device steady with good lighting."
        !blurRes.isPass ->
            "Image is too blurry (Blur Score: ${blurRes.score.toInt()}/100, min 35 required). Please hold device steady and recapture."
        !threshRes.isPass ->
            "Low ridge contrast (Clarity Score: ${threshRes.score.toInt()}/100, min 40 required). Please ensure finger is well illuminated."
        else -> "Quality Passed"
    }

    return QualityEvaluationResult(
        isPassed = isPassed,
        blurScore = blurRes.score,
        thresholdScore = threshRes.score,
        rejectionReason = reason
    )
}

/**
 * Accept & Reject Dialog shown after image passes quality check or is selected from gallery.
 */
@Composable
fun ScanAcceptRejectDialog(
    stepName: String,
    bitmap: Bitmap,
    blurScore: Float,
    thresholdScore: Float,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    Dialog(
        onDismissRequest = onReject,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0F172A))
                .border(2.dp, Color(0xFF6366F1), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "QUALITY CHECK PASSED",
                    color = Color(0xFF22C55E),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )

                Text(
                    text = stepName.uppercase(),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Bitmap Image Preview
                Box(
                    modifier = Modifier
                        .size(190.dp, 240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(16.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "Captured Fingerprint",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quality Scores Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Text(
                        text = "Blur: ${blurScore.toInt()}/100",
                        color = if (blurScore >= 35f) Color(0xFF22C55E) else Color(0xFFEF4444),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Clarity: ${thresholdScore.toInt()}/100",
                        color = if (thresholdScore >= 40f) Color(0xFF22C55E) else Color(0xFFEF4444),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Accept / Reject Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Reject", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REJECT", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onAccept,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = "Accept", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ACCEPT", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

/**
 * Gallery Upload Offer Dialog when 2 camera capture attempts have failed.
 */
@Composable
fun GalleryFallbackDialog(
    stepName: String,
    attempts: Int,
    onPickGallery: () -> Unit,
    onRetryCamera: () -> Unit
) {
    Dialog(
        onDismissRequest = onRetryCamera,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF0F172A))
                .border(2.dp, Color(0xFFF59E0B), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Quality Failed",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "FAILED $attempts ATTEMPTS",
                    color = Color(0xFFF59E0B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Quality Check Failed for $stepName",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Camera captures did not pass blur and ridge contrast thresholds after 2 attempts. You can select a clear fingerprint photo from your gallery instead.",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6366F1)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = "Gallery", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("UPLOAD FROM GALLERY", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

               /* TextButton(
                    onClick = onRetryCamera,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("RETRY CAMERA CAPTURE", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }*/
            }
        }
    }
}

/**
 * Quality Overlay with Oval Scanning Target, Rejection Banner & Retry Button.
 */
@Composable
fun QualityOverlayCard(
    rejectionReason: String,
    attemptNumber: Int,
    onRecapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .padding(horizontal = 20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.92f)),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Error,
                    contentDescription = "Rejected",
                    tint = Color(0xFFFF1744),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "QUALITY CHECK FAILED (ATTEMPT $attemptNumber/2)",
                    color = Color(0xFFFF1744),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = rejectionReason,
                color = Color.White,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onRecapture,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Recapture", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("RE-CAPTURE PHOTO", fontWeight = FontWeight.Bold)
            }
        }
    }
}

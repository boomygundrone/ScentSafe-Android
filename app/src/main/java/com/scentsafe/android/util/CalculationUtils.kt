package com.scentsafe.android.util

import com.scentsafe.android.model.Point2D
import kotlin.math.atan2
import kotlin.math.sqrt

object CalculationUtils {

    val leftEyeIndices = intArrayOf(33, 160, 158, 133, 153, 144)
    val rightEyeIndices = intArrayOf(362, 385, 387, 263, 373, 380)

    val mouthIndices = intArrayOf(13, 14, 12, 15, 61, 291)

    val mouthLandmarkIndices = setOf(
        0, 11, 12, 13, 14, 15, 16, 17, 18, 200, 199, 175,
        61, 84, 314, 405, 320, 307, 375, 321, 308, 324, 318, 402, 317,
        87, 178, 88, 95, 78, 191, 80, 81, 82, 312, 311, 310, 415,
        291, 39, 181, 269
    )

    val eyeLandmarkIndices = setOf(
        33, 7, 163, 144, 145, 153, 154, 155, 133, 173, 157, 158, 159, 160, 161, 246,
        362, 382, 381, 380, 374, 373, 390, 249, 263, 466, 388, 387, 386, 385, 384, 398
    )

    fun calculateEAR(landmarks: List<Point2D>): Double {
        if (landmarks.size < 468) return 0.3

        val leftPoints = leftEyeIndices.map { landmarks[it] }
        val rightPoints = rightEyeIndices.map { landmarks[it] }

        val leftEAR = calculateSingleEyeEAR(leftPoints)
        val rightEAR = calculateSingleEyeEAR(rightPoints)

        return (leftEAR + rightEAR) / 2.0
    }

    private fun calculateSingleEyeEAR(points: List<Point2D>): Double {
        if (points.size != 6) return 0.0
        val vertical1 = distance(points[1], points[5])
        val vertical2 = distance(points[2], points[4])
        val horizontal = distance(points[0], points[3])
        if (horizontal <= 0) return 0.0
        return (vertical1 + vertical2) / (2.0 * horizontal)
    }

    fun calculateMAR(landmarks: List<Point2D>): Double {
        if (landmarks.size < 468) return 0.3

        val upperLip = landmarks[13]
        val lowerLip = landmarks[14]
        val upperLip2 = landmarks[12]
        val lowerLip2 = landmarks[15]
        val leftCorner = landmarks[61]
        val rightCorner = landmarks[291]

        val vertical1 = distance(upperLip, lowerLip)
        val vertical2 = distance(upperLip2, lowerLip2)
        val avgVertical = (vertical1 + vertical2) / 2.0
        val horizontal = distance(leftCorner, rightCorner)

        if (horizontal <= 0) return 0.0
        return avgVertical / horizontal
    }

    fun calculateHeadPose(
        landmarks: List<Point2D>,
        imageWidth: Float = 640f,
        imageHeight: Float = 480f
    ): Triple<Double, Double, Double> {
        if (landmarks.size < 468) return Triple(0.0, 0.0, 0.0)

        val nose = landmarks[1]
        val leftEye = landmarks[33]
        val rightEye = landmarks[263]

        val eyeMidX = (leftEye.x + rightEye.x) / 2.0f
        val eyeMidY = (leftEye.y + rightEye.y) / 2.0f

        val interEyeDist = distance(leftEye, rightEye)
        val noseDropY = (nose.y - eyeMidY).toDouble()
        val pitch = atan2(noseDropY, interEyeDist) * 180.0 / Math.PI
        val yaw = atan2((nose.x - eyeMidX).toDouble(), interEyeDist) * 180.0 / Math.PI

        val dx = (rightEye.x - leftEye.x).toDouble()
        val dy = (rightEye.y - leftEye.y).toDouble()
        val roll = atan2(dy, dx) * 180.0 / Math.PI

        return Triple(pitch, yaw, roll)
    }

    fun distance(p1: Point2D, p2: Point2D): Double {
        val dx = (p1.x - p2.x).toDouble()
        val dy = (p1.y - p2.y).toDouble()
        return sqrt(dx * dx + dy * dy)
    }

    fun isMouthLandmark(index: Int): Boolean = mouthLandmarkIndices.contains(index)
    fun isEyeLandmark(index: Int): Boolean = eyeLandmarkIndices.contains(index)
}

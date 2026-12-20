package com.motionx.app

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.min

data class MotionPoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val imageX: Float,
    val imageY: Float,
    val visibility: Float
)

data class MotionFrame(
    val timeMs: Long,
    val points: List<MotionPoint>
)

class PoseVideoProcessor(private val context: Context) {
    companion object {
        const val MAX_VIDEO_MS = 20_000L
        const val SAMPLE_INTERVAL_MS = 250L
    }

    fun process(
        uri: Uri,
        onProgress: (Int, Int) -> Unit,
        onComplete: (List<MotionFrame>) -> Unit,
        onError: (String) -> Unit
    ) {
        Thread {
            var retriever: MediaMetadataRetriever? = null
            var landmarker: PoseLandmarker? = null
            try {
                retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val duration = retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_DURATION
                )?.toLongOrNull() ?: 0L
                require(duration > 0L) { "Could not read video duration." }

                val processDuration = min(duration, MAX_VIDEO_MS)
                val total = ((processDuration + SAMPLE_INTERVAL_MS - 1) / SAMPLE_INTERVAL_MS).toInt()
                val options = PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(
                        BaseOptions.builder()
                            .setModelAssetPath("pose_landmarker_lite.task")
                            .build()
                    )
                    .setRunningMode(RunningMode.VIDEO)
                    .setNumPoses(1)
                    .build()

                val poseLandmarker = PoseLandmarker.createFromOptions(context, options)
                landmarker = poseLandmarker
                val frames = ArrayList<MotionFrame>()
                var timeMs = 0L
                var processed = 0

                while (timeMs < processDuration) {
                    val bitmap: Bitmap? = retriever.getFrameAtTime(
                        timeMs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST
                    )
                    if (bitmap != null) {
                        try {
                            val mpImage = BitmapImageBuilder(bitmap).build()
                            val result = poseLandmarker.detectForVideo(mpImage, timeMs)
                            val normalized = result.landmarks().firstOrNull()
                            val world = result.worldLandmarks().firstOrNull()
                            if (normalized != null && world != null) {
                                val count = min(normalized.size, world.size)
                                val points = ArrayList<MotionPoint>(count)
                                for (i in 0 until count) {
                                    val imagePoint = normalized[i]
                                    val worldPoint = world[i]
                                    points.add(
                                        MotionPoint(
                                            x = worldPoint.x(),
                                            y = worldPoint.y(),
                                            z = worldPoint.z(),
                                            imageX = imagePoint.x(),
                                            imageY = imagePoint.y(),
                                            visibility = imagePoint.visibility().orElse(0f)
                                        )
                                    )
                                }
                                frames.add(MotionFrame(timeMs, points))
                            }
                        } finally {
                            bitmap.recycle()
                        }
                    }
                    processed++
                    onProgress(processed, total)
                    timeMs += SAMPLE_INTERVAL_MS
                }

                require(frames.isNotEmpty()) {
                    "No person was detected. Try a brighter video with the full body visible."
                }
                onComplete(frames)
            } catch (error: Exception) {
                onError(error.message ?: "Motion analysis failed.")
            } finally {
                try { landmarker?.close() } catch (_: Exception) {}
                try { retriever?.release() } catch (_: Exception) {}
            }
        }.start()
    }
}

object MotionJson {
    fun encode(frames: List<MotionFrame>): String {
        val root = JSONObject()
        root.put("format", "MOTION-X")
        root.put("version", 1)
        root.put("coordinateSystem", "MediaPipe world landmarks in meters; origin at hip center")
        root.put("landmarkCount", 33)
        val frameArray = JSONArray()
        frames.forEach { frame ->
            val frameObject = JSONObject()
            frameObject.put("timeMs", frame.timeMs)
            val points = JSONArray()
            frame.points.forEachIndexed { index, point ->
                points.put(
                    JSONObject()
                        .put("id", index)
                        .put("x", point.x.toDouble())
                        .put("y", point.y.toDouble())
                        .put("z", point.z.toDouble())
                        .put("imageX", point.imageX.toDouble())
                        .put("imageY", point.imageY.toDouble())
                        .put("visibility", point.visibility.toDouble())
                )
            }
            frameObject.put("landmarks", points)
            frameArray.put(frameObject)
        }
        root.put("frames", frameArray)
        return root.toString(2)
    }
}

package com.motionx.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var statusText: TextView
    private lateinit var progressText: TextView
    private lateinit var preview: SkeletonPreviewView
    private lateinit var exportButton: Button
    private var motionFrames: List<MotionFrame> = emptyList()
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(10, 13, 22)
        window.navigationBarColor = Color.rgb(10, 13, 22)
        buildHome()
    }

    private fun buildHome() {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(24))
            setBackgroundColor(Color.rgb(10, 13, 22))
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(page)
        }

        page.addView(label("MOTION X", 30f, Color.WHITE, true))
        page.addView(label("MOBILE MOTION CAPTURE STUDIO", 11f, Color.rgb(91, 220, 190), true).apply {
            letterSpacing = 0.12f
            setPadding(0, dp(5), 0, dp(22))
        })

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(24), dp(20), dp(24))
            background = rounded(Color.rgb(21, 29, 43), 22)
        }
        hero.addView(label("TURN MOVEMENT INTO ANIMATION", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
        })
        hero.addView(label("On-device pose tracking • 33 body landmarks • 3D coordinates", 13f, Color.rgb(178, 190, 207), false).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(0, dp(12), 0, 0)
        })
        page.addView(hero, matchWrap())

        page.addView(sectionTitle("CREATE A MOTION"))
        page.addView(actionButton("●   Record a movement") { recordVideo() })
        page.addView(actionButton("＋   Import a video") { importVideo() })

        page.addView(sectionTitle("POSE PREVIEW"))
        preview = SkeletonPreviewView(this).apply {
            background = rounded(Color.rgb(15, 22, 34), 18)
        }
        page.addView(preview, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(330)
        ))

        progressText = label("READY  •  Waiting for a video", 12f, Color.rgb(91, 220, 190), true).apply {
            setPadding(0, dp(16), 0, dp(5))
        }
        page.addView(progressText)
        statusText = label("Videos are processed locally on this device.", 12f, Color.rgb(155, 169, 190), false)
        page.addView(statusText)

        exportButton = actionButton("↓   Export motion JSON") { exportMotion() }
        exportButton.isEnabled = false
        exportButton.alpha = 0.45f
        page.addView(exportButton.apply { setPadding(dp(12), dp(10), dp(12), dp(10)) })

        page.addView(sectionTitle("HOW IT WORKS"))
        listOf(
            "01  Capture — record or choose a video",
            "02  Track — detect 33 body landmarks",
            "03  Motion — extract 3D joint coordinates",
            "04  Export — save reusable motion data"
        ).forEach { step ->
            page.addView(label(step, 14f, Color.rgb(205, 214, 228), false).apply {
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(Color.rgb(18, 23, 35), 12)
            }, matchWrap().apply { bottomMargin = dp(8) })
        }
        setContentView(scroll)
    }

    private fun recordVideo() {
        val intent = Intent(MediaStore.ACTION_VIDEO_CAPTURE)
        if (intent.resolveActivity(packageManager) != null) {
            startActivityForResult(intent, REQUEST_RECORD)
        } else {
            statusText.text = "No camera app is available on this device."
        }
    }

    private fun importVideo() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
        }
        startActivityForResult(intent, REQUEST_IMPORT)
    }

    private fun startAnalysis(uri: Uri) {
        motionFrames = emptyList()
        exportButton.isEnabled = false
        exportButton.alpha = 0.45f
        preview.setFrame(null)
        progressText.text = "PREPARING  •  Loading pose model"
        statusText.text = "Analyzing up to the first 20 seconds. Keep the full body visible."
        PoseVideoProcessor(this).process(
            uri,
            onProgress = { done, total ->
                runOnUiThread {
                    progressText.text = "ANALYZING  •  $done / $total frames"
                }
            },
            onComplete = { frames ->
                runOnUiThread {
                    motionFrames = frames
                    preview.setFrame(frames.lastOrNull())
                    progressText.text = "COMPLETE  •  ${frames.size} motion frames"
                    statusText.text = "33-point body tracking data is ready to export."
                    exportButton.isEnabled = true
                    exportButton.alpha = 1f
                }
            },
            onError = { message ->
                runOnUiThread {
                    progressText.text = "ANALYSIS FAILED"
                    statusText.text = message
                }
            }
        )
    }

    private fun exportMotion() {
        if (motionFrames.isEmpty()) return
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "motion-x-animation.json")
        }
        startActivityForResult(intent, REQUEST_EXPORT)
    }

    @Deprecated("Uses the platform activity-result callback for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) {
            if (requestCode == REQUEST_IMPORT || requestCode == REQUEST_RECORD) {
                statusText.text = "No video selected."
            }
            return
        }
        when (requestCode) {
            REQUEST_RECORD, REQUEST_IMPORT -> {
                val uri = data?.data
                if (uri != null) startAnalysis(uri)
                else statusText.text = "Could not open the selected video."
            }
            REQUEST_EXPORT -> {
                val uri = data?.data
                if (uri != null) {
                    try {
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(MotionJson.encode(motionFrames).toByteArray(Charsets.UTF_8))
                        }
                        progressText.text = "EXPORTED  •  JSON motion file saved"
                        statusText.text = "You can import this motion data into your own tools."
                    } catch (error: Exception) {
                        statusText.text = "Export failed: ${error.message}"
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    private fun sectionTitle(value: String) = label(value, 12f, Color.rgb(125, 145, 170), true).apply {
        setPadding(0, dp(24), 0, dp(12))
    }

    private fun actionButton(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        textSize = 15f
        isAllCaps = false
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(35, 116, 105), 14)
        setPadding(dp(12), dp(9), dp(12), dp(9))
        setOnClickListener { action() }
        layoutParams = matchWrap().apply { bottomMargin = dp(10) }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_RECORD = 1001
        private const val REQUEST_IMPORT = 1002
        private const val REQUEST_EXPORT = 1003
    }
}

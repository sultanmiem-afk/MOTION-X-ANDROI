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

class MainActivity : Activity() {
    private lateinit var statusText: TextView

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
            setPadding(0, dp(5), 0, dp(24))
        })

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(26), dp(20), dp(26))
            background = rounded(Color.rgb(21, 29, 43), 22)
        }
        hero.addView(label("TURN MOVEMENT INTO ANIMATION", 19f, Color.WHITE, true).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
        })
        hero.addView(label("Record a movement or import a video.\nYour motion-capture workspace starts here.", 14f, Color.rgb(178, 190, 207), false).apply {
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(0, dp(12), 0, dp(6))
        })
        page.addView(hero, matchWrap())

        page.addView(sectionTitle("CREATE A MOTION"))
        page.addView(actionButton("●   Record a movement") { recordVideo() })
        page.addView(actionButton("＋   Import a video") { importVideo() })

        page.addView(sectionTitle("WORKFLOW"))
        listOf(
            "01  Capture — record your movement",
            "02  Track — detect body pose and joints",
            "03  Animate — apply motion to a 3D rig",
            "04  Export — use animation in your projects"
        ).forEach { step ->
            page.addView(label(step, 14f, Color.rgb(205, 214, 228), false).apply {
                setPadding(dp(14), dp(13), dp(14), dp(13))
                background = rounded(Color.rgb(18, 23, 35), 12)
            }, matchWrap().apply { bottomMargin = dp(8) })
        }

        statusText = label("READY  •  Capture engine setup is next", 12f, Color.rgb(91, 220, 190), true).apply {
            setPadding(0, dp(20), 0, 0)
        }
        page.addView(statusText)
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

    @Deprecated("Uses the platform activity-result callback for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) {
            statusText.text = "No video selected."
            return
        }
        val uri: Uri? = data?.data
        statusText.text = when (requestCode) {
            REQUEST_RECORD -> "VIDEO RECORDED  •  ${uri ?: "Ready for motion analysis"}"
            REQUEST_IMPORT -> "VIDEO IMPORTED  •  ${uri ?: "No file URI"}"
            else -> "READY"
        }
    }

    private fun sectionTitle(value: String) = label(value, 12f, Color.rgb(125, 145, 170), true).apply {
        setPadding(0, dp(26), 0, dp(12))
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
    }
}

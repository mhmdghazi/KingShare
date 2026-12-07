package com.kingshare.app

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat

class MainActivity : AppCompatActivity() {

    private val navyDark = Color.parseColor("#0F2A66")
    private val navyLight = Color.parseColor("#2F63D6")
    private val purpleDark = Color.parseColor("#5B2A9E")
    private val purpleLight = Color.parseColor("#9B5CF0")
    private val silverLight = Color.parseColor("#F6F7F9")
    private val silverMid = Color.parseColor("#CBD0D8")
    private val silverEnd = Color.parseColor("#E9ECF0")
    private val silverBorder = Color.parseColor("#B3B9C3")
    private val silverText = Color.parseColor("#2B3340")
    private val silverIcon = Color.parseColor("#4F5866")
    private val taglineColor = Color.parseColor("#4A5878")
    private val skyBottom = Color.parseColor("#EEF3FD")

    // حاجز النقر المتكرر
    private var lastTapMs = 0L

    private fun guardTap(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTapMs < 500L) return false
        lastTapMs = now
        return true
    }

    private val pickFiles = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val list = result.data?.getStringArrayListExtra("uris") ?: arrayListOf()
            if (list.isNotEmpty()) {
                val i = Intent(this, SendActivity::class.java)
                i.putStringArrayListExtra("uris", ArrayList(list))
                startActivity(i)
            }
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.WHITE
        window.navigationBarColor = skyBottom
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.WHITE, skyBottom)
        )

        val pattern = ImageView(this)
        pattern.setImageResource(R.drawable.bg_home_pattern)
        pattern.scaleType = ImageView.ScaleType.CENTER_CROP
        pattern.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        root.addView(
            pattern,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // ScrollView حول العمود حتى لا يُقتطع المحتوى على الشاشات الصغيرة
        val scroll = ScrollView(this)
        scroll.isFillViewport = true
        scroll.overScrollMode = View.OVER_SCROLL_NEVER
        scroll.isVerticalScrollBarEnabled = false

        val column = LinearLayout(this)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER_HORIZONTAL
        column.setPadding(dp(24), dp(80), dp(24), dp(24))
        scroll.addView(
            column,
            ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        root.addView(
            scroll,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val title = TextView(this)
        title.text = getString(R.string.app_name)
        title.textSize = 36f
        title.typeface = Typeface.DEFAULT_BOLD
        title.letterSpacing = 0.02f
        title.setTextColor(navyDark)
        title.gravity = Gravity.CENTER
        column.addView(title)

        val tagline = TextView(this)
        tagline.text = getString(R.string.tagline)
        tagline.textSize = 15f
        tagline.setTextColor(taglineColor)
        tagline.gravity = Gravity.CENTER
        val tagParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        tagParams.topMargin = dp(10)
        tagParams.bottomMargin = dp(32)
        column.addView(tagline, tagParams)

        column.addView(makeMainButton(getString(R.string.send), navyDark, navyLight) {
            if (guardTap()) {
                pickFiles.launch(Intent(this, FilePickerActivity::class.java))
            }
        })
        column.addView(makeMainButton(getString(R.string.receive), purpleDark, purpleLight) {
            if (guardTap()) {
                startActivity(Intent(this, ReceiveActivity::class.java))
            }
        })
        column.addView(makeReceivedFilesButton())

        val profileParams = FrameLayout.LayoutParams(
            dp(48), dp(48), Gravity.TOP or Gravity.END
        )
        profileParams.topMargin = dp(16)
        profileParams.marginEnd = dp(18)
        root.addView(makeProfileButton(), profileParams)

        setContentView(root)
    }

    private fun comingSoon() {
        Toast.makeText(this, getString(R.string.coming_soon), Toast.LENGTH_SHORT).show()
    }

    private fun makeMainButton(
        label: String,
        c1: Int,
        c2: Int,
        onClick: () -> Unit
    ): TextView {
        val b = TextView(this)
        b.text = label
        b.textSize = 20f
        b.typeface = Typeface.DEFAULT_BOLD
        b.letterSpacing = 0.02f
        b.setTextColor(Color.WHITE)
        b.gravity = Gravity.CENTER

        val bg = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2))
        bg.cornerRadius = dp(22).toFloat()

        // mask مطابق للشكل حتى لا يخرج الـ ripple عن الحواف المستديرة
        val mask = GradientDrawable().apply {
            cornerRadius = dp(22).toFloat()
            setColor(Color.WHITE)
        }
        b.background = RippleDrawable(
            ColorStateList.valueOf(Color.argb(64, 255, 255, 255)),
            bg,
            mask
        )

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(76)
        )
        params.topMargin = dp(16)
        b.layoutParams = params

        b.setOnClickListener { onClick() }
        return b
    }

    private fun makeReceivedFilesButton(): LinearLayout {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(dp(18), 0, dp(18), 0)

        val bg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(silverLight, silverMid, silverEnd)
        )
        bg.cornerRadius = dp(18).toFloat()
        bg.setStroke(dp(1), silverBorder)

        val mask = GradientDrawable().apply {
            cornerRadius = dp(18).toFloat()
            setColor(Color.WHITE)
        }
        row.background = RippleDrawable(
            ColorStateList.valueOf(Color.argb(40, 0, 0, 0)),
            bg,
            mask
        )

        row.addView(FileIconView(this, silverIcon), LinearLayout.LayoutParams(dp(26), dp(26)))

        val label = TextView(this)
        label.text = getString(R.string.received_files)
        label.textSize = 17f
        label.typeface = Typeface.DEFAULT_BOLD
        label.setTextColor(silverText)
        val labelParams = LinearLayout.LayoutParams(
            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        )
        labelParams.marginStart = dp(12)
        row.addView(label, labelParams)

        val rtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val chevron = TextView(this)
        chevron.text = if (rtl) "\u2039" else "\u203A"
        chevron.textSize = 26f
        chevron.setTextColor(silverIcon)
        row.addView(chevron)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(60)
        )
        params.topMargin = dp(16)
        row.layoutParams = params

        row.setOnClickListener {
            if (guardTap()) comingSoon()
        }
        return row
    }

    private fun makeProfileButton(): FrameLayout {
        val circle = FrameLayout(this)
        val bg = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(silverLight, silverMid, silverEnd)
        )
        bg.shape = GradientDrawable.OVAL
        bg.setStroke(dp(1), silverBorder)

        val mask = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.WHITE)
        }
        circle.background = RippleDrawable(
            ColorStateList.valueOf(Color.argb(40, 0, 0, 0)),
            bg,
            mask
        )
        circle.contentDescription = getString(R.string.profile)

        circle.addView(
            PersonIconView(this, silverIcon),
            FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER)
        )

        circle.setOnClickListener {
            if (guardTap()) comingSoon()
        }
        return circle
    }
}

private class PersonIconView(context: Context, private val tint: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = tint
        paint.style = Paint.Style.FILL
        val w = width.toFloat()
        val h = height.toFloat()

        // الرأس
        canvas.drawCircle(w / 2f, h * 0.32f, w * 0.20f, paint)

        // الجسم — ينتهي داخل الحدود (كان 1.10f سابقاً خارج الـ View)
        val body = RectF(w * 0.18f, h * 0.58f, w * 0.82f, h * 0.92f)
        canvas.drawRoundRect(body, w * 0.30f, w * 0.30f, paint)
    }
}

private class FileIconView(context: Context, private val tint: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = tint
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width * 0.09f
        paint.strokeJoin = Paint.Join.ROUND
        paint.strokeCap = Paint.Cap.ROUND

        val w = width.toFloat()
        val h = height.toFloat()
        val l = w * 0.22f
        val r = w * 0.78f
        val t = h * 0.10f
        val b = h * 0.90f
        val fold = w * 0.20f

        val path = Path()
        path.moveTo(l, t)
        path.lineTo(r - fold, t)
        path.lineTo(r, t + fold)
        path.lineTo(r, b)
        path.lineTo(l, b)
        path.close()
        canvas.drawPath(path, paint)
        canvas.drawLine(r - fold, t, r - fold, t + fold, paint)
        canvas.drawLine(r - fold, t + fold, r, t + fold, paint)
    }
}

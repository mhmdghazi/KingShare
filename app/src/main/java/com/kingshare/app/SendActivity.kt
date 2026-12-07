package com.kingshare.app

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class SendActivity : AppCompatActivity() {

    private val navy = Color.parseColor("#0F2A66")
    private val navyLight = Color.parseColor("#2F63D6")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navyLight

        val count = intent.getStringArrayListExtra("uris")?.size ?: 0

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(navy, navyLight)
        )

        // الرادار في المنتصف
        root.addView(
            RadarView(this, navy),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        // الشريط العلوي
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(8), dp(12), dp(20), dp(12))

        val close = TextView(this)
        close.text = "\u2715"
        close.textSize = 22f
        close.setTextColor(Color.WHITE)
        close.setPadding(dp(14), dp(6), dp(14), dp(6))
        close.setOnClickListener { finish() }
        bar.addView(close)

        val title = TextView(this)
        title.text = "إرسال"
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val files = TextView(this)
        files.text = "$count ملف"
        files.textSize = 15f
        files.setTextColor(Color.WHITE)
        val fbg = GradientDrawable()
        fbg.cornerRadius = dp(14).toFloat()
        fbg.setColor(Color.parseColor("#33FFFFFF"))
        files.background = fbg
        files.setPadding(dp(14), dp(6), dp(14), dp(6))
        bar.addView(files)

        root.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )

        // الجزء السفلي
        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.gravity = Gravity.CENTER_HORIZONTAL
        bottom.setPadding(dp(24), 0, dp(24), dp(28))

        val status = TextView(this)
        status.text = "جارٍ البحث عن أجهزة قريبة..."
        status.textSize = 18f
        status.typeface = Typeface.DEFAULT_BOLD
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER
        bottom.addView(status)

        val hint = TextView(this)
        hint.text = "اطلب من المستلم فتح التطبيق والضغط على «استقبال»"
        hint.textSize = 14f
        hint.setTextColor(Color.parseColor("#CCFFFFFF"))
        hint.gravity = Gravity.CENTER
        val hp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        hp.topMargin = dp(8)
        hp.bottomMargin = dp(20)
        bottom.addView(hint, hp)

        val cancel = TextView(this)
        cancel.text = "إلغاء"
        cancel.textSize = 17f
        cancel.typeface = Typeface.DEFAULT_BOLD
        cancel.setTextColor(Color.WHITE)
        cancel.gravity = Gravity.CENTER
        val cbg = GradientDrawable()
        cbg.cornerRadius = dp(18).toFloat()
        cbg.setColor(Color.parseColor("#33FFFFFF"))
        cbg.setStroke(dp(1), Color.parseColor("#66FFFFFF"))
        cancel.background = cbg
        cancel.setOnClickListener { finish() }
        bottom.addView(
            cancel,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54))
        )

        root.addView(
            bottom,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        )

        setContentView(root)
    }
}

private class RadarView(context: Context, private val navy: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var progress = 0f

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 3000
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator.start()
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxR = minOf(width, height) / 2f
        val minR = maxR * 0.22f

        for (i in 0 until 3) {
            val p = (progress + i / 3f) % 1f
            val r = minR + (maxR - minR) * p

            paint.style = Paint.Style.FILL
            paint.color = Color.WHITE
            paint.alpha = ((1f - p) * 55).toInt()
            canvas.drawCircle(cx, cy, r, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f
            paint.color = Color.WHITE
            paint.alpha = ((1f - p) * 150).toInt()
            canvas.drawCircle(cx, cy, r, paint)
        }

        // الدائرة المركزية
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.alpha = 255
        canvas.drawCircle(cx, cy, minR, paint)

        // أيقونة الشخص
        paint.color = navy
        paint.alpha = 255
        canvas.drawCircle(cx, cy - minR * 0.22f, minR * 0.28f, paint)
        val body = RectF(cx - minR * 0.48f, cy + minR * 0.14f, cx + minR * 0.48f, cy + minR * 0.62f)
        canvas.drawRoundRect(body, minR * 0.26f, minR * 0.26f, paint)
    }
}

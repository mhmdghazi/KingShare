package com.kingshare.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val gold = Color.parseColor("#D4AF37")
    private val darkBg = Color.parseColor("#14110A")
    private val cardBg = Color.parseColor("#2A2412")

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = darkBg
        window.navigationBarColor = darkBg

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL
        root.setBackgroundColor(darkBg)
        root.setPadding(dp(24), dp(72), dp(24), dp(24))

        val title = TextView(this)
        title.text = getString(R.string.app_name)
        title.textSize = 40f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(gold)
        title.gravity = Gravity.CENTER
        root.addView(title)

        val tagline = TextView(this)
        tagline.text = getString(R.string.tagline)
        tagline.textSize = 16f
        tagline.setTextColor(Color.parseColor("#C9B98A"))
        tagline.gravity = Gravity.CENTER
        val tagParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        tagParams.topMargin = dp(12)
        tagParams.bottomMargin = dp(48)
        tagline.layoutParams = tagParams
        root.addView(tagline)

        root.addView(makeButton(getString(R.string.send), true))
        root.addView(makeButton(getString(R.string.receive), false))

        setContentView(root)
    }

    private fun makeButton(label: String, filled: Boolean): TextView {
        val b = TextView(this)
        b.text = label
        b.textSize = 22f
        b.typeface = Typeface.DEFAULT_BOLD
        b.gravity = Gravity.CENTER

        val bg = GradientDrawable()
        bg.cornerRadius = dp(22).toFloat()
        if (filled) {
            bg.setColor(gold)
            b.setTextColor(darkBg)
        } else {
            bg.setColor(cardBg)
            bg.setStroke(dp(2), gold)
            b.setTextColor(gold)
        }
        b.background = bg

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(88)
        )
        params.topMargin = dp(20)
        b.layoutParams = params

        b.setOnClickListener {
            Toast.makeText(this, getString(R.string.coming_soon), Toast.LENGTH_SHORT).show()
        }
        return b
    }
}


package com.kingshare.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val blue = Color.parseColor("#2878D0")
    private val backgroundColor = Color.parseColor("#F4F9FF")
    private val textColor = Color.parseColor("#183B60")

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = backgroundColor
        window.navigationBarColor = backgroundColor
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER_HORIZONTAL

        // خلفية King Share ذات الأيقونات الـ11
        root.setBackgroundResource(R.drawable.bg_home_pattern)

        root.setPadding(dp(24), dp(72), dp(24), dp(24))

        val title = TextView(this)
        title.text = getString(R.string.app_name)
        title.textSize = 38f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(blue)
        title.gravity = Gravity.CENTER
        root.addView(title)

        val tagline = TextView(this)
        tagline.text = getString(R.string.tagline)
        tagline.textSize = 16f
        tagline.setTextColor(textColor)
        tagline.gravity = Gravity.CENTER

        val tagParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        tagParams.topMargin = dp(12)
        tagParams.bottomMargin = dp(48)
        root.addView(tagline, tagParams)

        root.addView(makeButton(getString(R.string.send), true))
        root.addView(makeButton(getString(R.string.receive), false))

        setContentView(root)
    }

    private fun makeButton(label: String, filled: Boolean): TextView {
        val button = TextView(this)
        button.text = label
        button.textSize = 22f
        button.typeface = Typeface.DEFAULT_BOLD
        button.gravity = Gravity.CENTER

        val bg = GradientDrawable()
        bg.cornerRadius = dp(22).toFloat()

        if (filled) {
            bg.setColor(blue)
            button.setTextColor(Color.WHITE)
        } else {
            bg.setColor(Color.WHITE)
            bg.setStroke(dp(2), blue)
            button.setTextColor(blue)
        }

        button.background = bg

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(88)
        )
        params.topMargin = dp(20)
        button.layoutParams = params

        button.setOnClickListener {
            Toast.makeText(
                this,
                getString(R.string.coming_soon),
                Toast.LENGTH_SHORT
            ).show()
        }

        return button
    }
}

package com.kingshare.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView

object Ui {

    val navyDark: Int = Color.parseColor("#0F2A66")
    val navyLight: Int = Color.parseColor("#2F63D6")

    fun dp(context: Context, v: Int): Int =
        (v * context.resources.displayMetrics.density).toInt()

    fun placeholderScreen(activity: Activity, titleText: String, messageText: String): View {
        activity.window.statusBarColor = navyDark
        activity.window.navigationBarColor = Color.WHITE

        val root = LinearLayout(activity)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.WHITE)

        val header = TextView(activity)
        header.text = titleText
        header.textSize = 20f
        header.typeface = Typeface.DEFAULT_BOLD
        header.setTextColor(Color.WHITE)
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 20))
        header.background = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(navyDark, navyLight)
        )
        root.addView(
            header,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val message = TextView(activity)
        message.text = messageText
        message.textSize = 18f
        message.setTextColor(Color.parseColor("#4A5878"))
        message.gravity = Gravity.CENTER
        root.addView(
            message,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        return root
    }
}

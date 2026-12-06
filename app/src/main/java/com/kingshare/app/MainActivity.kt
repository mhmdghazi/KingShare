package com.kingshare.app

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = TextView(this)
        text.text = "King Share"
        text.textSize = 32f
        text.setTextColor(Color.parseColor("#1565C0"))
        text.gravity = Gravity.CENTER

        setContentView(text)
    }
}

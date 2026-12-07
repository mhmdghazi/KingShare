package com.kingshare.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class ReceiveActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            Ui.placeholderScreen(
                this,
                getString(R.string.receive),
                getString(R.string.coming_soon)
            )
        )
    }
}

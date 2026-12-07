package com.kingshare.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class SendActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            Ui.placeholderScreen(
                this,
                getString(R.string.send),
                getString(R.string.coming_soon)
            )
        )
    }
}

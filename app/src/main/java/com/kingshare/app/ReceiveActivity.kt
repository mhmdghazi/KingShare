package com.kingshare.app

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy

class ReceiveActivity : AppCompatActivity() {

    private val purpleDark = Color.parseColor("#5B2A9E")
    private val purpleLight = Color.parseColor("#9B5CF0")

    private lateinit var client: ConnectionsClient
    private lateinit var status: TextView

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (NearbyHelper.hasAll(this)) {
            startAdvertising()
        } else {
            status.text = "لم يتم منح الأذونات المطلوبة"
        }
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {}
        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private val lifecycle = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            AlertDialog.Builder(this@ReceiveActivity)
                .setTitle("طلب اتصال")
                .setMessage("يريد ${info.endpointName} الاتصال بك")
                .setCancelable(false)
                .setPositiveButton("قبول") { _, _ ->
                    client.acceptConnection(endpointId, payloadCallback)
                }
                .setNegativeButton("رفض") { _, _ ->
                    client.rejectConnection(endpointId)
                }
                .show()
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            status.text = if (result.status.isSuccess) "تم الاتصال بنجاح" else "فشل الاتصال"
        }

        override fun onDisconnected(endpointId: String) {
            status.text = "انقطع الاتصال"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = purpleDark
        window.navigationBarColor = purpleLight
        client = Nearby.getConnectionsClient(this)

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(purpleDark, purpleLight)
        )

        root.addView(
            RadarView(this, purpleDark),
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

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
        title.text = "استقبال"
        title.textSize = 20f
        title.typeface = Typeface.DEFAULT_BOLD
        title.setTextColor(Color.WHITE)
        bar.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        root.addView(
            bar,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP
            )
        )

        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.gravity = Gravity.CENTER_HORIZONTAL
        bottom.setPadding(dp(24), 0, dp(24), dp(28))

        status = TextView(this)
        status.text = "جارٍ التجهيز..."
        status.textSize = 18f
        status.typeface = Typeface.DEFAULT_BOLD
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER
        bottom.addView(status)

        val hint = TextView(this)
        hint.text = "اسم جهازك: ${Build.MODEL}\nاطلب من المرسل الضغط على «إرسال»"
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

        if (NearbyHelper.hasAll(this)) {
            startAdvertising()
        } else {
            permLauncher.launch(NearbyHelper.permissions())
        }
    }

    private fun startAdvertising() {
        val opts = AdvertisingOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        client.startAdvertising(Build.MODEL, NearbyHelper.SERVICE_ID, lifecycle, opts)
            .addOnSuccessListener { status.text = "جهازك ظاهر الآن للمرسل" }
            .addOnFailureListener { status.text = "تعذر البدء: ${it.message}" }
    }

    override fun onDestroy() {
        super.onDestroy()
        client.stopAdvertising()
        client.stopAllEndpoints()
    }
}

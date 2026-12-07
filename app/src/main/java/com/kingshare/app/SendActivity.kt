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
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionsClient
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy

class SendActivity : AppCompatActivity() {

    private val navy = Color.parseColor("#0F2A66")
    private val navyLight = Color.parseColor("#2F63D6")

    private lateinit var client: ConnectionsClient
    private lateinit var status: TextView
    private lateinit var devices: LinearLayout
    private val found = LinkedHashMap<String, String>()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (NearbyHelper.hasAll(this)) {
            startDiscovery()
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
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                status.text = "تم الاتصال بـ ${found[endpointId] ?: ""}"
            } else {
                status.text = "رفض المستلم أو فشل الاتصال"
            }
        }

        override fun onDisconnected(endpointId: String) {
            status.text = "انقطع الاتصال"
        }
    }

    private val endpointCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            found[endpointId] = info.endpointName
            refreshDevices()
        }

        override fun onEndpointLost(endpointId: String) {
            found.remove(endpointId)
            refreshDevices()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = navy
        window.navigationBarColor = navyLight
        client = Nearby.getConnectionsClient(this)

        val count = intent.getStringArrayListExtra("uris")?.size ?: 0

        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(navy, navyLight)
        )

        root.addView(
            RadarView(this, navy),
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

        val bottom = LinearLayout(this)
        bottom.orientation = LinearLayout.VERTICAL
        bottom.gravity = Gravity.CENTER_HORIZONTAL
        bottom.setPadding(dp(24), 0, dp(24), dp(28))

        devices = LinearLayout(this)
        devices.orientation = LinearLayout.VERTICAL
        bottom.addView(
            devices,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        status = TextView(this)
        status.text = "جارٍ البحث عن أجهزة قريبة..."
        status.textSize = 18f
        status.typeface = Typeface.DEFAULT_BOLD
        status.setTextColor(Color.WHITE)
        status.gravity = Gravity.CENTER
        val sp = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        sp.topMargin = dp(12)
        bottom.addView(status, sp)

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

        if (NearbyHelper.hasAll(this)) {
            startDiscovery()
        } else {
            permLauncher.launch(NearbyHelper.permissions())
        }
    }

    private fun startDiscovery() {
        val opts = DiscoveryOptions.Builder().setStrategy(Strategy.P2P_CLUSTER).build()
        client.startDiscovery(NearbyHelper.SERVICE_ID, endpointCallback, opts)
            .addOnFailureListener { status.text = "تعذر البحث: ${it.message}" }
    }

    private fun refreshDevices() {
        devices.removeAllViews()
        for ((id, name) in found) {
            val b = TextView(this)
            b.text = name
            b.textSize = 18f
            b.typeface = Typeface.DEFAULT_BOLD
            b.setTextColor(navy)
            b.gravity = Gravity.CENTER
            val bg = GradientDrawable()
            bg.cornerRadius = dp(18).toFloat()
            bg.setColor(Color.WHITE)
            b.background = bg
            b.setOnClickListener {
                status.text = "بانتظار موافقة المستلم..."
                client.requestConnection(Build.MODEL, id, lifecycle)
                    .addOnFailureListener { e -> status.text = "تعذر الاتصال: ${e.message}" }
            }
            val lp = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(56)
            )
            lp.topMargin = dp(8)
            devices.addView(b, lp)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        client.stopDiscovery()
        client.stopAllEndpoints()
    }
}

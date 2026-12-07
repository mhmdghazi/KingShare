package com.kingshare.app

import android.Manifest
import android.animation.ValueAnimator
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat

object NearbyHelper {
    const val SERVICE_ID = "com.kingshare.app"

    fun permissions(): Array<String> {
        val list = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            list.add(Manifest.permission.BLUETOOTH_SCAN)
            list.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            list.add(Manifest.permission.BLUETOOTH_CONNECT)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            list.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        if (Build.VERSION.SDK_INT <= 32) {
            list.add(Manifest.permission.ACCESS_FINE_LOCATION)
            list.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        return list.toTypedArray()
    }

    fun hasAll(context: Context): Boolean {
        fun ok(p: String) =
            ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
        return permissions().all { p ->
            if (p == Manifest.permission.ACCESS_FINE_LOCATION) {
                ok(p) || ok(Manifest.permission.ACCESS_COARSE_LOCATION)
            } else if (p == Manifest.permission.ACCESS_COARSE_LOCATION) {
                true
            } else {
                ok(p)
            }
        }
    }
}

class RadarView(context: Context, private val iconColor: Int) : View(context) {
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

        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.alpha = 255
        canvas.drawCircle(cx, cy, minR, paint)

        paint.color = iconColor
        paint.alpha = 255
        canvas.drawCircle(cx, cy - minR * 0.22f, minR * 0.28f, paint)
        val body = RectF(
            cx - minR * 0.48f, cy + minR * 0.14f,
            cx + minR * 0.48f, cy + minR * 0.62f
        )
        canvas.drawRoundRect(body, minR * 0.26f, minR * 0.26f, paint)
    }
}

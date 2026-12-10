package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.location.GeoMath
import com.example.location.LocationSpoofEngine
import kotlin.math.hypot

class FloatingJoystickOverlay(private val context: Context) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var rootView: LinearLayout? = null
    private var coordText: TextView? = null
    private var pauseBtn: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    val isShowing: Boolean get() = rootView != null

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (rootView != null) return
        if (!Settings.canDrawOverlays(context)) return

        val density = context.resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(10f), dp(8f), dp(10f), dp(10f))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#EA0E1724"))
                cornerRadius = dp(20f).toFloat()
                setStroke(dp(1.2f), Color.parseColor("#6600E5A3"))
            }
        }

        // Top drag handle & mini controls
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val dragLabel = TextView(context).apply {
            text = "≡ GeoDrift"
            setTextColor(Color.parseColor("#00E5A3"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setPadding(dp(4f), dp(2f), dp(8f), dp(2f))
        }

        val pauseButton = TextView(context).apply {
            text = "⏸"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(8f), dp(2f), dp(8f), dp(2f))
            setOnClickListener {
                LocationSpoofEngine.togglePaused()
                updateState()
            }
        }
        pauseBtn = pauseButton

        val closeButton = TextView(context).apply {
            text = "✕"
            setTextColor(Color.parseColor("#FF6B81"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(dp(8f), dp(2f), dp(4f), dp(2f))
            setOnClickListener {
                LocationSpoofEngine.setFloatingOverlayRequested(false)
                hide()
            }
        }

        header.addView(dragLabel)
        header.addView(pauseButton)
        header.addView(closeButton)

        val stickPad = JoystickOverlayCanvasView(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(116f), dp(116f)).apply {
                topMargin = dp(4f)
            }
        }

        val coords = TextView(context).apply {
            setTextColor(Color.parseColor("#CBD5E1"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
            gravity = Gravity.CENTER
            setPadding(0, dp(4f), 0, 0)
        }
        coordText = coords

        container.addView(header)
        container.addView(stickPad)
        container.addView(coords)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(20f)
            y = dp(180f)
        }

        // Enable dragging the overlay window via header bar
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f

        dragLabel.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - initialTouchX).toInt()
                    params.y = initialY + (event.rawY - initialTouchY).toInt()
                    try {
                        windowManager.updateViewLayout(container, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                else -> false
            }
        }

        layoutParams = params
        rootView = container
        try {
            windowManager.addView(container, params)
            updateState()
        } catch (_: Exception) {
            rootView = null
        }
    }

    fun updateState() {
        val state = LocationSpoofEngine.state.value
        coordText?.text = "${GeoMath.formatCoord(state.latitude)}\n${GeoMath.formatCoord(state.longitude)}"
        pauseBtn?.text = if (state.isPaused) "▶" else "⏸"
    }

    fun hide() {
        val view = rootView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
        rootView = null
        coordText = null
        pauseBtn = null
    }
}

private class JoystickOverlayCanvasView(context: Context) : View(context) {
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#243447")
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#8800E5A3")
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val crossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#3394A3B8")
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#00E5A3")
        style = Paint.Style.FILL
    }

    private var normX = 0f
    private var normY = 0f

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val maxRadius = (minOf(width, height) / 2f) * 0.85f
        val knobRadius = maxRadius * 0.34f

        canvas.drawCircle(cx, cy, maxRadius, ringPaint)
        canvas.drawCircle(cx, cy, maxRadius, strokePaint)
        canvas.drawLine(cx - maxRadius * 0.7f, cy, cx + maxRadius * 0.7f, cy, crossPaint)
        canvas.drawLine(cx, cy - maxRadius * 0.7f, cx, cy + maxRadius * 0.7f, crossPaint)

        val travel = maxRadius - knobRadius * 0.65f
        val kx = cx + normX * travel
        val ky = cy + normY * travel
        canvas.drawCircle(kx, ky, knobRadius, knobPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val cx = width / 2f
        val cy = height / 2f
        val maxRadius = (minOf(width, height) / 2f) * 0.7f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val dx = (event.x - cx) / maxRadius
                val dy = (event.y - cy) / maxRadius
                val mag = hypot(dx, dy)
                normX = if (mag > 1f) dx / mag else dx
                normY = if (mag > 1f) dy / mag else dy
                LocationSpoofEngine.setJoystickVector(normX, normY)
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                normX = 0f
                normY = 0f
                LocationSpoofEngine.setJoystickVector(0f, 0f)
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

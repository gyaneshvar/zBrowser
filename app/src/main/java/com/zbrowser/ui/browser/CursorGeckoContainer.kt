package com.zbrowser.ui.browser

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PanZoomController
import org.mozilla.geckoview.ScreenLength
import kotlin.math.min

class CursorGeckoContainer(context: Context) : FrameLayout(context) {

    val geckoView = GeckoView(context)
    var onExitTop: () -> Unit = {}
    var fullscreen = false
        set(value) {
            if (field == value) return
            field = value
            if (value) scheduleHide() else show()
        }

    private val density = resources.displayMetrics.density
    private val size = 24 * density
    private val arrow = Path().apply {
        moveTo(0f, 0f)
        lineTo(0f, 17f)
        lineTo(4.5f, 13f)
        lineTo(7.5f, 20f)
        lineTo(10.5f, 18.5f)
        lineTo(7.5f, 12f)
        lineTo(13f, 12f)
        close()
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        color = Color.BLACK
    }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 }

    private var cursorX = 0f
    private var cursorY = 0f
    private var placed = false
    private var visibleCursor = true
    private var pressed = false
    private var scrollY = 0
    private var ignoredKey = -1
    private var heldSince = 0L
    private var lastFrame = 0L
    private val held = mutableSetOf<Int>()
    private var boundSession: GeckoSession? = null
    private var editing = false
    private val scrollPositions = mutableMapOf<GeckoSession, Int>()

    private val frame = Runnable { step() }
    private val hide = Runnable {
        visibleCursor = false
        invalidate()
    }

    init {
        isFocusable = true
        addView(geckoView, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    fun bind(session: GeckoSession) {
        if (boundSession == session) return
        boundSession?.scrollDelegate = null
        boundSession?.textInput?.setDelegate(null)
        boundSession = session
        scrollY = scrollPositions[session] ?: 0
        editing = false
        geckoView.setSession(session)
        session.scrollDelegate = object : GeckoSession.ScrollDelegate {
            override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                scrollPositions[session] = scrollY
                this@CursorGeckoContainer.scrollY = scrollY
            }
        }
        val input = session.textInput
        input.setDelegate(EditingDelegate(input.delegate))
    }

    fun release() {
        removeCallbacks(frame)
        removeCallbacks(hide)
        boundSession?.scrollDelegate = null
        boundSession?.textInput?.setDelegate(null)
        boundSession = null
        geckoView.releaseSession()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        if (!placed) {
            cursorX = w / 2f
            cursorY = h / 2f
            placed = true
        } else {
            cursorX = cursorX.coerceIn(0f, w.toFloat())
            cursorY = cursorY.coerceIn(0f, h.toFloat())
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val isDpad = code in DIRECTIONS
        val isClick = code in CLICK_KEYS
        if (!hasFocus() || !(isDpad || isClick)) return super.dispatchKeyEvent(event)

        if (editing && (code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_ENTER)) {
            return geckoView.dispatchKeyEvent(event)
        }

        val down = event.action == KeyEvent.ACTION_DOWN
        if (code == ignoredKey) {
            if (!down) ignoredKey = -1
            return true
        }
        if (down && !visibleCursor) {
            ignoredKey = code
            show()
            return true
        }
        if (down) scheduleHide()

        if (isClick) {
            if (down && event.repeatCount == 0) {
                pressed = true
                invalidate()
            } else if (!down && pressed) {
                pressed = false
                invalidate()
                tap()
            }
            return true
        }

        if (!down) {
            held.remove(code)
            return true
        }
        if (code == KeyEvent.KEYCODE_DPAD_UP && event.repeatCount == 0 && cursorY <= 0f && scrollY <= 0) {
            held.clear()
            onExitTop()
            return true
        }
        if (held.add(code) && held.size == 1) {
            heldSince = SystemClock.uptimeMillis()
            lastFrame = heldSince
            postOnAnimation(frame)
        }
        return true
    }

    private fun step() {
        if (!hasFocus()) held.clear()
        if (held.isEmpty()) return
        val now = SystemClock.uptimeMillis()
        val dt = min(now - lastFrame, 50L)
        lastFrame = now
        val ramp = min(1f, (now - heldSince) / 1000f)
        val distance = (8 + 32 * ramp) * density * dt / 16f
        var dx = (axis(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_LEFT)) * distance
        var dy = (axis(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP)) * distance
        if (dx != 0f && dy != 0f) {
            dx *= 0.7071f
            dy *= 0.7071f
        }
        val newX = (cursorX + dx).coerceIn(0f, width.toFloat())
        val newY = (cursorY + dy).coerceIn(0f, height.toFloat())
        val overflowX = cursorX + dx - newX
        val overflowY = cursorY + dy - newY
        if (overflowX != 0f || overflowY != 0f) {
            boundSession?.panZoomController?.scrollBy(
                ScreenLength.fromPixels(overflowX.toDouble()),
                ScreenLength.fromPixels(overflowY.toDouble()),
                PanZoomController.SCROLL_BEHAVIOR_AUTO,
            )
        }
        if (newX != cursorX || newY != cursorY) {
            cursorX = newX
            cursorY = newY
            hover()
            invalidate()
        }
        postOnAnimation(frame)
    }

    private inner class EditingDelegate(private val original: GeckoSession.TextInputDelegate) :
        GeckoSession.TextInputDelegate by original {

        override fun restartInput(session: GeckoSession, reason: Int) {
            if (reason == GeckoSession.TextInputDelegate.RESTART_REASON_FOCUS) {
                editing = true
                if (hasFocus()) geckoView.requestFocus()
            } else if (reason == GeckoSession.TextInputDelegate.RESTART_REASON_BLUR) {
                editing = false
                if (geckoView.hasFocus()) requestFocus()
            }
            original.restartInput(session, reason)
        }
    }

    private fun axis(positive: Int, negative: Int): Int =
        (if (positive in held) 1 else 0) - (if (negative in held) 1 else 0)

    private fun hover() {
        val now = SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, cursorX, cursorY, 0)
        event.source = InputDevice.SOURCE_MOUSE
        geckoView.dispatchGenericMotionEvent(event)
        event.recycle()
    }

    private fun tap() {
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, cursorX, cursorY, 0)
        val up = MotionEvent.obtain(downTime, downTime + 50, MotionEvent.ACTION_UP, cursorX, cursorY, 0)
        down.source = InputDevice.SOURCE_TOUCHSCREEN
        up.source = InputDevice.SOURCE_TOUCHSCREEN
        geckoView.onTouchEvent(down)
        geckoView.onTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    private fun show() {
        visibleCursor = true
        invalidate()
        scheduleHide()
    }

    private fun scheduleHide() {
        removeCallbacks(hide)
        if (fullscreen) postDelayed(hide, 4000)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (!visibleCursor) return
        val scale = size / 20f * if (pressed) 0.75f else 1f
        fill.color = if (pressed) 0xFF8AB4F8.toInt() else Color.WHITE
        outline.strokeWidth = 1.5f / scale * density
        canvas.save()
        canvas.translate(cursorX, cursorY)
        canvas.scale(scale, scale)
        canvas.save()
        canvas.translate(1.5f, 1.5f)
        canvas.drawPath(arrow, shadow)
        canvas.restore()
        canvas.drawPath(arrow, fill)
        canvas.drawPath(arrow, outline)
        canvas.restore()
    }

    private companion object {
        val DIRECTIONS = setOf(
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
        )
        val CLICK_KEYS = setOf(
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_BUTTON_A,
        )
    }
}

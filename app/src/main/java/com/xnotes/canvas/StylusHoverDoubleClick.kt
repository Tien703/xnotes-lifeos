package com.xnotes.canvas

import android.view.MotionEvent

/**
 * Detects a quick double-click of the stylus side button while hovering (EMR pens such as the
 * Samsung Galaxy Tab S9 FE S Pen, which report buttonState transitions only on hover/contact and
 * have no Bluetooth air-actions).
 *
 * A press where the pen tip touches the screen is ignored so normal hold-to-erase strokes never
 * trigger the quick palette.
 */
class StylusHoverDoubleClick {

    private var isDown = false
    private var pressStartMs = 0L
    private var touchedDuringPress = false
    private var firstClickReleaseMs = 0L

    /** Call from Activity.dispatchTouchEvent so pen-down presses cancel any pending click. */
    fun onTouch(ev: MotionEvent) {
        if (ev.pointerCount == 0) return
        if (ev.getToolType(0) != MotionEvent.TOOL_TYPE_STYLUS) return
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                touchedDuringPress = true
                firstClickReleaseMs = 0L
            }
        }
    }

    /**
     * Call from Activity.dispatchGenericMotionEvent. Invokes [onDoubleClick] with window
     * coordinates (ev.x, ev.y) when two clean hover clicks finish within [MAX_DOUBLE_GAP_MS].
     */
    fun onGenericMotion(ev: MotionEvent, onDoubleClick: (x: Float, y: Float) -> Unit) {
        if (ev.pointerCount == 0) return
        if (ev.getToolType(0) != MotionEvent.TOOL_TYPE_STYLUS) return

        val action = ev.actionMasked
        if (action == MotionEvent.ACTION_HOVER_EXIT) {
            isDown = false
            pressStartMs = 0L
            return
        }

        val buttonDown = when (action) {
            MotionEvent.ACTION_BUTTON_PRESS ->
                (ev.actionButton and BUTTON_1_MASK) != 0 || (ev.buttonState and BUTTON_1_MASK) != 0
            MotionEvent.ACTION_BUTTON_RELEASE ->
                if ((ev.actionButton and BUTTON_1_MASK) != 0) false
                else (ev.buttonState and BUTTON_1_MASK) != 0
            else -> (ev.buttonState and BUTTON_1_MASK) != 0
        }

        val now = ev.eventTime
        if (!isDown && buttonDown) {
            isDown = true
            pressStartMs = now
            touchedDuringPress = false
        } else if (isDown && !buttonDown) {
            isDown = false
            val duration = now - pressStartMs
            pressStartMs = 0L
            if (!touchedDuringPress && duration in 1..MAX_CLICK_DURATION_MS) {
                if (firstClickReleaseMs > 0L && (now - firstClickReleaseMs) <= MAX_DOUBLE_GAP_MS) {
                    firstClickReleaseMs = 0L
                    onDoubleClick(ev.x, ev.y)
                } else {
                    firstClickReleaseMs = now
                }
            }
        }
    }

    private companion object {
        const val MAX_CLICK_DURATION_MS = 350L
        const val MAX_DOUBLE_GAP_MS = 450L
        const val BUTTON_1_MASK =
            MotionEvent.BUTTON_STYLUS_PRIMARY or MotionEvent.BUTTON_SECONDARY
    }
}

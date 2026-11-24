package network.cardinal.sharer

import android.app.Instrumentation
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent

/**
 * For tests only: a pinch with two fingers, as a person makes one, wherever
 * the screen shows it. `adb shell input` has one pointer and the shell may
 * not write to the touchscreen, so this instrumentation, which targets this
 * app alone (Cardinal is not restarted), injects it through UiAutomation.
 * Arguments: cx, cy, the centre; from, to, how far apart the fingers start
 * and end, in pixels, one above the other; steps.
 */
class Pinch : Instrumentation() {
    private var args = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        args = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        val cx = args.getString("cx")!!.toFloat()
        val cy = args.getString("cy")!!.toFloat()
        val from = args.getString("from")!!.toFloat()
        val to = args.getString("to")!!.toFloat()
        val steps = args.getString("steps")?.toInt() ?: 12
        val ui = uiAutomation
        val down = SystemClock.uptimeMillis()
        var now = down
        fun send(action: Int, gap: Float, count: Int) {
            val props = Array(count) { i -> MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER } }
            val coords = Array(count) { i ->
                MotionEvent.PointerCoords().apply {
                    x = cx
                    y = cy + (if (i == 0) -gap else gap) / 2
                    pressure = 1f
                    size = 1f
                }
            }
            val e = MotionEvent.obtain(down, now, action, count, props, coords, 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0)
            ui.injectInputEvent(e, true)
            e.recycle()
        }
        send(MotionEvent.ACTION_DOWN, from, 1)
        now += 10
        send(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), from, 2)
        for (i in 1..steps) {
            now += 25
            SystemClock.sleep(25)
            send(MotionEvent.ACTION_MOVE, from + (to - from) * i / steps, 2)
        }
        now += 10
        send(MotionEvent.ACTION_POINTER_UP or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), to, 2)
        now += 10
        send(MotionEvent.ACTION_UP, to, 1)
        finish(0, Bundle().apply { putString("pinched", "$from to $to") })
    }
}

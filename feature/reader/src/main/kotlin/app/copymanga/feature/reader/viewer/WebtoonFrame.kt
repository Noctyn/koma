package app.copymanga.feature.reader.viewer

import android.content.Context
import android.graphics.Rect
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Pinch-to-zoom and fling wrapper around [WebtoonRecyclerView].
 */
class WebtoonFrame(context: Context) : FrameLayout(context) {

    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())
    private val flingDetector = GestureDetector(context, FlingListener())

    var doubleTapZoom = true
        set(value) {
            field = value
            recycler?.doubleTapZoom = value
            scaleDetector.isQuickScaleEnabled = value
        }

    var pinchToZoom = true
        set(value) {
            field = value
            recycler?.pinchToZoom = value
        }

    var zoomOutDisabled = true
        set(value) {
            field = value
            recycler?.zoomOutDisabled = value
        }

    var onUserZoom: (() -> Unit)? = null
    var onHorizontalSwipe: ((forward: Boolean) -> Unit)? = null

    private val minSwipeDistancePx = 56f * context.resources.displayMetrics.density
    private val minSwipeVelocityPx = 280f * context.resources.displayMetrics.density

    private val recyclerRect = Rect()

    private val recycler: WebtoonRecyclerView?
        get() = getChildAt(0) as? WebtoonRecyclerView

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(ev)
        flingDetector.onTouchEvent(ev)

        recycler?.getHitRect(recyclerRect) ?: return super.dispatchTouchEvent(ev)
        recyclerRect.inset(1, 1)

        if (recyclerRect.right < recyclerRect.left || recyclerRect.bottom < recyclerRect.top) {
            return super.dispatchTouchEvent(ev)
        }

        ev.setLocation(
            ev.x.coerceIn(recyclerRect.left.toFloat(), recyclerRect.right.toFloat()),
            ev.y.coerceIn(recyclerRect.top.toFloat(), recyclerRect.bottom.toFloat()),
        )
        return super.dispatchTouchEvent(ev)
    }

    inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            recycler?.onScaleBegin()
            onUserZoom?.invoke()
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            recycler?.onScale(detector.scaleFactor)
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            recycler?.onScaleEnd()
        }
    }

    inner class FlingListener : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent): Boolean = true

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float,
        ): Boolean {
            val rv = recycler ?: return false
            if (!rv.isZoomed() && e1 != null) {
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (
                    abs(dx) >= minSwipeDistancePx &&
                    abs(dx) > abs(dy) * 1.5f &&
                    abs(velocityX) >= minSwipeVelocityPx
                ) {
                    onHorizontalSwipe?.invoke(dx < 0f)
                    return true
                }
            }
            rv.onManualScroll()
            return rv.zoomFling(velocityX.toInt(), velocityY.toInt())
        }
    }
}

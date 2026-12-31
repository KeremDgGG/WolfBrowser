package com.wolfbrowser.app.ui

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import com.wolfbrowser.app.data.PreferencesStore
import org.mozilla.geckoview.GeckoView
import org.mozilla.geckoview.PanZoomController

/** Sayfanın en üstündeyken aşağı çekince yenileyen GeckoView. */
class WolfGeckoView(context: Context) : GeckoView(context) {
    var onPullRefresh: (() -> Unit)? = null

    private var startX = 0f
    private var startY = 0f
    private var canPull = false
    private var gesture = 0

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                canPull = false
                val current = ++gesture
                onTouchEventForDetailResult(event).accept { detail ->
                    if (detail != null && current == gesture) {
                        canPull = detail.handledResult() != PanZoomController.INPUT_RESULT_HANDLED_CONTENT &&
                            detail.scrollableDirections() and PanZoomController.SCROLLABLE_FLAG_TOP == 0 &&
                            detail.overscrollDirections() and PanZoomController.OVERSCROLL_FLAG_VERTICAL != 0
                    }
                }
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                gesture++
                canPull = false
            }
            MotionEvent.ACTION_UP -> {
                val dy = event.y - startY
                val dx = kotlin.math.abs(event.x - startX)
                val threshold = 140 * resources.displayMetrics.density
                if (canPull && dy > threshold && dy > dx * 2 && PreferencesStore(context).pullToRefreshEnabled) {
                    onPullRefresh?.invoke()
                }
            }
        }
        return super.onTouchEvent(event)
    }
}

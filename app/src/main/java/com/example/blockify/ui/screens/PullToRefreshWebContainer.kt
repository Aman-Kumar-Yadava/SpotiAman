package com.example.blockify.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.webkit.WebView
import android.widget.FrameLayout
import kotlin.math.abs

/**
 * Lightweight FrameLayout wrapper adding Chrome-style Pull-to-Refresh around a WebView
 * without conflicting with Spotify Web's inner scrollable playlist/home containers.
 */
class PullToRefreshWebContainer(
    context: Context,
    private val onPullProgress: (Float) -> Unit,
    private val onPullCancelled: () -> Unit,
    private val onTriggerRefresh: () -> Unit
) : FrameLayout(context) {

    var isRefreshing: Boolean = false

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val triggerDistancePx = (78f * resources.displayMetrics.density)
    private var startX = 0f
    private var startY = 0f
    private var isDragging = false
    private var currentFraction = 0f
    private var canPullHere = false
    private var gestureCheckSeq = 0

    private fun findWebView(): WebView? {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child is WebView) return child
        }
        return null
    }

    private fun evaluateTopOfScrollableAt(webView: WebView, rawX: Float, rawY: Float) {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val cssX = (rawX / density).toInt()
        val cssY = (rawY / density).toInt()
        val seq = ++gestureCheckSeq
        val js = """
            (function(){
                try {
                    var el = document.elementFromPoint($cssX, $cssY);
                    while (el && el !== document.body && el !== document.documentElement) {
                        var st = el.scrollTop || 0;
                        if (st > 2) return false;
                        el = el.parentElement;
                    }
                    var wy = window.scrollY || window.pageYOffset || document.documentElement.scrollTop || 0;
                    return wy <= 2;
                } catch (e) {
                    return true;
                }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { result ->
            if (seq != gestureCheckSeq) return@evaluateJavascript
            canPullHere = result?.trim() == "true"
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        val webView = findWebView() ?: return false
        if (isRefreshing) return false

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = ev.x
                startY = ev.y
                isDragging = false
                currentFraction = 0f
                val nativeAtTop = webView.scrollY <= 2 && !webView.canScrollVertically(-1)
                canPullHere = nativeAtTop
                if (nativeAtTop) {
                    evaluateTopOfScrollableAt(webView, ev.x, ev.y)
                }
                return false
            }

            MotionEvent.ACTION_MOVE -> {
                if (ev.pointerCount > 1) return false
                val dx = ev.x - startX
                val dy = ev.y - startY
                if (dy < -touchSlop) {
                    canPullHere = false
                    return false
                }
                if (canPullHere &&
                    webView.scrollY <= 2 &&
                    !webView.canScrollVertically(-1) &&
                    dy > touchSlop * 1.5f &&
                    dy > abs(dx) * 1.6f
                ) {
                    isDragging = true
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                gestureCheckSeq++
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!isDragging) return super.onTouchEvent(ev)

        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val dy = (ev.y - startY).coerceAtLeast(0f)
                // Gentle rubber-band damping past trigger distance
                val damped = if (dy <= triggerDistancePx) {
                    dy / triggerDistancePx
                } else {
                    1f + ((dy - triggerDistancePx) / (triggerDistancePx * 3f)).coerceAtMost(0.35f)
                }
                currentFraction = damped
                onPullProgress(damped)
                return true
            }

            MotionEvent.ACTION_UP -> {
                isDragging = false
                if (currentFraction >= 1f) {
                    onTriggerRefresh()
                } else {
                    onPullCancelled()
                }
                currentFraction = 0f
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                currentFraction = 0f
                onPullCancelled()
                return true
            }
        }
        return true
    }
}

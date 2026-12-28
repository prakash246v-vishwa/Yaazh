@file:Suppress("MagicNumber")

package org.fossify.calendar.tamil.ui

import android.content.Context
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.Scroller
import androidx.fragment.app.FragmentTransaction
import androidx.viewpager.widget.ViewPager
import org.fossify.calendar.R
import org.fossify.calendar.extensions.config
import org.fossify.calendar.helpers.ANIMATION_DURATION_FAST
import org.fossify.calendar.helpers.ANIMATION_DURATION_SLOW
import org.fossify.calendar.helpers.ANIMATION_NONE
import kotlin.math.abs

/**
 * Custom Heritage choreography for YAAZH views:
 * - "Palm-Leaf Sanctum Depth" ViewPager PageTransformer for buttery swipes
 * - Smooth custom ViewPager scroller for arrow taps
 * - GPU-accelerated directional glides & tab pill springs
 */
internal object YaazhTransitions {
    private const val MIN_PAGE_SCALE = 0.93f
    private const val MIN_PAGE_ALPHA = 0.42f
    private const val DEFAULT_SCROLL_MS = 320
    private const val SLOW_SCROLL_MS = 440
    private const val FAST_SCROLL_MS = 200
    private const val DIRECTION_SHIFT_DP = 18f

    class PalmLeafPageTransformer : ViewPager.PageTransformer {
        override fun transformPage(page: View, position: Float) {
            val absPos = abs(position)
            when {
                absPos >= 0.98f -> {
                    page.alpha = 0f
                    page.scaleX = 1f
                    page.scaleY = 1f
                    page.translationX = 0f
                }
                absPos <= 0.01f -> {
                    page.alpha = 1f
                    page.scaleX = 1f
                    page.scaleY = 1f
                    page.translationX = 0f
                }
                else -> {
                    val scale = MIN_PAGE_SCALE + (1f - absPos) * (1f - MIN_PAGE_SCALE)
                    page.alpha = (MIN_PAGE_ALPHA + (1f - absPos) * (1f - MIN_PAGE_ALPHA)).coerceIn(0f, 1f)
                    page.scaleX = scale
                    page.scaleY = scale
                    page.translationX = 0f
                }
            }
        }
    }

    private class SmoothDurationScroller(
        context: Context,
        private val durationMs: Int,
    ) : Scroller(context, DecelerateInterpolator(1.6f)) {
        override fun startScroll(startX: Int, startY: Int, dx: Int, dy: Int, duration: Int) {
            super.startScroll(startX, startY, dx, dy, durationMs)
        }

        override fun startScroll(startX: Int, startY: Int, dx: Int, dy: Int) {
            super.startScroll(startX, startY, dx, dy, durationMs)
        }
    }

    fun attachSilkPager(viewPager: ViewPager, offscreenLimit: Int = 2) {
        val ctx = viewPager.context
        if (ctx.config.animationStyle == ANIMATION_NONE) return
        viewPager.offscreenPageLimit = offscreenLimit
        viewPager.setPageTransformer(true, PalmLeafPageTransformer())
        val durationMs = when (ctx.config.animationDurationMode) {
            ANIMATION_DURATION_FAST -> FAST_SCROLL_MS
            ANIMATION_DURATION_SLOW -> SLOW_SCROLL_MS
            else -> DEFAULT_SCROLL_MS
        }
        runCatching {
            val scrollerField = ViewPager::class.java.getDeclaredField("mScroller")
            scrollerField.isAccessible = true
            scrollerField.set(viewPager, SmoothDurationScroller(ctx, durationMs))
        }
    }

    fun applyDayRevealAnimations(tx: FragmentTransaction, context: Context) {
        if (context.config.animationStyle == ANIMATION_NONE) return
        tx.setCustomAnimations(
            R.anim.yaazh_day_enter,
            R.anim.yaazh_day_exit,
            R.anim.yaazh_month_pop_enter,
            R.anim.yaazh_month_pop_exit
        )
    }

    fun applyMonthReturnAnimations(tx: FragmentTransaction, context: Context) {
        if (context.config.animationStyle == ANIMATION_NONE) return
        tx.setCustomAnimations(
            R.anim.yaazh_month_pop_enter,
            R.anim.yaazh_month_pop_exit,
            R.anim.yaazh_day_enter,
            R.anim.yaazh_day_exit
        )
    }

    fun applyTabSwitchAnimations(tx: FragmentTransaction, context: Context) {
        if (context.config.animationStyle == ANIMATION_NONE) return
        tx.setCustomAnimations(R.anim.yaazh_tab_fade_enter, R.anim.yaazh_tab_fade_exit)
    }

    fun animateDirectionalSwap(view: View, forward: Boolean) {
        if (view.context.config.animationStyle == ANIMATION_NONE) return
        val shift = DIRECTION_SHIFT_DP * view.resources.displayMetrics.density * if (forward) 1f else -1f
        view.animate().cancel()
        view.alpha = 0.25f
        view.translationX = shift
        view.animate()
            .alpha(1f)
            .translationX(0f)
            .setDuration(240L)
            .setInterpolator(DecelerateInterpolator(1.5f))
            .start()
    }

    fun animatePillPop(view: View) {
        if (view.context.config.animationStyle == ANIMATION_NONE) return
        view.animate().cancel()
        view.scaleX = 0.92f
        view.scaleY = 0.92f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(210L)
            .setInterpolator(android.view.animation.OvershootInterpolator(1.3f))
            .start()
    }

    fun fadeInTab(view: View) {
        if (view.context.config.animationStyle == ANIMATION_NONE) return
        view.animate().cancel()
        view.alpha = 0.85f
        view.animate().alpha(1f).setDuration(180L).start()
    }
}

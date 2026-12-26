package net.kdt.pojavlaunch.aerix.ui

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import net.kdt.pojavlaunch.R
import kotlin.math.min

/** Shared intro playback flag so popups, tours, and video wallpapers wait until the intro finishes. */
object AerixIntroState {
    var active by mutableStateOf(false)
        internal set
}

/**
 * Native Tiger Launcher animated loading splash overlay shown above `mainContent` at startup.
 * Renders the Tiger Launcher emblem, title, radial glow, and animated progress bar before
 * smoothly fading into the launcher UI.
 */
class AerixIntroController(
    private val activity: Activity,
    private val mainContent: View,
    private val onFinished: () -> Unit
) {
    private val handler = Handler(Looper.getMainLooper())
    private val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content)
    private val introContainer: FrameLayout
    private val touchBlocker: View
    private val glowView: TigerGlowBackdropView
    private val logoView: ImageView
    private val titleView: TextView
    private val subtitleView: TextView
    private val progressView: TigerLoadingBarView

    private var entranceAnimatorSet: AnimatorSet? = null
    private var pulseAnimator: ValueAnimator? = null
    private var progressAnimator: ValueAnimator? = null
    private var finishing = false
    private var cleanedUp = false

    private val finishRunnable = Runnable { finishIntro(animate = true) }

    init {
        AerixIntroState.active = true
        activity.window.setBackgroundDrawable(ColorDrawable(BG_COLOR))

        introContainer = FrameLayout(activity).apply {
            setBackgroundColor(BG_COLOR)
            clipChildren = true
            clipToPadding = true
        }

        glowView = TigerGlowBackdropView(activity)
        introContainer.addView(
            glowView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        val centerColumn = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(24), dp(24), dp(24))
        }

        val logoFrameSize = dp(136)
        val logoFrame = FrameLayout(activity).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF171325.toInt())
                setStroke(dp(2), 0x88FFC107.toInt())
            }
            elevation = dp(10).toFloat()
        }

        logoView = ImageView(activity).apply {
            setImageResource(R.drawable.aerix_logo)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = activity.getString(R.string.aerix_app_label)
            alpha = 0f
            scaleX = 0.78f
            scaleY = 0.78f
            clipToOutline = true
            outlineProvider = object : android.view.ViewOutlineProvider() {
                override fun getOutline(view: View, outline: android.graphics.Outline) {
                    outline.setOval(0, 0, view.width, view.height)
                }
            }
        }
        val innerPad = dp(4)
        logoFrame.addView(
            logoView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ).apply {
                setMargins(innerPad, innerPad, innerPad, innerPad)
            }
        )
        centerColumn.addView(
            logoFrame,
            LinearLayout.LayoutParams(logoFrameSize, logoFrameSize)
        )

        titleView = TextView(activity).apply {
            text = activity.getString(R.string.aerix_app_label).uppercase()
            setTextColor(0xFFF8FAFC.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.14f
            gravity = Gravity.CENTER
            alpha = 0f
            translationY = dp(12).toFloat()
            setShadowLayer(dp(8).toFloat(), 0f, dp(2).toFloat(), 0x99000000.toInt())
        }
        centerColumn.addView(
            titleView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(18)
            }
        )

        subtitleView = TextView(activity).apply {
            text = "LOADING..."
            setTextColor(0xFFFFC857.toInt())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.22f
            gravity = Gravity.CENTER
            alpha = 0f
            translationY = dp(10).toFloat()
        }
        centerColumn.addView(
            subtitleView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(6)
            }
        )

        progressView = TigerLoadingBarView(activity).apply {
            alpha = 0f
        }
        centerColumn.addView(
            progressView,
            LinearLayout.LayoutParams(dp(196), dp(6)).apply {
                topMargin = dp(16)
            }
        )

        introContainer.addView(
            centerColumn,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        )

        touchBlocker = View(activity).apply {
            isClickable = true
            isFocusable = true
            setOnTouchListener { _, _ -> true }
        }

        contentRoot.addView(
            introContainer,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        contentRoot.addView(
            touchBlocker,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )

        startAnimations()
        handler.postDelayed(finishRunnable, INTRO_DISPLAY_MS)
    }

    private fun startAnimations() {
        val logoScaleX = ObjectAnimator.ofFloat(logoView, View.SCALE_X, 0.78f, 1f).apply {
            duration = 520L
            interpolator = OvershootInterpolator(1.1f)
        }
        val logoScaleY = ObjectAnimator.ofFloat(logoView, View.SCALE_Y, 0.78f, 1f).apply {
            duration = 520L
            interpolator = OvershootInterpolator(1.1f)
        }
        val logoAlpha = ObjectAnimator.ofFloat(logoView, View.ALPHA, 0f, 1f).apply {
            duration = 380L
            interpolator = DecelerateInterpolator()
        }
        val titleAlpha = ObjectAnimator.ofFloat(titleView, View.ALPHA, 0f, 1f).apply {
            startDelay = 120L
            duration = 380L
        }
        val titleSlide = ObjectAnimator.ofFloat(titleView, View.TRANSLATION_Y, dp(12).toFloat(), 0f).apply {
            startDelay = 120L
            duration = 420L
            interpolator = DecelerateInterpolator()
        }
        val subAlpha = ObjectAnimator.ofFloat(subtitleView, View.ALPHA, 0f, 0.92f).apply {
            startDelay = 200L
            duration = 340L
        }
        val subSlide = ObjectAnimator.ofFloat(subtitleView, View.TRANSLATION_Y, dp(10).toFloat(), 0f).apply {
            startDelay = 200L
            duration = 360L
            interpolator = DecelerateInterpolator()
        }
        val barAlpha = ObjectAnimator.ofFloat(progressView, View.ALPHA, 0f, 1f).apply {
            startDelay = 220L
            duration = 300L
        }

        entranceAnimatorSet = AnimatorSet().apply {
            playTogether(logoScaleX, logoScaleY, logoAlpha, titleAlpha, titleSlide, subAlpha, subSlide, barAlpha)
            start()
        }

        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1200L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                if (!cleanedUp) {
                    glowView.pulse = anim.animatedValue as Float
                }
            }
            start()
        }

        progressAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = INTRO_DISPLAY_MS - 120L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                if (!cleanedUp) {
                    progressView.progress = anim.animatedValue as Float
                }
            }
            start()
        }
    }

    fun onPause() {
        finishIntro(animate = false)
    }

    fun onDestroy() {
        finishIntro(animate = false)
    }

    private fun finishIntro(animate: Boolean) {
        if (cleanedUp) return
        if (finishing) {
            if (!animate) cleanup()
            return
        }
        finishing = true
        handler.removeCallbacks(finishRunnable)
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)

        mainContent.alpha = 1f
        if (!animate || activity.isFinishing || activity.isDestroyed) {
            introContainer.animate().cancel()
            cleanup()
            return
        }

        introContainer.animate()
            .alpha(0f)
            .setDuration(FADE_OUT_MS)
            .setInterpolator(AccelerateDecelerateInterpolator())
            .withEndAction { cleanup() }
            .start()
    }

    private fun cancelAnimators() {
        entranceAnimatorSet?.cancel()
        entranceAnimatorSet = null
        pulseAnimator?.cancel()
        pulseAnimator = null
        progressAnimator?.cancel()
        progressAnimator = null
    }

    private fun cleanup() {
        if (cleanedUp) return
        cleanedUp = true
        finishing = true
        handler.removeCallbacks(finishRunnable)
        cancelAnimators()
        (touchBlocker.parent as? ViewGroup)?.removeView(touchBlocker)
        (introContainer.parent as? ViewGroup)?.removeView(introContainer)
        mainContent.alpha = 1f
        activity.window.setBackgroundDrawable(null)
        AerixIntroState.active = false
        onFinished()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            activity.resources.displayMetrics
        ).toInt()
    }

    private class TigerGlowBackdropView(context: Context) : View(context) {
        private val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val violetPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pulse: Float = 0f
            set(value) {
                field = value
                invalidate()
            }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val baseRadius = min(width, height).coerceAtLeast(1) * 0.48f

            val violetRadius = baseRadius * (1.15f + 0.08f * pulse)
            violetPaint.shader = RadialGradient(
                cx,
                cy,
                violetRadius,
                intArrayOf(0x447C3AED, 0x185B21B6, Color.TRANSPARENT),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, violetRadius, violetPaint)

            val goldRadius = baseRadius * (0.62f + 0.06f * pulse)
            goldPaint.shader = RadialGradient(
                cx,
                cy - baseRadius * 0.08f,
                goldRadius,
                intArrayOf(0x4DFFB703, 0x1AFF8800, Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy - baseRadius * 0.08f, goldRadius, goldPaint)
        }
    }

    private class TigerLoadingBarView(context: Context) : View(context) {
        private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33FFFFFF
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFB703.toInt()
        }
        private val rect = RectF()
        var progress: Float = 0f
            set(value) {
                field = value.coerceIn(0f, 1f)
                invalidate()
            }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val r = height / 2f
            rect.set(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawRoundRect(rect, r, r, trackPaint)

            val fillWidth = (width * progress).coerceAtLeast(if (progress > 0f) height.toFloat() else 0f)
            if (fillWidth > 0f) {
                rect.set(0f, 0f, fillWidth, height.toFloat())
                canvas.drawRoundRect(rect, r, r, fillPaint)
            }
        }
    }

    companion object {
        private const val BG_COLOR = 0xFF0D0A16.toInt()
        private const val INTRO_DISPLAY_MS = 1_600L
        private const val FADE_OUT_MS = 280L
    }
}

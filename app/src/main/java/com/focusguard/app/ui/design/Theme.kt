package com.focusguard.app.ui.design

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.animation.DecelerateInterpolator
import android.widget.TextView

import com.focusguard.app.R

/**
 * Apple Design Language (iOS Pure Dark Mode) design tokens: true OLED black canvas,
 * elevated graphite inset-grouped surfaces, subtle 1px specular borders,
 * iOS semantic system colors, bold Large Title scale, and native-only primitives.
 */
object Palette {
    const val CANVAS: Int = 0xFF000000.toInt()
    const val SURFACE: Int = 0xFF1C1C1E.toInt()
    const val ELEVATED: Int = 0xFF2C2C2E.toInt()
    const val SUNKEN: Int = 0xFF121214.toInt()
    const val HAIRLINE: Int = 0xFF38383A.toInt()
    const val CARD_BORDER: Int = 0x16FFFFFF
    const val PILL_BG: Int = 0xFF0B0B0D.toInt()
    const val PILL_BORDER: Int = 0x28FFFFFF
    const val TAB_BAR_BG: Int = 0xF2161618.toInt()
    const val OVERLAY_BG: Int = 0xEB000000.toInt()

    const val TEXT_PRIMARY: Int = 0xFFFFFFFF.toInt()
    const val TEXT_SECONDARY: Int = 0xFF98989F.toInt()
    const val TEXT_MUTED: Int = 0xFF636366.toInt()

    /** Sheet grabber pill. */
    const val GRABBER: Int = 0xFF48484A.toInt()

    /** iOS list-row press feedback: ~12% white, no ripple ring. */
    const val ROW_HIGHLIGHT: Int = 0x1FFFFFFF

    const val ACCENT: Int = 0xFF0A84FF.toInt()
    const val ACCENT_ON: Int = 0xFFFFFFFF.toInt()
    const val ACCENT_SUBTLE: Int = 0x240A84FF
    const val ACCENT_TRACK: Int = 0x550A84FF

    const val SAGE: Int = 0xFF30D158.toInt()
    const val SAGE_SUBTLE: Int = 0x2430D158

    const val WARN: Int = 0xFFFF9F0A.toInt()
    const val WARN_SUBTLE: Int = 0x24FF9F0A

    const val DANGER: Int = 0xFFFF453A.toInt()
    const val DANGER_SUBTLE: Int = 0x24FF453A

    const val RIPPLE: Int = 0x1FFFFFFF
}

object TypeScale {
    const val DISPLAY_SP = 34f
    const val TIMER_SP = 42f
    const val TITLE_L_SP = 22f
    const val TITLE_M_SP = 17f
    const val BODY_SP = 15f
    const val LABEL_SP = 13f
    const val CAPTION_SP = 12f
    const val OVERLINE_SP = 11f
    const val TAB_SP = 10.5f
    const val OVERLINE_TRACKING = 0.06f
    const val LARGE_TITLE_TRACKING = -0.02f
    const val TITLE_TRACKING = -0.014f
    const val LABEL_TRACKING = -0.006f
}

object Space {
    const val XS = 4
    const val S = 8
    const val M = 12
    const val L = 16
    const val XL = 20
    const val XXL = 24
    const val XXXL = 32
    const val HUGE = 40
    const val GIANT = 48
}

object Radius {
    const val SMALL = 12
    const val BUTTON = 14
    const val ALERT = 14
    const val SEGMENT = 7
    const val CARD = 18
    const val SHEET = 28
    const val PILL = 999
}

object Motion {
    const val FAST = 150L
    const val BASE = 220L
    const val SLOW = 320L
    const val SHEET_ENTER = 260L
    const val SHEET_EXIT = 180L
}

object Theme {

    const val WEIGHT_LIGHT = 300
    const val WEIGHT_REGULAR = 400
    const val WEIGHT_MEDIUM = 500
    const val WEIGHT_SEMIBOLD = 600
    const val WEIGHT_BOLD = 700

    private val SPRING_INTERPOLATOR = DecelerateInterpolator(1.6f)
    private val typefaceCache = HashMap<Int, Typeface>()

    /**
     * Resolves the bundled Inter instance for [weight], cached for the process.
     * Falls back to the platform sans-serif family if the font resource cannot be
     * loaded on an OEM device, so typography can degrade but never crash.
     */
    fun font(context: Context, weight: Int = WEIGHT_REGULAR): Typeface {
        synchronized(typefaceCache) { typefaceCache[weight]?.let { return it } }
        val resolved = loadTypeface(context.applicationContext, weight)
        synchronized(typefaceCache) { typefaceCache[weight] = resolved }
        return resolved
    }

    private fun loadTypeface(context: Context, weight: Int): Typeface {
        val fontRes = when (weight) {
            WEIGHT_LIGHT, WEIGHT_REGULAR -> R.font.inter_regular
            WEIGHT_MEDIUM -> R.font.inter_medium
            WEIGHT_SEMIBOLD -> R.font.inter_semibold
            else -> R.font.inter_bold
        }
        return runCatching { context.resources.getFont(fontRes) }
            .getOrElse { fallbackTypeface(weight) }
    }

    private fun fallbackTypeface(weight: Int): Typeface = when (weight) {
        WEIGHT_LIGHT -> Typeface.create("sans-serif-light", Typeface.NORMAL)
        WEIGHT_MEDIUM, WEIGHT_SEMIBOLD -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
        WEIGHT_BOLD -> Typeface.create("sans-serif", Typeface.BOLD)
        else -> Typeface.create("sans-serif", Typeface.NORMAL)
    }

    fun dp(context: Context, value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        context.resources.displayMetrics
    ).toInt()

    /**
     * Fixed one-physical-pixel hairline: used for card borders so they stay razor
     * sharp on every density bucket (iOS specular 1px border).
     */
    fun hairlinePx(): Int = 1

    /**
     * Density-scaled hairline: used for dividers inside boxes, which must keep a
     * constant optical weight relative to dp-sized content.
     */
    fun hairlineDp(context: Context): Int = dp(context, 1)

    /** Applies the iOS body leading (extra spacing on top of the natural line height). */
    fun lineSpacing(context: Context, extraDp: Int = 4): Float = dp(context, extraDp).toFloat()

    fun box(
        fillColor: Int,
        cornerDp: Int = Radius.CARD,
        density: Float = 1f,
        strokeColor: Int? = null,
        strokeWidthDp: Int = 0
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = cornerDp * density
        setColor(fillColor)
        if (strokeColor != null && strokeWidthDp > 0) {
            setStroke(
                (strokeWidthDp * density + 0.5f).toInt().coerceAtLeast(hairlinePx()),
                strokeColor
            )
        }
    }

    /**
     * iOS Dark Mode inset-grouped card surface with a razor-sharp 1px specular border.
     */
    fun cardBox(
        context: Context,
        fillColor: Int = Palette.SURFACE,
        cornerDp: Int = Radius.CARD,
        strokeColor: Int = Palette.CARD_BORDER
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(context, cornerDp).toFloat()
        setColor(fillColor)
        setStroke(hairlinePx(), strokeColor)
    }

    fun cardRipple(
        context: Context,
        fillColor: Int = Palette.SURFACE,
        cornerDp: Int = Radius.CARD,
        strokeColor: Int = Palette.CARD_BORDER,
        rippleColor: Int = Palette.RIPPLE
    ): Drawable {
        val density = context.resources.displayMetrics.density
        val content = cardBox(context, fillColor, cornerDp, strokeColor)
        val mask = box(Color.WHITE, cornerDp, density)
        return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
    }

    fun ripple(
        fillColor: Int,
        cornerDp: Int = Radius.CARD,
        density: Float = 1f,
        rippleColor: Int = Palette.RIPPLE,
        strokeColor: Int? = null,
        strokeWidthDp: Int = 0
    ): Drawable {
        val content = box(fillColor, cornerDp, density, strokeColor, strokeWidthDp)
        val mask = box(Color.WHITE, cornerDp, density)
        return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
    }

    fun text(
        context: Context,
        value: CharSequence,
        sizeSp: Float = TypeScale.BODY_SP,
        color: Int = Palette.TEXT_PRIMARY,
        weight: Int = WEIGHT_REGULAR,
        letterSpacing: Float = 0f,
        gravity: Int = Gravity.START,
        maxLines: Int = Int.MAX_VALUE
    ): TextView = TextView(context).apply {
        text = value
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        this.typeface = font(context, weight)
        this.letterSpacing = letterSpacing
        this.gravity = gravity
        this.maxLines = maxLines
        includeFontPadding = false
    }

    /**
     * iOS Navigation Bar Large Title (34sp Bold, tight negative tracking).
     */
    fun largeTitle(
        context: Context,
        value: CharSequence
    ): TextView = text(
        context,
        value,
        TypeScale.DISPLAY_SP,
        Palette.TEXT_PRIMARY,
        WEIGHT_BOLD,
        letterSpacing = TypeScale.LARGE_TITLE_TRACKING
    )

    /**
     * iOS body paragraph: 15sp secondary text with the standard 4dp leading.
     * Replaces the duplicated inline `setLineSpacing(dp(4))` calls.
     */
    fun bodyText(
        context: Context,
        value: CharSequence,
        sizeSp: Float = TypeScale.BODY_SP,
        color: Int = Palette.TEXT_SECONDARY,
        weight: Int = WEIGHT_REGULAR,
        maxLines: Int = Int.MAX_VALUE,
        extraDp: Int = 4
    ): TextView = text(
        context,
        value,
        sizeSp,
        color,
        weight,
        maxLines = maxLines
    ).apply {
        setLineSpacing(lineSpacing(context, extraDp), 1f)
    }

    /**
     * iOS list-row feedback: swaps to a constant row-highlight color on press instead
     * of scaling. Reserved for whole-row clickable rows; never attach it to a row that
     * hosts its own interactive control (switch, slider).
     */
    fun attachHighlight(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> v.setBackgroundColor(Palette.ROW_HIGHLIGHT)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    v.setBackgroundColor(Color.TRANSPARENT)
            }
            false
        }
    }

    fun attachSpringPress(view: View, scaleDown: Float = 0.97f) {        if (isReducedMotion(view.context)) return
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.animate()
                        .scaleX(scaleDown)
                        .scaleY(scaleDown)
                        .setDuration(110L)
                        .setInterpolator(SPRING_INTERPOLATOR)
                        .start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(160L)
                        .setInterpolator(SPRING_INTERPOLATOR)
                        .start()
                }
            }
            false
        }
    }

    fun applyInsets(
        view: View,
        applyTop: Boolean = true,
        applyBottom: Boolean = true,
        applyLeft: Boolean = false,
        applyRight: Boolean = false
    ) {
        val initialLeft = view.paddingLeft
        val initialTop = view.paddingTop
        val initialRight = view.paddingRight
        val initialBottom = view.paddingBottom
        view.setOnApplyWindowInsetsListener { v, insets ->
            val leftInset: Int
            val topInset: Int
            val rightInset: Int
            val bottomInset: Int
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                leftInset = bars.left
                topInset = bars.top
                rightInset = bars.right
                bottomInset = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                leftInset = insets.systemWindowInsetLeft
                @Suppress("DEPRECATION")
                topInset = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                rightInset = insets.systemWindowInsetRight
                @Suppress("DEPRECATION")
                bottomInset = insets.systemWindowInsetBottom
            }
            v.setPadding(
                initialLeft + if (applyLeft) leftInset else 0,
                initialTop + if (applyTop) topInset else 0,
                initialRight + if (applyRight) rightInset else 0,
                initialBottom + if (applyBottom) bottomInset else 0
            )
            insets
        }
    }

    fun isReducedMotion(context: Context): Boolean = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

}

fun View.hapticConfirm() {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.CONFIRM
    } else {
        HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(feedback)
}

fun View.hapticLight() {
    val feedback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        HapticFeedbackConstants.GESTURE_START
    } else {
        HapticFeedbackConstants.KEYBOARD_TAP
    }
    performHapticFeedback(feedback)
}

/** Formats a duration as a tabular `mm:ss` (or `h:mm:ss` when >= 1 hour) clock, clamped at zero. */
fun formatClock(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    if (safe >= 3600L) {
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val seconds = safe % 60L
        return String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    }
    return String.format(java.util.Locale.US, "%02d:%02d", safe / 60L, safe % 60L)
}

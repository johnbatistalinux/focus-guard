package com.focusguard.app.service

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import com.focusguard.app.R
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.Radius
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.formatClock
import com.focusguard.app.ui.design.hapticConfirm
import com.focusguard.app.ui.design.hapticLight

/**
 * Ultra-compact floating session timer: bare tabular countdown inside a minimal
 * obsidian capsule with a 1px hairline border (no progress bar or dot).
 * Tap to swap sides; long-press (or tap in final 30s) to end the session early.
 */
class FloatingPillView(
    context: Context,
    private val onToggleSide: () -> Unit,
    private val onEndSession: () -> Unit
) : LinearLayout(context) {

    private val pillBackground: GradientDrawable
    private val timerText: TextView
    private var lastStateKey: Int = -1
    private var lastRemainingSeconds: Long = -1L
    private var isEndingSoonNow: Boolean = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        pillBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = context.dp(Radius.PILL).toFloat()
            setColor(Palette.PILL_BG)
            setStroke(Theme.hairlinePx(), Palette.PILL_BORDER)
        }
        background = pillBackground
        elevation = context.dp(4).toFloat()
        val padH = context.dp(10)
        val padV = context.dp(4)
        setPadding(padH, padV, padH, padV)
        isClickable = true
        isFocusable = true
        Theme.attachSpringPress(this, scaleDown = 0.94f)

        timerText = Theme.text(
            context,
            "",
            TIMER_SP,
            Palette.TEXT_PRIMARY,
            Theme.WEIGHT_SEMIBOLD,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
        }
        addView(timerText)

        setOnClickListener { view ->
            if (isEndingSoonNow) {
                view.hapticConfirm()
                onEndSession()
            } else {
                view.hapticLight()
                onToggleSide()
            }
        }
        setOnLongClickListener { view ->
            view.hapticConfirm()
            onEndSession()
            true
        }
    }

    fun bind(remainingSeconds: Long) {
        val safeRemaining = remainingSeconds.coerceAtLeast(0L)
        if (safeRemaining == lastRemainingSeconds) return
        lastRemainingSeconds = safeRemaining
        val isEndingSoon = safeRemaining <= 30L
        val isUrgent = safeRemaining <= 10L
        val clockStr = formatClock(safeRemaining)

        isEndingSoonNow = isEndingSoon
        if (isEndingSoon) {
            timerText.text = context.getString(R.string.overlay_pill_ending_soon, clockStr)
            contentDescription = context.getString(R.string.overlay_pill_ending_desc, clockStr)
        } else {
            timerText.text = clockStr
            contentDescription = context.getString(R.string.overlay_pill_desc, clockStr)
        }

        val stateKey = when {
            isUrgent -> 2
            isEndingSoon -> 1
            else -> 0
        }
        if (stateKey != lastStateKey) {
            val enteredEndingWindow = lastStateKey == 0 && stateKey >= 1
            lastStateKey = stateKey
            val (borderColor, textColor) = when (stateKey) {
                2 -> Palette.DANGER to Palette.DANGER
                1 -> Palette.WARN to Palette.WARN
                else -> Palette.PILL_BORDER to Palette.TEXT_PRIMARY
            }
            pillBackground.setStroke(Theme.hairlinePx(), borderColor)
            timerText.setTextColor(textColor)
            if (enteredEndingWindow) {
                hapticLight()
            }
        }
    }

    private companion object {
        const val TIMER_SP = 11.5f
    }
}

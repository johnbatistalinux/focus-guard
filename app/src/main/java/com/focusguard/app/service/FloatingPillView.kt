package com.focusguard.app.service

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.focusguard.app.R
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.Radius
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.formatClock
import com.focusguard.app.ui.design.hapticConfirm
import com.focusguard.app.ui.design.hapticLight

/**
 * Dynamic Island–style floating session pill: deep obsidian capsule with a 1px specular border,
 * semantic live status indicator dot, tabular countdown, and a thin progress track.
 * Tap to swap sides; long-press (or tap in final 30s) to end the session early.
 */
class FloatingPillView(
    context: Context,
    private val onToggleSide: () -> Unit,
    private val onEndSession: () -> Unit
) : LinearLayout(context) {

    private val statusDot: View
    private val timerText: TextView
    private val progressFill: View
    private var lastStateKey: Int = -1
    private var isEndingSoonNow: Boolean = false

    init {
        val density = context.resources.displayMetrics.density
        orientation = VERTICAL
        gravity = Gravity.CENTER_VERTICAL
        background = Theme.box(
            Palette.PILL_BG,
            Radius.PILL,
            density = density,
            strokeColor = Palette.PILL_BORDER,
            strokeWidthDp = 1
        )
        elevation = context.dp(6).toFloat()
        val padH = context.dp(14)
        val padV = context.dp(Space.S)
        setPadding(padH, padV, padH, padV)
        isClickable = true
        isFocusable = true
        Theme.attachSpringPress(this, scaleDown = 0.95f)

        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = View(context).apply {
            val dotSize = context.dp(6)
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = context.dp(6)
            }
            background = Theme.box(Palette.ACCENT, Radius.PILL, density = density)
        }
        timerText = Theme.text(
            context,
            "",
            TypeScale.LABEL_SP,
            Palette.TEXT_PRIMARY,
            Theme.WEIGHT_BOLD,
            gravity = Gravity.CENTER
        ).apply {
            fontFeatureSettings = "tnum"
        }
        topRow.addView(statusDot)
        topRow.addView(timerText)
        addView(topRow)

        val track = LinearLayout(context).apply {
            orientation = HORIZONTAL
            background = Theme.box(Palette.ELEVATED, Radius.PILL, density = density)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                context.dp(3)
            ).apply { topMargin = context.dp(Space.XS) }
        }
        progressFill = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            background = Theme.box(Palette.ACCENT, Radius.PILL, density = density)
        }
        track.addView(progressFill)
        addView(track)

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

    fun bind(remainingSeconds: Long, totalSeconds: Long) {
        val safeRemaining = remainingSeconds.coerceAtLeast(0L)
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
            val density = context.resources.displayMetrics.density
            val (borderColor, textColor, barColor) = when (stateKey) {
                2 -> Triple(Palette.DANGER, Palette.DANGER, Palette.DANGER)
                1 -> Triple(Palette.WARN, Palette.WARN, Palette.WARN)
                else -> Triple(Palette.PILL_BORDER, Palette.TEXT_PRIMARY, Palette.ACCENT)
            }
            background = Theme.box(
                Palette.PILL_BG,
                Radius.PILL,
                density = density,
                strokeColor = borderColor,
                strokeWidthDp = 1
            )
            statusDot.background = Theme.box(barColor, Radius.PILL, density = density)
            timerText.setTextColor(textColor)
            progressFill.background = Theme.box(barColor, Radius.PILL, density = density)
            if (enteredEndingWindow) {
                hapticLight()
            }
        }

        val ratio = if (totalSeconds > 0L) {
            (safeRemaining.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }
        progressFill.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.MATCH_PARENT,
            ratio.coerceAtLeast(0.001f)
        )
    }
}

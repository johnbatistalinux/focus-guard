package com.focusguard.app.service

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.focusguard.app.R
import com.focusguard.app.domain.BlockReason
import com.focusguard.app.domain.InterventionAction
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.Radius
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.applyLineSpacing
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.formatClock
import com.focusguard.app.ui.design.hapticConfirm
import com.focusguard.app.ui.design.hapticLight
import com.focusguard.app.ui.design.matchWrap
import com.focusguard.app.ui.design.withAlpha

/**
 * Minimalist full-screen intervention overlay shared by the mindful pause and
 * hard-block states. Built once in a calm 3-zone OLED layout (quiet header,
 * typographic focal center, thumb-zone actions) and rebound in place with zero
 * per-tick allocations.
 */
class BarrierView(
    context: Context,
    private val onExitToHome: () -> Unit,
    private val onConfirmSession: (Int) -> Unit
) : LinearLayout(context) {

    // Top zone — whisper-quiet app & group context
    private val statusDot: View
    private val statusDotDrawable: GradientDrawable
    private val contextLabel: TextView
    private var lastStatusDotColor: Int = 0

    // Center zone — Mindful Pause
    private val pauseGroup: LinearLayout
    private val pauseCounter: TextView
    private val readyTitle: TextView
    private val pauseCue: TextView
    private val quotaLine: TextView
    private var lastQuotaColor: Int = 0

    // Center zone — Hard Block
    private val blockGroup: LinearLayout
    private val blockValue: TextView
    private val blockMeta: TextView
    private var lastBlockValueSizeSp: Float = -1f
    private var lastUnlockReason: BlockReason? = null
    private var lastUnlockTargetRealtimeMs: Long = -1L
    private var lastUnlockComputedAtMs: Long = -1L
    private var lastUnlockClockText: String = ""

    // Bottom zone — Thumb-zone actions
    private val exitButton: Button
    private val secondarySlot: FrameLayout
    private val waitingLabel: TextView
    private val singleProceedButton: Button
    private val choicesContainer: LinearLayout
    private val sessionChoicesRow: LinearLayout
    private var lastSessionChoices: List<Int> = emptyList()

    init {
        val density = context.resources.displayMetrics.density

        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(Palette.OVERLAY_BG)
        setPadding(
            context.dp(Space.XXL),
            context.dp(Space.XL),
            context.dp(Space.XXL),
            context.dp(Space.XXL)
        )
        isFocusable = true
        isFocusableInTouchMode = true
        Theme.applyInsets(this, applyTop = true, applyBottom = true)

        // ── Top Zone: Minimal Context Header ────────────────────────────────
        val headerRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = matchWrap().apply { topMargin = context.dp(Space.S) }
        }
        statusDotDrawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Palette.TEXT_MUTED)
        }
        statusDot = View(context).apply {
            val dotSize = context.dp(6)
            layoutParams = LinearLayout.LayoutParams(dotSize, dotSize).apply {
                marginEnd = context.dp(Space.S)
            }
            background = statusDotDrawable
        }
        contextLabel = Theme.text(
            context,
            "",
            TypeScale.LABEL_SP,
            Palette.TEXT_SECONDARY,
            Theme.WEIGHT_MEDIUM,
            letterSpacing = TypeScale.LABEL_TRACKING,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            ellipsize = TextUtils.TruncateAt.END
        }
        headerRow.addView(statusDot)
        headerRow.addView(contextLabel)

        // ── Center Zone: Balanced Focal Canvas ──────────────────────────────
        val centerStage = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            // Slight upward optical nudge so the focal element sits balanced above the thumb zone.
            setPadding(0, 0, 0, context.dp(Space.L))
        }

        // Mindful pause focal group
        pauseGroup = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        pauseCounter = Theme.text(
            context,
            "",
            COUNTER_SP,
            Palette.TEXT_PRIMARY,
            Theme.WEIGHT_LIGHT,
            letterSpacing = -0.04f,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
            layoutParams = matchWrap().apply { bottomMargin = context.dp(Space.XL) }
        }

        readyTitle = Theme.text(
            context,
            context.getString(R.string.overlay_pause_title_ready),
            READY_TITLE_SP,
            Palette.TEXT_PRIMARY,
            Theme.WEIGHT_SEMIBOLD,
            letterSpacing = -0.024f,
            gravity = Gravity.CENTER,
            maxLines = 2
        ).apply {
            applyLineSpacing(4)
            visibility = GONE
            setPadding(context.dp(Space.S), 0, context.dp(Space.S), 0)
        }

        pauseCue = Theme.text(
            context,
            "",
            TypeScale.BODY_SP,
            Palette.TEXT_SECONDARY,
            Theme.WEIGHT_REGULAR,
            gravity = Gravity.CENTER,
            maxLines = 2
        ).apply {
            applyLineSpacing(4)
            setPadding(context.dp(Space.M), 0, context.dp(Space.M), 0)
        }

        quotaLine = Theme.text(
            context,
            "",
            TypeScale.LABEL_SP,
            Palette.TEXT_MUTED,
            Theme.WEIGHT_REGULAR,
            letterSpacing = TypeScale.LABEL_TRACKING,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
            layoutParams = matchWrap().apply { topMargin = context.dp(Space.M) }
        }

        pauseGroup.addView(pauseCounter)
        pauseGroup.addView(readyTitle)
        pauseGroup.addView(pauseCue)
        pauseGroup.addView(quotaLine)

        // Hard block focal group
        blockGroup = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            visibility = GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        val lockIcon = ImageView(context).apply {
            setImageResource(R.drawable.ic_lock)
            imageTintList = ColorStateList.valueOf(Palette.TEXT_MUTED)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            val iconSize = context.dp(20)
            layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = context.dp(Space.XL)
            }
        }
        blockValue = Theme.text(
            context,
            "",
            BLOCK_CLOCK_SP,
            Palette.TEXT_PRIMARY,
            Theme.WEIGHT_LIGHT,
            letterSpacing = -0.03f,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
        }
        blockMeta = Theme.text(
            context,
            "",
            TypeScale.BODY_SP,
            Palette.TEXT_SECONDARY,
            Theme.WEIGHT_REGULAR,
            gravity = Gravity.CENTER,
            maxLines = 2
        ).apply {
            applyLineSpacing(3)
            layoutParams = matchWrap().apply { topMargin = context.dp(Space.M) }
            setPadding(context.dp(Space.M), 0, context.dp(Space.M), 0)
        }
        blockGroup.addView(lockIcon)
        blockGroup.addView(blockValue)
        blockGroup.addView(blockMeta)

        centerStage.addView(pauseGroup)
        centerStage.addView(blockGroup)

        // ── Bottom Zone: Thumb-Zone Actions ─────────────────────────────────
        val bottomActions = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = matchWrap()
        }

        exitButton = Button(context).apply {
            isAllCaps = false
            includeFontPadding = false
            minWidth = 0
            minimumWidth = 0
            minHeight = context.dp(54)
            stateListAnimator = null
            gravity = Gravity.CENTER
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(Palette.CANVAS)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            typeface = Theme.font(context, Theme.WEIGHT_SEMIBOLD)
            background = Theme.ripple(
                fillColor = Palette.TEXT_PRIMARY,
                cornerDp = Radius.PILL,
                density = density,
                rippleColor = withAlpha(Palette.CANVAS, 0x24)
            )
            setPadding(context.dp(Space.XXL), context.dp(14), context.dp(Space.XXL), context.dp(14))
            layoutParams = matchWrap()
            Theme.attachSpringPress(this)
            setOnClickListener { view ->
                view.hapticConfirm()
                onExitToHome()
            }
        }

        secondarySlot = FrameLayout(context).apply {
            layoutParams = matchWrap().apply { topMargin = context.dp(Space.M) }
            minimumHeight = context.dp(76)
        }

        waitingLabel = Theme.text(
            context,
            "",
            TypeScale.LABEL_SP,
            Palette.TEXT_MUTED,
            Theme.WEIGHT_MEDIUM,
            letterSpacing = TypeScale.LABEL_TRACKING,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }

        singleProceedButton = Button(context).apply {
            isAllCaps = false
            includeFontPadding = false
            minWidth = 0
            minimumWidth = 0
            minHeight = context.dp(48)
            stateListAnimator = null
            gravity = Gravity.CENTER
            visibility = GONE
            setTextColor(Palette.TEXT_SECONDARY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Theme.font(context, Theme.WEIGHT_MEDIUM)
            background = Theme.ripple(
                fillColor = Color.TRANSPARENT,
                cornerDp = Radius.PILL,
                density = density,
                rippleColor = Palette.RIPPLE
            )
            setPadding(context.dp(Space.XL), context.dp(Space.M), context.dp(Space.XL), context.dp(Space.M))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
            Theme.attachSpringPress(this)
        }

        choicesContainer = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            visibility = GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            )
        }
        val choicesPrompt = Theme.text(
            context,
            context.getString(R.string.overlay_enter_for),
            TypeScale.CAPTION_SP,
            Palette.TEXT_MUTED,
            Theme.WEIGHT_REGULAR,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            setPadding(0, context.dp(Space.XS), 0, context.dp(Space.S))
        }
        sessionChoicesRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = matchWrap()
        }
        choicesContainer.addView(choicesPrompt)
        choicesContainer.addView(sessionChoicesRow)

        secondarySlot.addView(waitingLabel)
        secondarySlot.addView(singleProceedButton)
        secondarySlot.addView(choicesContainer)

        bottomActions.addView(exitButton)
        bottomActions.addView(secondarySlot)

        addView(headerRow)
        addView(centerStage)
        addView(bottomActions)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            onExitToHome()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    fun showMindfulPause(action: InterventionAction.ShowMindfulPause) {
        blockGroup.visibility = GONE
        pauseGroup.visibility = VISIBLE
        secondarySlot.visibility = VISIBLE

        bindHeader(
            displayName = action.displayName,
            groupName = action.groupName,
            dotColor = if (action.readyToStartSession) Palette.TEXT_SECONDARY else Palette.TEXT_MUTED
        )

        if (action.readyToStartSession) {
            pauseCounter.visibility = GONE
            pauseCue.visibility = GONE
            readyTitle.visibility = VISIBLE
        } else {
            readyTitle.visibility = GONE
            pauseCounter.visibility = VISIBLE
            pauseCue.visibility = VISIBLE
            val sec = action.remainingPauseSeconds.coerceAtLeast(0)
            pauseCounter.text = if (sec >= 60) formatClock(sec.toLong()) else sec.toString()
            pauseCue.text = if (action.breathingCue.isNotBlank()) {
                action.breathingCue
            } else {
                context.getString(R.string.overlay_pause_cue)
            }
        }

        quotaLine.text = context.getString(
            R.string.overlay_quota_remaining,
            formatClock(action.remainingDailyQuotaSeconds)
        )
        val quotaColor = when {
            action.remainingDailyQuotaSeconds <= 60L -> Palette.DANGER
            action.remainingDailyQuotaSeconds <= 300L -> Palette.WARN
            action.readyToStartSession -> Palette.TEXT_SECONDARY
            else -> Palette.TEXT_MUTED
        }
        if (quotaColor != lastQuotaColor) {
            lastQuotaColor = quotaColor
            quotaLine.setTextColor(quotaColor)
        }

        exitButton.text = action.anchorActionLabel

        val choices = if (action.availableSessionMinutes.isNotEmpty()) {
            action.availableSessionMinutes
        } else if (action.readyToStartSession) {
            listOf(action.sessionDurationMinutes)
        } else {
            emptyList()
        }

        if (!action.readyToStartSession) {
            waitingLabel.visibility = VISIBLE
            singleProceedButton.visibility = GONE
            choicesContainer.visibility = GONE
            waitingLabel.text = context.getString(R.string.overlay_waiting, action.remainingPauseSeconds)
        } else if (choices.size > 1) {
            waitingLabel.visibility = GONE
            singleProceedButton.visibility = GONE
            choicesContainer.visibility = VISIBLE
            bindSessionChoices(choices)
        } else {
            waitingLabel.visibility = GONE
            choicesContainer.visibility = GONE
            singleProceedButton.visibility = VISIBLE
            val targetMin = choices.firstOrNull() ?: action.sessionDurationMinutes
            singleProceedButton.text = context.getString(R.string.overlay_continue, targetMin)
            singleProceedButton.setOnClickListener { view ->
                view.hapticLight()
                onConfirmSession(targetMin)
            }
        }
    }

    fun showHardBlock(action: InterventionAction.ShowHardBlock) {
        pauseGroup.visibility = GONE
        secondarySlot.visibility = GONE
        blockGroup.visibility = VISIBLE

        bindHeader(
            displayName = action.displayName,
            groupName = action.groupName,
            dotColor = Palette.DANGER
        )

        when (action.reason) {
            BlockReason.DAILY_QUOTA_EXCEEDED -> {
                applyBlockValueSize(BLOCK_WORD_SP)
                blockValue.text = context.getString(R.string.overlay_block_quota_value)
                blockMeta.text = context.getString(R.string.overlay_block_quota_meta)
            }
            BlockReason.QUIET_HOURS_ACTIVE -> {
                val unlockAt = unlockClockTime(action.reason, action.remainingBlockSeconds)
                applyBlockValueSize(BLOCK_CLOCK_SP)
                blockValue.text = unlockAt
                blockMeta.text = context.getString(R.string.overlay_block_quiet_meta, unlockAt)
            }
            BlockReason.COOLDOWN_ACTIVE -> {
                val unlockAt = unlockClockTime(action.reason, action.remainingBlockSeconds)
                applyBlockValueSize(BLOCK_CLOCK_SP)
                blockValue.text = formatClock(action.remainingBlockSeconds)
                blockMeta.text = context.getString(R.string.overlay_block_cooldown_meta, unlockAt)
            }
        }

        exitButton.text = context.getString(R.string.overlay_block_return_home)
    }

    private fun bindHeader(displayName: String, groupName: String, dotColor: Int) {
        contextLabel.text = if (groupName.isNotBlank()) {
            context.getString(R.string.overlay_pause_overline, displayName, groupName)
        } else {
            context.getString(R.string.overlay_pause_overline_simple, displayName)
        }
        if (dotColor != lastStatusDotColor) {
            lastStatusDotColor = dotColor
            statusDotDrawable.setColor(dotColor)
        }
    }

    private fun applyBlockValueSize(sizeSp: Float) {
        if (sizeSp == lastBlockValueSizeSp) return
        lastBlockValueSizeSp = sizeSp
        blockValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    }

    private fun bindSessionChoices(choices: List<Int>) {
        if (choices == lastSessionChoices && sessionChoicesRow.childCount == choices.size) {
            return
        }
        lastSessionChoices = choices
        sessionChoicesRow.removeAllViews()
        val density = context.resources.displayMetrics.density
        for ((index, minutes) in choices.withIndex()) {
            val label = context.getString(R.string.overlay_session_option, minutes)
            val choicePill = Button(context).apply {
                text = label
                isAllCaps = false
                includeFontPadding = false
                minWidth = 0
                minimumWidth = 0
                minHeight = context.dp(48)
                stateListAnimator = null
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(Palette.TEXT_SECONDARY)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                typeface = Theme.font(context, Theme.WEIGHT_MEDIUM)
                background = Theme.ripple(
                    fillColor = Color.TRANSPARENT,
                    cornerDp = Radius.PILL,
                    density = density,
                    rippleColor = Palette.RIPPLE,
                    strokeColor = Palette.HAIRLINE,
                    strokeWidthDp = 1
                )
                setPadding(context.dp(Space.M), context.dp(Space.M), context.dp(Space.M), context.dp(Space.M))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    if (index < choices.lastIndex) {
                        marginEnd = context.dp(Space.S)
                    }
                }
                Theme.attachSpringPress(this)
                setOnClickListener { view ->
                    view.hapticLight()
                    onConfirmSession(minutes)
                }
            }
            sessionChoicesRow.addView(choicePill)
        }
    }

    private fun unlockClockTime(reason: BlockReason, remainingSeconds: Long): String {
        val safeRemaining = remainingSeconds.coerceAtLeast(0L)
        val nowRealtimeMs = SystemClock.elapsedRealtime()
        val targetRealtimeMs = nowRealtimeMs + safeRemaining * 1000L
        val cacheValid = lastUnlockClockText.isNotEmpty() &&
            lastUnlockReason == reason &&
            (nowRealtimeMs - lastUnlockComputedAtMs) in 0L until UNLOCK_CACHE_TTL_MS &&
            kotlin.math.abs(targetRealtimeMs - lastUnlockTargetRealtimeMs) <= UNLOCK_TARGET_DRIFT_MS
        if (cacheValid) {
            return lastUnlockClockText
        }
        val formatted = runCatching {
            java.time.LocalTime.now()
                .plusSeconds(safeRemaining)
                .format(CLOCK_FORMATTER)
        }.getOrDefault("--:--")
        lastUnlockReason = reason
        lastUnlockTargetRealtimeMs = targetRealtimeMs
        lastUnlockComputedAtMs = nowRealtimeMs
        lastUnlockClockText = formatted
        return formatted
    }

    private companion object {
        const val COUNTER_SP = 72f
        const val READY_TITLE_SP = 28f
        const val BLOCK_CLOCK_SP = 56f
        const val BLOCK_WORD_SP = 40f
        const val UNLOCK_CACHE_TTL_MS = 60_000L
        const val UNLOCK_TARGET_DRIFT_MS = 2_000L
        val CLOCK_FORMATTER: java.time.format.DateTimeFormatter =
            java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    }
}

package com.focusguard.app.ui

import android.app.Dialog
import android.content.Context
import android.graphics.PorterDuff
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.focusguard.app.R
import com.focusguard.app.data.SystemTimeProvider
import com.focusguard.app.domain.FocusGroup
import com.focusguard.app.domain.FocusLimits
import com.focusguard.app.domain.FocusPreset
import com.focusguard.app.domain.GroupIcon
import com.focusguard.app.ui.design.ButtonStyle
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.Radius
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.button
import com.focusguard.app.ui.design.groupedCard
import com.focusguard.app.ui.design.segmentedControl
import com.focusguard.app.ui.design.updateSegmentedControlSelection
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.inputField
import com.focusguard.app.ui.design.matchWrap
import com.focusguard.app.ui.design.iosSlider
import com.focusguard.app.ui.design.themedSwitch
import com.focusguard.app.ui.design.hapticLight

/**
 * Group configuration sheet: identity, presets, rhythm sliders, shared quota
 * behavior and an explicit destructive confirmation.
 */
class GroupConfigSheet(
    context: Context,
    private val group: FocusGroup,
    private val isNewGroup: Boolean = false,
    private val isLocked: Boolean = false,
    private val onSave: (FocusGroup) -> Unit,
    private val onDelete: ((FocusGroup) -> Unit)? = null
) : BottomSheet(context) {

    private var currentIcon: GroupIcon = group.icon
    private var mindfulPauseSec = group.mindfulPauseSeconds
    private var sessionDurationMin = group.sessionDurationMinutes
    private var cooldownMin = group.cooldownMinutes
    private var dailyQuotaMin = group.dailyQuotaMinutes
    private var progressivePause = group.progressivePauseEnabled
    private var sharedQuota = group.sharedQuota
    private var taperingEnabled = group.taperingEnabled
    private var taperingTargetMin = clampTaperingTarget(group.taperingTargetQuotaMinutes)
    private var taperingStartEpochDay = group.taperingStartEpochDay
    private var quietHoursEnabled = group.quietHoursEnabled
    private var quietHoursStartMin = group.quietHoursStartMinute
    private var quietHoursEndMin = group.quietHoursEndMinute

    private lateinit var nameInput: android.widget.EditText
    private lateinit var presetsHost: LinearLayout
    private lateinit var quietStartHost: LinearLayout
    private lateinit var quietEndHost: LinearLayout
    private var presetsControl: LinearLayout? = null
    private var quietStartControl: LinearLayout? = null
    private var quietEndControl: LinearLayout? = null
    private var deleteConfirmDialog: Dialog? = null
    private val iconButtons = ArrayList<FrameLayout>()
    private lateinit var pauseSeekBar: SeekBar
    private lateinit var sessionSeekBar: SeekBar
    private lateinit var sessionValText: TextView
    private lateinit var cooldownSeekBar: SeekBar
    private lateinit var quotaSeekBar: SeekBar
    private lateinit var quotaValText: TextView
    private lateinit var pauseValText: TextView
    private lateinit var cooldownValText: TextView
    private lateinit var taperingDetailContainer: LinearLayout
    private lateinit var taperingSeekBar: SeekBar
    private lateinit var taperingValText: TextView
    private lateinit var quietHoursDetailContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSheetTitle(
            context.getString(
                if (isNewGroup) R.string.group_config_new_title else R.string.group_config_edit_title
            )
        )
        setSheetSubtitle(if (isLocked) context.getString(R.string.group_config_subtitle_locked) else null)

        val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        body.addView(label(R.string.group_config_name_label))
        nameInput = inputField(context, context.getString(R.string.group_config_name_label)).apply {
            setText(group.name)
            isEnabled = !isLocked
            layoutParams = matchWrap().apply { bottomMargin = context.dp(Space.L) }
        }
        body.addView(nameInput)

        body.addView(label(R.string.group_config_icon_label))
        body.addView(buildIconPicker())

        body.addView(label(R.string.group_config_presets))
        presetsHost = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, context.dp(Space.L))
        }
        body.addView(presetsHost)
        renderPresets()

        body.addView(section(R.string.group_config_rhythm))
        val rhythmCard = groupedCard(context, bottomMarginDp = Space.L)
        val (pBar, pauseText, pauseRow) = buildSliderRow(
            context.getString(R.string.group_config_pause),
            mindfulPauseSec,
            FocusLimits.PAUSE_SECONDS,
            context.getString(R.string.unit_seconds, mindfulPauseSec)
        ) { value, valueText ->
            mindfulPauseSec = value
            valueText.text = context.getString(R.string.unit_seconds, value)
            updatePresetsHighlight()
        }
        pauseSeekBar = pBar
        pauseValText = pauseText
        rhythmCard.addView(pauseRow)

        val (sBar, sText, sRow) = buildSliderRow(
            context.getString(R.string.group_config_session),
            sessionDurationMin,
            FocusLimits.SESSION_MINUTES,
            context.getString(R.string.unit_minutes, sessionDurationMin)
        ) { value, valueText ->
            val (session, quota) = FocusLimits.coerceSessionAndQuota(
                value,
                dailyQuotaMin,
                FocusLimits.ChangedField.SESSION_DURATION
            )
            sessionDurationMin = session
            valueText.text = context.getString(R.string.unit_minutes, session)
            if (quota != dailyQuotaMin) {
                dailyQuotaMin = quota
                syncQuotaBar()
            }
            if (taperingTargetMin < sessionDurationMin || taperingTargetMin > dailyQuotaMin) {
                syncTaperingBar()
            }
            updatePresetsHighlight()
        }
        sessionSeekBar = sBar
        sessionValText = sText
        rhythmCard.addView(sRow)

        val (cBar, cooldownText, cooldownRow) = buildSliderRow(
            context.getString(R.string.group_config_cooldown),
            cooldownMin,
            FocusLimits.COOLDOWN_MINUTES,
            FocusLimits.formatDurationMinutes(cooldownMin)
        ) { value, valueText ->
            cooldownMin = value
            valueText.text = FocusLimits.formatDurationMinutes(value)
            updatePresetsHighlight()
        }
        cooldownSeekBar = cBar
        cooldownValText = cooldownText
        rhythmCard.addView(cooldownRow)
        body.addView(rhythmCard)

        body.addView(section(R.string.group_config_quota))
        val quotaCard = groupedCard(context, bottomMarginDp = Space.L)
        val (qBar, qText, qRow) = buildSliderRow(
            label = "",
            initial = dailyQuotaMin,
            range = FocusLimits.DAILY_QUOTA_MINUTES,
            initialLabel = context.getString(R.string.unit_minutes, dailyQuotaMin),
            showLabel = false
        ) { value, valueText ->
            val (session, quota) = FocusLimits.coerceSessionAndQuota(
                sessionDurationMin,
                value,
                FocusLimits.ChangedField.DAILY_QUOTA
            )
            dailyQuotaMin = quota
            valueText.text = context.getString(R.string.unit_minutes, quota)
            if (session != sessionDurationMin) {
                sessionDurationMin = session
                syncSessionBar()
            }
            if (taperingTargetMin > dailyQuotaMin) {
                taperingTargetMin = dailyQuotaMin
                syncTaperingBar()
            }
            updatePresetsHighlight()
        }
        quotaSeekBar = qBar
        quotaValText = qText
        quotaCard.addView(qRow)
        quotaCard.addView(
            Theme.bodyText(
                context,
                context.getString(R.string.group_config_quota_shared_hint),
                TypeScale.CAPTION_SP,
                Palette.TEXT_SECONDARY,
                extraDp = 3
            ).apply {
                setPadding(context.dp(Space.L), 0, context.dp(Space.L), context.dp(Space.L))
            }
        )
        body.addView(quotaCard)

        body.addView(section(R.string.group_config_behavior))
        val behaviorCard = groupedCard(context, bottomMarginDp = Space.L)
        behaviorCard.addView(buildSwitchRow(R.string.group_config_progressive, progressivePause) {
            progressivePause = it
        })
        behaviorCard.addView(buildSwitchRow(R.string.group_config_shared, sharedQuota, showDivider = true) {
            sharedQuota = it
        })
        behaviorCard.addView(buildSwitchRow(R.string.group_config_tapering, taperingEnabled, showDivider = true) { enabled ->
            taperingEnabled = enabled
            if (enabled && taperingStartEpochDay <= 0L) {
                taperingStartEpochDay = SystemTimeProvider.currentEpochDay()
            }
            taperingDetailContainer.visibility = if (enabled) View.VISIBLE else View.GONE
        })
        taperingDetailContainer = buildTaperingDetail()
        behaviorCard.addView(taperingDetailContainer)

        behaviorCard.addView(buildSwitchRow(R.string.group_config_quiet_hours, quietHoursEnabled, showDivider = true) { enabled ->
            quietHoursEnabled = enabled
            quietHoursDetailContainer.visibility = if (enabled) View.VISIBLE else View.GONE
        })
        quietHoursDetailContainer = buildQuietHoursDetail()
        behaviorCard.addView(quietHoursDetailContainer)
        body.addView(behaviorCard)

        setBodyView(body)
        updatePresetsHighlight()
        updateQuietHoursHighlights()
        buildFooter()
    }

    private fun label(resId: Int): TextView = Theme.text(
        context,
        context.getString(resId),
        TypeScale.LABEL_SP,
        Palette.TEXT_SECONDARY,
        Theme.WEIGHT_SEMIBOLD,
        TypeScale.LABEL_TRACKING,
        maxLines = 1
    ).apply {
        setPadding(0, 0, 0, context.dp(Space.S))
    }

    private fun section(resId: Int): TextView = Theme.text(
        context,
        context.getString(resId),
        TypeScale.TITLE_M_SP,
        Palette.TEXT_PRIMARY,
        Theme.WEIGHT_SEMIBOLD,
        TypeScale.TITLE_TRACKING
    ).apply {
        setPadding(0, context.dp(Space.M), 0, context.dp(Space.S))
    }

    private fun hairline(insetDp: Int = Space.L): View = View(context).apply {
        setBackgroundColor(Palette.HAIRLINE)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            Theme.hairlinePx()
        ).apply { leftMargin = context.dp(insetDp) }
    }

    private fun buildIconPicker(): View {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, context.dp(Space.L))
        }
        for (icon in GroupIcon.entries) {
            val badge = FrameLayout(context).apply {
                val size = context.dp(48)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = context.dp(Space.S)
                }
                background = Theme.box(
                    if (icon == currentIcon) Palette.ACCENT_SUBTLE else Palette.ELEVATED,
                    Radius.SMALL
                )
                isClickable = true
                isFocusable = true
                contentDescription = icon.label
                setOnClickListener { view ->
                    if (isLocked) return@setOnClickListener
                    view.hapticLight()
                    currentIcon = icon
                    refreshIconSelection()
                }
            }
            val image = ImageView(context).apply {
                setImageResource(icon.drawableRes())
                setColorFilter(
                    if (icon == currentIcon) Palette.ACCENT else Palette.TEXT_MUTED,
                    PorterDuff.Mode.SRC_IN
                )
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = FrameLayout.LayoutParams(context.dp(24), context.dp(24), Gravity.CENTER)
            }
            badge.addView(image)
            iconButtons.add(badge)
            row.addView(badge)
        }
        return HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(row)
        }
    }

    private fun refreshIconSelection() {
        for ((index, badge) in iconButtons.withIndex()) {
            val icon = GroupIcon.entries[index]
            badge.background = Theme.box(
                if (icon == currentIcon) Palette.ACCENT_SUBTLE else Palette.ELEVATED,
                Radius.SMALL
            )
            (badge.getChildAt(0) as? ImageView)?.setColorFilter(
                if (icon == currentIcon) Palette.ACCENT else Palette.TEXT_MUTED,
                PorterDuff.Mode.SRC_IN
            )
        }
    }

    private fun renderPresets() {
        if (!::presetsHost.isInitialized) return
        val matched = FocusLimits.findMatchingPreset(
            mindfulPauseSec,
            sessionDurationMin,
            cooldownMin,
            dailyQuotaMin
        )
        val presets = FocusPreset.entries
        val selectedIndex = presets.indexOf(matched)
        val existing = presetsControl
        if (existing != null) {
            updateSegmentedControlSelection(context, existing, selectedIndex)
            return
        }
        val control = segmentedControl(
            context,
            presets.map { it.title },
            selectedIndex
        ) { index ->
            val preset = presets[index]
            mindfulPauseSec = preset.mindfulPauseSeconds
            sessionDurationMin = preset.sessionDurationMinutes
            cooldownMin = preset.cooldownMinutes
            dailyQuotaMin = preset.dailyQuotaMinutes
            syncAll()
        }
        for (index in 0 until control.childCount) control.getChildAt(index).isEnabled = !isLocked
        if (isLocked) control.alpha = 0.5f
        presetsControl = control
        presetsHost.addView(control)
    }

    private fun buildSliderRow(
        label: String,
        initial: Int,
        range: IntRange,
        initialLabel: String,
        showLabel: Boolean = true,
        onChange: (Int, TextView) -> Unit
    ): Triple<SeekBar, TextView, View> {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                context.dp(Space.L),
                context.dp(Space.M),
                context.dp(Space.L),
                context.dp(Space.XS)
            )
        }
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (showLabel) {
            top.addView(
                Theme.text(
                    context,
                    label,
                    TypeScale.TITLE_M_SP,
                    Palette.TEXT_PRIMARY,
                    maxLines = 1
                ).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
            )
        } else {
            top.addView(
                View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                }
            )
        }
        val valueText = Theme.text(
            context,
            initialLabel,
            TypeScale.BODY_SP,
            Palette.ACCENT,
            Theme.WEIGHT_SEMIBOLD,
            maxLines = 1
        ).apply {
            fontFeatureSettings = "tnum"
        }
        top.addView(valueText)
        row.addView(top)
        val seekBar = iosSlider(context, range, initial) { value ->
            onChange(value, valueText)
        }.apply {
            isEnabled = !isLocked
            alpha = if (isLocked) 0.5f else 1f
            setPadding(0, context.dp(Space.XS), 0, 0)
        }
        row.addView(seekBar)
        return Triple(seekBar, valueText, row)
    }

    private fun buildSwitchRow(
        titleRes: Int,
        initial: Boolean,
        showDivider: Boolean = false,
        onToggle: (Boolean) -> Unit
    ): View = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        if (showDivider) addView(hairline())
        addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = context.dp(52)
                setPadding(
                    context.dp(Space.L),
                    context.dp(Space.S),
                    context.dp(Space.L),
                    context.dp(Space.S)
                )
                addView(
                    Theme.text(
                        context,
                        context.getString(titleRes),
                        TypeScale.TITLE_M_SP,
                        Palette.TEXT_PRIMARY,
                        maxLines = 2
                    ).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }
                )
                addView(
                    themedSwitch(context, initial).apply {
                        isEnabled = !isLocked
                        alpha = if (isLocked) 0.5f else 1f
                        setOnCheckedChangeListener { _, checked -> onToggle(checked) }
                    }
                )
            }
        )
    }

    private fun syncSessionBar() {
        sessionSeekBar.progress = sessionDurationMin - FocusLimits.SESSION_MINUTES.first
        sessionValText.text = context.getString(R.string.unit_minutes, sessionDurationMin)
    }

    private fun syncQuotaBar() {
        quotaSeekBar.progress = dailyQuotaMin - FocusLimits.DAILY_QUOTA_MINUTES.first
        quotaValText.text = context.getString(R.string.unit_minutes, dailyQuotaMin)
    }

    private fun clampTaperingTarget(value: Int): Int {
        val minAllowed = minOf(maxOf(sessionDurationMin, FocusLimits.DAILY_QUOTA_MINUTES.first), dailyQuotaMin)
        return value.coerceIn(minAllowed, dailyQuotaMin)
    }

    private fun syncTaperingBar() {
        if (!::taperingSeekBar.isInitialized) return
        taperingTargetMin = clampTaperingTarget(taperingTargetMin)
        taperingSeekBar.progress = taperingTargetMin - FocusLimits.DAILY_QUOTA_MINUTES.first
        taperingValText.text = context.getString(R.string.unit_minutes, taperingTargetMin)
    }

    private fun syncAll() {
        pauseSeekBar.progress = mindfulPauseSec - FocusLimits.PAUSE_SECONDS.first
        cooldownSeekBar.progress = cooldownMin - FocusLimits.COOLDOWN_MINUTES.first
        syncSessionBar()
        syncQuotaBar()
        syncTaperingBar()
        pauseValText.text = context.getString(R.string.unit_seconds, mindfulPauseSec)
        cooldownValText.text = FocusLimits.formatDurationMinutes(cooldownMin)
        updatePresetsHighlight()
    }

    private fun buildTaperingDetail(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = if (taperingEnabled) View.VISIBLE else View.GONE
        setPadding(0, 0, 0, context.dp(Space.S))

        val (tBar, tText, tRow) = buildSliderRow(
            context.getString(R.string.group_config_tapering_target),
            taperingTargetMin,
            FocusLimits.DAILY_QUOTA_MINUTES,
            context.getString(R.string.unit_minutes, taperingTargetMin)
        ) { value, valueText ->
            val clamped = clampTaperingTarget(value)
            taperingTargetMin = clamped
            valueText.text = context.getString(R.string.unit_minutes, clamped)
            if (clamped != value) {
                syncTaperingBar()
            }
        }
        taperingSeekBar = tBar
        taperingValText = tText
        addView(tRow)
        addView(
            Theme.bodyText(
                context,
                context.getString(R.string.group_config_tapering_hint),
                TypeScale.CAPTION_SP,
                Palette.TEXT_SECONDARY,
                extraDp = 3
            ).apply {
                setPadding(context.dp(Space.L), context.dp(Space.XS), context.dp(Space.L), context.dp(Space.M))
            }
        )
    }

    private fun buildQuietHoursDetail(): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = if (quietHoursEnabled) View.VISIBLE else View.GONE
        setPadding(context.dp(Space.L), context.dp(Space.XS), context.dp(Space.L), context.dp(Space.L))

        addView(label(R.string.group_config_quiet_start))
        quietStartHost = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(quietStartHost)
        renderQuietStart()

        addView(
            label(R.string.group_config_quiet_end).apply {
                setPadding(0, context.dp(Space.M), 0, context.dp(Space.S))
            }
        )
        quietEndHost = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        addView(quietEndHost)
        renderQuietEnd()

        addView(
            Theme.bodyText(
                context,
                context.getString(R.string.group_config_quiet_hint),
                TypeScale.CAPTION_SP,
                Palette.TEXT_SECONDARY,
                extraDp = 3
            ).apply {
                setPadding(0, context.dp(Space.S), 0, 0)
            }
        )
    }

    private fun renderQuietStart() {
        if (!::quietStartHost.isInitialized) return
        val presets = FocusLimits.QUIET_START_PRESETS
        val selectedIndex = presets.indexOf(quietHoursStartMin)
        val existing = quietStartControl
        if (existing != null) {
            updateSegmentedControlSelection(context, existing, selectedIndex)
            return
        }
        val control = segmentedControl(
            context,
            presets.map { FocusLimits.formatMinuteOfDay(it) },
            selectedIndex
        ) { index ->
            quietHoursStartMin = presets[index]
            renderQuietStart()
        }
        for (index in 0 until control.childCount) control.getChildAt(index).isEnabled = !isLocked
        if (isLocked) control.alpha = 0.5f
        quietStartControl = control
        quietStartHost.addView(control)
    }

    private fun renderQuietEnd() {
        if (!::quietEndHost.isInitialized) return
        val presets = FocusLimits.QUIET_END_PRESETS
        val selectedIndex = presets.indexOf(quietHoursEndMin)
        val existing = quietEndControl
        if (existing != null) {
            updateSegmentedControlSelection(context, existing, selectedIndex)
            return
        }
        val control = segmentedControl(
            context,
            presets.map { FocusLimits.formatMinuteOfDay(it) },
            selectedIndex
        ) { index ->
            quietHoursEndMin = presets[index]
            renderQuietEnd()
        }
        for (index in 0 until control.childCount) control.getChildAt(index).isEnabled = !isLocked
        if (isLocked) control.alpha = 0.5f
        quietEndControl = control
        quietEndHost.addView(control)
    }

    override fun onStop() {
        deleteConfirmDialog?.let { if (it.isShowing) it.dismiss() }
        deleteConfirmDialog = null
        super.onStop()
    }

    private fun updateQuietHoursHighlights() {
        renderQuietStart()
        renderQuietEnd()
    }

    private fun updatePresetsHighlight() {
        renderPresets()
    }

    private fun buildFooter() {
        val footer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val saveButton = button(context, context.getString(R.string.action_save), ButtonStyle.PRIMARY) {
            val finalName = nameInput.text.toString().trim().ifEmpty { group.name }
            val finalTaperingTarget = clampTaperingTarget(taperingTargetMin)
            val finalTaperingStart = if (taperingEnabled) {
                if (taperingStartEpochDay > 0L) taperingStartEpochDay else SystemTimeProvider.currentEpochDay()
            } else {
                0L
            }
            onSave(
                group.copy(
                    name = finalName,
                    iconKey = currentIcon.key,
                    mindfulPauseSeconds = mindfulPauseSec,
                    sessionDurationMinutes = sessionDurationMin,
                    cooldownMinutes = cooldownMin,
                    dailyQuotaMinutes = dailyQuotaMin,
                    progressivePauseEnabled = progressivePause,
                    sharedQuota = sharedQuota,
                    taperingEnabled = taperingEnabled,
                    taperingTargetQuotaMinutes = finalTaperingTarget,
                    taperingStartEpochDay = finalTaperingStart,
                    quietHoursEnabled = quietHoursEnabled,
                    quietHoursStartMinute = quietHoursStartMin,
                    quietHoursEndMinute = quietHoursEndMin
                )
            )
            dismiss()
        }.apply {
            isEnabled = !isLocked
            alpha = if (isLocked) 0.5f else 1f
        }
        footer.addView(saveButton)

        val canDelete = !isNewGroup &&
            group.id != FocusGroup.DEFAULT_GROUP_SOCIAL_ID &&
            group.id != FocusGroup.DEFAULT_GROUP_GAMES_ID &&
            !isLocked &&
            onDelete != null
        if (canDelete) {
            footer.addView(
                button(context, context.getString(R.string.group_config_delete), ButtonStyle.GHOST) {
                    val dialog = IosAlert.confirm(
                        context,
                        context.getString(R.string.group_delete_title),
                        context.getString(R.string.group_delete_body),
                        context.getString(R.string.group_delete_action)
                    ) {
                        onDelete?.invoke(group)
                        dismiss()
                    }
                    dialog.setOnDismissListener {
                        if (deleteConfirmDialog === dialog) deleteConfirmDialog = null
                    }
                    deleteConfirmDialog = dialog
                    dialog.show()
                }.apply {
                    layoutParams = matchWrap().apply { topMargin = context.dp(Space.XS) }
                }
            )
        }
        setFooterView(footer)
    }
}

package com.focusguard.app.ui

import android.content.Context
import android.widget.LinearLayout
import android.widget.ScrollView
import com.focusguard.app.R
import com.focusguard.app.data.SystemTimeProvider
import com.focusguard.app.ui.design.GroupedRow
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.RowAccessory
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.groupedCard
import com.focusguard.app.ui.design.groupedRow
import com.focusguard.app.ui.design.matchWrap
import com.focusguard.app.ui.design.sectionHeader
import com.focusguard.app.ui.presenter.SettingsState

/**
 * "Ajustes" tab: service activation with a testable barrier preview, the anchor
 * habit, reversible data resets and a zero-telemetry statement.
 */
class SettingsScreen(
    context: Context,
    private val onOpenAccessibilitySettings: () -> Unit,
    private val onTestBarrier: () -> Unit,
    private val onChangeAnchorHabit: () -> Unit,
    private val onOpenCommitmentLock: () -> Unit = {},
    private val onResetToday: () -> Unit,
    private val onResetAll: () -> Unit,
    private val onLockedAttempt: () -> Unit
) : ScrollView(context) {

    private val content: LinearLayout
    private val serviceCard: ServiceStatusCard
    private val anchorCard: AnchorHabitCardView
    private val commitmentRow: GroupedRow
    private val resetTodayRow: GroupedRow
    private val resetAllRow: GroupedRow
    private var isLockedNow: Boolean = false

    init {
        setBackgroundColor(Palette.CANVAS)
        isFillViewport = true
        isVerticalScrollBarEnabled = false

        content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(context.dp(Space.L), context.dp(Space.L), context.dp(Space.L), context.dp(Space.HUGE))
        }
        Theme.applyInsets(content, applyTop = true, applyBottom = false)

        content.addView(
            Theme.largeTitle(
                context,
                context.getString(R.string.settings_title)
            ).apply {
                setPadding(0, context.dp(Space.S), 0, context.dp(Space.M))
            }
        )

        content.addView(sectionHeader(context, context.getString(R.string.settings_service_title)))
        serviceCard = ServiceStatusCard(
            context,
            detailed = true,
            onActivate = onOpenAccessibilitySettings,
            onTest = onTestBarrier
        ).apply {
            layoutParams = matchWrap().apply { bottomMargin = context.dp(Space.XL) }
        }
        content.addView(serviceCard)

        content.addView(sectionHeader(context, context.getString(R.string.settings_habit_title)))
        anchorCard = AnchorHabitCardView(context) {
            if (isLockedNow) onLockedAttempt() else onChangeAnchorHabit()
        }.apply {
            layoutParams = matchWrap().apply { bottomMargin = context.dp(Space.S) }
        }
        content.addView(anchorCard)
        content.addView(
            Theme.text(
                context,
                context.getString(R.string.settings_habit_body),
                TypeScale.CAPTION_SP,
                Palette.TEXT_SECONDARY
            ).apply {
                setPadding(context.dp(Space.XS), 0, context.dp(Space.XS), context.dp(Space.XL))
            }
        )

        content.addView(sectionHeader(context, context.getString(R.string.settings_commitment_title)))
        val commitmentCard = groupedCard(context, bottomMarginDp = Space.XL)
        commitmentRow = groupedRow(
            context = context,
            title = context.getString(R.string.settings_commitment_unlocked_title),
            subtitle = context.getString(R.string.settings_commitment_unlocked_body),
            iconRes = R.drawable.ic_lock,
            iconTint = Palette.ACCENT,
            iconBadge = Palette.ACCENT_SUBTLE,
            accessory = RowAccessory.Chevron,
            showDivider = false
        ) {
            if (isLockedNow) onLockedAttempt() else onOpenCommitmentLock()
        }
        commitmentCard.addView(commitmentRow.view)
        content.addView(commitmentCard)

        content.addView(sectionHeader(context, context.getString(R.string.settings_data_title)))
        val dataCard = groupedCard(context, bottomMarginDp = Space.XL)
        resetTodayRow = groupedRow(
            context = context,
            title = context.getString(R.string.settings_reset_today),
            subtitle = context.getString(R.string.settings_reset_today_body),
            iconRes = R.drawable.ic_today,
            iconTint = Palette.ACCENT,
            iconBadge = Palette.ACCENT_SUBTLE,
            accessory = RowAccessory.Chevron,
            showDivider = true
        ) {
            if (isLockedNow) onLockedAttempt() else onResetToday()
        }
        resetAllRow = groupedRow(
            context = context,
            title = context.getString(R.string.settings_reset_all),
            subtitle = context.getString(R.string.settings_reset_all_body),
            iconRes = R.drawable.ic_leaf,
            iconTint = Palette.DANGER,
            iconBadge = Palette.DANGER_SUBTLE,
            accessory = RowAccessory.Chevron,
            titleColor = Palette.DANGER,
            showDivider = false
        ) {
            if (isLockedNow) onLockedAttempt() else onResetAll()
        }
        dataCard.addView(resetTodayRow.view)
        dataCard.addView(resetAllRow.view)
        content.addView(dataCard)

        content.addView(sectionHeader(context, context.getString(R.string.settings_about_title)))
        val aboutCard = groupedCard(context)
        aboutCard.addView(
            LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(context.dp(Space.L), context.dp(Space.L), context.dp(Space.L), context.dp(Space.L))
                addView(
                    Theme.bodyText(
                        context,
                        context.getString(R.string.settings_about_body),
                        TypeScale.BODY_SP,
                        Palette.TEXT_SECONDARY,
                        extraDp = 3
                    )
                )
                addView(
                    Theme.bodyText(
                        context,
                        context.getString(R.string.settings_privacy),
                        TypeScale.CAPTION_SP,
                        Palette.TEXT_SECONDARY,
                        extraDp = 3
                    ).apply {
                        setPadding(0, context.dp(Space.S), 0, 0)
                    }
                )
            },
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        aboutCard.addView(
            groupedRow(
                context = context,
                title = context.getString(R.string.settings_version_label),
                accessory = RowAccessory.Value(appVersionName()),
                showDivider = false
            ).view
        )
        content.addView(aboutCard)

        addView(content)
    }

    fun bind(state: SettingsState) {
        isLockedNow = state.lock.isLocked
        serviceCard.bind(state.serviceActive)
        anchorCard.setAnchorHabit(state.config.selectedAnchorHabit)
        anchorCard.alpha = if (isLockedNow) 0.5f else 1f
        val today = SystemTimeProvider.currentEpochDay()
        val remainingCommitmentDays = (state.config.commitmentLockUntilEpochDay - today).coerceAtLeast(0L)
        if (remainingCommitmentDays > 0L) {
            commitmentRow.titleView.text = context.getString(
                R.string.settings_commitment_locked_title,
                remainingCommitmentDays.toInt()
            )
            commitmentRow.titleView.setTextColor(Palette.SAGE)
            commitmentRow.subtitleView?.text = context.getString(R.string.settings_commitment_locked_body)
        } else {
            commitmentRow.titleView.text = context.getString(R.string.settings_commitment_unlocked_title)
            commitmentRow.titleView.setTextColor(Palette.TEXT_PRIMARY)
            commitmentRow.subtitleView?.text = context.getString(R.string.settings_commitment_unlocked_body)
        }
        commitmentRow.view.alpha = if (isLockedNow && remainingCommitmentDays <= 0L) 0.5f else 1f
        resetTodayRow.view.alpha = if (isLockedNow) 0.5f else 1f
        resetAllRow.view.alpha = if (isLockedNow) 0.5f else 1f
    }

    private fun appVersionName(): String = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.versionName.orEmpty()
    }.getOrDefault("")
}

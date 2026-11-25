package com.focusguard.app.ui

import android.content.Context
import android.os.Bundle
import android.text.InputFilter
import android.widget.EditText
import android.widget.LinearLayout
import com.focusguard.app.R
import com.focusguard.app.domain.FocusConfig
import com.focusguard.app.domain.FocusLimits
import com.focusguard.app.ui.design.ButtonStyle
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.RowAccessory
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.button
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.groupedCard
import com.focusguard.app.ui.design.groupedRow
import com.focusguard.app.ui.design.inputField
import com.focusguard.app.ui.design.matchWrap

/**
 * Anchor habit picker: curated presets plus a sanitized custom habit
 * (max 40 characters), rendered as iOS radio rows with a sticky save action.
 */
class AnchorHabitSheet(
    context: Context,
    private val currentHabit: String,
    private val onHabitConfirmed: (String) -> Unit
) : BottomSheet(context) {

    private var selectedHabit: String = currentHabit
    private var isCustomSelected: Boolean = false
    private lateinit var customEditText: EditText
    private lateinit var rowsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSheetTitle(context.getString(R.string.anchor_title))
        setSheetSubtitle(context.getString(R.string.anchor_subtitle))

        val isPreset = FocusConfig.PRESET_ANCHOR_HABITS.contains(currentHabit)
        isCustomSelected = !isPreset && currentHabit.isNotBlank()

        customEditText = inputField(context, context.getString(R.string.anchor_custom_hint)).apply {
            filters = arrayOf(InputFilter.LengthFilter(FocusLimits.MAX_ANCHOR_HABIT_LENGTH))
            setText(if (isCustomSelected) currentHabit else "")
            isEnabled = isCustomSelected
        }

        rowsContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        renderRows()

        val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        body.addView(rowsContainer)
        body.addView(
            customEditText,
            matchWrap().apply {
                topMargin = context.dp(Space.S)
                bottomMargin = context.dp(Space.M)
            }
        )
        body.addView(
            Theme.text(
                context,
                context.getString(R.string.anchor_current) + ": " + currentHabit,
                TypeScale.CAPTION_SP,
                Palette.TEXT_SECONDARY
            )
        )

        setBodyView(body)
        setFooterView(
            button(context, context.getString(R.string.action_save), ButtonStyle.PRIMARY) {
                val resolved = if (customEditText.isEnabled) {
                    FocusLimits.sanitizeAnchorHabit(customEditText.text.toString())
                } else {
                    FocusLimits.sanitizeAnchorHabit(selectedHabit)
                }
                onHabitConfirmed(resolved)
                dismiss()
            }
        )
    }

    private fun renderRows() {
        rowsContainer.removeAllViews()
        val card = groupedCard(context)
        val presets = FocusConfig.PRESET_ANCHOR_HABITS
        presets.forEach { preset ->
            card.addView(
                groupedRow(
                    context = context,
                    title = preset,
                    accessory = RowAccessory.Radio(!isCustomSelected && preset == selectedHabit),
                    showDivider = true
                ) {
                    selectedHabit = preset
                    isCustomSelected = false
                    customEditText.isEnabled = false
                    renderRows()
                }.view
            )
        }
        card.addView(
            groupedRow(
                context = context,
                title = context.getString(R.string.anchor_custom_label),
                accessory = RowAccessory.Radio(isCustomSelected),
                showDivider = false
            ) {
                isCustomSelected = true
                customEditText.isEnabled = true
                customEditText.requestFocus()
                renderRows()
            }.view
        )
        rowsContainer.addView(card)
    }
}

package com.focusguard.app.ui

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import com.focusguard.app.R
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

/**
 * Ulysses Contract pre-commitment bottom sheet: allows the user to lock all
 * configuration mutations for 3, 7, 14, or 30 days.
 */
class CommitmentLockSheet(
    context: Context,
    private val onConfirmDays: (Int) -> Unit
) : BottomSheet(context) {

    private var selectedDays: Int = FocusLimits.COMMITMENT_LOCK_DAY_OPTIONS.first()
    private lateinit var optionsContainer: LinearLayout
    private lateinit var confirmBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setSheetTitle(context.getString(R.string.commitment_sheet_title))
        setSheetSubtitle(context.getString(R.string.commitment_sheet_subtitle))

        val body = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        optionsContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        body.addView(optionsContainer)
        renderOptions()

        body.addView(
            Theme.bodyText(
                context,
                context.getString(R.string.commitment_warning_body),
                TypeScale.CAPTION_SP,
                Palette.WARN,
                extraDp = 3
            ).apply {
                setPadding(0, context.dp(Space.M), 0, 0)
            }
        )

        setBodyView(body)
        confirmBtn = button(
            context,
            context.getString(R.string.commitment_confirm_action, selectedDays),
            ButtonStyle.PRIMARY
        ) {
            onConfirmDays(selectedDays)
            dismiss()
        }
        setFooterView(confirmBtn)
    }

    private fun renderOptions() {
        optionsContainer.removeAllViews()
        val card = groupedCard(context)
        val options = FocusLimits.COMMITMENT_LOCK_DAY_OPTIONS
        options.forEachIndexed { index, days ->
            card.addView(
                groupedRow(
                    context = context,
                    title = context.getString(R.string.commitment_days_option, days),
                    accessory = RowAccessory.Radio(selectedDays == days),
                    showDivider = index < options.lastIndex
                ) {
                    if (selectedDays != days) {
                        selectedDays = days
                        renderOptions()
                        if (::confirmBtn.isInitialized) {
                            confirmBtn.text = context.getString(
                                R.string.commitment_confirm_action,
                                selectedDays
                            )
                        }
                    }
                }.view
            )
        }
        optionsContainer.addView(card)
    }
}

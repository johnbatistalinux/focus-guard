package com.focusguard.app.ui

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.focusguard.app.R
import com.focusguard.app.ui.design.Palette
import com.focusguard.app.ui.design.Radius
import com.focusguard.app.ui.design.Space
import com.focusguard.app.ui.design.Theme
import com.focusguard.app.ui.design.TypeScale
import com.focusguard.app.ui.design.dp
import com.focusguard.app.ui.design.hapticLight

/**
 * iOS centered alert: 270dp elevated card, hairline-separated action buttons inside the
 * card, destructive action in semantic red and a side-by-side Cancel. Supersedes the
 * stacked-button ConfirmSheet for destructive confirmations and blocking notices.
 */
class IosAlert(
    context: Context,
    private val title: CharSequence?,
    private val message: CharSequence?,
    private val confirmLabel: CharSequence,
    private val destructive: Boolean = false,
    private val cancelLabel: CharSequence? = null,
    private val onConfirm: (() -> Unit)? = null
) : Dialog(context, R.style.Theme_FocusGuard_Alert) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(context.dp(270), WindowManager.LayoutParams.WRAP_CONTENT)
            setGravity(Gravity.CENTER)
            @Suppress("DEPRECATION")
            setDimAmount(0.4f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !Theme.isReducedMotion(context)) {
                runCatching {
                    addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                    attributes = attributes.apply { blurBehindRadius = context.dp(20) }
                }
            }
        }
        setContentView(buildContent())
    }

    private fun buildContent(): LinearLayout {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = context.dp(Radius.ALERT).toFloat()
                setColor(Palette.ELEVATED)
                setStroke(Theme.hairlinePx(), Palette.CARD_BORDER)
            }
            clipToOutline = true
        }

        val body = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                context.dp(Space.XL),
                context.dp(Space.XL),
                context.dp(Space.XL),
                context.dp(Space.XL)
            )
        }
        if (!title.isNullOrBlank()) {
            body.addView(
                Theme.text(
                    context,
                    title,
                    TypeScale.TITLE_M_SP,
                    Palette.TEXT_PRIMARY,
                    Theme.WEIGHT_SEMIBOLD,
                    TypeScale.TITLE_TRACKING,
                    gravity = Gravity.CENTER,
                    maxLines = 3
                ).apply { ellipsize = TextUtils.TruncateAt.END }
            )
        }
        if (!message.isNullOrBlank()) {
            body.addView(
                Theme.bodyText(
                    context,
                    message,
                    TypeScale.LABEL_SP,
                    Palette.TEXT_SECONDARY,
                    maxLines = 8
                ).apply {
                    gravity = Gravity.CENTER
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, context.dp(Space.S), 0, 0)
                }
            )
        }
        card.addView(body)

        card.addView(View(context).apply {
            setBackgroundColor(Palette.HAIRLINE)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                Theme.hairlinePx()
            )
        })

        val cancel = cancelLabel?.takeIf { it.isNotBlank() }
        val actions = LinearLayout(context).apply {
            orientation = if (cancel != null) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        }
        fun actionParams(): LinearLayout.LayoutParams =
            if (cancel != null) {
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            } else {
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
        if (cancel != null) {
            actions.addView(
                alertAction(cancel, Palette.ACCENT, semibold = true) { dismiss() },
                actionParams()
            )
            actions.addView(View(context).apply {
                setBackgroundColor(Palette.HAIRLINE)
                layoutParams = LinearLayout.LayoutParams(
                    Theme.hairlinePx(),
                    LinearLayout.LayoutParams.MATCH_PARENT
                )
            })
        }
        actions.addView(
            alertAction(
                confirmLabel,
                if (destructive) Palette.DANGER else Palette.ACCENT,
                semibold = destructive || cancel == null
            ) {
                onConfirm?.invoke()
                dismiss()
            },
            actionParams()
        )
        card.addView(
            actions,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        return card
    }

    private fun alertAction(
        label: CharSequence,
        color: Int,
        semibold: Boolean,
        onClick: () -> Unit
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TypeScale.TITLE_M_SP)
        typeface = Theme.font(context, if (semibold) Theme.WEIGHT_SEMIBOLD else Theme.WEIGHT_REGULAR)
        includeFontPadding = false
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        minimumHeight = context.dp(44)
        setPadding(context.dp(Space.S), context.dp(Space.M), context.dp(Space.S), context.dp(Space.M))
        isClickable = true
        isFocusable = true
        Theme.attachHighlight(this)
        setOnClickListener { view ->
            view.hapticLight()
            onClick()
        }
    }

    companion object {
        fun confirm(
            context: Context,
            title: CharSequence?,
            message: CharSequence?,
            confirmLabel: CharSequence,
            destructive: Boolean = true,
            onConfirm: () -> Unit
        ): IosAlert = IosAlert(
            context = context,
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            destructive = destructive,
            cancelLabel = context.getString(R.string.action_cancel),
            onConfirm = onConfirm
        )

        fun notice(
            context: Context,
            title: CharSequence?,
            message: CharSequence?,
            confirmLabel: CharSequence = context.getString(R.string.action_ok)
        ): IosAlert = IosAlert(
            context = context,
            title = title,
            message = message,
            confirmLabel = confirmLabel,
            destructive = false,
            cancelLabel = null,
            onConfirm = null
        )
    }
}

package com.focusguard.app.ui.design

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import com.focusguard.app.R

fun Context.dp(value: Int): Int = Theme.dp(this, value)

/** Applies the design-system leading to a TextView (replaces inline setLineSpacing calls). */
fun TextView.applyLineSpacing(extraDp: Int = 4) {
    setLineSpacing(Theme.lineSpacing(context, extraDp), 1f)
}

fun parseColor(hex: String, fallback: Int = Palette.ACCENT): Int =
    runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

fun withAlpha(color: Int, alpha: Int): Int =
    (color and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

fun LinearLayout.LayoutParams.margins(
    left: Int = -1,
    top: Int = -1,
    right: Int = -1,
    bottom: Int = -1
): LinearLayout.LayoutParams = apply {
    if (left >= 0) leftMargin = left
    if (top >= 0) topMargin = top
    if (right >= 0) rightMargin = right
    if (bottom >= 0) bottomMargin = bottom
}

fun matchWrap(bottomMargin: Int = 0): LinearLayout.LayoutParams =
    LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { this.bottomMargin = bottomMargin }

fun cardContainer(
    context: Context,
    padDp: Int = Space.L,
    bottomMarginDp: Int = 0
): LinearLayout = LinearLayout(context).apply {
    orientation = LinearLayout.VERTICAL
    background = Theme.cardBox(context)
    val pad = context.dp(padDp)
    setPadding(pad, pad, pad, pad)
    layoutParams = matchWrap(if (bottomMarginDp > 0) context.dp(bottomMarginDp) else 0)
}

enum class ButtonStyle { PRIMARY, SECONDARY, GHOST, DANGER }

fun button(
    context: Context,
    label: CharSequence,
    style: ButtonStyle = ButtonStyle.PRIMARY,
    onClick: () -> Unit
): Button {
    val fill: Int
    val textColor: Int
    val stroke: Int?
    when (style) {
        ButtonStyle.PRIMARY -> {
            fill = Palette.ACCENT
            textColor = Palette.ACCENT_ON
            stroke = null
        }
        ButtonStyle.SECONDARY -> {
            fill = Palette.ELEVATED
            textColor = Palette.TEXT_PRIMARY
            stroke = Palette.CARD_BORDER
        }
        ButtonStyle.GHOST -> {
            fill = Color.TRANSPARENT
            textColor = Palette.ACCENT
            stroke = null
        }
        ButtonStyle.DANGER -> {
            fill = Palette.DANGER_SUBTLE
            textColor = Palette.DANGER
            stroke = null
        }
    }
    val density = context.resources.displayMetrics.density
    val corner = if (style == ButtonStyle.PRIMARY) Radius.BUTTON else Radius.SMALL
    return Button(context).apply {
        text = label
        isAllCaps = false
        includeFontPadding = false
        minWidth = 0
        minimumWidth = 0
        minHeight = context.dp(if (style == ButtonStyle.PRIMARY) 52 else 48)
        stateListAnimator = null
        gravity = Gravity.CENTER
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (style == ButtonStyle.PRIMARY) 16f else 15f)
        typeface = Theme.font(context, Theme.WEIGHT_MEDIUM)
        background = Theme.ripple(fill, corner, density, strokeColor = stroke, strokeWidthDp = if (stroke != null) 1 else 0)
        val padH = context.dp(20)
        val padV = context.dp(if (style == ButtonStyle.PRIMARY) 14 else 12)
        setPadding(padH, padV, padH, padV)
        layoutParams = matchWrap()
        Theme.attachSpringPress(this)
        setOnClickListener { view ->
            view.hapticLight()
            onClick()
        }
    }
}

fun sectionHeader(
    context: Context,
    title: CharSequence,
    actionText: CharSequence? = null,
    onAction: (() -> Unit)? = null
): LinearLayout = LinearLayout(context).apply {
    orientation = LinearLayout.HORIZONTAL
    gravity = Gravity.CENTER_VERTICAL
    minimumHeight = context.dp(44)
    setPadding(context.dp(Space.XS), 0, context.dp(Space.XS), 0)
    val label = Theme.text(
        context,
        title,
        TypeScale.LABEL_SP,
        Palette.TEXT_SECONDARY,
        Theme.WEIGHT_SEMIBOLD,
        TypeScale.LABEL_TRACKING,
        maxLines = 1
    ).apply {
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    addView(label)
    if (actionText != null && onAction != null) {
        val action = Theme.text(
            context,
            actionText,
            TypeScale.LABEL_SP,
            Palette.ACCENT,
            Theme.WEIGHT_SEMIBOLD,
            TypeScale.LABEL_TRACKING
        ).apply {
            gravity = Gravity.CENTER
            val padH = context.dp(10)
            setPadding(padH, context.dp(8), 0, context.dp(8))
            minimumHeight = context.dp(44)
            setOnClickListener { view ->
                view.hapticLight()
                onAction()
            }
        }
        addView(action)
    }
}

fun statusChip(
    context: Context,
    label: CharSequence,
    textColor: Int,
    fillColor: Int
): TextView = Theme.text(
    context,
    label,
    TypeScale.CAPTION_SP,
    textColor,
    Theme.WEIGHT_MEDIUM
).apply {
    gravity = Gravity.CENTER
    setPadding(context.dp(10), context.dp(4), context.dp(10), context.dp(4))
    minimumHeight = context.dp(26)
    background = Theme.box(fillColor, Radius.PILL)
}

fun monogram(
    context: Context,
    name: CharSequence,
    colorHex: String,
    sizeDp: Int = 40
): TextView {
    val brand = parseColor(colorHex)
    val letter = name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    return Theme.text(
        context,
        letter,
        if (sizeDp >= 40) 16f else 13f,
        brand,
        Theme.WEIGHT_BOLD,
        gravity = Gravity.CENTER
    ).apply {
        val size = context.dp(sizeDp)
        layoutParams = LinearLayout.LayoutParams(size, size)
        background = Theme.box(withAlpha(brand, 0x2E), Radius.SMALL, context.resources.displayMetrics.density)
    }
}

/**
 * Custom programmatic iOS-style capsule switch (50x30dp track in iOS System Green #30D158
 * when active, #2C2C2E when inactive, with a floating 26dp white circular thumb).
 */
fun themedSwitch(context: Context, checked: Boolean): Switch = Switch(context).apply {
    isChecked = checked
    showText = false
    splitTrack = false
    minimumHeight = context.dp(48)
    switchMinWidth = context.dp(50)
    thumbTextPadding = context.dp(12)
    gravity = Gravity.CENTER_VERTICAL

    val thumbSize = context.dp(30)
    val thumbInset = context.dp(2)
    thumbDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setSize(thumbSize, thumbSize)
        setColor(Color.WHITE)
        setStroke(thumbInset, Color.TRANSPARENT)
    }

    val trackHeight = context.dp(30)
    val trackWidth = context.dp(50)
    val trackRadius = context.dp(15).toFloat()
    val checkedTrack = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = trackRadius
        setSize(trackWidth, trackHeight)
        setColor(Palette.SAGE)
    }
    val uncheckedTrack = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = trackRadius
        setSize(trackWidth, trackHeight)
        setColor(Palette.ELEVATED)
        setStroke(1, Palette.CARD_BORDER)
    }
    trackDrawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_checked), checkedTrack)
        addState(intArrayOf(), uncheckedTrack)
    }
}

fun themedCheckBox(context: Context, checked: Boolean): CheckBox = CheckBox(context).apply {
    isChecked = checked
    isClickable = false
    buttonTintList = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
        intArrayOf(Palette.ACCENT, Palette.TEXT_MUTED)
    )
}

fun iosSlider(
    context: Context,
    range: IntRange,
    value: Int,
    onChange: (Int) -> Unit
): SeekBar = SeekBar(context).apply {
    max = range.last - range.first
    progress = (value - range.first).coerceIn(0, max)
    splitTrack = false
    minimumHeight = context.dp(44)
    if (isInEditMode) return@apply

    val trackHeight = context.dp(4).coerceAtLeast(2)
    val trackRadius = trackHeight / 2f
    val backgroundTrack = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = trackRadius
        setColor(Palette.SUNKEN)
    }
    val progressTrack = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = trackRadius
        setColor(Palette.ACCENT)
    }
    val layers = LayerDrawable(
        arrayOf(
            backgroundTrack,
            ClipDrawable(progressTrack, Gravity.START, ClipDrawable.HORIZONTAL)
        )
    ).apply {
        setLayerHeight(0, trackHeight)
        setLayerHeight(1, trackHeight)
        setLayerGravity(0, Gravity.CENTER_VERTICAL)
        setLayerGravity(1, Gravity.CENTER_VERTICAL)
    }
    progressDrawable = layers
    thumb = IosThumbDrawable(context)
    val thumbInset = context.dp(14)
    setPadding(thumbInset, 0, thumbInset, 0)
    splitTrack = false
    setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress + range.first)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
        override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
    })
}

/** UISlider knob: 28dp white circle that grows slightly while pressed. */
private class IosThumbDrawable(context: Context) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private var pressed = false

    private fun px(value: Float): Float = value * density

    override fun draw(canvas: Canvas) {
        val radius = px(if (pressed) 13f else 11f)
        canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), radius, paint)
    }

    override fun onStateChange(state: IntArray): Boolean {
        val nowPressed = state.contains(android.R.attr.state_pressed)
        if (nowPressed != pressed) {
            pressed = nowPressed
            invalidateSelf()
        }
        return true
    }

    override fun isStateful(): Boolean = true

    override fun getIntrinsicWidth(): Int = px(28f).toInt()

    override fun getIntrinsicHeight(): Int = px(28f).toInt()

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Drawable")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Accessory rendered at the trailing edge of a [groupedRow]. */
sealed class RowAccessory {
    object None : RowAccessory()
    object Chevron : RowAccessory()
    data class Check(val checked: Boolean) : RowAccessory()
    data class Radio(val selected: Boolean) : RowAccessory()
    data class Switch(val checked: Boolean, val onChange: (Boolean) -> Unit) : RowAccessory()
    data class Value(val text: CharSequence) : RowAccessory()
}

/**
 * iOS inset-grouped container: one rounded surface with clipped children and
 * hairline-separated [groupedRow]s inside it.
 */
fun groupedCard(context: Context, bottomMarginDp: Int = 0): LinearLayout = LinearLayout(context).apply {
    orientation = LinearLayout.VERTICAL
    background = Theme.cardBox(context)
    clipToOutline = true
    layoutParams = matchWrap(if (bottomMarginDp > 0) context.dp(bottomMarginDp) else 0)
}

/** A grouped row plus the text handles callers need to re-bind dynamic state. */
class GroupedRow internal constructor(
    val view: LinearLayout,
    val titleView: TextView,
    val subtitleView: TextView?
)

/**
 * iOS inset-grouped list row. Returns a vertical wrapper holding the row content and
 * its leading-inset hairline separator; set [showDivider] to false on the last row.
 */
fun groupedRow(
    context: Context,
    title: CharSequence,
    subtitle: CharSequence? = null,
    subtitleColor: Int = Palette.TEXT_SECONDARY,
    iconRes: Int? = null,
    iconTint: Int = Palette.TEXT_SECONDARY,
    iconBadge: Int? = null,
    leadingView: View? = null,
    accessory: RowAccessory = RowAccessory.None,
    titleColor: Int = Palette.TEXT_PRIMARY,
    showDivider: Boolean = true,
    onClick: (() -> Unit)? = null
): GroupedRow {
    val padH = context.dp(Space.L)
    val content = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(44)
        setPadding(padH, context.dp(Space.M), padH, context.dp(Space.M))
        isClickable = onClick != null
        isFocusable = onClick != null
    }

    if (leadingView != null) {
        content.addView(leadingView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { rightMargin = context.dp(Space.M) })
    } else if (iconRes != null) {
        val badge = iconBadge
        if (badge != null) {
            content.addView(FrameLayout(context).apply {
                val size = context.dp(29)
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    rightMargin = context.dp(Space.M)
                }
                background = Theme.box(badge, Radius.SEGMENT, context.resources.displayMetrics.density)
                addView(ImageView(context).apply {
                    setImageResource(iconRes)
                    setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    val inset = context.dp(6)
                    setPadding(inset, inset, inset, inset)
                    contentDescription = null
                    layoutParams = FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                })
            })
        } else {
            content.addView(ImageView(context).apply {
                setImageResource(iconRes)
                setColorFilter(iconTint, PorterDuff.Mode.SRC_IN)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                layoutParams = LinearLayout.LayoutParams(context.dp(24), context.dp(24)).apply {
                    rightMargin = context.dp(Space.M)
                }
                contentDescription = null
            })
        }
    }

    val textColumn = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
    }
    val titleView = Theme.text(
        context,
        title,
        TypeScale.TITLE_M_SP,
        titleColor,
        Theme.WEIGHT_REGULAR,
        TypeScale.TITLE_TRACKING,
        maxLines = 2
    ).apply { ellipsize = TextUtils.TruncateAt.END }
    textColumn.addView(titleView)
    val subtitleView = if (!subtitle.isNullOrBlank()) {
        Theme.text(
            context,
            subtitle,
            TypeScale.LABEL_SP,
            subtitleColor,
            letterSpacing = TypeScale.LABEL_TRACKING,
            maxLines = 3
        ).apply {
            setPadding(0, context.dp(2), 0, 0)
            ellipsize = TextUtils.TruncateAt.END
        }.also { textColumn.addView(it) }
    } else {
        null
    }
    content.addView(textColumn)

    when (accessory) {
        RowAccessory.Chevron -> content.addView(ImageView(context).apply {
            setImageResource(R.drawable.ic_chevron_right)
            setColorFilter(Palette.TEXT_MUTED, PorterDuff.Mode.SRC_IN)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            layoutParams = LinearLayout.LayoutParams(context.dp(18), context.dp(18)).apply {
                leftMargin = context.dp(Space.S)
            }
            contentDescription = null
        })
        is RowAccessory.Check -> content.addView(selectionCircle(context, accessory.checked).apply {
            (layoutParams as LinearLayout.LayoutParams).leftMargin = context.dp(Space.M)
        })
        is RowAccessory.Radio -> content.addView(radioCircle(context, accessory.selected).apply {
            (layoutParams as LinearLayout.LayoutParams).leftMargin = context.dp(Space.M)
        })
        is RowAccessory.Switch -> content.addView(
            themedSwitch(context, accessory.checked).apply {
                setOnCheckedChangeListener { _, isChecked -> accessory.onChange(isChecked) }
            }
        )
        is RowAccessory.Value -> content.addView(
            Theme.text(
                context,
                accessory.text,
                TypeScale.BODY_SP,
                Palette.TEXT_SECONDARY,
                maxLines = 1
            ).apply {
                ellipsize = TextUtils.TruncateAt.END
                setPadding(context.dp(Space.M), 0, 0, 0)
            }
        )
        RowAccessory.None -> Unit
    }

    if (onClick != null) {
        content.setOnClickListener { view ->
            view.hapticLight()
            onClick()
        }
        if (accessory !is RowAccessory.Switch) Theme.attachHighlight(content)
    }

    val wrapper = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = matchWrap()
        addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        if (showDivider) {
            val dividerInsetDp = when {
                iconRes != null -> Space.L + 24 + Space.M
                leadingView != null -> Space.L + 34 + Space.M
                else -> Space.L
            }
            addView(View(context).apply {
                setBackgroundColor(Palette.HAIRLINE)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    Theme.hairlinePx()
                ).apply {
                    leftMargin = context.dp(dividerInsetDp)
                }
            })
        }
    }
    return GroupedRow(wrapper, titleView, subtitleView)
}

/** iOS multi-select indicator: empty ring when off, filled accent circle with a check when on. */
fun selectionCircle(context: Context, selected: Boolean): View {
    val size = context.dp(22)
    return if (selected) {
        ImageView(context).apply {
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = Theme.box(Palette.ACCENT, Radius.PILL)
            setImageResource(R.drawable.ic_check)
            setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val inset = context.dp(3)
            setPadding(inset, inset, inset, inset)
        }
    } else {
        View(context).apply {
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.TRANSPARENT)
                setStroke(Theme.hairlinePx().coerceAtLeast(1), Palette.TEXT_MUTED)
            }
        }
    }
}

/** iOS single-select indicator: muted ring, accent ring plus accent dot when on. */
fun radioCircle(context: Context, selected: Boolean): FrameLayout {
    val size = context.dp(22)
    return FrameLayout(context).apply {
        layoutParams = LinearLayout.LayoutParams(size, size)
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(Theme.hairlinePx().coerceAtLeast(1), if (selected) Palette.ACCENT else Palette.TEXT_MUTED)
        }
        if (selected) {
            addView(View(context).apply {
                val dot = context.dp(10)
                layoutParams = FrameLayout.LayoutParams(dot, dot, Gravity.CENTER)
                background = Theme.box(Palette.ACCENT, Radius.PILL)
            })
        }
    }
}

/**
 * iOS segmented control: sunken capsule track with an elevated selected pill.
 */
fun segmentedControl(
    context: Context,
    options: List<CharSequence>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
): LinearLayout {
    val density = context.resources.displayMetrics.density
    val track = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPadding(context.dp(2), context.dp(2), context.dp(2), context.dp(2))
        background = Theme.box(Palette.SUNKEN, Radius.SEGMENT, density, Palette.CARD_BORDER, 1)
        layoutParams = matchWrap()
        tag = selectedIndex
    }
    options.forEachIndexed { index, option ->
        val selected = index == selectedIndex
        val segment = Theme.text(
            context,
            option,
            TypeScale.LABEL_SP,
            if (selected) Palette.TEXT_PRIMARY else Palette.TEXT_SECONDARY,
            if (selected) Theme.WEIGHT_SEMIBOLD else Theme.WEIGHT_MEDIUM,
            TypeScale.LABEL_TRACKING,
            gravity = Gravity.CENTER,
            maxLines = 1
        ).apply {
            ellipsize = TextUtils.TruncateAt.END
            if (selected) {
                background = Theme.box(
                    Palette.ELEVATED,
                    Radius.SEGMENT,
                    density,
                    Palette.CARD_BORDER,
                    Theme.hairlinePx()
                )
            }
            setPadding(context.dp(8), context.dp(7), context.dp(8), context.dp(7))
            minimumHeight = context.dp(34)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { view ->
                if (index == (track.tag as? Int)) return@setOnClickListener
                view.hapticLight()
                onSelect(index)
            }
        }
        track.addView(segment)
    }
    return track
}

/**
 * Updates the active segment styling of a [segmentedControl] in place without
 * removing or recreating child views.
 */
fun updateSegmentedControlSelection(
    context: Context,
    track: LinearLayout,
    selectedIndex: Int
) {
    if ((track.tag as? Int) == selectedIndex) return
    track.tag = selectedIndex
    val density = context.resources.displayMetrics.density
    for (index in 0 until track.childCount) {
        val segment = track.getChildAt(index) as? TextView ?: continue
        val selected = index == selectedIndex
        segment.setTextColor(if (selected) Palette.TEXT_PRIMARY else Palette.TEXT_SECONDARY)
        segment.typeface = Theme.font(context, if (selected) Theme.WEIGHT_SEMIBOLD else Theme.WEIGHT_MEDIUM)
        segment.background = if (selected) {
            Theme.box(
                Palette.ELEVATED,
                Radius.SEGMENT,
                density,
                Palette.CARD_BORDER,
                Theme.hairlinePx()
            )
        } else {
            null
        }
    }
}

fun inputField(
    context: Context,
    hint: CharSequence,
    singleLine: Boolean = true
): EditText = EditText(context).apply {
    this.hint = hint
    setHintTextColor(Palette.TEXT_MUTED)
    setTextColor(Palette.TEXT_PRIMARY)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, TypeScale.BODY_SP)
    typeface = Theme.font(context)
    background = Theme.cardBox(context, Palette.ELEVATED, Radius.SMALL)
    val padH = context.dp(14)
    val padV = context.dp(12)
    setPadding(padH, padV, padH, padV)
    isSingleLine = singleLine
    inputType = if (singleLine) {
        android.text.InputType.TYPE_CLASS_TEXT
    } else {
        android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
    }
    layoutParams = matchWrap()
}

fun emptyState(
    context: Context,
    iconRes: Int,
    title: CharSequence,
    body: CharSequence,
    actionText: CharSequence? = null,
    onAction: (() -> Unit)? = null
): LinearLayout = LinearLayout(context).apply {
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.CENTER_HORIZONTAL
    val pad = context.dp(Space.XXL)
    setPadding(pad, pad, pad, pad)
    val iconBg = ImageView(context).apply {
        setImageResource(iconRes)
        setColorFilter(Palette.ACCENT, PorterDuff.Mode.SRC_IN)
        scaleType = ImageView.ScaleType.CENTER_INSIDE
        val size = context.dp(56)
        layoutParams = LinearLayout.LayoutParams(size, size).margins(bottom = context.dp(Space.M))
        setPadding(context.dp(14), context.dp(14), context.dp(14), context.dp(14))
        background = Theme.box(Palette.ACCENT_SUBTLE, Radius.PILL)
    }
    addView(iconBg)
    addView(Theme.text(context, title, TypeScale.TITLE_M_SP, Palette.TEXT_PRIMARY, Theme.WEIGHT_MEDIUM, gravity = Gravity.CENTER))
    addView(Theme.text(context, body, TypeScale.BODY_SP, Palette.TEXT_SECONDARY, gravity = Gravity.CENTER).apply {
        applyLineSpacing(4)
        setPadding(0, context.dp(Space.XS), 0, context.dp(Space.L))
    })
    if (actionText != null && onAction != null) {
        addView(button(context, actionText, ButtonStyle.SECONDARY, onAction))
    }
}

/**
 * Rounded quota track with a semantic fill. Updated in place to avoid allocations on refresh.
 */
class QuotaBarView(
    context: Context,
    private val heightDp: Int = 8
) : LinearLayout(context) {

    private val fillView: View = View(context)
    private val emptyView: View = View(context)
    private var lastRatio: Float = -1f
    private var lastColor: Int = 0

    init {
        orientation = HORIZONTAL
        background = Theme.box(Palette.SUNKEN, heightDp / 2)
        fillView.background = Theme.box(Palette.ACCENT, heightDp / 2)
        addView(fillView, LayoutParams(0, LayoutParams.MATCH_PARENT, 0.001f))
        addView(emptyView, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            context.dp(heightDp)
        )
    }

    fun setProgress(ratio: Float, color: Int) {
        val safe = ratio.coerceIn(0f, 1f)
        if (safe == lastRatio && color == lastColor) return
        lastRatio = safe
        lastColor = color
        fillView.visibility = if (safe <= 0.001f) View.GONE else View.VISIBLE
        emptyView.visibility = if (safe >= 0.999f) View.GONE else View.VISIBLE
        fillView.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, safe.coerceAtLeast(0.001f))
        emptyView.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, (1f - safe).coerceAtLeast(0.001f))
        fillView.background = Theme.box(color, heightDp / 2)
    }
}

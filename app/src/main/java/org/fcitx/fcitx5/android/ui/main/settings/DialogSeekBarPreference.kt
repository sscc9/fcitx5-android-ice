/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings

import android.content.Context
import android.content.res.TypedArray
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.DialogPreference
import com.google.android.material.slider.LabelFormatter
import com.google.android.material.slider.Slider
import org.fcitx.fcitx5.android.R
import splitties.dimensions.dp
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalMargin
import splitties.views.dsl.core.lParams
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.verticalLayout
import splitties.views.dsl.core.verticalMargin
import splitties.views.gravityHorizontalCenter
import kotlin.math.roundToInt

/**
 * Custom preference which represents a seek bar which shows the current value in the summary.
 * Upgraded to Material 3 Expressive Slider + tonal value pill.
 */
class DialogSeekBarPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle
) : DialogPreference(context, attrs, defStyleAttr) {

    private var value = 0
    var min: Int
    var max: Int
    var step: Int
    var unit: String

    var default: Int = 0
    var defaultLabel: String? = null

    init {
        context.theme.obtainStyledAttributes(attrs, R.styleable.DialogSeekBarPreference, 0, 0).run {
            try {
                min = getInteger(R.styleable.DialogSeekBarPreference_min, 0)
                max = getInteger(R.styleable.DialogSeekBarPreference_max, 100)
                step = getInteger(R.styleable.DialogSeekBarPreference_step, 1)
                unit = getString(R.styleable.DialogSeekBarPreference_unit) ?: ""
                if (getBoolean(R.styleable.DialogSeekBarPreference_useSimpleSummaryProvider, false)) {
                    summaryProvider = SimpleSummaryProvider
                }
            } finally {
                recycle()
            }
        }
    }

    override fun persistInt(value: Int): Boolean {
        return super.persistInt(value).also {
            if (it) this@DialogSeekBarPreference.value = value
        }
    }

    override fun setDefaultValue(defaultValue: Any?) {
        super.setDefaultValue(defaultValue)
        default = defaultValue as? Int ?: 0
    }

    override fun onGetDefaultValue(a: TypedArray, index: Int): Any {
        return a.getInteger(index, default)
    }

    override fun onSetInitialValue(defaultValue: Any?) {
        value = getPersistedInt(defaultValue as? Int ?: default)
    }

    override fun onClick() {
        showSeekBarDialog()
    }

    private fun showSeekBarDialog() {
        val safeStep = step.coerceAtLeast(1)
        val maxProgress = ((max - min) / safeStep).coerceAtLeast(1)
        val initProgress = progressForValue(value).coerceIn(0, maxProgress)

        val valueBadge = context.textView {
            text = textForValue(value)
            setTextColor(ContextCompat.getColor(context, R.color.ice_accent))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(context.dp(16), context.dp(6), context.dp(16), context.dp(6))
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(context, R.color.ice_accent_soft))
                cornerRadius = context.dp(100f)
            }
        }
        val slider = Slider(context).apply {
            valueFrom = 0f
            valueTo = maxProgress.toFloat()
            stepSize = 1f
            isTickVisible = false
            labelBehavior = LabelFormatter.LABEL_GONE
            this.value = initProgress.toFloat()
            addOnChangeListener { _, v, _ ->
                valueBadge.text = textForValue(valueForProgress(v.roundToInt()))
            }
        }
        val dialogContent = context.verticalLayout {
            gravity = gravityHorizontalCenter
            if (dialogMessage != null) {
                val messageText = textView {
                    text = dialogMessage
                    setTextColor(ContextCompat.getColor(context, R.color.ice_text_secondary))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                }
                add(messageText, lParams {
                    verticalMargin = dp(8)
                    horizontalMargin = dp(24)
                })
            }
            add(valueBadge, lParams {
                topMargin = dp(16)
                bottomMargin = dp(8)
            })
            add(slider, lParams {
                width = matchParent
                horizontalMargin = dp(16)
                bottomMargin = dp(4)
            })
        }
        AlertDialog.Builder(context)
            .setTitle(this@DialogSeekBarPreference.dialogTitle)
            .setView(dialogContent)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                setValue(valueForProgress(slider.value.roundToInt()))
            }
            .setNeutralButton(R.string.default_) { _, _ ->
                setValue(default)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun setValue(value: Int) {
        if (callChangeListener(value)) {
            persistInt(value)
            notifyChanged()
        }
    }

    private fun progressForValue(value: Int) = (value - min) / step.coerceAtLeast(1)

    private fun valueForProgress(progress: Int) = (progress * step.coerceAtLeast(1)) + min

    private fun textForValue(value: Int = this@DialogSeekBarPreference.value): String =
        if (value == default && defaultLabel != null) defaultLabel!! else "$value $unit".trim()

    object SimpleSummaryProvider : SummaryProvider<DialogSeekBarPreference> {
        override fun provideSummary(preference: DialogSeekBarPreference): CharSequence {
            return preference.textForValue()
        }
    }
}

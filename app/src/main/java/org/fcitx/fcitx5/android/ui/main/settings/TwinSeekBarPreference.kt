/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.settings

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.preference.DialogPreference
import com.google.android.material.slider.LabelFormatter
import com.google.android.material.slider.Slider
import org.fcitx.fcitx5.android.R
import splitties.dimensions.dp
import splitties.views.dsl.constraintlayout.below
import splitties.views.dsl.constraintlayout.centerHorizontally
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.startOfParent
import splitties.views.dsl.constraintlayout.topOfParent
import splitties.views.dsl.core.add
import splitties.views.dsl.core.horizontalMargin
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.verticalMargin
import splitties.views.dsl.core.wrapContent
import kotlin.math.roundToInt

class TwinSeekBarPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : DialogPreference(context, attrs) {

    var min: Int = 0
    var max: Int = 100
    var step: Int = 1
    var unit: String = ""

    var label: String = ""
    var secondaryKey: String = ""
    var secondaryLabel: String = ""

    var default: Int = 0
    var secondaryDefault: Int = 0
    var defaultLabel: String? = null

    var value = 0
        private set
    var secondaryValue = 0
        private set

    override fun onSetInitialValue(defaultValue: Any?) {
        preferenceDataStore?.apply {
            value = getInt(key, default)
            secondaryValue = getInt(secondaryKey, secondaryDefault)
        } ?: sharedPreferences?.apply {
            value = getInt(key, default)
            secondaryValue = getInt(secondaryKey, secondaryDefault)
        }
    }

    /**
     * @param defaultValue should be `Pair<Int, Int>`
     */
    override fun setDefaultValue(defaultValue: Any?) {
        super.setDefaultValue(defaultValue)
        val (first, second) = defaultValue as? Pair<*, *> ?: return
        default = first as? Int ?: 0
        secondaryDefault = second as? Int ?: 0
    }

    private fun persistValues(primary: Int, secondary: Int) {
        if (!shouldPersist()) return
        value = primary
        secondaryValue = secondary
        preferenceDataStore?.apply {
            putInt(key, primary)
            putInt(secondaryKey, secondary)
        } ?: sharedPreferences?.edit {
            putInt(key, primary)
            putInt(secondaryKey, secondary)
        }
    }

    override fun onClick() {
        showDialog()
    }

    private fun ConstraintLayout.addSliderRow(
        label: String,
        initialValue: Int,
        defaultValue: Int? = null,
        belowView: View? = null
    ): Slider {
        val safeStep = step.coerceAtLeast(1)
        val maxProgress = ((max - min) / safeStep).coerceAtLeast(1)
        val initProgress = progressForValue(initialValue).coerceIn(0, maxProgress)

        val textLabel = textView {
            id = View.generateViewId()
            text = label
            setTextColor(ContextCompat.getColor(context, R.color.ice_text_primary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        val valueBadge = textView {
            id = View.generateViewId()
            text = textForValue(initialValue, defaultValue)
            setTextColor(ContextCompat.getColor(context, R.color.ice_accent))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setPadding(context.dp(12), context.dp(4), context.dp(12), context.dp(4))
            background = GradientDrawable().apply {
                setColor(ContextCompat.getColor(context, R.color.ice_accent_soft))
                cornerRadius = context.dp(100f)
            }
        }
        val slider = Slider(context).apply {
            id = View.generateViewId()
            valueFrom = 0f
            valueTo = maxProgress.toFloat()
            stepSize = 1f
            isTickVisible = false
            labelBehavior = LabelFormatter.LABEL_GONE
            this.value = initProgress.toFloat()
            addOnChangeListener { _, v, _ ->
                valueBadge.text = textForValue(valueForProgress(v.roundToInt()), defaultValue)
            }
        }
        val topSpace = if (belowView == null) dp(16) else dp(12)
        val sideMargin = dp(24)
        add(textLabel, lParams(wrapContent, wrapContent) {
            if (belowView == null) topOfParent(topSpace)
            else below(belowView, topSpace)
            startOfParent(sideMargin)
        })
        add(valueBadge, lParams(wrapContent, wrapContent) {
            if (belowView == null) topOfParent(topSpace - dp(2))
            else below(belowView, topSpace - dp(2))
            endOfParent(sideMargin)
        })
        add(slider, lParams(matchConstraints, wrapContent) {
            below(valueBadge, dp(2))
            centerHorizontally(dp(14))
        })
        return slider
    }

    private fun showDialog() {
        var messageText: TextView? = null
        val primarySlider: Slider
        val secondarySlider: Slider
        val dialogContent = context.constraintLayout {
            setPadding(0, 0, 0, dp(4))
            if (dialogMessage != null) {
                messageText = textView {
                    id = View.generateViewId()
                    text = dialogMessage
                    setTextColor(ContextCompat.getColor(context, R.color.ice_text_secondary))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                }
                add(messageText, lParams {
                    verticalMargin = dp(8)
                    horizontalMargin = dp(24)
                })
            }
            primarySlider = addSliderRow(label, value, default, messageText)
            secondarySlider = addSliderRow(secondaryLabel, secondaryValue, secondaryDefault, primarySlider)
        }
        AlertDialog.Builder(context)
            .setTitle(this@TwinSeekBarPreference.dialogTitle)
            .setView(dialogContent)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val primary = valueForProgress(primarySlider.value.roundToInt())
                val secondary = valueForProgress(secondarySlider.value.roundToInt())
                setValue(primary, secondary)
            }
            .setNeutralButton(R.string.default_) { _, _ ->
                setValue(default, secondaryDefault)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun setValue(primary: Int, secondary: Int) {
        if (callChangeListener(primary to secondary)) {
            persistValues(primary, secondary)
            notifyChanged()
        }
    }

    private fun progressForValue(value: Int) = (value - min) / step.coerceAtLeast(1)

    private fun valueForProgress(progress: Int) = (progress * step.coerceAtLeast(1)) + min

    private fun textForValue(value: Int, default: Int? = null): String =
        if (value == default && defaultLabel != null) defaultLabel!! else "$value $unit".trim()

    object SimpleSummaryProvider : SummaryProvider<TwinSeekBarPreference> {
        override fun provideSummary(preference: TwinSeekBarPreference): CharSequence {
            return preference.run {
                val primary = textForValue(value, default)
                val secondary = textForValue(secondaryValue, secondaryDefault)
                "$primary / $secondary"
            }
        }
    }

}

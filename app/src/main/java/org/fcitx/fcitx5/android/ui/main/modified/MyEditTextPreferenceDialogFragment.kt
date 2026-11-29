/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main.modified

import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.preference.EditTextPreference
import androidx.preference.EditTextPreferenceDialogFragmentCompat
import org.fcitx.fcitx5.android.R
import splitties.dimensions.dp

class MyEditTextPreferenceDialogFragment : EditTextPreferenceDialogFragmentCompat() {
    override fun onPrepareDialogBuilder(builder: AlertDialog.Builder) {
        val p = preference as EditTextPreference
        builder.setNeutralButton(R.string.default_) { _, _ ->
            p.restore()
        }
        super.onPrepareDialogBuilder(builder)
    }

    override fun onBindDialogView(view: View) {
        super.onBindDialogView(view)
        fixDialogMargin(view)
        val ctx = view.context
        view.findViewById<EditText>(android.R.id.edit)?.apply {
            val radius = ctx.dp(14f)
            val fillColor = ContextCompat.getColor(ctx, R.color.ice_canvas)
            val focusedStroke = ContextCompat.getColor(ctx, R.color.ice_accent)
            val normalStroke = ContextCompat.getColor(ctx, R.color.ice_outline_variant)

            val focusedBg = GradientDrawable().apply {
                setColor(fillColor)
                cornerRadius = radius
                setStroke(ctx.dp(2), focusedStroke)
            }
            val normalBg = GradientDrawable().apply {
                setColor(fillColor)
                cornerRadius = radius
                setStroke(ctx.dp(1), normalStroke)
            }
            background = StateListDrawable().apply {
                addState(intArrayOf(android.R.attr.state_focused), focusedBg)
                addState(intArrayOf(), normalBg)
            }
            setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_primary))
            setHintTextColor(ContextCompat.getColor(ctx, R.color.ice_text_secondary))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            val hPad = ctx.dp(16)
            val vPad = ctx.dp(14)
            setPadding(hPad, vPad, hPad, vPad)
            (layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                topMargin = ctx.dp(8)
                bottomMargin = ctx.dp(4)
            }
            setSelection(text?.length ?: 0)
        }
    }

    companion object {
        fun newInstance(key: String): MyEditTextPreferenceDialogFragment {
            val fragment = MyEditTextPreferenceDialogFragment()
            val b = Bundle(1)
            b.putString(ARG_KEY, key)
            fragment.arguments = b
            return fragment
        }
    }
}

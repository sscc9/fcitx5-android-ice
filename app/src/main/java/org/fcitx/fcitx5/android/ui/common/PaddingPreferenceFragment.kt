/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.CallSuper
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroupAdapter
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import androidx.recyclerview.widget.RecyclerView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.main.IceHeaderPreference
import org.fcitx.fcitx5.android.ui.main.modified.MyPreferenceFragment
import org.fcitx.fcitx5.android.utils.applyNavBarInsetsBottomPadding
import splitties.dimensions.dp

abstract class PaddingPreferenceFragment : MyPreferenceFragment() {

    @CallSuper
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = super.onCreateView(inflater, container, savedInstanceState).apply {
        setDivider(null)
        setDividerHeight(0)
        val hPad = requireContext().dp(16)
        listView.setPadding(hPad, requireContext().dp(4), hPad, requireContext().dp(24))
        listView.applyNavBarInsetsBottomPadding()
    }

    @SuppressLint("RestrictedApi")
    override fun onCreateAdapter(preferenceScreen: PreferenceScreen): RecyclerView.Adapter<*> {
        return ModernPreferenceGroupAdapter(preferenceScreen)
    }

    @SuppressLint("RestrictedApi")
    private class ModernPreferenceGroupAdapter(
        preferenceScreen: PreferenceScreen
    ) : PreferenceGroupAdapter(preferenceScreen) {

        private fun buildCardBackground(
            ctx: Context,
            isFirst: Boolean,
            isLast: Boolean
        ): RippleDrawable {
            val r = ctx.dp(16f)
            val topR = if (isFirst) r else 0f
            val botR = if (isLast) r else 0f
            val radii = floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR)

            val surfaceColor = ContextCompat.getColor(ctx, R.color.ice_card_surface)
            val rippleColor = ContextCompat.getColor(ctx, R.color.ice_card_ripple)
            val dividerColor = ContextCompat.getColor(ctx, R.color.ice_card_divider)

            val cardBg = GradientDrawable().apply {
                setColor(surfaceColor)
                cornerRadii = radii
            }
            val mask = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = radii
            }

            val content = if (!isLast) {
                val divider = GradientDrawable().apply {
                    setColor(dividerColor)
                }
                LayerDrawable(arrayOf(cardBg, divider)).apply {
                    setLayerGravity(1, Gravity.BOTTOM)
                    setLayerHeight(1, 1)
                    val inset = ctx.dp(16)
                    setLayerInset(1, inset, 0, inset, 0)
                }
            } else {
                cardBg
            }

            return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
        }

        override fun onBindViewHolder(holder: PreferenceViewHolder, position: Int) {
            super.onBindViewHolder(holder, position)
            holder.isDividerAllowedAbove = false
            holder.isDividerAllowedBelow = false

            val pref = getItem(position) ?: return
            val view = holder.itemView
            val ctx = view.context

            if (pref is IceHeaderPreference) {
                return
            }

            if (pref is PreferenceCategory) {
                view.background = null
                view.minimumHeight = 0
                view.setPadding(ctx.dp(12), ctx.dp(16), ctx.dp(12), ctx.dp(8))
                (view.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin = 0
                (holder.findViewById(android.R.id.title) as? TextView)?.apply {
                    setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_secondary))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                }
                return
            }

            val prev = if (position > 0) getItem(position - 1) else null
            val next = if (position + 1 < itemCount) getItem(position + 1) else null
            val isFirst = prev == null || prev is PreferenceCategory || prev is IceHeaderPreference
            val isLast = next == null || next is PreferenceCategory || next is IceHeaderPreference

            view.background = buildCardBackground(ctx, isFirst, isLast)
            view.minimumHeight = ctx.dp(56)
            view.setPadding(ctx.dp(16), ctx.dp(12), ctx.dp(16), ctx.dp(12))
            (view.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin =
                if (isLast) ctx.dp(8) else 0

            (holder.findViewById(android.R.id.title) as? TextView)?.apply {
                setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_primary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            }
            (holder.findViewById(android.R.id.summary) as? TextView)?.apply {
                setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            }
            (holder.findViewById(android.R.id.icon) as? ImageView)?.apply {
                if (drawable != null) {
                    imageTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(ctx, R.color.ice_accent)
                    )
                }
            }
        }
    }
}

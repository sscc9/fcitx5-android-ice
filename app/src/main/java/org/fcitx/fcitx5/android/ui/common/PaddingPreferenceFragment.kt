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
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.util.TypedValue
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
        listView.setPadding(hPad, requireContext().dp(2), hPad, requireContext().dp(24))
        listView.applyNavBarInsetsBottomPadding()
    }

    @SuppressLint("RestrictedApi")
    override fun onCreateAdapter(preferenceScreen: PreferenceScreen): RecyclerView.Adapter<*> {
        return ExpressivePreferenceGroupAdapter(preferenceScreen)
    }

    /**
     * Material 3 Expressive segmented card adapter:
     * - No faint 1px hairline dividers.
     * - Each item in a group is a distinct rounded surface separated by a crisp 2.5dp canvas gap:
     *   outer corners 24dp, inner corners 4dp.
     * - Section headers align flush with card left edge in accent medium typography.
     * - Icons sit inside expressive tonal rounded-square badges.
     */
    @SuppressLint("RestrictedApi")
    private class ExpressivePreferenceGroupAdapter(
        preferenceScreen: PreferenceScreen
    ) : PreferenceGroupAdapter(preferenceScreen) {

        private fun buildExpressiveCardBackground(
            ctx: Context,
            isFirst: Boolean,
            isLast: Boolean
        ): RippleDrawable {
            val outer = ctx.dp(24f)
            val inner = ctx.dp(4f)
            val topR = if (isFirst) outer else inner
            val botR = if (isLast) outer else inner
            val radii = floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR)

            val surfaceColor = ContextCompat.getColor(ctx, R.color.ice_card_surface)
            val rippleColor = ContextCompat.getColor(ctx, R.color.ice_card_ripple)

            val cardBg = GradientDrawable().apply {
                setColor(surfaceColor)
                cornerRadii = radii
            }
            val mask = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadii = radii
            }
            return RippleDrawable(ColorStateList.valueOf(rippleColor), cardBg, mask)
        }

        override fun onBindViewHolder(holder: PreferenceViewHolder, position: Int) {
            super.onBindViewHolder(holder, position)
            holder.isDividerAllowedAbove = false
            holder.isDividerAllowedBelow = false

            val pref = getItem(position) ?: return
            val view = holder.itemView
            val ctx = view.context

            if (pref is IceHeaderPreference) {
                view.background = null
                return
            }

            if (pref is PreferenceCategory) {
                view.background = null
                view.minimumHeight = 0
                view.setPadding(ctx.dp(8), ctx.dp(16), ctx.dp(8), ctx.dp(8))
                (view.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                    topMargin = 0
                    bottomMargin = 0
                }
                // Collapse AndroidX PreferenceCategory's empty 56dp icon column so title aligns flush left
                holder.findViewById(androidx.preference.R.id.icon_frame)?.visibility = View.GONE
                (holder.findViewById(android.R.id.title) as? TextView)?.apply {
                    setTextColor(ContextCompat.getColor(ctx, R.color.ice_accent))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setPadding(0, 0, 0, 0)
                    (layoutParams as? ViewGroup.MarginLayoutParams)?.marginStart = 0
                }
                return
            }

            val prev = if (position > 0) getItem(position - 1) else null
            val next = if (position + 1 < itemCount) getItem(position + 1) else null
            val isFirst = prev == null || prev is PreferenceCategory || prev is IceHeaderPreference
            val isLast = next == null || next is PreferenceCategory || next is IceHeaderPreference

            view.background = buildExpressiveCardBackground(ctx, isFirst, isLast)
            view.minimumHeight = ctx.dp(62)
            view.setPadding(ctx.dp(16), ctx.dp(12), ctx.dp(16), ctx.dp(12))
            (view.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
                topMargin = 0
                // Crisp 2.5dp gap between items in same group; 10dp spacing after last item
                bottomMargin = if (isLast) ctx.dp(10) else ctx.dp(3)
            }

            (holder.findViewById(android.R.id.title) as? TextView)?.apply {
                setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_primary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            }
            (holder.findViewById(android.R.id.summary) as? TextView)?.apply {
                setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_secondary))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            }

            val iconView = holder.findViewById(android.R.id.icon) as? ImageView
            val iconFrame = holder.findViewById(androidx.preference.R.id.icon_frame)
            if (iconView?.drawable != null) {
                iconFrame?.apply {
                    visibility = View.VISIBLE
                    minimumWidth = 0
                    setPadding(0, 0, ctx.dp(14), 0)
                }
                iconView.apply {
                    val badgeSize = ctx.dp(38)
                    val innerPad = ctx.dp(8)
                    layoutParams = layoutParams.apply {
                        width = badgeSize
                        height = badgeSize
                    }
                    setPadding(innerPad, innerPad, innerPad, innerPad)
                    background = GradientDrawable().apply {
                        setColor(ContextCompat.getColor(ctx, R.color.ice_accent_soft))
                        cornerRadius = ctx.dp(13f)
                    }
                    imageTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(ctx, R.color.ice_accent)
                    )
                }
            } else {
                iconFrame?.visibility = View.GONE
            }
        }
    }
}

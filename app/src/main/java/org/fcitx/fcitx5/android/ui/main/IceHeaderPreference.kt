/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.main

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.theme.ThemeManager
import org.fcitx.fcitx5.android.input.keyboard.ShuangpinKeyboardLayout
import splitties.dimensions.dp

class IceHeaderPreference(context: Context) : Preference(context) {

    init {
        layoutResource = R.layout.preference_ice_header
        isIconSpaceReserved = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val ctx = context
        val surfaceColor = ContextCompat.getColor(ctx, R.color.ice_card_surface)
        val rippleColor = ContextCompat.getColor(ctx, R.color.ice_card_ripple)
        val accentColor = ContextCompat.getColor(ctx, R.color.ice_accent)
        val accentSoftColor = ContextCompat.getColor(ctx, R.color.ice_accent_soft)

        val card = holder.findViewById(R.id.ice_header_card) as? LinearLayout
        val cardShape = GradientDrawable().apply {
            setColor(surfaceColor)
            cornerRadius = ctx.dp(24f)
        }
        val mask = GradientDrawable().apply {
            setColor(0xFFFFFFFF.toInt())
            cornerRadius = ctx.dp(24f)
        }
        card?.background = RippleDrawable(ColorStateList.valueOf(rippleColor), cardShape, mask)

        val iconBg = holder.findViewById(R.id.ice_header_icon_bg) as? FrameLayout
        iconBg?.background = GradientDrawable().apply {
            setColor(accentSoftColor)
            cornerRadius = ctx.dp(16f)
        }
        val icon = holder.findViewById(R.id.ice_header_icon) as? ImageView
        icon?.imageTintList = ColorStateList.valueOf(accentColor)

        val pillBg = {
            GradientDrawable().apply {
                setColor(accentSoftColor)
                cornerRadius = ctx.dp(100f)
            }
        }
        val layoutPill = holder.findViewById(R.id.ice_pill_layout) as? TextView
        val is18Key = AppPrefs.getInstance().keyboard.shuangpinKeyboardLayout.getValue() ==
            ShuangpinKeyboardLayout.EighteenKey
        layoutPill?.text = ctx.getString(
            if (is18Key) R.string.ice_pill_18key else R.string.ice_pill_26key
        )
        layoutPill?.background = pillBg()

        val themePill = holder.findViewById(R.id.ice_pill_theme) as? TextView
        val followSystem = ThemeManager.prefs.followSystemDayNightTheme.getValue()
        themePill?.text = ctx.getString(
            if (followSystem) R.string.ice_pill_daynight_auto else R.string.ice_pill_daynight_manual
        )
        themePill?.background = pillBg()
    }
}

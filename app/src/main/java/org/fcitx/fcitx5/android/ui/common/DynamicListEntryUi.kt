/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.common

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox
import org.fcitx.fcitx5.android.R
import splitties.dimensions.dp
import splitties.resources.drawable
import splitties.resources.styledDrawable
import splitties.views.dsl.constraintlayout.after
import splitties.views.dsl.constraintlayout.before
import splitties.views.dsl.constraintlayout.centerVertically
import splitties.views.dsl.constraintlayout.constraintLayout
import splitties.views.dsl.constraintlayout.endOfParent
import splitties.views.dsl.constraintlayout.lParams
import splitties.views.dsl.constraintlayout.matchConstraints
import splitties.views.dsl.constraintlayout.startOfParent
import splitties.views.dsl.core.Ui
import splitties.views.dsl.core.add
import splitties.views.dsl.core.imageButton
import splitties.views.dsl.core.imageView
import splitties.views.dsl.core.matchParent
import splitties.views.dsl.core.textView
import splitties.views.dsl.core.view
import splitties.views.dsl.core.wrapContent
import splitties.views.imageDrawable
import splitties.views.setPaddingDp

class DynamicListEntryUi(override val ctx: Context) : Ui {

    val handleImage = imageView {
        imageDrawable = drawable(R.drawable.ic_baseline_drag_handle_24)!!.apply {
            setTint(ContextCompat.getColor(ctx, R.color.ice_accent))
        }
        setPaddingDp(2, 0, 2, 0)
    }

    val multiselectCheckBox = view(::MaterialCheckBox)

    val checkBox = view(::MaterialCheckBox)

    val nameText = textView {
        setPaddingDp(0, 14, 0, 14)
        setTextColor(ContextCompat.getColor(ctx, R.color.ice_text_primary))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    val editButton = imageButton {
        background = styledDrawable(android.R.attr.selectableItemBackgroundBorderless)
        imageDrawable = drawable(R.drawable.ic_baseline_edit_24)!!.apply {
            setTint(ContextCompat.getColor(ctx, R.color.ice_icon_tint))
        }
    }

    val settingsButton = imageButton {
        background = styledDrawable(android.R.attr.selectableItemBackgroundBorderless)
        imageDrawable = drawable(R.drawable.ic_baseline_settings_24)!!.apply {
            setTint(ContextCompat.getColor(ctx, R.color.ice_icon_tint))
        }
    }

    override val root: View = constraintLayout {
        layoutParams = RecyclerView.LayoutParams(matchParent, wrapContent)
        minHeight = dp(62)

        val hGap = dp(12)

        add(handleImage, lParams {
            width = dp(28)
            height = matchConstraints
            centerVertically()
            startOfParent(dp(16))
        })

        add(multiselectCheckBox, lParams {
            width = wrapContent
            height = wrapContent
            centerVertically()
            after(handleImage, hGap)
        })

        add(checkBox, lParams {
            width = wrapContent
            height = wrapContent
            centerVertically()
            after(multiselectCheckBox, hGap)
        })

        add(nameText, lParams {
            width = matchConstraints
            height = wrapContent
            centerVertically()
            after(checkBox, dp(14))
            before(editButton, dp(4))
        })

        add(editButton, lParams {
            width = dp(44)
            height = dp(44)
            centerVertically()
            before(settingsButton, dp(2))
        })

        add(settingsButton, lParams {
            width = dp(44)
            height = dp(44)
            centerVertically()
            endOfParent(dp(8))
        })
    }
}

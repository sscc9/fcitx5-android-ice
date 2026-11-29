/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.utils

import android.app.AlertDialog as FrameworkAlertDialog
import android.widget.Button
import androidx.appcompat.app.AlertDialog

val AlertDialog.positiveButton: Button
    get() = getButton(AlertDialog.BUTTON_POSITIVE)

val AlertDialog.negativeButton: Button
    get() = getButton(AlertDialog.BUTTON_NEGATIVE)

val AlertDialog.neutralButton: Button
    get() = getButton(AlertDialog.BUTTON_NEUTRAL)

fun AlertDialog.onPositiveButtonClick(l: AlertDialog.() -> Boolean?): AlertDialog {
    positiveButton.setOnClickListener {
        if (l.invoke(this) == true) dismiss()
    }
    return this
}

fun AlertDialog.onNegativeButtonClick(l: AlertDialog.() -> Boolean): AlertDialog {
    negativeButton.setOnClickListener {
        if (l.invoke(this)) dismiss()
    }
    return this
}

fun AlertDialog.onNeutralButtonClick(l: AlertDialog.() -> Boolean): AlertDialog {
    neutralButton.setOnClickListener {
        if (l.invoke(this)) dismiss()
    }
    return this
}

val FrameworkAlertDialog.positiveButton: Button
    get() = getButton(FrameworkAlertDialog.BUTTON_POSITIVE)

fun FrameworkAlertDialog.onPositiveButtonClick(l: FrameworkAlertDialog.() -> Boolean?): FrameworkAlertDialog {
    positiveButton.setOnClickListener {
        if (l.invoke(this) == true) dismiss()
    }
    return this
}

/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceEnum

enum class ShuangpinKeyboardLayout(override val stringRes: Int) : ManagedPreferenceEnum {
    Qwerty26(R.string.shuangpin_keyboard_layout_26),
    EighteenKey(R.string.shuangpin_keyboard_layout_18);
}

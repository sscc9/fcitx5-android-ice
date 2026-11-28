/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.data.prefs.ManagedPreferenceEnum

enum class BottomRowLayout(override val stringRes: Int) : ManagedPreferenceEnum {
    ModernCn(R.string.bottom_row_layout_modern_cn),
    Classic(R.string.bottom_row_layout_classic);
}

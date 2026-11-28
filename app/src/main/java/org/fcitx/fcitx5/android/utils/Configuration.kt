/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.utils

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources

fun Configuration.isDarkMode(): Boolean =
    uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/**
 * Resolves the live system dark mode state across Android 17 / OEM ROMs (such as OriginOS 7),
 * where [android.app.Application.onConfigurationChanged] may be deferred or stale for IME processes.
 */
fun resolveSystemDarkMode(context: Context, config: Configuration? = null): Boolean {
    val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    val nightMode = uiModeManager?.nightMode
    val sysMask = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    if (nightMode == UiModeManager.MODE_NIGHT_YES || sysMask == Configuration.UI_MODE_NIGHT_YES) {
        return true
    }
    if (sysMask == Configuration.UI_MODE_NIGHT_NO) {
        return false
    }
    if (nightMode == UiModeManager.MODE_NIGHT_NO) {
        return false
    }
    return (config ?: context.resources.configuration).isDarkMode()
}

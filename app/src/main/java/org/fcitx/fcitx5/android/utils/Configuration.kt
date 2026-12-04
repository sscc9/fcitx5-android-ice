/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2024-2026 Fcitx5 for Android Contributors
 */

package org.fcitx.fcitx5.android.utils

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import org.fcitx.fcitx5.android.data.theme.ThemeManager

private val lastNightModeRecreateAt = HashMap<Class<*>, Long>()

fun Configuration.isDarkMode(): Boolean =
    uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

/**
 * Resolves the live system dark mode state across Android 17 / OEM ROMs (such as OriginOS 7),
 * where [android.app.Application.onConfigurationChanged] and [android.content.res.Resources.getSystem]
 * may stay cached at a stale `UI_MODE_NIGHT_YES` inside resident IME processes after manually
 * turning off system dark mode.
 *
 * Always obtains [UiModeManager] from [appContext] rather than an Activity's unattached `newBase`
 * (whose `outerContext` points to the Activity before `super.attachBaseContext` sets `mBase`).
 *
 * @param newConfig Pass ONLY a fresh [Configuration] received directly from `onConfigurationChanged`
 *                  or `attachBaseContext(newBase)`. Leave `null` when polling on demand.
 */
fun resolveSystemDarkMode(context: Context, newConfig: Configuration? = null): Boolean {
    val serviceCtx = runCatching { appContext }.getOrNull()
        ?: runCatching { context.applicationContext }.getOrNull()
        ?: context
    val uiModeManager = runCatching {
        serviceCtx.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
    }.getOrNull()
    when (uiModeManager?.nightMode) {
        UiModeManager.MODE_NIGHT_NO -> return false
        UiModeManager.MODE_NIGHT_YES -> return true
    }
    // Scheduled / sunset-to-sunrise mode (MODE_NIGHT_AUTO / MODE_NIGHT_CUSTOM) or unavailable:
    // manual Control Center override updates Configuration.uiMode without changing nightMode.
    if (newConfig != null) {
        when (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) {
            Configuration.UI_MODE_NIGHT_YES -> return true
            Configuration.UI_MODE_NIGHT_NO -> return false
        }
    }
    val liveCtx = when (context) {
        is InputMethodService -> context.window?.window?.context ?: serviceCtx
        else -> serviceCtx
    }
    return liveCtx.resources.configuration.isDarkMode()
}

/**
 * Keeps AppCompat Activity UIs (MainActivity, dialogs, etc.) in sync with the live system
 * DayNight state even when running inside the long-lived IME process where `applicationContext`
 * configuration may lag behind manual Control Center dark-mode toggles.
 *
 * Call from `attachBaseContext(newBase)` BEFORE `super.attachBaseContext(newBase)` so AppCompat
 * creates the Activity's resources with the right night mode on the very first frame.
 */
fun syncAppNightMode(context: Context, newConfig: Configuration? = null): Boolean {
    val isDark = resolveSystemDarkMode(context, newConfig)
    val targetMode = if (isDark) {
        AppCompatDelegate.MODE_NIGHT_YES
    } else {
        AppCompatDelegate.MODE_NIGHT_NO
    }
    if (AppCompatDelegate.getDefaultNightMode() != targetMode) {
        AppCompatDelegate.setDefaultNightMode(targetMode)
    }
    return isDark
}

/**
 * Safe helper for `AppCompatActivity.attachBaseContext(newBase)`: syncs [AppCompatDelegate]
 * using [appContext] (never touching unattached `newBase` system services) before AppCompat
 * creates the Activity's themed resources.
 */
fun prepareActivityNightMode(newBase: Context) {
    runCatching {
        val ctx = runCatching { appContext }.getOrNull() ?: newBase
        syncAppNightMode(ctx, newBase.resources.configuration)
    }
}

/**
 * Ensures an already-attached [AppCompatActivity] matches the live system dark mode,
 * recreating it at most once per cooldown window if a background `singleTask` instance
 * stayed on the previous mode.
 */
fun AppCompatActivity.syncActivityNightMode() {
    val prevMode = AppCompatDelegate.getDefaultNightMode()
    val expectedDark = ThemeManager.syncSystemDarkMode(this)
    if (isFinishing || isDestroyed) return
    val modeChanged = AppCompatDelegate.getDefaultNightMode() != prevMode
    if (!modeChanged && resources.configuration.isDarkMode() != expectedDark) {
        val now = SystemClock.elapsedRealtime()
        val last = lastNightModeRecreateAt[javaClass] ?: 0L
        if (now - last > 1500L) {
            lastNightModeRecreateAt[javaClass] = now
            if (!delegate.applyDayNight()) {
                recreate()
            }
        }
    }
}

/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import org.fcitx.fcitx5.android.FcitxApplication
import org.fcitx.fcitx5.android.core.FcitxAPI
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import timber.log.Timber
import java.io.File

/**
 * Supports the community-standard 18-key (7-6-5) Shuangpin layout:
 *   Row 1 (7): Q  | WE | RT | Y | U | IO | P
 *   Row 2 (6): A  | SD | FG | H | JK | L
 *   Row 3 (5): Z  | XC | V  | BN | M
 *
 * Uses libime's native multimap Custom Shuangpin profile (`config/pinyin/sp.dat`) so each merged
 * key maps to both letters' initials & finals and libime's Viterbi language model disambiguates
 * whole sentences automatically without swiping.
 */
object Shuangpin18KeyHelper {

    private val charTo18Key: Map<Char, Char> = mapOf(
        'q' to 'q',
        'w' to 'w', 'e' to 'w',
        'r' to 'r', 't' to 'r',
        'y' to 'y',
        'u' to 'u',
        'i' to 'i', 'o' to 'i',
        'p' to 'p',
        'a' to 'a',
        's' to 's', 'd' to 's',
        'f' to 'f', 'g' to 'f',
        'h' to 'h',
        'j' to 'j', 'k' to 'j',
        'l' to 'l', ';' to 'l',
        'z' to 'z',
        'x' to 'x', 'c' to 'x',
        'v' to 'v',
        'b' to 'b', 'n' to 'b',
        'm' to 'm',
    )

    // Single-letter consonants absorbed into their paired 18-key representative
    private val absorbedInitials: List<Pair<String, Char>> = listOf(
        "t" to 'r',
        "d" to 's',
        "g" to 'f',
        "k" to 'j',
        "c" to 'x',
        "n" to 'b',
    )

    private data class SchemeDef(
        val zeroS: String,
        val initials: Map<String, Char>,
        val finals: Map<String, Char>,
    )

    private val builtInSchemes: Map<String, SchemeDef> = mapOf(
        "Xiaohe" to SchemeDef(
            zeroS = "*",
            initials = mapOf("ch" to 'i', "sh" to 'u', "zh" to 'v'),
            finals = mapOf(
                "ai" to 'd', "an" to 'j', "ang" to 'h', "ao" to 'c', "ei" to 'w',
                "en" to 'f', "eng" to 'g', "ia" to 'x', "ian" to 'm', "iang" to 'l',
                "iao" to 'n', "ie" to 'p', "in" to 'b', "ing" to 'k', "iong" to 's',
                "iu" to 'q', "ong" to 's', "ou" to 'z', "ua" to 'x', "uai" to 'k',
                "uan" to 'r', "uang" to 'l', "ue" to 't', "ui" to 'v', "un" to 'y',
                "uo" to 'o', "ve" to 't', "v" to 'v',
            ),
        ),
        "Ziranma" to SchemeDef(
            zeroS = "o*",
            initials = mapOf("ch" to 'i', "sh" to 'u', "zh" to 'v'),
            finals = mapOf(
                "ai" to 'l', "an" to 'j', "ang" to 'h', "ao" to 'k', "ei" to 'z',
                "en" to 'f', "eng" to 'g', "er" to 'r', "ia" to 'w', "ian" to 'm',
                "iang" to 'd', "iao" to 'c', "ie" to 'x', "in" to 'n', "ing" to 'y',
                "iong" to 's', "iu" to 'q', "ong" to 's', "ou" to 'b', "ua" to 'w',
                "uai" to 'y', "uan" to 'r', "uang" to 'd', "ue" to 't', "ui" to 'v',
                "un" to 'p', "uo" to 'o', "ve" to 't', "v" to 'v',
            ),
        ),
        "MS" to SchemeDef(
            zeroS = "o",
            initials = mapOf("ch" to 'i', "sh" to 'u', "zh" to 'v'),
            finals = mapOf(
                "ai" to 'l', "an" to 'j', "ang" to 'h', "ao" to 'k', "ei" to 'z',
                "en" to 'f', "eng" to 'g', "er" to 'r', "ia" to 'w', "ian" to 'm',
                "iang" to 'd', "iao" to 'c', "ie" to 'x', "in" to 'n', "ing" to ';',
                "iong" to 's', "iu" to 'q', "ong" to 's', "ou" to 'b', "ua" to 'w',
                "uai" to 'y', "uan" to 'r', "uang" to 'd', "ue" to 't', "ui" to 'v',
                "un" to 'p', "uo" to 'o', "ve" to 'v', "v" to 'y',
            ),
        ),
        "Ziguang" to SchemeDef(
            zeroS = "o",
            initials = mapOf("ch" to 'a', "sh" to 'i', "zh" to 'u'),
            finals = mapOf(
                "ai" to 'p', "an" to 'r', "ang" to 's', "ao" to 'q', "ei" to 'k',
                "en" to 'w', "eng" to 't', "er" to 'j', "ia" to 'x', "ian" to 'f',
                "iang" to 'g', "iao" to 'b', "ie" to 'd', "in" to 'y', "ing" to ';',
                "iong" to 'h', "iu" to 'j', "ong" to 'h', "ou" to 'z', "ua" to 'x',
                "uai" to 'y', "uan" to 'l', "uang" to 'g', "ue" to 'n', "ui" to 'n',
                "un" to 'm', "uo" to 'o', "ve" to 'n', "v" to 'v',
            ),
        ),
        "ABC" to SchemeDef(
            zeroS = "o",
            initials = mapOf("ch" to 'e', "sh" to 'v', "zh" to 'a'),
            finals = mapOf(
                "ai" to 'l', "an" to 'j', "ang" to 'h', "ao" to 'k', "ei" to 'q',
                "en" to 'f', "eng" to 'g', "er" to 'r', "ia" to 'd', "ian" to 'w',
                "iang" to 't', "iao" to 'z', "ie" to 'x', "in" to 'c', "ing" to 'y',
                "iong" to 's', "iu" to 'r', "ong" to 's', "ou" to 'b', "ua" to 'd',
                "uai" to 'c', "uan" to 'p', "uang" to 't', "ue" to 'm', "ui" to 'm',
                "un" to 'n', "uo" to 'o', "ve" to 'm', "v" to 'v',
            ),
        ),
        "Zhongwenzhixing" to SchemeDef(
            zeroS = "o",
            initials = mapOf("ch" to 'u', "sh" to 'i', "zh" to 'v'),
            finals = mapOf(
                "ai" to 's', "an" to 'f', "ang" to 'g', "ao" to 'd', "ei" to 'w',
                "en" to 'r', "eng" to 't', "er" to 'q', "ia" to 'b', "ian" to 'j',
                "iang" to 'h', "iao" to 'k', "ie" to 'm', "in" to 'l', "ing" to 'q',
                "iong" to 'y', "iu" to 'n', "ong" to 'y', "ou" to 'p', "ua" to 'b',
                "uai" to 'x', "uan" to 'c', "uang" to 'h', "ue" to 'x', "ui" to 'v',
                "un" to 'z', "uo" to 'o', "ve" to 'x', "v" to 'v',
            ),
        ),
        "PinyinJiajia" to SchemeDef(
            zeroS = "o*",
            initials = mapOf("ch" to 'u', "sh" to 'i', "zh" to 'v'),
            finals = mapOf(
                "ai" to 's', "an" to 'f', "ang" to 'g', "ao" to 'd', "ei" to 'w',
                "en" to 'r', "eng" to 't', "er" to 'q', "ia" to 'b', "ian" to 'j',
                "iang" to 'h', "iao" to 'k', "ie" to 'm', "in" to 'l', "ing" to 'q',
                "iong" to 'y', "iu" to 'n', "ong" to 'y', "ou" to 'p', "ua" to 'b',
                "uai" to 'x', "uan" to 'c', "uang" to 'h', "ue" to 'x', "ui" to 'v',
                "un" to 'z', "uo" to 'o', "ve" to 'x', "v" to 'v',
            ),
        ),
        "GB" to SchemeDef(
            zeroS = "a",
            initials = mapOf("ch" to 'i', "sh" to 'u', "zh" to 'v'),
            finals = mapOf(
                "ai" to 'k', "an" to 'f', "ang" to 'g', "ao" to 'c', "ei" to 'b',
                "en" to 'r', "eng" to 'h', "er" to 'l', "ia" to 'q', "ian" to 'd',
                "iang" to 'n', "iao" to 'm', "ie" to 't', "in" to 'l', "ing" to 'j',
                "iong" to 's', "iu" to 'y', "ong" to 's', "ou" to 'p', "ua" to 'q',
                "uai" to 'y', "uan" to 'w', "uang" to 'n', "ue" to 'x', "ui" to 'v',
                "un" to 'z', "uo" to 'o', "ve" to 'x', "v" to 'v',
            ),
        ),
    )

    private fun mapKey(c: Char): Char = charTo18Key[c.lowercaseChar()] ?: c.lowercaseChar()

    fun isChineseInputMethod(ime: InputMethodEntry): Boolean =
        ime.languageCode.startsWith("zh", ignoreCase = true) ||
            ime.uniqueName.contains("pinyin", ignoreCase = true) ||
            ime.uniqueName.contains("shuangpin", ignoreCase = true) ||
            ime.uniqueName.contains("wubi", ignoreCase = true) ||
            ime.uniqueName.contains("rime", ignoreCase = true)

    fun isShuangpinInputMethod(ime: InputMethodEntry): Boolean =
        ime.uniqueName.equals("shuangpin", ignoreCase = true)

    fun activeProfileDisplayName(): String {
        return when (AppPrefs.getInstance().internal.savedShuangpinProfile.getValue()) {
            "Xiaohe" -> "小鹤"
            "Ziranma" -> "自然码"
            "MS" -> "微软"
            "Ziguang" -> "紫光"
            "ABC" -> "智能ABC"
            "Zhongwenzhixing" -> "中文之星"
            "PinyinJiajia" -> "拼音加加"
            "GB" -> "国标"
            else -> "小鹤"
        }
    }

    fun generateSpDat(profileName: String): String {
        val scheme = builtInSchemes[profileName] ?: builtInSchemes.getValue("Xiaohe")
        val sb = StringBuilder()
        sb.appendLine("# Auto-generated 18-key Shuangpin profile for fcitx5-android-ice ($profileName)")
        sb.appendLine("方案名称=18键$profileName")

        // Map zero-initial prefix characters (preserve '*' as-is)
        val mappedZeroS = buildString {
            for (ch in scheme.zeroS) {
                append(if (ch == '*') '*' else mapKey(ch))
            }
        }
        sb.appendLine("=$mappedZeroS")

        // 1. Absorbed single-char initials mapped to their 18-key partner
        for ((initial, repKey) in absorbedInitials) {
            sb.appendLine("$initial=$repKey")
        }

        // 2. Digraph initials (zh/ch/sh) mapped through 18-key table
        for ((initial, origKey) in scheme.initials) {
            sb.appendLine("$initial=${mapKey(origKey)}")
        }

        // 3. Single-char finals (a, e, i, o, u, v) explicitly mapped so libime resolves e->w, o->i
        val singleFinals = listOf("a" to 'a', "e" to 'e', "i" to 'i', "o" to 'o', "u" to 'u', "v" to 'v')
        for ((finalStr, origKey) in singleFinals) {
            val mapped = if (finalStr == "v" && scheme.finals.containsKey("v")) {
                mapKey(scheme.finals.getValue("v"))
            } else {
                mapKey(origKey)
            }
            sb.appendLine("$finalStr=$mapped")
        }

        // 4. Compound finals mapped through 18-key table
        for ((finalStr, origKey) in scheme.finals) {
            if (finalStr == "v") continue
            sb.appendLine("$finalStr=${mapKey(origKey)}")
        }

        // 5. Explicit 2-key zero-initial syllables for *-style schemes (Xiaohe, Ziranma, PinyinJiajia)
        if ('*' in scheme.zeroS) {
            val zeroFinalSyllables = listOf(
                "a", "o", "e", "ai", "an", "ang", "ao", "ei", "en", "eng", "er", "ou"
            )
            for (syl in zeroFinalSyllables) {
                val twoKey = when (syl.length) {
                    1 -> "${mapKey(syl[0])}${mapKey(syl[0])}"
                    2 -> "${mapKey(syl[0])}${mapKey(syl[1])}"
                    else -> {
                        val finalKey = scheme.finals[syl]?.let(::mapKey) ?: mapKey(syl.last())
                        "${mapKey(syl[0])}$finalKey"
                    }
                }
                sb.appendLine("$syl=$twoKey")
            }
        }

        return sb.toString()
    }

    private fun spDatFile(): File {
        val ctx = FcitxApplication.getInstance().directBootAwareContext
        val baseDir = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        return File(baseDir, "config/pinyin/sp.dat")
    }

    suspend fun applyOfflineSmartDefaults(fcitx: FcitxAPI) {
        val internal = AppPrefs.getInstance().internal
        if (!internal.offlineSmartDefaultsApplied.getValue()) {
            try {
                val raw = fcitx.getImConfig("shuangpin")
                val cfg = raw.findByName("cfg")
                if (cfg != null) {
                    var changed = false
                    val nbestNode = cfg.findByName("Number of sentence")
                    if (nbestNode != null && nbestNode.value == "2") {
                        nbestNode.value = "3"
                        changed = true
                    }
                    val wordLimitNode = cfg.findByName("WordCandidateLimit")
                    if (wordLimitNode != null && wordLimitNode.value == "15") {
                        wordLimitNode.value = "20"
                        changed = true
                    }
                    if (changed) {
                        fcitx.setImConfig("shuangpin", cfg)
                    }
                    internal.offlineSmartDefaultsApplied.setValue(true)
                }
            } catch (e: Exception) {
                Timber.w(e, "Failed to apply offline smart defaults")
            }
        }
        if (!internal.hideImeInfoPopupApplied.getValue()) {
            try {
                val raw = fcitx.getGlobalConfig()
                val cfg = raw.findByName("cfg")
                if (cfg != null) {
                    val behavior = cfg.getOrCreate("Behavior")
                    behavior.getOrCreate("ShowInputMethodInformation").value = "False"
                    behavior.getOrCreate("showInputMethodInformationWhenFocusIn").value = "False"
                    fcitx.setGlobalConfig(cfg)
                    internal.hideImeInfoPopupApplied.setValue(true)
                }
            } catch (e: Exception) {
                Timber.w(e, "Failed to hide input method switch popup")
            }
        }
    }

    suspend fun syncEngineForLayout(fcitx: FcitxAPI, layout: ShuangpinKeyboardLayout) {
        try {
            val raw = fcitx.getImConfig("shuangpin")
            val cfg = raw.findByName("cfg") ?: return
            val internal = AppPrefs.getInstance().internal
            val profileNode = cfg.getOrCreate("ShuangpinProfile")
            val fuzzyNode = cfg.findByName("Fuzzy")
            val correctionNode = fuzzyNode?.findByName("Correction")

            when (layout) {
                ShuangpinKeyboardLayout.EighteenKey -> {
                    val currentProfile = profileNode.value
                    if (currentProfile.isNotEmpty() && currentProfile != "Custom") {
                        internal.savedShuangpinProfile.setValue(currentProfile)
                    }
                    val currentCorrection = correctionNode?.value
                    if (!currentCorrection.isNullOrEmpty() && currentCorrection != "None") {
                        internal.savedCorrectionLayout.setValue(currentCorrection)
                    }
                    val baseProfile = internal.savedShuangpinProfile.getValue().ifEmpty { "Xiaohe" }
                    val file = spDatFile()
                    file.parentFile?.mkdirs()
                    file.writeText(generateSpDat(baseProfile))

                    profileNode.value = "Custom"
                    correctionNode?.value = "None"
                    internal.managedCustomSpDat.setValue(true)
                    fcitx.setImConfig("shuangpin", cfg)
                }

                ShuangpinKeyboardLayout.Qwerty26 -> {
                    if (internal.managedCustomSpDat.getValue() && profileNode.value == "Custom") {
                        val restoreProfile =
                            internal.savedShuangpinProfile.getValue().ifEmpty { "Xiaohe" }
                        profileNode.value = restoreProfile
                        val restoreCorrection =
                            internal.savedCorrectionLayout.getValue().ifEmpty { "Qwerty" }
                        correctionNode?.value = restoreCorrection
                        internal.managedCustomSpDat.setValue(false)
                        fcitx.setImConfig("shuangpin", cfg)
                    } else if (internal.managedCustomSpDat.getValue()) {
                        internal.managedCustomSpDat.setValue(false)
                    }
                }
            }
        } catch (e: Exception) {
            Timber.w(e, "Failed to sync Shuangpin 18-key engine config")
        }
    }
}

/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import androidx.annotation.Keep
import androidx.core.view.allViews
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.core.InputMethodEntry
import org.fcitx.fcitx5.android.core.KeyState
import org.fcitx.fcitx5.android.core.KeyStates
import org.fcitx.fcitx5.android.data.prefs.AppPrefs
import org.fcitx.fcitx5.android.data.prefs.ManagedPreference
import org.fcitx.fcitx5.android.data.theme.Theme
import org.fcitx.fcitx5.android.input.popup.PopupAction
import org.fcitx.fcitx5.android.utils.alpha
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class EighteenKeyKeyboard(
    context: Context,
    theme: Theme
) : BaseKeyboard(context, theme, currentLayout()) {

    companion object {
        const val Name = "EighteenKey"

        private const val Row1W = 1f / 7f
        private const val Row2W = 1f / 6f
        private const val Row3W = 0.14f

        private val TopThreeRows: List<List<KeyDef>> = listOf(
            listOf(
                AlphabetKey("Q", "1", percentWidth = Row1W),
                DualAlphabetKey("W E", "W", "2", Row1W, popupLetters = arrayOf("W", "E", "2")),
                DualAlphabetKey("R T", "R", "3", Row1W, popupLetters = arrayOf("R", "T", "3")),
                AlphabetKey("Y", "4", percentWidth = Row1W),
                AlphabetKey("U", "5", percentWidth = Row1W),
                DualAlphabetKey("I O", "I", "6", Row1W, popupLetters = arrayOf("I", "O", "6")),
                AlphabetKey("P", "7", percentWidth = Row1W),
            ),
            listOf(
                AlphabetKey("A", "8", percentWidth = Row2W),
                DualAlphabetKey("S D", "S", "9", Row2W, popupLetters = arrayOf("S", "D", "9")),
                DualAlphabetKey("F G", "F", "0", Row2W, popupLetters = arrayOf("F", "G", "0")),
                AlphabetKey("H", "@", percentWidth = Row2W),
                DualAlphabetKey("J K", "J", "-", Row2W, popupLetters = arrayOf("J", "K", "-")),
                AlphabetKey("L", "/", percentWidth = Row2W),
            ),
            listOf(
                CapsKey(),
                AlphabetKey("Z", ":", percentWidth = Row3W),
                DualAlphabetKey("X C", "X", "\"", Row3W, popupLetters = arrayOf("X", "C", "\"")),
                AlphabetKey("V", "?", percentWidth = Row3W),
                DualAlphabetKey("B N", "B", "!", Row3W, popupLetters = arrayOf("B", "N", "!")),
                AlphabetKey("M", "~", percentWidth = Row3W),
                BackspaceKey(),
            ),
        )

        fun currentLayout(): List<List<KeyDef>> =
            TopThreeRows + listOf(TextKeyboard.currentBottomRow())
    }

    val caps: ImageKeyView by lazy { findViewById(R.id.button_caps) }
    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val lang: KeyView by lazy { findViewById(R.id.button_lang) }
    val space: TextKeyView by lazy { findViewById(R.id.button_space) }
    val `return`: ImageKeyView by lazy { findViewById(R.id.button_return) }

    private val showLangSwitchKey = AppPrefs.getInstance().keyboard.showLangSwitchKey

    @Keep
    private val showLangSwitchKeyListener = ManagedPreference.OnChangeListener<Boolean> { _, v ->
        updateLangSwitchKey(v)
    }

    private val keepLettersUppercase by AppPrefs.getInstance().keyboard.keepLettersUppercase

    init {
        updateLangSwitchKey(showLangSwitchKey.getValue())
        showLangSwitchKey.registerOnChangeListener(showLangSwitchKeyListener)
        space.mainText.setTextColor(theme.altKeyTextColor.alpha(0.75f))
    }

    private val textKeys: List<TextKeyView> by lazy {
        allViews.filterIsInstance(TextKeyView::class.java).toList()
    }

    private var capsState: TextKeyboard.CapsState = TextKeyboard.CapsState.None
    private var punctuationMapping: Map<String, String> = mapOf()

    private fun transformAlphabet(c: String): String {
        return when (capsState) {
            TextKeyboard.CapsState.None -> c.lowercase()
            else -> c.uppercase()
        }
    }

    private fun displayAlphabet(c: String): String {
        return if (keepLettersUppercase) c.uppercase() else transformAlphabet(c)
    }

    private fun transformPunctuation(p: String) = punctuationMapping.getOrDefault(p, p)

    override fun onAction(action: KeyAction, source: KeyActionListener.Source) {
        var transformed = action
        when (action) {
            is KeyAction.FcitxKeyAction -> when (source) {
                KeyActionListener.Source.Keyboard -> {
                    when (capsState) {
                        TextKeyboard.CapsState.None -> {
                            transformed = action.copy(act = action.act.lowercase())
                        }
                        TextKeyboard.CapsState.Once -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.Shift)
                            )
                            switchCapsState()
                        }
                        TextKeyboard.CapsState.Lock -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.CapsLock)
                            )
                        }
                    }
                }
                KeyActionListener.Source.Popup -> {
                    if (capsState == TextKeyboard.CapsState.Once) {
                        switchCapsState()
                    }
                }
            }
            is KeyAction.CapsAction -> switchCapsState(action.lock)
            else -> {}
        }
        super.onAction(transformed, source)
    }

    override fun onAttach() {
        capsState = TextKeyboard.CapsState.None
        updateCapsButtonIcon()
        updateAlphabetKeys()
    }

    override fun onReturnDrawableUpdate(returnDrawable: Int) {
        `return`.img.imageResource = returnDrawable
    }

    override fun onPunctuationUpdate(mapping: Map<String, String>) {
        punctuationMapping = mapping
        updatePunctuationKeys()
    }

    override fun onInputMethodUpdate(ime: InputMethodEntry) {
        space.mainText.text = if (Shuangpin18KeyHelper.isShuangpinInputMethod(ime)) {
            "${ime.displayName} (18键·${Shuangpin18KeyHelper.activeProfileDisplayName()})"
        } else {
            ime.displayName
        }
        TextKeyboard.updateCnEnLangLabel(lang, theme, ime)
        if (capsState != TextKeyboard.CapsState.None) {
            switchCapsState()
        }
    }

    override fun onPopupAction(action: PopupAction) {
        val newAction = when (action) {
            is PopupAction.PreviewAction -> {
                val c = action.content
                when {
                    c.all { it.isLetter() } -> action.copy(content = displayAlphabet(c))
                    c.length == 1 -> action.copy(content = transformPunctuation(c))
                    else -> action
                }
            }
            is PopupAction.PreviewUpdateAction -> {
                val c = action.content
                when {
                    c.all { it.isLetter() } -> action.copy(content = displayAlphabet(c))
                    c.length == 1 -> action.copy(content = transformPunctuation(c))
                    else -> action
                }
            }
            else -> action
        }
        super.onPopupAction(newAction)
    }

    private fun switchCapsState(lock: Boolean = false) {
        capsState =
            if (lock) {
                when (capsState) {
                    TextKeyboard.CapsState.Lock -> TextKeyboard.CapsState.None
                    else -> TextKeyboard.CapsState.Lock
                }
            } else {
                when (capsState) {
                    TextKeyboard.CapsState.None -> TextKeyboard.CapsState.Once
                    else -> TextKeyboard.CapsState.None
                }
            }
        updateCapsButtonIcon()
        updateAlphabetKeys()
    }

    private fun updateAlphabetKeys() {
        textKeys.forEach {
            if (it.def !is KeyDef.Appearance.AltText) return@forEach
            val str = it.def.displayText
            if (str.any { ch -> ch.isLetter() }) {
                it.mainText.text = displayAlphabet(str)
            }
        }
    }

    private fun updateCapsButtonIcon() {
        caps.img.apply {
            imageResource = when (capsState) {
                TextKeyboard.CapsState.None -> R.drawable.ic_capslock_none
                TextKeyboard.CapsState.Once -> R.drawable.ic_capslock_once
                TextKeyboard.CapsState.Lock -> R.drawable.ic_capslock_lock
            }
        }
    }

    private fun updateLangSwitchKey(visible: Boolean) {
        lang.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun updatePunctuationKeys() {
        textKeys.forEach {
            if (it is AltTextKeyView) {
                val def = it.def as KeyDef.Appearance.AltText
                it.altText.text = transformPunctuation(def.altText)
            } else {
                val def = it.def as KeyDef.Appearance.Text
                it.mainText.text = def.displayText.let { str ->
                    if (str.length != 1 || str[0].run { isLetterOrDigit() || isWhitespace() }) return@forEach
                    transformPunctuation(str)
                }
            }
        }
    }
}

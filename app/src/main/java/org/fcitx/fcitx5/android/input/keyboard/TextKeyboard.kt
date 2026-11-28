/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.input.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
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
import org.fcitx.fcitx5.android.input.picker.PickerWindow
import org.fcitx.fcitx5.android.input.popup.PopupAction
import org.fcitx.fcitx5.android.utils.alpha
import splitties.views.imageResource

@SuppressLint("ViewConstructor")
class TextKeyboard(
    context: Context,
    theme: Theme
) : BaseKeyboard(context, theme, currentLayout()) {

    enum class CapsState { None, Once, Lock }

    companion object {
        const val Name = "Text"

        private val TopThreeRows: List<List<KeyDef>> = listOf(
            listOf(
                AlphabetKey("Q", "1"),
                AlphabetKey("W", "2"),
                AlphabetKey("E", "3"),
                AlphabetKey("R", "4"),
                AlphabetKey("T", "5"),
                AlphabetKey("Y", "6"),
                AlphabetKey("U", "7"),
                AlphabetKey("I", "8"),
                AlphabetKey("O", "9"),
                AlphabetKey("P", "0")
            ),
            listOf(
                AlphabetKey("A", "@"),
                AlphabetKey("S", "*"),
                AlphabetKey("D", "+"),
                AlphabetKey("F", "-"),
                AlphabetKey("G", "="),
                AlphabetKey("H", "/"),
                AlphabetKey("J", "#"),
                AlphabetKey("K", "("),
                AlphabetKey("L", ")")
            ),
            listOf(
                CapsKey(),
                AlphabetKey("Z", "'"),
                AlphabetKey("X", ":"),
                AlphabetKey("C", "\""),
                AlphabetKey("V", "?"),
                AlphabetKey("B", "!"),
                AlphabetKey("N", "~"),
                AlphabetKey("M", "\\"),
                BackspaceKey()
            )
        )

        val ClassicBottomRow: List<KeyDef> = listOf(
            LayoutSwitchKey("?123", ""),
            CommaKey(0.1f, KeyDef.Appearance.Variant.Alternative),
            LanguageKey(),
            SpaceKey(),
            SymbolKey(".", 0.1f, KeyDef.Appearance.Variant.Alternative),
            ReturnKey()
        )

        /**
         * Ergonomic 7-key Chinese bottom row (symmetric alignment with Shift & Backspace):
         * [符 15%] [123 11.5%] [， 10%] [Space 27%] [。 10%] [中/英 11.5%] [Return 15%]
         */
        val ModernCnBottomRow: List<KeyDef> = listOf(
            TextPickerSwitchKey("符", PickerWindow.Key.Symbol, 0.15f, KeyDef.Appearance.Variant.Alternative),
            LayoutSwitchKey("123", NumberKeyboard.Name, 0.115f, KeyDef.Appearance.Variant.Alternative),
            ModernCommaKey(0.10f, KeyDef.Appearance.Variant.Normal),
            SpaceKey(),
            SymbolKey(".", 0.10f, KeyDef.Appearance.Variant.Normal),
            CnEnLanguageKey(0.115f, KeyDef.Appearance.Variant.Alternative),
            ReturnKey(0.15f)
        )

        val Layout: List<List<KeyDef>> = TopThreeRows + listOf(ModernCnBottomRow)

        fun currentBottomRow(): List<KeyDef> =
            when (AppPrefs.getInstance().keyboard.bottomRowLayout.getValue()) {
                BottomRowLayout.ModernCn -> ModernCnBottomRow
                BottomRowLayout.Classic -> ClassicBottomRow
            }

        fun currentLayout(): List<List<KeyDef>> = TopThreeRows + listOf(currentBottomRow())

        fun updateCnEnLangLabel(lang: KeyView, theme: Theme, ime: InputMethodEntry) {
            val textLang = lang as? TextKeyView ?: return
            val isChinese = Shuangpin18KeyHelper.isChineseInputMethod(ime)
            val label = SpannableString("中/英")
            val activeColor = theme.keyTextColor
            val mutedColor = theme.altKeyTextColor.alpha(0.55f)
            if (isChinese) {
                label.setSpan(StyleSpan(Typeface.BOLD), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(ForegroundColorSpan(activeColor), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(RelativeSizeSpan(1.05f), 0, 1, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(ForegroundColorSpan(mutedColor), 1, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(RelativeSizeSpan(0.85f), 1, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            } else {
                label.setSpan(ForegroundColorSpan(mutedColor), 0, 2, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(RelativeSizeSpan(0.85f), 0, 2, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(StyleSpan(Typeface.BOLD), 2, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(ForegroundColorSpan(activeColor), 2, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                label.setSpan(RelativeSizeSpan(1.05f), 2, 3, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textLang.mainText.text = label
        }
    }

    val caps: ImageKeyView by lazy { findViewById(R.id.button_caps) }
    val backspace: ImageKeyView by lazy { findViewById(R.id.button_backspace) }
    val quickphrase: ImageKeyView by lazy { findViewById(R.id.button_quickphrase) }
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

    private var capsState: CapsState = CapsState.None
    private var isChineseIme: Boolean = false

    private fun transformAlphabet(c: String): String {
        return when (capsState) {
            CapsState.None -> c.lowercase()
            else -> c.uppercase()
        }
    }

    private fun displayAlphabet(c: String): String {
        return if (keepLettersUppercase || isChineseIme) c.uppercase() else transformAlphabet(c)
    }

    private var punctuationMapping: Map<String, String> = mapOf()
    private fun transformPunctuation(p: String) = punctuationMapping.getOrDefault(p, p)

    override fun onAction(action: KeyAction, source: KeyActionListener.Source) {
        var transformed = action
        when (action) {
            is KeyAction.FcitxKeyAction -> when (source) {
                KeyActionListener.Source.Keyboard -> {
                    when (capsState) {
                        CapsState.None -> {
                            transformed = action.copy(act = action.act.lowercase())
                        }
                        CapsState.Once -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.Shift)
                            )
                            switchCapsState()
                        }
                        CapsState.Lock -> {
                            transformed = action.copy(
                                act = action.act.uppercase(),
                                states = KeyStates(KeyState.Virtual, KeyState.CapsLock)
                            )
                        }
                    }
                }
                KeyActionListener.Source.Popup -> {
                    if (capsState == CapsState.Once) {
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
        capsState = CapsState.None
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
        isChineseIme = Shuangpin18KeyHelper.isChineseInputMethod(ime)
        space.mainText.text = buildString {
            append(ime.displayName)
            ime.subMode.run { label.ifEmpty { name.ifEmpty { null } } }?.let { append(" ($it)") }
        }
        updateCnEnLangLabel(lang, theme, ime)
        if (capsState != CapsState.None) {
            switchCapsState()
        } else {
            updateAlphabetKeys()
        }
    }

    private fun transformPopupPreview(c: String): String {
        if (c.length != 1) return c
        if (c[0].isLetter()) return displayAlphabet(c)
        return transformPunctuation(c)
    }

    override fun onPopupAction(action: PopupAction) {
        val newAction = when (action) {
            is PopupAction.PreviewAction -> action.copy(content = transformPopupPreview(action.content))
            is PopupAction.PreviewUpdateAction -> action.copy(content = transformPopupPreview(action.content))
            is PopupAction.ShowKeyboardAction -> {
                when (action.keyboard) {
                    is KeyDef.Popup.Keyboard.Preset -> {
                        val label = action.keyboard.label
                        if (label.length == 1 && label[0].isLetter())
                            action.copy(
                                keyboard = action.keyboard.copy(label = transformAlphabet(label))
                            )
                        else action
                    }
                    is KeyDef.Popup.Keyboard.Explicit -> action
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
                    CapsState.Lock -> CapsState.None
                    else -> CapsState.Lock
                }
            } else {
                when (capsState) {
                    CapsState.None -> CapsState.Once
                    else -> CapsState.None
                }
            }
        updateCapsButtonIcon()
        updateAlphabetKeys()
    }

    private fun updateCapsButtonIcon() {
        caps.img.apply {
            imageResource = when (capsState) {
                CapsState.None -> R.drawable.ic_capslock_none
                CapsState.Once -> R.drawable.ic_capslock_once
                CapsState.Lock -> R.drawable.ic_capslock_lock
            }
        }
    }

    private fun updateLangSwitchKey(visible: Boolean) {
        lang.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun updateAlphabetKeys() {
        textKeys.forEach {
            if (it.def !is KeyDef.Appearance.AltText) return@forEach
            it.mainText.text = it.def.displayText.let { str ->
                if (str.length != 1 || !str[0].isLetter()) return@forEach
                displayAlphabet(str)
            }
        }
    }

    private fun updatePunctuationKeys() {
        textKeys.forEach {
            if (it is AltTextKeyView) {
                it.def as KeyDef.Appearance.AltText
                it.altText.text = transformPunctuation(it.def.altText)
            } else {
                it.def as KeyDef.Appearance.Text
                it.mainText.text = it.def.displayText.let { str ->
                    if (str.length != 1 || str[0].run { isLetterOrDigit() || isWhitespace() }) return@forEach
                    transformPunctuation(str)
                }
            }
        }
    }

}
/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2021-2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.ui.common

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcher
import androidx.annotation.CallSuper
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import org.fcitx.fcitx5.android.R
import org.fcitx.fcitx5.android.ui.main.MainViewModel
import org.fcitx.fcitx5.android.ui.main.MainViewModel.ButtonMode
import splitties.dimensions.dp
import java.util.Collections

private const val PAYLOAD_CORNERS = "corners"

abstract class DynamicListAdapter<T>(
    initialEntries: List<T>,
    val enableAddAndDelete: Boolean = true,
    val enableOrder: Boolean = false,
    val initCheckBox: (CheckBox.(T) -> Unit) = { visibility = View.GONE },
    var initEditButton: (ImageButton.(T) -> Unit) = { visibility = View.GONE },
    var initSettingsButton: (ImageButton.(T) -> Unit) = { visibility = View.GONE }
) :
    RecyclerView.Adapter<DynamicListAdapter<T>.ViewHolder>() {

    private val _entries = initialEntries.toMutableList()

    val entries: List<T>
        get() = _entries

    var multiselect = false
        private set

    private val selected = mutableListOf<T>()

    private var listener: OnItemChangedListener<T>? = null

    fun removeItemChangedListener() {
        listener = null
    }

    fun addOnItemChangedListener(x: OnItemChangedListener<T>) {
        listener = listener?.let { OnItemChangedListener.merge(it, x) } ?: x
    }

    protected var itemTouchHelper: ItemTouchHelper? = null

    var removable: (T) -> Boolean = { true }

    private var onBackPressedCallback: OnBackPressedCallback? = null

    abstract fun showEntry(x: T): String

    private var mainViewModel: MainViewModel? = null

    fun setViewModel(model: MainViewModel) {
        mainViewModel = model
    }

    inner class ViewHolder(entryUi: DynamicListEntryUi) : RecyclerView.ViewHolder(entryUi.root) {
        val multiselectCheckBox = entryUi.multiselectCheckBox
        val handleImage = entryUi.handleImage
        val checkBox = entryUi.checkBox
        val nameText = entryUi.nameText
        val editButton = entryUi.editButton
        val settingsButton = entryUi.settingsButton
        var hasBoundItem = false
    }

    private fun buildCardBackground(
        ctx: Context,
        isFirst: Boolean,
        isLast: Boolean,
        isFloating: Boolean = false
    ): RippleDrawable {
        val outer = ctx.dp(24f)
        val inner = ctx.dp(4f)
        val floatR = ctx.dp(18f)
        val topR = if (isFloating) floatR else if (isFirst) outer else inner
        val botR = if (isFloating) floatR else if (isLast) outer else inner
        val radii = floatArrayOf(topR, topR, topR, topR, botR, botR, botR, botR)

        val surfaceColor = ContextCompat.getColor(ctx, R.color.ice_card_surface)
        val rippleColor = ContextCompat.getColor(ctx, R.color.ice_card_ripple)

        val cardBg = GradientDrawable().apply {
            setColor(surfaceColor)
            cornerRadii = radii
        }
        val mask = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadii = radii
        }
        return RippleDrawable(ColorStateList.valueOf(rippleColor), cardBg, mask)
    }

    internal fun applyCardPositionStyle(view: View, position: Int) {
        if (position < 0 || position >= itemCount) return
        val ctx = view.context
        val isFirst = position == 0
        val isLast = position == itemCount - 1
        view.background = buildCardBackground(ctx, isFirst, isLast)
        (view.layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
            topMargin = 0
            bottomMargin = if (isLast) ctx.dp(12) else ctx.dp(3)
        }
    }

    internal fun applyFloatingCardStyle(view: View) {
        view.background = buildCardBackground(view.context, isFirst = false, isLast = false, isFloating = true)
    }

    internal fun refreshCardCorners() {
        if (itemCount > 0) {
            notifyItemRangeChanged(0, itemCount, PAYLOAD_CORNERS)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(DynamicListEntryUi(parent.context))

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: MutableList<Any>) {
        if (payloads.isNotEmpty() && payloads.all { it == PAYLOAD_CORNERS } && holder.hasBoundItem) {
            applyCardPositionStyle(holder.itemView, position)
            return
        }
        super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.itemView.apply {
            alpha = 1f
            translationX = 0f
            translationY = 0f
            translationZ = 0f
        }
        applyCardPositionStyle(holder.itemView, position)
        holder.hasBoundItem = true
        val item = entries[position]
        with(holder) {
            handleImage.setOnLongClickListener {
                if (!multiselect && removable(item))
                    itemTouchHelper
                        ?.startDrag(this)
                        ?.run { true }
                        ?: false
                else false
            }
            nameText.text = showEntry(item)

            if (multiselect) {
                handleImage.visibility = View.GONE
                multiselectCheckBox.visibility = View.VISIBLE
                checkBox.visibility = View.GONE
                settingsButton.visibility = View.GONE
                editButton.visibility = View.GONE
            } else {
                handleImage.visibility = if (enableOrder) View.VISIBLE else View.GONE
                multiselectCheckBox.visibility = View.GONE
                checkBox.visibility = View.VISIBLE
                settingsButton.visibility = View.VISIBLE
                editButton.visibility = View.VISIBLE
                initCheckBox(checkBox, item)
                initSettingsButton(settingsButton, item)
                initEditButton(editButton, item)
            }

            multiselectCheckBox.isChecked = item in selected

            if (enableAddAndDelete && removable(item)) {
                multiselectCheckBox.setOnCheckedChangeListener { _, isChecked ->
                    select(item, isChecked)
                }
                nameText.setOnLongClickListener {
                    itemTouchHelper?.startDrag(holder)
                    true
                }
                nameText.setOnClickListener {
                    if (multiselect) {
                        multiselectCheckBox.toggle()
                    }
                }
            } else {
                multiselectCheckBox.isEnabled = false
                multiselectCheckBox.setOnCheckedChangeListener(null)
                nameText.setOnClickListener(null)
            }
        }
    }

    override fun onViewRecycled(holder: DynamicListAdapter<T>.ViewHolder) {
        // reset view state and remove listeners once recycled
        holder.apply {
            hasBoundItem = false
            itemView.alpha = 1f
            itemView.translationX = 0f
            itemView.translationY = 0f
            itemView.translationZ = 0f
            multiselectCheckBox.setOnCheckedChangeListener(null)
            multiselectCheckBox.isEnabled = true
            multiselectCheckBox.isChecked = false
            checkBox.setOnCheckedChangeListener(null)
            checkBox.isEnabled = true
            checkBox.isChecked = false
            nameText.setOnClickListener(null)
            settingsButton.setOnClickListener(null)
            editButton.setOnClickListener(null)
        }
    }

    private fun select(item: T, shouldSelect: Boolean) {
        if (!enableAddAndDelete || !multiselect)
            return
        if (shouldSelect) {
            if (selected.indexOf(item) == -1) selected.add(item)
        } else {
            selected.remove(item)
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    @CallSuper
    open fun enterMultiSelect(onBackPressedDispatcher: OnBackPressedDispatcher) {
        mainViewModel?.let {
            if (multiselect)
                return
            onBackPressedCallback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    exitMultiSelect()
                }
            }
            onBackPressedDispatcher.addCallback(onBackPressedCallback!!)
            it.toolbarButton.value = ButtonMode.DELETE
            multiselect = true
            notifyDataSetChanged()
        }
    }

    internal fun deleteSelected() {
        if (!multiselect || selected.isEmpty())
            return
        val indexed = selected.mapNotNull { entry ->
            indexItem(entry).takeIf { it != -1 }?.let { it to entry }
        }.sortedByDescending { it.first }
        indexed.forEach { (index, _) ->
            _entries.removeAt(index)
            notifyItemRemoved(index)
        }
        if (itemCount > 0) {
            notifyItemChanged(0, PAYLOAD_CORNERS)
            if (itemCount > 1) notifyItemChanged(itemCount - 1, PAYLOAD_CORNERS)
        }
        listener?.onItemRemovedBatch(indexed)
    }

    @SuppressLint("NotifyDataSetChanged")
    @CallSuper
    open fun exitMultiSelect() {
        mainViewModel?.let {
            if (!multiselect)
                return
            onBackPressedCallback?.remove()
            multiselect = false
            selected.clear()
            notifyDataSetChanged()
            it.toolbarButton.value = if (entries.isNotEmpty()) ButtonMode.EDIT else ButtonMode.NONE
        }
    }

    override fun getItemCount(): Int = entries.size

    @CallSuper
    open fun addItem(idx: Int = _entries.size, item: T) {
        _entries.add(idx, item)
        notifyItemInserted(idx)
        // Only refresh adjacent existing items whose top/bottom corner radius may have changed;
        // never send a payload update to the newly inserted `idx` itself.
        if (idx > 0) notifyItemChanged(idx - 1, PAYLOAD_CORNERS)
        if (idx + 1 < itemCount) notifyItemChanged(idx + 1, PAYLOAD_CORNERS)
        listener?.onItemAdded(idx, item)
        mainViewModel?.toolbarButton?.value = ButtonMode.EDIT
    }

    @CallSuper
    open fun removeItem(idx: Int): T {
        val item = _entries.removeAt(idx)
        notifyItemRemoved(idx)
        if (idx > 0 && idx - 1 < itemCount) notifyItemChanged(idx - 1, PAYLOAD_CORNERS)
        if (idx < itemCount) notifyItemChanged(idx, PAYLOAD_CORNERS)
        listener?.onItemRemoved(idx, item)
        if (entries.isEmpty())
            mainViewModel?.toolbarButton?.value = ButtonMode.NONE
        return item
    }

    @CallSuper
    open fun swapItem(fromIdx: Int, toIdx: Int) {
        Collections.swap(_entries, fromIdx, toIdx)
        notifyItemMoved(fromIdx, toIdx)
        listener?.onItemSwapped(fromIdx, toIdx, _entries[toIdx])
    }

    @CallSuper
    open fun updateItem(idx: Int, item: T) {
        val old = _entries[idx]
        _entries[idx] = item
        notifyItemChanged(idx)
        listener?.onItemUpdated(idx, old, item)
    }

    fun indexItem(item: T): Int = _entries.indexOf(item)
}

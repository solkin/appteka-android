package com.tomclaw.appsend.screen.upload.adapter.screenshots

import android.annotation.SuppressLint
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import com.tomclaw.appsend.util.adapter.BaseItemViewHolder
import com.tomclaw.appsend.util.adapter.SimpleRecyclerAdapter
import com.tomclaw.appsend.util.adapter.ItemView
import com.tomclaw.appsend.R

interface ScreenshotsItemView : ItemView {

    fun notifyChanged()

    fun showHint(required: Boolean)

    fun showRequiredFieldError()

}

class ScreenshotsItemViewHolder(
    view: View,
    private val adapter: SimpleRecyclerAdapter,
) : BaseItemViewHolder(view), ScreenshotsItemView {

    private val recycler: RecyclerView = view.findViewById(R.id.recycler)
    private val hint: TextView = view.findViewById(R.id.screenshots_hint)

    private val layoutManager: LinearLayoutManager

    init {
        val orientation = RecyclerView.HORIZONTAL
        layoutManager = LinearLayoutManager(view.context, orientation, false)
        adapter.setHasStableIds(true)
        recycler.adapter = adapter
        recycler.layoutManager = layoutManager
        recycler.itemAnimator = DefaultItemAnimator()
        recycler.itemAnimator?.changeDuration = DURATION_MEDIUM
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun notifyChanged() {
        adapter.notifyDataSetChanged()
    }

    override fun showHint(required: Boolean) {
        hint.isVisible = required
        if (required) {
            hint.text = hint.context.getString(R.string.screenshots_required_hint)
            hint.setTextColor(
                MaterialColors.getColor(hint, com.google.android.material.R.attr.colorOnSurfaceVariant)
            )
        }
    }

    override fun showRequiredFieldError() {
        hint.isVisible = true
        hint.text = hint.context.getString(R.string.screenshots_required_error)
        hint.setTextColor(MaterialColors.getColor(hint, androidx.appcompat.R.attr.colorError))
    }

    override fun onUnbind() {
    }

}

private const val DURATION_MEDIUM = 300L

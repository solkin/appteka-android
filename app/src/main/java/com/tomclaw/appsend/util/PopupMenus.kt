package com.tomclaw.appsend.util

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.annotation.MenuRes
import androidx.appcompat.view.ContextThemeWrapper
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.Toolbar
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.forEach
import com.google.android.material.R as MaterialR
import com.google.android.material.color.MaterialColors
import com.tomclaw.appsend.R

/**
 * Shows a Material 3 Expressive [PopupMenu] with icons anchored to [anchorId]
 * inside this toolbar.
 *
 * Uses the public [PopupMenu.setForceShowIcon] API styled via
 * [R.style.AppTheme_PopupOverlay], tints every item's icon with
 * `colorOnSurfaceVariant`, and dismisses automatically if the toolbar detaches
 * so it cannot leak a window.
 */
fun Toolbar.showOverflowPopupMenu(
    @MenuRes menuRes: Int,
    anchorId: Int = R.id.menu_more,
    prepare: (Menu) -> Unit = {},
    onItemClick: (MenuItem) -> Boolean,
) {
    dismissOverflowPopupMenu()
    val anchor: View = findViewById(anchorId) ?: this
    val themedContext = ContextThemeWrapper(context, R.style.AppTheme_PopupOverlay)
    val popup = PopupMenu(
        themedContext,
        anchor,
        Gravity.END,
        androidx.appcompat.R.attr.actionOverflowMenuStyle,
        0,
    )
    popup.inflate(menuRes)
    prepare(popup.menu)
    if (!popup.menu.hasVisibleItems()) {
        return
    }
    val iconTint = MaterialColors.getColor(anchor, MaterialR.attr.colorOnSurfaceVariant)
    popup.menu.forEach { item ->
        item.icon?.let { raw ->
            val wrapped = DrawableCompat.wrap(raw.mutate())
            DrawableCompat.setTintList(wrapped, ColorStateList.valueOf(iconTint))
            item.icon = wrapped
        }
    }
    popup.setForceShowIcon(true)
    popup.setOnMenuItemClickListener(onItemClick)
    val detachListener = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) {
            popup.dismiss()
        }
    }
    addOnAttachStateChangeListener(detachListener)
    popup.setOnDismissListener {
        removeOnAttachStateChangeListener(detachListener)
        if (getTag(R.id.tag_overflow_popup) === popup) {
            setTag(R.id.tag_overflow_popup, null)
        }
    }
    setTag(R.id.tag_overflow_popup, popup)
    popup.show()
}

fun Toolbar.dismissOverflowPopupMenu() {
    val popup = getTag(R.id.tag_overflow_popup) as? PopupMenu ?: return
    setTag(R.id.tag_overflow_popup, null)
    popup.dismiss()
}
